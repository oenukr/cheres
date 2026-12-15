// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.recur

import ru.orangesoftware.financisto.recur.RecurrenceViewFactory.DayOfWeek
import ru.orangesoftware.financisto.recur.RecurrenceViewFactory.MonthlyPattern
import ru.orangesoftware.financisto.recur.RecurrenceViewFactory.SpecificDayPostfix
import ru.orangesoftware.financisto.recur.RecurrenceViewFactory.SpecificDayPrefix
import timber.log.Timber

class RecurrencePattern(@JvmField val frequency: RecurrenceFrequency, @JvmField val params: String?) {

    fun toRRuleString(): String {
        val state = RecurrenceViewFactory.parseState(params)
        val interval = state[RecurrenceViewFactory.P_INTERVAL]?.toIntOrNull() ?: 1
        val sb = StringBuilder()
        when (frequency) {
            RecurrenceFrequency.DAILY -> sb.append("FREQ=DAILY;INTERVAL=$interval")
            RecurrenceFrequency.WEEKLY -> appendWeeklyRRule(sb, state, interval)
            RecurrenceFrequency.MONTHLY -> appendMonthlyRRule(sb, state, interval)
            else -> {}
        }
        return sb.toString()
    }

    private fun appendWeeklyRRule(
        sb: StringBuilder,
        state: Map<String, String>,
        interval: Int,
    ) {
        val rfcDays = state[RecurrenceViewFactory.P_DAYS]
            ?.split(",")
            ?.mapNotNull { token ->
                val parsed = DayOfWeek.fromCodeOrNull(token)
                if (parsed == null && token.isNotBlank()) {
                    Timber.w("Unrecognized persisted DayOfWeek code '%s'; skipping", token)
                }
                parsed?.rfcName
            }
            ?.distinct()
            ?.joinToString(",")
            .orEmpty()
        if (rfcDays.isNotEmpty()) {
            sb.append("FREQ=WEEKLY;INTERVAL=$interval;BYDAY=$rfcDays")
        }
    }

    private fun appendMonthlyRRule(
        sb: StringBuilder,
        state: Map<String, String>,
        interval: Int,
    ) {
        sb.append("FREQ=MONTHLY;INTERVAL=$interval")
        val monthlyPatternParam = state[RecurrenceViewFactory.P_MONTHLY_PATTERN + "_0"] ?: return
        val paramValue = state[RecurrenceViewFactory.P_MONTHLY_PATTERN_PARAMS + "_0"]
        when (MonthlyPattern.fromCode(monthlyPatternParam)) {
            MonthlyPattern.EVERY_NTH_DAY -> {
                val everyNthDay = paramValue?.toIntOrNull() ?: 1
                sb.append(";BYMONTHDAY=$everyNthDay")
            }
            MonthlyPattern.SPECIFIC_DAY -> {
                val parts = paramValue?.split("-")?.dropLastWhile { it.isEmpty() }.orEmpty()
                if (parts.size < 2) return
                val prefix = SpecificDayPrefix.fromCode(parts[0])
                val postfix = SpecificDayPostfix.fromCode(parts[1])
                val num = if (prefix == SpecificDayPrefix.LAST) -1 else prefix.ordinal + 1
                when (postfix) {
                    SpecificDayPostfix.DAY -> sb.append(";BYMONTHDAY=$num")
                    SpecificDayPostfix.WEEKDAY -> sb.append(";BYDAY=MO,TU,WE,TH,FR;BYSETPOS=$num")
                    SpecificDayPostfix.WEEKEND_DAY -> sb.append(";BYDAY=SA,SU;BYSETPOS=$num")
                    else -> sb.append(";BYDAY=$num${postfix.rfcName}")
                }
            }
        }
    }

    fun stateToString(): String {
        return "${frequency.dbCode}:$params"
    }

    companion object {
        @JvmStatic
        fun parse(recurrencePattern: String): RecurrencePattern {
            val a = recurrencePattern.split(":")
            if (a.size < 2) {
                return noRecur()
            }
            return RecurrencePattern(RecurrenceFrequency.fromCode(a[0]), a[1])
        }

        @JvmStatic
        fun noRecur(): RecurrencePattern {
            return RecurrencePattern(RecurrenceFrequency.NO_RECUR, null)
        }

        @JvmStatic
        fun empty(frequency: RecurrenceFrequency): RecurrencePattern {
            return RecurrencePattern(frequency, null)
        }
    }
}
