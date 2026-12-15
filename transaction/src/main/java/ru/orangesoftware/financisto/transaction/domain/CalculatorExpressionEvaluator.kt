// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.transaction.domain

private const val PercentDivisor = 100.0
private const val UnaryPredecessors = "(*+-/"

/**
 * Pure Kotlin recursive-descent arithmetic evaluator supporting +, -, *, /, %, unary signs, and parentheses.
 */
object CalculatorExpressionEvaluator {

    private data class TermValue(val value: Double, val isPercent: Boolean) {
        fun asScalar(): Double = if (isPercent) value / PercentDivisor else value
    }

    fun evaluate(expression: String): Double? {
        val sanitized = sanitize(expression)
        if (sanitized.isEmpty()) return null
        val parser = Parser(sanitized)
        val result = parser.parseExpression()
        return result?.takeIf { parser.isAtEnd && it.isFinite() }
    }

    fun toggleSign(expression: String): String = when {
        expression.isEmpty() -> "-"
        expression == "-" -> ""
        else -> toggleTrailingOperator(expression) ?: toggleTrailingOperand(expression)
    }

    private fun toggleTrailingOperand(expression: String): String {
        val start = findTrailingOperandStart(expression)
        return if (start == null) {
            if (expression.startsWith('-')) expression.drop(1) else "-$expression"
        } else if (start == 0) {
            "-$expression"
        } else {
            val prev = expression[start - 1]
            when {
                prev == '+' -> expression.replaceRange(start - 1, start, "-")
                prev == '-' && (start == 1 || expression[start - 2] in UnaryPredecessors) ->
                    expression.removeRange(start - 1, start)
                prev == '-' -> expression.replaceRange(start - 1, start, "+")
                prev in "(*/" -> expression.substring(0, start) + "-" + expression.substring(start)
                expression.startsWith('-') -> expression.drop(1)
                else -> "-$expression"
            }
        }
    }

    private fun toggleTrailingOperator(expression: String): String? {
        return when (expression.last()) {
            '+' -> expression.dropLast(1) + "-"
            '(', '*', '/' -> "$expression-"
            '-' -> {
                val prev = expression.getOrNull(expression.length - 2)
                if (prev != null && (prev.isDigit() || prev == ')' || prev == '%')) {
                    expression.dropLast(1) + "+"
                } else {
                    expression.dropLast(1)
                }
            }
            else -> null
        }
    }

    private fun findTrailingOperandStart(expression: String): Int? {
        var idx = expression.length - 1
        while (idx >= 0 && expression[idx] == '%') {
            idx--
        }
        return when {
            idx < 0 -> null
            expression[idx].isDigit() || expression[idx] == '.' -> {
                while (idx >= 0 && (expression[idx].isDigit() || expression[idx] == '.')) {
                    idx--
                }
                idx + 1
            }
            expression[idx] == ')' -> findMatchingParenStart(expression, idx)
            else -> null
        }
    }

    private fun findMatchingParenStart(expression: String, closeIndex: Int): Int? {
        var idx = closeIndex
        var depth = 0
        var result: Int? = null
        while (idx >= 0 && result == null) {
            if (expression[idx] == ')') {
                depth++
            } else if (expression[idx] == '(') {
                depth--
                if (depth == 0) result = idx
            }
            idx--
        }
        return result
    }

    private fun sanitize(expression: String): String {
        return buildString(expression.length) {
            for (ch in expression) {
                when (ch) {
                    ' ', '\t', '\n', '\r' -> Unit
                    ',' -> append('.')
                    '×' -> append('*')
                    '÷' -> append('/')
                    '−' -> append('-')
                    else -> append(ch)
                }
            }
        }
    }

    private class Parser(private val text: String) {
        private var pos = 0

        val isAtEnd: Boolean
            get() = pos >= text.length

        fun parseExpression(): Double? {
            var left = parseTerm()?.asScalar()
            while (left != null && pos < text.length) {
                val op = text[pos]
                if (op != '+' && op != '-') break
                pos++
                val right = parseTerm()
                left = if (right == null) {
                    null
                } else {
                    val delta = if (right.isPercent) left * (right.value / PercentDivisor) else right.value
                    if (op == '+') left + delta else left - delta
                }
            }
            return left
        }

        private fun parseTerm(): TermValue? {
            val first = parseFactor() ?: return null
            val hasMulDiv = pos < text.length && (text[pos] == '*' || text[pos] == '/')
            return if (!hasMulDiv) {
                first
            } else {
                var acc: Double? = first.asScalar()
                while (acc != null && pos < text.length) {
                    val op = text[pos]
                    if (op != '*' && op != '/') break
                    pos++
                    acc = applyMulDiv(acc, op, parseFactor()?.asScalar())
                }
                acc?.let { TermValue(it, isPercent = false) }
            }
        }

        private fun applyMulDiv(left: Double, op: Char, right: Double?): Double? = when {
            right == null -> null
            op == '/' && right == 0.0 -> null
            op == '*' -> left * right
            else -> left / right
        }

        private fun parseFactor(): TermValue? {
            if (pos >= text.length) return null
            return when (text[pos]) {
                '+' -> {
                    pos++
                    parseFactor()
                }
                '-' -> {
                    pos++
                    parseFactor()?.let { it.copy(value = -it.value) }
                }
                '(' -> parseParenthesized()?.let { applyTrailingPercent(it) }
                else -> parseNumber()?.let { applyTrailingPercent(it) }
            }
        }

        private fun applyTrailingPercent(base: Double): TermValue {
            var value = base
            var isPercent = false
            while (pos < text.length && text[pos] == '%') {
                pos++
                if (!isPercent) {
                    isPercent = true
                } else {
                    value /= PercentDivisor
                }
            }
            return TermValue(value, isPercent)
        }

        private fun parseParenthesized(): Double? {
            pos++
            val inner = parseExpression()
            val valid = inner != null && pos < text.length && text[pos] == ')'
            if (valid) pos++
            return if (valid) inner else null
        }

        private fun parseNumber(): Double? {
            val start = pos
            var dotSeen = false
            while (pos < text.length) {
                val ch = text[pos]
                if (ch.isDigit()) {
                    pos++
                } else if (ch == '.' && !dotSeen) {
                    dotSeen = true
                    pos++
                } else {
                    break
                }
            }
            return if (pos == start) null else text.substring(start, pos).toDoubleOrNull()
        }
    }
}
