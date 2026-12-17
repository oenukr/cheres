// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.report

import android.content.Context
import io.github.oenukr.cheres.R
import io.github.oenukr.cheres.db.DatabaseHelper.TransactionColumns
import io.github.oenukr.cheres.db.MyEntityManager
import io.github.oenukr.cheres.graph.Report2DChart
import io.github.oenukr.cheres.model.Currency
import io.github.oenukr.cheres.model.Payee
import java.util.Calendar

class PayeeByPeriodReport(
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
    override fun getFilterName(): String = if (filterIds.isNotEmpty()) {
        val payeeId: Long = filterIds[currentFilterOrder]
        val payee: Payee? = em.get(Payee::class.java, payeeId)
        if (payee != null) {
            payee.getTitle()
        } else {
            context.getString(R.string.no_payee)
        }
    } else {
        // no payee
        context.getString(R.string.no_payee)
    }

    override fun setFilterIds() {
        filterIds = mutableListOf()
        currentFilterOrder = 0
        em.allPayeeList.forEach { filterIds.add(it.getId()) }
    }

    override fun setColumnFilter() {
        columnFilter = TransactionColumns.payee_id.name
    }

    override fun getNoFilterMessage(context: Context?): String? =
        context?.getString(R.string.report_no_payee)
}
