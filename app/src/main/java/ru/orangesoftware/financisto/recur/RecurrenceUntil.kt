// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.recur

import ru.orangesoftware.financisto.R
import ru.orangesoftware.financisto.utils.LocalizableEnum
import ru.orangesoftware.financisto.utils.PersistableEnum
import ru.orangesoftware.financisto.utils.PersistableEnums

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
