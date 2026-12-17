// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.report

import android.content.Context
import io.github.oenukr.cheres.R
import io.github.oenukr.cheres.db.DatabaseHelper.TransactionColumns
import io.github.oenukr.cheres.db.MyEntityManager
import io.github.oenukr.cheres.graph.Report2DChart
import io.github.oenukr.cheres.model.Account
import io.github.oenukr.cheres.model.Currency
import java.util.Calendar

/**
 * 2D Chart Report to display monthly account results.
 *
 * @author Abdsandryk
 */
class AccountByPeriodReport(
    context: Context,
    em: MyEntityManager,
    startPeriod: Calendar,
    periodLength: Int,
    currency: Currency,
) : Report2DChart(
    context,
    em,
    startPeriod,
    periodLength,
    currency,
) {

    /* (non-Javadoc)
     * @see io.github.oenukr.cheres.graph.ReportGraphic2D#getFilterName()
     */
    override fun getFilterName(): String = if (filterIds.isNotEmpty()) {
        val accountId: Long = filterIds[currentFilterOrder]
        val a: Account? = em.getAccount(accountId)
        a?.title ?: context.getString(R.string.no_account)
    } else {
        // no category
        context.getString(R.string.no_account)
    }

    /* (non-Javadoc)
     * @see io.github.oenukr.cheres.graph.ReportGraphic2D#setFilterIds()
     */
    override fun setFilterIds() {
        filterIds = mutableListOf()
        currentFilterOrder = 0
        val accounts: List<Account> = em.getAllAccountsList()
        if (accounts.isNotEmpty()) {
            accounts.forEach {
                filterIds.add(it.id)
            }
        }
    }

    override fun setColumnFilter() {
        columnFilter = TransactionColumns.from_account_id.name
    }

    override fun getNoFilterMessage(context: Context): String =
        context.getString(R.string.report_no_account)
}
