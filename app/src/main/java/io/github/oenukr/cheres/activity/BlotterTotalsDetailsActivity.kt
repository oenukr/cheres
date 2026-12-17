// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.activity

import io.github.oenukr.cheres.R
import io.github.oenukr.cheres.blotter.AccountTotalCalculationTask
import io.github.oenukr.cheres.blotter.BlotterFilter
import io.github.oenukr.cheres.blotter.BlotterTotalCalculationTask
import io.github.oenukr.cheres.blotter.TotalCalculationTask
import io.github.oenukr.cheres.filter.WhereFilter
import io.github.oenukr.cheres.model.Total

class BlotterTotalsDetailsActivity : AbstractTotalsDetailsActivity(
    R.string.blotter_total_in_currency,
) {

    @Volatile
    private var totalCalculationTask: TotalCalculationTask? = null

    override fun internalOnCreate() {
        if (intent != null) {
            val blotterFilter: WhereFilter = WhereFilter.fromIntent(intent)
            cleanupFilter(blotterFilter)
            totalCalculationTask = createTotalCalculationTask(blotterFilter)
        }
    }

    private fun cleanupFilter(blotterFilter: WhereFilter) {
        blotterFilter.remove(BlotterFilter.BUDGET_ID)
    }

    private fun createTotalCalculationTask(blotterFilter: WhereFilter): TotalCalculationTask {
        val filter: WhereFilter = WhereFilter.copyOf(blotterFilter)
        return if (filter.getAccountId() > 0) {
            shouldShowHomeCurrencyTotal = false
            AccountTotalCalculationTask(this, db, filter, null)
        } else {
            BlotterTotalCalculationTask(this, db, filter, null)
        }
    }

    override fun getTotalInHomeCurrency(): Total =
        totalCalculationTask?.getTotalInHomeCurrency() ?: Total.ZERO

    override fun getTotals(): Array<Total> = totalCalculationTask?.getTotals() ?: emptyArray()
}
