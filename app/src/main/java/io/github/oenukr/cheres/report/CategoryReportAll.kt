// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.report

import io.github.oenukr.cheres.activity.BlotterActivity
import io.github.oenukr.cheres.activity.SplitsBlotterActivity
import io.github.oenukr.cheres.blotter.BlotterFilter
import io.github.oenukr.cheres.db.DatabaseAdapter
import io.github.oenukr.cheres.db.DatabaseHelper.V_REPORT_CATEGORY
import io.github.oenukr.cheres.filter.Criteria
import io.github.oenukr.cheres.filter.WhereFilter
import io.github.oenukr.cheres.model.Category
import io.github.oenukr.cheres.model.Currency

class CategoryReportAll(
    currency: Currency,
    skipTransfers: Boolean,
    screenDensity: Float,
) : Report(ReportType.BY_CATEGORY, currency, skipTransfers, screenDensity) {

    override fun getReport(db: DatabaseAdapter?, filter: WhereFilter?): ReportData {
        cleanupFilter(filter)
        return queryReport(db, V_REPORT_CATEGORY, filter)
    }

    override fun getCriteriaForId(db: DatabaseAdapter, id: Long): Criteria {
        val c: Category = db.getCategoryWithParent(id)
        return Criteria.btw(BlotterFilter.CATEGORY_LEFT, c.left.toString(), c.right.toString())
    }

    override fun shouldDisplayTotal(): Boolean = false

    override fun getBlotterActivityClass(): Class<out BlotterActivity> =
        SplitsBlotterActivity::class.java
}
