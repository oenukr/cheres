// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.utils

import android.app.Activity
import android.content.Intent
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import ru.orangesoftware.financisto.R
import ru.orangesoftware.financisto.activity.RecurActivity
import ru.orangesoftware.financisto.utils.RecurUtils.DayOfWeek
import ru.orangesoftware.financisto.utils.RecurUtils.EveryXDay
import ru.orangesoftware.financisto.utils.RecurUtils.NoRecur
import ru.orangesoftware.financisto.utils.RecurUtils.RecurInterval
import ru.orangesoftware.financisto.utils.RecurUtils.RecurPeriod
import ru.orangesoftware.financisto.utils.RecurUtils.SemiMonthly
import ru.orangesoftware.financisto.utils.RecurUtils.Weekly
import timber.log.Timber

@RunWith(RobolectricTestRunner::class)
class RecurUtilsCodecTest {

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
    fun recurEnums_resolveDbCodesAndDefaults() {
        RecurInterval.entries.forEach { interval ->
            assertEquals(interval.name, interval.dbCode)
            assertEquals(interval, RecurInterval.fromCodeOrNull(interval.dbCode))
            assertEquals(interval, RecurInterval.fromCode(" ${interval.dbCode} "))
        }
        assertNull(RecurInterval.fromCodeOrNull(null))
        assertNull(RecurInterval.fromCodeOrNull("UNKNOWN"))
        assertEquals(RecurInterval.NO_RECUR, RecurInterval.fromCode(null))
        assertEquals(RecurInterval.NO_RECUR, RecurInterval.fromCode("  "))

        RecurPeriod.entries.forEach { period ->
            assertEquals(period.name, period.dbCode)
            assertEquals(period, RecurPeriod.fromCodeOrNull(period.dbCode))
            assertEquals(period, RecurPeriod.fromCode(" ${period.dbCode} "))
        }
        assertNull(RecurPeriod.fromCodeOrNull(null))
        assertEquals(RecurPeriod.EXACTLY_TIMES, RecurPeriod.fromCode(null))
        assertEquals(RecurPeriod.EXACTLY_TIMES, RecurPeriod.fromCode("  "))

        DayOfWeek.entries.forEach { day ->
            assertEquals(day.name, day.dbCode)
            assertEquals(day, DayOfWeek.fromCodeOrNull(day.dbCode))
            assertEquals(day, DayOfWeek.fromCode(" ${day.dbCode} "))
        }
        assertNull(DayOfWeek.fromCodeOrNull(null))
        assertEquals(DayOfWeek.MON, DayOfWeek.fromCode(null))
        assertEquals(DayOfWeek.MON, DayOfWeek.fromCode("  "))
        assertTrue(warnings.isEmpty())

        assertEquals(RecurInterval.NO_RECUR, RecurInterval.fromCode("QUARTERLY"))
        assertEquals(RecurPeriod.EXACTLY_TIMES, RecurPeriod.fromCode("FOREVER"))
        assertEquals(DayOfWeek.MON, DayOfWeek.fromCode("FUNDAY"))
        assertEquals(3, warnings.size)
    }

    @Test
    fun createFromExtraString_andToString_roundTripAllVariants() {
        val everyXDay = EveryXDay().apply {
            startDate = 1_700_000_000_000L
            period = RecurPeriod.EXACTLY_TIMES
            periodParam = 5L
            days = 3
        }
        val parsedEveryXDay = RecurUtils.createFromExtraString(everyXDay.toString()) as EveryXDay
        assertEquals(RecurInterval.EVERY_X_DAY, parsedEveryXDay.interval)
        assertEquals(1_700_000_000_000L, parsedEveryXDay.startDate)
        assertEquals(RecurPeriod.EXACTLY_TIMES, parsedEveryXDay.period)
        assertEquals(5L, parsedEveryXDay.periodParam)
        assertEquals(3, parsedEveryXDay.days)
        assertEquals(everyXDay.toString(), parsedEveryXDay.toString())

        val semiMonthly = SemiMonthly().apply {
            startDate = 1_700_000_000_000L
            period = RecurPeriod.STOPS_ON_DATE
            periodParam = 1_800_000_000_000L
            firstDay = 10
            secondDay = 25
        }
        val parsedSemiMonthly = RecurUtils.createFromExtraString(semiMonthly.toString()) as SemiMonthly
        assertEquals(10, parsedSemiMonthly.firstDay)
        assertEquals(25, parsedSemiMonthly.secondDay)
        assertEquals(RecurPeriod.STOPS_ON_DATE, parsedSemiMonthly.period)

        val weekly = Weekly().apply {
            startDate = 1_700_000_000_000L
            period = RecurPeriod.EXACTLY_TIMES
            periodParam = 2L
            DayOfWeek.entries.forEach { unset(it) }
            set(DayOfWeek.FRI)
        }
        val parsedWeekly = RecurUtils.createFromExtraString(weekly.toString()) as Weekly
        assertTrue(parsedWeekly.isSet(DayOfWeek.FRI))
        assertFalse(parsedWeekly.isSet(DayOfWeek.MON))
        assertEquals(weekly.toString(), parsedWeekly.toString())
        assertTrue(warnings.isEmpty())
    }

    @Test
    fun weeklyConstructor_decodesDayTokensSafelyAndSkipsUnknown() {
        val values = hashMapOf(
            "startDate" to "1700000000000",
            "period" to "UNKNOWN_PERIOD",
            "periodParam" to "4",
            "days" to "TUE,BOGUS, ,SAT",
        )
        val weekly = object : Weekly(values) {}
        assertEquals(RecurPeriod.EXACTLY_TIMES, weekly.period)
        assertTrue(weekly.isSet(DayOfWeek.TUE))
        assertTrue(weekly.isSet(DayOfWeek.SAT))
        assertFalse(weekly.isSet(DayOfWeek.MON))
        assertEquals(
            listOf(
                "Unrecognized persisted RecurPeriod code 'UNKNOWN_PERIOD'; falling back to 'EXACTLY_TIMES'",
                "Unrecognized persisted DayOfWeek code 'BOGUS'; skipping",
            ),
            warnings,
        )
    }

    @Test
    fun createFromExtraString_handlesEmptyAndMalformedInputsWithoutCrashing() {
        assertTrue(RecurUtils.createFromExtraString(null) is NoRecur)
        assertTrue(RecurUtils.createFromExtraString("") is NoRecur)
        assertTrue(warnings.isEmpty())

        val unknownInterval = RecurUtils.createFromExtraString("UNKNOWN_INTERVAL")
        assertTrue(unknownInterval is NoRecur)
        assertEquals(RecurInterval.NO_RECUR, unknownInterval.interval)
        assertEquals(RecurPeriod.EXACTLY_TIMES, unknownInterval.period)
        assertTrue(warnings.any { it.contains("UNKNOWN_INTERVAL") })
    }

    @Test
    fun createFromExtraString_rejectsInvalidStopsOnDatePeriodParamAndSupportsPre1970Dates() {
        assertThrows(IllegalArgumentException::class.java) {
            RecurUtils.createFromExtraString("WEEKLY,startDate=1700000000000,period=STOPS_ON_DATE")
        }
        assertThrows(IllegalArgumentException::class.java) {
            RecurUtils.createFromExtraString("WEEKLY,startDate=1700000000000,period=STOPS_ON_DATE,periodParam=abc")
        }

        val endBeforeStart = RecurUtils.createFromExtraString(
            "WEEKLY,startDate=1700000000000,period=STOPS_ON_DATE,periodParam=0",
        )
        assertEquals(0, RecurUtils.periods(endBeforeStart).size)

        val pre1970Start = -86_400_000L * 20L
        val pre1970End = -86_400_000L * 5L
        val pre1970Weekly = RecurUtils.createFromExtraString(
            "WEEKLY,startDate=$pre1970Start,period=STOPS_ON_DATE,periodParam=$pre1970End",
        )
        assertEquals(RecurPeriod.STOPS_ON_DATE, pre1970Weekly.period)
        assertEquals(pre1970End, pre1970Weekly.periodParam)
        val pre1970WeeklyPeriods = RecurUtils.periods(pre1970Weekly)
        assertTrue(pre1970WeeklyPeriods.isNotEmpty())
        assertTrue(pre1970WeeklyPeriods.last().end >= pre1970End)

        val epochBoundaryNoRecur = RecurUtils.createFromExtraString(
            "NO_RECUR,startDate=$pre1970Start,period=STOPS_ON_DATE,periodParam=0",
        )
        assertEquals(0L, epochBoundaryNoRecur.periodParam)
        assertEquals(1, RecurUtils.periods(epochBoundaryNoRecur).size)

        val startDate = 1_700_000_000_000L
        val endDate = startDate + 14L * 24L * 60L * 60L * 1_000L
        val valid = RecurUtils.createFromExtraString(
            "WEEKLY,startDate=$startDate,period=STOPS_ON_DATE,periodParam=$endDate",
        )
        assertEquals(RecurPeriod.STOPS_ON_DATE, valid.period)
        assertEquals(endDate, valid.periodParam)
        assertTrue(RecurUtils.periods(valid).isNotEmpty())
    }

    @Test
    fun recurActivity_rejectsZeroAndInvalidExactlyTimesAndAcceptsPositiveCount() {
        val weekly = Weekly().apply {
            startDate = 1_700_000_000_000L
            period = RecurPeriod.EXACTLY_TIMES
            periodParam = 2L
        }
        val intent = Intent().putExtra(RecurActivity.EXTRA_RECUR, weekly.toString())
        val activity = Robolectric.buildActivity(RecurActivity::class.java, intent).setup().get()
        val edTimes = activity.findViewById<EditText>(R.id.edTimes)
        val okButton = activity.findViewById<Button>(R.id.bOK)

        edTimes.setText("0")
        okButton.performClick()
        assertEquals(activity.getString(R.string.recur_error_specify_times), edTimes.error)
        assertFalse(activity.isFinishing)

        edTimes.setText("-2")
        okButton.performClick()
        assertEquals(activity.getString(R.string.recur_error_specify_times), edTimes.error)
        assertFalse(activity.isFinishing)

        edTimes.setText("abc")
        okButton.performClick()
        assertEquals(activity.getString(R.string.recur_error_specify_times), edTimes.error)
        assertFalse(activity.isFinishing)

        edTimes.setText("3")
        okButton.performClick()
        assertTrue(activity.isFinishing)
        val shadow = shadowOf(activity)
        assertEquals(Activity.RESULT_OK, shadow.resultCode)
        val returnedRecur = RecurUtils.createFromExtraString(
            shadow.resultIntent.getStringExtra(RecurActivity.EXTRA_RECUR),
        )
        assertEquals(RecurPeriod.EXACTLY_TIMES, returnedRecur.period)
        assertEquals(3L, returnedRecur.periodParam)
    }

    @Test
    fun recurActivity_populatesPersistableEnumSpinnerItemsAndRestoresSelection() {
        val weekly = Weekly().apply {
            startDate = 1_700_000_000_000L
            period = RecurPeriod.STOPS_ON_DATE
            periodParam = 1_800_000_000_000L
        }
        val intent = Intent().putExtra(RecurActivity.EXTRA_RECUR, weekly.toString())
        val activity = Robolectric.buildActivity(RecurActivity::class.java, intent).setup().get()
        val intervalSpinner = activity.findViewById<Spinner>(R.id.intervalSpinner)
        val periodSpinner = activity.findViewById<Spinner>(R.id.recurSpinner)

        assertNotNullItemValue(activity, intervalSpinner.selectedItem)
        assertEquals(RecurPeriod.STOPS_ON_DATE.ordinal, periodSpinner.selectedItemPosition)
        assertTrue(warnings.isEmpty())
    }

    private fun assertNotNullItemValue(activity: RecurActivity, selectedItem: Any) {
        val method = RecurActivity::class.java.getDeclaredMethod("getRecurInterval", Any::class.java)
        method.isAccessible = true
        val resolved = method.invoke(activity, selectedItem) as RecurInterval
        assertEquals(RecurInterval.WEEKLY, resolved)
    }
}
