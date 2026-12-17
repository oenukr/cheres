// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.activity

import io.github.oenukr.cheres.R
import io.github.oenukr.cheres.db.BudgetsTotalCalculator
import io.github.oenukr.cheres.filter.WhereFilter
import io.github.oenukr.cheres.model.Total

class BudgetListTotalsDetailsActivity : AbstractTotalsDetailsActivity(
    R.string.budget_total_in_currency,
) {

    private var filter: WhereFilter = WhereFilter.empty()
    private val calculator: BudgetsTotalCalculator by lazy {
        BudgetsTotalCalculator(db, db.getAllBudgets(filter))
    }

    override fun internalOnCreate() {
        filter = WhereFilter.fromIntent(intent)
    }

    override suspend fun prepareInBackground() {
        calculator.updateBudgets()
    }

    override fun getTotalInHomeCurrency(): Total = calculator.calculateTotalInHomeCurrency()

    override fun getTotals(): Array<Total> = calculator.calculateTotals()
}
