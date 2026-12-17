// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.export.qif

import io.github.oenukr.cheres.export.CategoryInfo
import io.github.oenukr.cheres.export.qif.QifUtils.trimFirstChar
import io.github.oenukr.cheres.model.Category
import java.io.IOException

class QifCategory @JvmOverloads constructor(
    name: String? = null,
    income: Boolean = false,
) : CategoryInfo(name, income) {
    companion object {
        @JvmStatic
        fun fromCategory(c: Category): QifCategory = QifCategory(
            buildName(c),
            c.isIncome,
        )
    }

    @Throws(IOException::class)
    fun writeTo(qifWriter: QifBufferedWriter) {
        qifWriter.write("N").write(name).newLine()
        qifWriter.write(if (isIncome) "I" else "E").newLine()
        qifWriter.end()
    }

    @Throws(IOException::class)
    fun readFrom(r: QifBufferedReader) {
        r.readLinesUntil { it.startsWith("^") }.forEach { line ->
            when {
                line.startsWith("N") -> this.name = trimFirstChar(line)
                line.startsWith("I") -> this.isIncome = true
            }
        }
    }

    private fun QifBufferedReader.readLinesUntil(predicate: (String) -> Boolean): Sequence<String> =
        generateSequence { readLine() }.takeWhile { !predicate(it) }
}
