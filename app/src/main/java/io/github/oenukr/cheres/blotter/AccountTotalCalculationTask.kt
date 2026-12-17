// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.blotter

import android.content.Context
import android.widget.TextView
import io.github.oenukr.cheres.db.DatabaseAdapter
import io.github.oenukr.cheres.db.DatabaseAdapter.enhanceFilterForAccountBlotter
import io.github.oenukr.cheres.db.TransactionsTotalCalculator
import io.github.oenukr.cheres.filter.WhereFilter
import io.github.oenukr.cheres.model.Total
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

class AccountTotalCalculationTask(
    context: Context?,
    private val db: DatabaseAdapter,
    whereFilter: WhereFilter,
    totalText: TextView?,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : TotalCalculationTask(context, totalText, ioDispatcher) {

    private val filter: WhereFilter = enhanceFilterForAccountBlotter(whereFilter)

    override fun getTotalInHomeCurrency(): Total =
        TransactionsTotalCalculator(db, filter).accountTotal

    override fun getTotals(): Array<Total> =
        TransactionsTotalCalculator(db, filter).transactionsBalance
}
