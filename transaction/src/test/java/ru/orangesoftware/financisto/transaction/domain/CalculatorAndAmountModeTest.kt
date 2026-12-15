// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.transaction.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.orangesoftware.financisto.transaction.model.AccountOption
import ru.orangesoftware.financisto.transaction.model.CategoryOption
import ru.orangesoftware.financisto.transaction.model.CurrencyOption
import ru.orangesoftware.financisto.transaction.model.EditableSplit
import ru.orangesoftware.financisto.transaction.model.TransactionCatalog
import ru.orangesoftware.financisto.transaction.model.TransactionFormPreferences
import ru.orangesoftware.financisto.transaction.model.TransactionIds
import ru.orangesoftware.financisto.transaction.model.TransactionMode
import ru.orangesoftware.financisto.transaction.mvi.ActiveSheet
import ru.orangesoftware.financisto.transaction.mvi.CalculatorTarget
import ru.orangesoftware.financisto.transaction.mvi.TransactionFormState
import ru.orangesoftware.financisto.transaction.mvi.TransactionIntent
import ru.orangesoftware.financisto.transaction.mvi.TransactionUiState

class CalculatorAndAmountModeTest {

    @Test
    fun calculatorEvaluatorSupportsPercentageExpressionsAndRejectsMalformedOnes() {
        assertEvaluatesTo(55.0, "50+10%")
        assertEvaluatesTo(45.0, "50-10%")
        assertEvaluatesTo(5.0, "50*10%")
        assertEvaluatesTo(500.0, "50/10%")
        assertEvaluatesTo(0.1, "10%")
        assertEvaluatesTo(121.0, "100+10%+10%")
        assertEvaluatesTo(101.0, "100+2*50%")
        assertEvaluatesTo(55.0, "50+(5+5)%")
        assertEvaluatesTo(-55.0, "-50+10%")
        assertEvaluatesTo(0.001, "10%%")
        assertNull(CalculatorExpressionEvaluator.evaluate("%"))
        assertNull(CalculatorExpressionEvaluator.evaluate("50+%"))
        assertNull(CalculatorExpressionEvaluator.evaluate("50%2"))
        assertNull(CalculatorExpressionEvaluator.evaluate("10/0%"))
    }

    @Test
    fun calculatorEvaluatorToggleSignHandlesNumbersGroupsAndOperators() {
        assertEquals("-", CalculatorExpressionEvaluator.toggleSign(""))
        assertEquals("", CalculatorExpressionEvaluator.toggleSign("-"))
        assertEquals("-50", CalculatorExpressionEvaluator.toggleSign("50"))
        assertEquals("50", CalculatorExpressionEvaluator.toggleSign("-50"))
        assertEquals("-50%", CalculatorExpressionEvaluator.toggleSign("50%"))
        assertEquals("50-10", CalculatorExpressionEvaluator.toggleSign("50+10"))
        assertEquals("50+10", CalculatorExpressionEvaluator.toggleSign("50-10"))
        assertEquals("50-10%", CalculatorExpressionEvaluator.toggleSign("50+10%"))
        assertEquals("50*-2", CalculatorExpressionEvaluator.toggleSign("50*2"))
        assertEquals("50*2", CalculatorExpressionEvaluator.toggleSign("50*-2"))
        assertEquals("-(50+10)", CalculatorExpressionEvaluator.toggleSign("(50+10)"))
        assertEquals("(50+10)", CalculatorExpressionEvaluator.toggleSign("-(50+10)"))
        assertEquals("100-(50+10)", CalculatorExpressionEvaluator.toggleSign("100+(50+10)"))
        assertEquals("50-", CalculatorExpressionEvaluator.toggleSign("50+"))
        assertEquals("50*-", CalculatorExpressionEvaluator.toggleSign("50*"))
        assertEquals("50+", CalculatorExpressionEvaluator.toggleSign("50-"))
        assertEquals("50*", CalculatorExpressionEvaluator.toggleSign("50*-"))
        assertEquals("(-", CalculatorExpressionEvaluator.toggleSign("("))
        assertEquals("(", CalculatorExpressionEvaluator.toggleSign("(-"))
    }

    @Test
    fun amountModeReducerFlipsExpenseAndIncomeOnNegativeCalculatorResult() {
        val expenseState = blankReadyState()
        val afterNegPrimary = AmountModeReducer.reduce(
            expenseState,
            TransactionIntent.ApplyCalculatorResult(CalculatorTarget.PRIMARY_AMOUNT, -25.0),
        )
        assertEquals(TransactionMode.INCOME, afterNegPrimary.form.mode)
        assertEquals(2500L, afterNegPrimary.form.primaryAmountMinor)

        val afterSecondNegPrimary = AmountModeReducer.reduce(
            afterNegPrimary,
            TransactionIntent.ApplyCalculatorResult(CalculatorTarget.PRIMARY_AMOUNT, -12.5),
        )
        assertEquals(TransactionMode.EXPENSE, afterSecondNegPrimary.form.mode)
        assertEquals(1250L, afterSecondNegPrimary.form.primaryAmountMinor)

        val dualCurrencyExpense = expenseState.copy(
            form = expenseState.form.copy(
                originalCurrencyId = 2L,
                primaryAmountMinor = 10000L,
                primaryAmountInput = "100.00",
            ),
        )
        val afterNegSecondary = AmountModeReducer.reduce(
            dualCurrencyExpense,
            TransactionIntent.ApplyCalculatorResult(CalculatorTarget.SECONDARY_AMOUNT, -80.0),
        )
        assertEquals(TransactionMode.INCOME, afterNegSecondary.form.mode)
        assertEquals(8000L, afterNegSecondary.form.secondaryAmountMinor)
    }

    @Test
    fun amountModeReducerPreservesTransferRateZeroAndFlipsSplitSignOnNegativeCalculatorResult() {
        val expenseState = blankReadyState()
        val transferState = AmountModeReducer.reduce(
            expenseState,
            TransactionIntent.SwitchMode(TransactionMode.TRANSFER),
        )
        val afterNegTransfer = AmountModeReducer.reduce(
            transferState,
            TransactionIntent.ApplyCalculatorResult(CalculatorTarget.PRIMARY_AMOUNT, -30.0),
        )
        assertEquals(TransactionMode.TRANSFER, afterNegTransfer.form.mode)
        assertEquals(3000L, afterNegTransfer.form.primaryAmountMinor)

        val dualCurrencyExpense = expenseState.copy(
            form = expenseState.form.copy(originalCurrencyId = 2L),
        )
        val afterNegRate = AmountModeReducer.reduce(
            dualCurrencyExpense,
            TransactionIntent.ApplyCalculatorResult(CalculatorTarget.EXCHANGE_RATE, -1.25),
        )
        assertEquals(TransactionMode.EXPENSE, afterNegRate.form.mode)
        assertEquals(1.25, afterNegRate.form.exchangeRate, 1e-6)

        val afterZero = AmountModeReducer.reduce(
            expenseState,
            TransactionIntent.ApplyCalculatorResult(CalculatorTarget.PRIMARY_AMOUNT, 0.0),
        )
        assertEquals(TransactionMode.EXPENSE, afterZero.form.mode)
        val afterNegZero = AmountModeReducer.reduce(
            expenseState,
            TransactionIntent.ApplyCalculatorResult(CalculatorTarget.PRIMARY_AMOUNT, -0.0),
        )
        assertEquals(TransactionMode.EXPENSE, afterNegZero.form.mode)

        var splitState = TransactionReducer.reduce(splitReadyState(), TransactionIntent.OpenEditSplitEditor(-1L))
        splitState = AmountModeReducer.reduce(
            splitState,
            TransactionIntent.ApplyCalculatorResult(CalculatorTarget.SPLIT_AMOUNT, -45.0, splitLocalId = -1L),
        )
        val editedSplit = (splitState.activeSheet as ActiveSheet.SplitItemEditor).split
        assertEquals(4500L, editedSplit.amountMinor)
        assertTrue(editedSplit.isIncome)

        val fallbackSplitState = AmountModeReducer.reduce(
            splitReadyState(),
            TransactionIntent.ApplyCalculatorResult(CalculatorTarget.SPLIT_AMOUNT, -35.0, splitLocalId = -1L),
        )
        assertEquals(3500L, fallbackSplitState.form.splits.first().amountMinor)
        assertTrue(fallbackSplitState.form.splits.first().isIncome)
    }

    private fun assertEvaluatesTo(expected: Double, expression: String) {
        val actual = requireNotNull(CalculatorExpressionEvaluator.evaluate(expression)) {
            "Expected non-null evaluation for '$expression'"
        }
        assertEquals(expected, actual, 1e-6)
    }

    private fun blankReadyState(): TransactionUiState.Ready {
        val initialForm = TransactionFormState(
            mode = TransactionMode.EXPENSE,
            fromAccountId = 1L,
            primaryAmountMinor = 6000L,
            primaryAmountInput = "60.00",
        )
        return TransactionUiState.Ready(
            form = initialForm,
            initialFormSnapshot = initialForm,
            catalog = sampleCatalog(),
            prefs = TransactionFormPreferences(),
        )
    }

    private fun splitReadyState(): TransactionUiState.Ready {
        val initialForm = TransactionFormState(
            mode = TransactionMode.EXPENSE,
            fromAccountId = 1L,
            primaryAmountMinor = 10000L,
            primaryAmountInput = "100.00",
            isSplitMode = true,
            categoryId = TransactionIds.SPLIT_CATEGORY_ID,
            splits = listOf(
                EditableSplit(localId = -1L, categoryId = 10L, amountMinor = 6000L, isIncome = false),
            ),
            nextSplitLocalId = -2L,
        )
        return TransactionUiState.Ready(
            form = initialForm,
            initialFormSnapshot = initialForm,
            catalog = sampleCatalog(),
            prefs = TransactionFormPreferences(),
        )
    }

    private fun sampleCatalog(): TransactionCatalog {
        val usd = CurrencyOption(id = 1L, code = "USD", symbol = "$", decimals = 2, isDefault = true)
        val eur = CurrencyOption(id = 2L, code = "EUR", symbol = "€", decimals = 2)
        return TransactionCatalog(
            accounts = listOf(
                AccountOption(
                    id = 1L,
                    title = "Cash",
                    typeLabel = "CASH",
                    currencyId = 1L,
                    currencyCode = "USD",
                    currencySymbol = "$",
                    currencyDecimals = 2,
                    balanceMinor = 50000L,
                    lastAccountId = 2L,
                ),
                AccountOption(
                    id = 2L,
                    title = "Euro Bank",
                    typeLabel = "BANK",
                    currencyId = 2L,
                    currencyCode = "EUR",
                    currencySymbol = "€",
                    currencyDecimals = 2,
                    balanceMinor = 40000L,
                ),
            ),
            currencies = listOf(usd, eur),
            categories = listOf(
                CategoryOption(id = 10L, parentId = 0L, title = "Food", fullPath = "Food", level = 1, isIncome = false),
            ),
        )
    }
}
