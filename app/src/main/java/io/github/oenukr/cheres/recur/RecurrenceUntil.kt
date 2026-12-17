// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.recur

import io.github.oenukr.cheres.R
import io.github.oenukr.cheres.utils.LocalizableEnum
import io.github.oenukr.cheres.utils.PersistableEnum
import io.github.oenukr.cheres.utils.PersistableEnums

enum class RecurrenceUntil(
    override val titleId: Int,
    override val dbCode: String,
    override val legacyCodes: Set<String> = emptySet(),
) : LocalizableEnum, PersistableEnum {

    INDEFINITELY(
        R.string.recur_indefinitely,
        dbCode = "INDEFINITELY",
        legacyCodes = setOf("INDEFINETELY"),
    ),
    EXACTLY_TIMES(R.string.recur_exactly_n_times, dbCode = "EXACTLY_TIMES"),
    STOPS_ON_DATE(R.string.recur_stops_on_date, dbCode = "STOPS_ON_DATE"),
    ;

    companion object {
        @JvmStatic
        fun fromCodeOrNull(raw: String?): RecurrenceUntil? =
            PersistableEnums.fromCodeOrNull(entries.toTypedArray(), raw)

        @JvmStatic
        @JvmOverloads
        fun fromCode(
            raw: String?,
            default: RecurrenceUntil = INDEFINITELY,
        ): RecurrenceUntil =
            PersistableEnums.fromCode(entries.toTypedArray(), raw, default, "RecurrenceUntil")
    }
}
