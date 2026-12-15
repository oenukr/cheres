// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.recur

import android.content.Intent
import android.widget.LinearLayout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import ru.orangesoftware.financisto.activity.RecurrenceActivity
import ru.orangesoftware.financisto.recur.RecurrenceViewFactory.DayOfWeek
import ru.orangesoftware.financisto.recur.RecurrenceViewFactory.MonthlyPattern
import ru.orangesoftware.financisto.recur.RecurrenceViewFactory.SpecificDayPostfix
import ru.orangesoftware.financisto.recur.RecurrenceViewFactory.SpecificDayPrefix
import ru.orangesoftware.financisto.test.DateTime
import timber.log.Timber

@RunWith(RobolectricTestRunner::class)
class RecurrenceCodecTest {

    private val warnings = mutableListOf<String>()

    private val recordingTree = object : Timber.Tree() {
        override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
            if (priority == WARN_PRIORITY) {
                warnings += message
            }
        }
    }

    private companion object {
        private const val WARN_PRIORITY = 5
    }

    @Before
    fun setUp() {
        warnings.clear()
        Timber.plant(recordingTree)
    }

    @After
    fun tearDown() {
        Timber.uproot(recordingTree)
    }

    @Test
    fun recurrenceFrequency_roundTripsAndFallsBackSafely() {
        val expectedCodes = mapOf(
            RecurrenceFrequency.NO_RECUR to "NO_RECUR",
            RecurrenceFrequency.DAILY to "DAILY",
            RecurrenceFrequency.WEEKLY to "WEEKLY",
            RecurrenceFrequency.MONTHLY to "MONTHLY",
            RecurrenceFrequency.GEEKY to "GEEKY",
        )
        assertEquals(expectedCodes.keys, RecurrenceFrequency.entries.toSet())
        expectedCodes.forEach { (freq, code) ->
            assertEquals(code, freq.dbCode)
            assertEquals(freq, RecurrenceFrequency.fromCodeOrNull(code))
            assertEquals(freq, RecurrenceFrequency.fromCode(" $code "))
        }
        assertNull(RecurrenceFrequency.fromCodeOrNull(null))
        assertNull(RecurrenceFrequency.fromCodeOrNull("  "))
        assertNull(RecurrenceFrequency.fromCodeOrNull("YEARLY"))

        assertEquals(RecurrenceFrequency.NO_RECUR, RecurrenceFrequency.fromCode(null))
        assertEquals(RecurrenceFrequency.NO_RECUR, RecurrenceFrequency.fromCode("   "))
        assertTrue(warnings.isEmpty())

        assertEquals(RecurrenceFrequency.NO_RECUR, RecurrenceFrequency.fromCode("BOGUS"))
        assertEquals(
            listOf("Unrecognized persisted RecurrenceFrequency code 'BOGUS'; falling back to 'NO_RECUR'"),
            warnings,
        )
    }

    @Test
    fun recurrenceUntil_handlesLegacyTypoAndFallbacks() {
        assertEquals("INDEFINITELY", RecurrenceUntil.INDEFINITELY.dbCode)
        assertEquals(setOf("INDEFINETELY"), RecurrenceUntil.INDEFINITELY.legacyCodes)
        assertEquals("EXACTLY_TIMES", RecurrenceUntil.EXACTLY_TIMES.dbCode)
        assertEquals("STOPS_ON_DATE", RecurrenceUntil.STOPS_ON_DATE.dbCode)

        assertEquals(RecurrenceUntil.INDEFINITELY, RecurrenceUntil.fromCodeOrNull("INDEFINETELY"))
        assertEquals(RecurrenceUntil.INDEFINITELY, RecurrenceUntil.fromCode(" INDEFINETELY "))
        assertEquals(RecurrenceUntil.EXACTLY_TIMES, RecurrenceUntil.fromCode("EXACTLY_TIMES"))
        assertEquals(RecurrenceUntil.STOPS_ON_DATE, RecurrenceUntil.fromCode("STOPS_ON_DATE"))
        assertEquals(RecurrenceUntil.INDEFINITELY, RecurrenceUntil.fromCode(null))
        assertEquals(RecurrenceUntil.INDEFINITELY, RecurrenceUntil.fromCode(" "))
        assertTrue(warnings.isEmpty())

        assertEquals(RecurrenceUntil.INDEFINITELY, RecurrenceUntil.fromCode("FOREVER"))
        assertEquals(
            listOf("Unrecognized persisted RecurrenceUntil code 'FOREVER'; falling back to 'INDEFINITELY'"),
            warnings,
        )
    }

    @Test
    fun recurrenceViewFactoryEnums_resolveDbCodesAndDefaults() {
        DayOfWeek.entries.forEach { day ->
            assertEquals(day.name, day.dbCode)
            assertEquals(day, DayOfWeek.fromCodeOrNull(day.dbCode))
            assertEquals(day, DayOfWeek.fromCode(" ${day.dbCode} "))
        }
        assertEquals(DayOfWeek.MON, DayOfWeek.fromCode(null))
        assertEquals(DayOfWeek.MON, DayOfWeek.fromCode("  "))
        assertNull(DayOfWeek.fromCodeOrNull("UNKNOWN"))

        MonthlyPattern.entries.forEach { pattern ->
            assertEquals(pattern.name, pattern.dbCode)
            assertEquals(pattern, MonthlyPattern.fromCode(pattern.dbCode))
        }
        assertEquals(MonthlyPattern.EVERY_NTH_DAY, MonthlyPattern.fromCode(null))

        SpecificDayPrefix.entries.forEach { prefix ->
            assertEquals(prefix.name, prefix.dbCode)
            assertEquals(prefix, SpecificDayPrefix.fromCode(prefix.dbCode))
        }
        assertEquals(SpecificDayPrefix.FIRST, SpecificDayPrefix.fromCode(null))

        SpecificDayPostfix.entries.forEach { postfix ->
            assertEquals(postfix.name, postfix.dbCode)
            assertEquals(postfix, SpecificDayPostfix.fromCode(postfix.dbCode))
        }
        assertEquals(SpecificDayPostfix.DAY, SpecificDayPostfix.fromCode(null))
        assertTrue(warnings.isEmpty())

        assertEquals(DayOfWeek.MON, DayOfWeek.fromCode("BAD_DAY"))
        assertEquals(MonthlyPattern.EVERY_NTH_DAY, MonthlyPattern.fromCode("BAD_PATTERN"))
        assertEquals(SpecificDayPrefix.FIRST, SpecificDayPrefix.fromCode("BAD_PREFIX"))
        assertEquals(SpecificDayPostfix.DAY, SpecificDayPostfix.fromCode("BAD_POSTFIX"))
        assertEquals(4, warnings.size)
    }

    @Test
    fun recurrencePattern_serializesParsesAndBuildsRRuleSafely() {
        val weekly = RecurrencePattern(RecurrenceFrequency.WEEKLY, "interval@2#days@MON,FRI#")
        assertEquals("WEEKLY:interval@2#days@MON,FRI#", weekly.stateToString())
        assertEquals("FREQ=WEEKLY;INTERVAL=2;BYDAY=MO,FR", weekly.toRRuleString())

        val parsedWeekly = RecurrencePattern.parse(weekly.stateToString())
        assertEquals(RecurrenceFrequency.WEEKLY, parsedWeekly.frequency)
        assertEquals("interval@2#days@MON,FRI#", parsedWeekly.params)

        val monthlySpecific = RecurrencePattern(
            RecurrenceFrequency.MONTHLY,
            "count@1#interval@1#monthly_pattern_0@SPECIFIC_DAY#monthly_pattern_params_0@LAST-WEEKDAY#",
        )
        assertEquals("FREQ=MONTHLY;INTERVAL=1;BYDAY=MO,TU,WE,TH,FR;BYSETPOS=-1", monthlySpecific.toRRuleString())

        val missingColon = RecurrencePattern.parse("DAILY")
        assertEquals(RecurrenceFrequency.NO_RECUR, missingColon.frequency)
        assertNull(missingColon.params)
        assertTrue(warnings.isEmpty())

        val unknownFreq = RecurrencePattern.parse("BIWEEKLY:interval@1#")
        assertEquals(RecurrenceFrequency.NO_RECUR, unknownFreq.frequency)
        assertEquals("interval@1#", unknownFreq.params)
        assertEquals("", unknownFreq.toRRuleString())

        val mixedWeekly = RecurrencePattern(RecurrenceFrequency.WEEKLY, "interval@1#days@TUE,BAD_DAY, ,SUN#")
        assertEquals("FREQ=WEEKLY;INTERVAL=1;BYDAY=TU,SU", mixedWeekly.toRRuleString())

        val malformedWeekly = RecurrencePattern(RecurrenceFrequency.WEEKLY, "interval@1#days@BAD_DAY#")
        assertEquals("", malformedWeekly.toRRuleString())
        val missingDaysWeekly = RecurrencePattern(RecurrenceFrequency.WEEKLY, "interval@1#")
        assertEquals("", missingDaysWeekly.toRRuleString())
        val inactiveWeeklyDates = Recurrence.parse(
            "2011-08-02T23:00:00~WEEKLY:interval@1#days@BAD_DAY#~EXACTLY_TIMES:count@3#",
        ).generateDates(
            DateTime.date(2011, 8, 1).atMidnight().asDate(),
            DateTime.date(2011, 8, 30).atDayEnd().asDate(),
        )
        assertTrue(inactiveWeeklyDates.isEmpty())

        val malformedMonthlyPattern = RecurrencePattern(
            RecurrenceFrequency.MONTHLY,
            "interval@1#monthly_pattern_0@BAD_PAT#",
        )
        assertEquals("FREQ=MONTHLY;INTERVAL=1;BYMONTHDAY=1", malformedMonthlyPattern.toRRuleString())

        val malformedMonthlySpecific = RecurrencePattern(
            RecurrenceFrequency.MONTHLY,
            "interval@1#monthly_pattern_0@SPECIFIC_DAY#monthly_pattern_params_0@BAD_PFX-BAD_SFX#",
        )
        assertEquals("FREQ=MONTHLY;INTERVAL=1;BYMONTHDAY=1", malformedMonthlySpecific.toRRuleString())
        assertEquals(
            listOf(
                "Unrecognized persisted RecurrenceFrequency code 'BIWEEKLY'; falling back to 'NO_RECUR'",
                "Unrecognized persisted DayOfWeek code 'BAD_DAY'; skipping",
                "Unrecognized persisted DayOfWeek code 'BAD_DAY'; skipping",
                "Unrecognized persisted DayOfWeek code 'BAD_DAY'; skipping",
                "Unrecognized persisted MonthlyPattern code 'BAD_PAT'; falling back to 'EVERY_NTH_DAY'",
                "Unrecognized persisted SpecificDayPrefix code 'BAD_PFX'; falling back to 'FIRST'",
                "Unrecognized persisted SpecificDayPostfix code 'BAD_SFX'; falling back to 'DAY'",
            ),
            warnings,
        )
    }

    @Test
    fun recurrencePeriod_handlesLegacyIndefinitelyAndMalformedStrings() {
        val legacy = RecurrencePeriod.parse("INDEFINETELY:null")
        assertEquals(RecurrenceUntil.INDEFINITELY, legacy.until)
        assertEquals("null", legacy.params)
        assertEquals("INDEFINITELY:null", legacy.stateToString())
        assertTrue(warnings.isEmpty())

        val missingColon = RecurrencePeriod.parse("EXACTLY_TIMES")
        assertEquals(RecurrenceUntil.INDEFINITELY, missingColon.until)
        assertNull(missingColon.params)
        assertTrue(warnings.isEmpty())

        val unknownUntil = RecurrencePeriod.parse("UNKNOWN_UNTIL:count@3#")
        assertEquals(RecurrenceUntil.INDEFINITELY, unknownUntil.until)
        assertEquals("count@3#", unknownUntil.params)
        assertEquals(
            listOf("Unrecognized persisted RecurrenceUntil code 'UNKNOWN_UNTIL'; falling back to 'INDEFINITELY'"),
            warnings,
        )
    }

    @Test
    fun recurrenceViewFactory_roundTripsAndGuardsMalformedStateMaps() {
        val activity = Robolectric.buildActivity(RecurrenceActivity::class.java, Intent()).setup().get()
        val factory = RecurrenceViewFactory(activity)
        val container = LinearLayout(RuntimeEnvironment.getApplication())

        val weeklyView = factory.create(RecurrencePattern.empty(RecurrenceFrequency.WEEKLY))
        assertNotNull(weeklyView)
        weeklyView.createNodes(container)
        weeklyView.stateFromString("interval@3#days@TUE,BAD_DAY, ,SUN#")
        val weeklySerialized = weeklyView.stateToString()
        assertTrue(weeklySerialized.startsWith("WEEKLY:"))
        assertTrue(weeklySerialized.contains("days@TUE,SUN#") || weeklySerialized.contains("days@TUE,SUN"))
        assertTrue(warnings.any { it.contains("BAD_DAY") })

        warnings.clear()
        val monthlyView = factory.create(
            RecurrencePattern(
                RecurrenceFrequency.MONTHLY,
                "monthly_pattern_0@SPECIFIC_DAY#monthly_pattern_params_0@BAD_PREFIX#",
            ),
        )
        assertNotNull(monthlyView)
        monthlyView.createNodes(container)
        monthlyView.stateFromString(
            "interval@2#count@not_a_number#monthly_pattern_0@SPECIFIC_DAY#monthly_pattern_params_0@BAD_PREFIX#",
        )
        val monthlySerialized = monthlyView.stateToString()
        assertTrue(monthlySerialized.startsWith("MONTHLY:"))
        assertTrue(monthlySerialized.contains("monthly_pattern_0@SPECIFIC_DAY"))
        assertTrue(monthlySerialized.contains("monthly_pattern_params_0@FIRST-DAY"))

        // Malformed monthly pattern in constructor should safely default to EVERY_NTH_DAY
        val fallbackMonthlyView = factory.create(
            RecurrencePattern(RecurrenceFrequency.MONTHLY, "monthly_pattern_0@UNKNOWN_PAT#"),
        )
        fallbackMonthlyView.createNodes(container)
        assertTrue(fallbackMonthlyView.stateToString().contains("monthly_pattern_0@EVERY_NTH_DAY"))
    }
}
