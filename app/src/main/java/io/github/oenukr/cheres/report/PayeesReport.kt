// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.report

import io.github.oenukr.cheres.blotter.BlotterFilter
import io.github.oenukr.cheres.db.DatabaseAdapter
import io.github.oenukr.cheres.db.DatabaseHelper.V_REPORT_PAYEES
import io.github.oenukr.cheres.filter.Criteria
import io.github.oenukr.cheres.filter.WhereFilter
import io.github.oenukr.cheres.model.Currency

class PayeesReport(
    currency: Currency,
    skipTransfers: Boolean,
    screenDensity: Float,
) : Report(ReportType.BY_PAYEE, currency, skipTransfers, screenDensity) {
    override fun getReport(db: DatabaseAdapter?, filter: WhereFilter?): ReportData {
        cleanupFilter(filter)
        return queryReport(db, V_REPORT_PAYEES, filter)
    }

    override fun getCriteriaForId(db: DatabaseAdapter, id: Long): Criteria =
        Criteria.eq(BlotterFilter.PAYEE_ID, id.toString())
}
