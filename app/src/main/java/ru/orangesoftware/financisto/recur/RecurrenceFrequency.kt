// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.recur

import ru.orangesoftware.financisto.R
import ru.orangesoftware.financisto.utils.LocalizableEnum
import ru.orangesoftware.financisto.utils.PersistableEnum
import ru.orangesoftware.financisto.utils.PersistableEnums

enum class RecurrenceFrequency(
    override val titleId: Int,
    override val dbCode: String,
) : LocalizableEnum, PersistableEnum {

    NO_RECUR(R.string.recur_interval_no_recur, dbCode = "NO_RECUR"),
    DAILY(R.string.recur_interval_daily, dbCode = "DAILY"),
    WEEKLY(R.string.recur_interval_weekly, dbCode = "WEEKLY"),
    MONTHLY(R.string.recur_interval_monthly, dbCode = "MONTHLY"),

    // SEMI_MONTHLY(R.string.recur_interval_semi_monthly),
    GEEKY(R.string.recur_interval_geeky, dbCode = "GEEKY"),
    // YEARLY(R.string.recur_interval_yearly);
    ;

    companion object {
        @JvmStatic
        fun fromCodeOrNull(raw: String?): RecurrenceFrequency? =
            PersistableEnums.fromCodeOrNull(entries.toTypedArray(), raw)

        @JvmStatic
        @JvmOverloads
        fun fromCode(
            raw: String?,
            default: RecurrenceFrequency = NO_RECUR,
        ): RecurrenceFrequency =
            PersistableEnums.fromCode(entries.toTypedArray(), raw, default, "RecurrenceFrequency")
    }
}
