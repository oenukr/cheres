// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.datetime

data class Period(
    val type: PeriodType,
    var start: Long,
    val end: Long
) {
    fun isSame(start: Long, end: Long): Boolean = this.start == start && this.end == end
    fun isCustom(): Boolean = type == PeriodType.CUSTOM
}
