// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.report

import io.github.oenukr.cheres.blotter.BlotterFilter
import io.github.oenukr.cheres.db.DatabaseAdapter
import io.github.oenukr.cheres.db.DatabaseHelper.V_REPORT_LOCATIONS
import io.github.oenukr.cheres.filter.Criteria
import io.github.oenukr.cheres.filter.WhereFilter
import io.github.oenukr.cheres.model.Currency

class LocationsReport(
    currency: Currency,
    skipTransfers: Boolean,
    screenDensity: Float,
) : Report(ReportType.BY_LOCATION, currency, skipTransfers, screenDensity) {

    override fun getReport(db: DatabaseAdapter?, filter: WhereFilter?): ReportData {
        cleanupFilter(filter)
        return queryReport(db, V_REPORT_LOCATIONS, filter)
    }

    override fun alterName(id: Long, name: String?): String =
// 		if (id == 0L) context.getString(R.string.no_fix) else name ?: ""
        if (id == 0L) "Unknown location" else name ?: ""

    override fun getCriteriaForId(db: DatabaseAdapter, id: Long): Criteria =
        Criteria.eq(BlotterFilter.LOCATION_ID, id.toString())
}
