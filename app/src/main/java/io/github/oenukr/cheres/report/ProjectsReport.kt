// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.report

import io.github.oenukr.cheres.activity.BlotterActivity
import io.github.oenukr.cheres.activity.SplitsBlotterActivity
import io.github.oenukr.cheres.blotter.BlotterFilter
import io.github.oenukr.cheres.db.DatabaseAdapter
import io.github.oenukr.cheres.db.DatabaseHelper.V_REPORT_PROJECTS
import io.github.oenukr.cheres.filter.Criteria
import io.github.oenukr.cheres.filter.WhereFilter
import io.github.oenukr.cheres.model.Currency

class ProjectsReport(
    currency: Currency,
    skipTransfers: Boolean,
    screenDensity: Float,
) : Report(ReportType.BY_PROJECT, currency, skipTransfers, screenDensity) {
    override fun getReport(db: DatabaseAdapter?, filter: WhereFilter?): ReportData {
        cleanupFilter(filter)
        return queryReport(db, V_REPORT_PROJECTS, filter)
    }

    override fun getCriteriaForId(db: DatabaseAdapter, id: Long): Criteria =
        Criteria.eq(BlotterFilter.PROJECT_ID, id.toString())

    override fun getBlotterActivityClass(): Class<out BlotterActivity> =
        SplitsBlotterActivity::class.java
}
