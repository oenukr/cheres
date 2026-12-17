// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.graph

import io.github.oenukr.cheres.model.Currency
import io.github.oenukr.cheres.utils.Utils
import kotlin.math.abs

class Amount(
    val currency: Currency,
    val amount: Long,
) : Comparable<Amount> {
	
    var amountTextWidth: Int = 0
    var amountTextHeight: Int = 0

    fun getAmountText(): String =
        Utils.amountToString(currency, amount, true)

    override fun compareTo(other: Amount): Int {
        val thisAmount = abs(this.amount)
        val otherAmount = abs(other.amount)
        return otherAmount.compareTo(thisAmount)
    }
}
