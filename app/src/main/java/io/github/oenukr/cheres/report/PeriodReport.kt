// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.report

import android.database.Cursor
import io.github.oenukr.cheres.datetime.Period
import io.github.oenukr.cheres.datetime.PeriodType
import io.github.oenukr.cheres.datetime.PeriodType.LAST_MONTH
import io.github.oenukr.cheres.datetime.PeriodType.LAST_WEEK
import io.github.oenukr.cheres.datetime.PeriodType.THIS_AND_LAST_MONTH
import io.github.oenukr.cheres.datetime.PeriodType.THIS_AND_LAST_WEEK
import io.github.oenukr.cheres.datetime.PeriodType.THIS_MONTH
import io.github.oenukr.cheres.datetime.PeriodType.THIS_WEEK
import io.github.oenukr.cheres.datetime.PeriodType.TODAY
import io.github.oenukr.cheres.datetime.PeriodType.YESTERDAY
import io.github.oenukr.cheres.db.DatabaseAdapter
import io.github.oenukr.cheres.db.DatabaseHelper.ReportColumns
import io.github.oenukr.cheres.db.DatabaseHelper.V_REPORT_PERIOD
import io.github.oenukr.cheres.filter.Criteria
import io.github.oenukr.cheres.filter.DateTimeCriteria
import io.github.oenukr.cheres.filter.WhereFilter
import io.github.oenukr.cheres.graph.GraphUnit
import io.github.oenukr.cheres.model.Currency

class PeriodReport(
    currency: Currency,
    skipTransfers: Boolean,
    screenDensity: Float,
) : Report(ReportType.BY_PERIOD, currency, skipTransfers, screenDensity) {

    private val periodTypes = arrayOf<PeriodType>(
        TODAY,
        YESTERDAY,
        THIS_WEEK,
        LAST_WEEK,
        THIS_AND_LAST_WEEK,
        THIS_MONTH,
        LAST_MONTH,
        THIS_AND_LAST_MONTH,
    )
    private val periods = periodTypes.map { it.calculatePeriod() }.toTypedArray()

    private lateinit var currentPeriod: Period

    override fun getReport(db: DatabaseAdapter, filter: WhereFilter): ReportData {
        val newFilter = WhereFilter.empty()
        val criteria = filter.get(ReportColumns.FROM_ACCOUNT_CURRENCY_ID)
        if (criteria != null) {
            newFilter.put(criteria)
        }
        filterTransfers(newFilter)
        val units = mutableListOf<GraphUnit>()

        periods.forEach {
            currentPeriod = it
            newFilter.put(
                Criteria.btw(
                    ReportColumns.DATETIME,
                    it.start.toString(),
                    it.end.toString()
                )
            )
            val c = db.db().query(
                V_REPORT_PERIOD,
                ReportColumns.NORMAL_PROJECTION,
                newFilter.selection,
                newFilter.selectionArgs,
                null,
                null,
                null,
            )
            val u = getUnitsFromCursor(db, c)
            if (!u.isEmpty() && u[0].size() > 0) {
                units.add(u[0])
            }
        }
        val total = calculateTotal(units)
        return ReportData(units, total)
    }

    override fun getId(c: Cursor): Long = currentPeriod.type.ordinal.toLong()

    // TODO: localize
    // currentPeriod.type.titleId.toString()
    override fun alterName(id: Long, name: String?): String = currentPeriod.type.defaultTitle
//    protected String alterName(long id, String name) {
//        return context.getString(currentPeriod.getType().titleId);
//    }

    override fun getCriteriaForId(db: DatabaseAdapter, id: Long): Criteria? =
        periods
            .find { it.type.ordinal.toLong() == id }
            ?.let { DateTimeCriteria(it) }

    override fun shouldDisplayTotal(): Boolean = false
}
