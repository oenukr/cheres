// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.report

import io.github.oenukr.cheres.graph.GraphUnit
import io.github.oenukr.cheres.model.Total

data class ReportData(
    val units: List<GraphUnit>,
    val total: Total,
)
