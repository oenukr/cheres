// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.utils

import android.database.Cursor
import io.github.oenukr.cheres.db.DatabaseAdapter
import io.github.oenukr.cheres.db.TransactionsTotalCalculator
import io.github.oenukr.cheres.filter.WhereFilter
import io.github.oenukr.cheres.model.Total
import io.github.oenukr.cheres.model.TransactionInfo
import java.util.Date

class FuturePlanner(
    db: DatabaseAdapter,
    filter: WhereFilter,
    now: Date,
) : AbstractPlanner(db, filter, now) {

    override fun getRegularTransactions(): Cursor = db.getBlotter(WhereFilter.copyOf(filter))

    override fun prepareScheduledTransaction(
        scheduledTransaction: TransactionInfo,
    ): TransactionInfo = scheduledTransaction

    override fun includeScheduledTransaction(transaction: TransactionInfo): Boolean = true

    override fun includeScheduledSplitTransaction(split: TransactionInfo): Boolean = false

    override fun calculateTotals(transactions: List<TransactionInfo>): Array<Total> =
        arrayOf(
            TransactionsTotalCalculator.calculateTotalFromListInHomeCurrency(
                db,
                transactions
            )
        )
}
