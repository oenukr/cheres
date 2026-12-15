// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.filter

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.core.content.edit
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.kotlin.whenever
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import ru.orangesoftware.financisto.activity.DateFilterActivity
import ru.orangesoftware.financisto.activity.ReportsListActivity
import ru.orangesoftware.financisto.blotter.BlotterFilter
import ru.orangesoftware.financisto.datetime.Period
import ru.orangesoftware.financisto.datetime.PeriodType
import ru.orangesoftware.financisto.db.MyEntityManager
import ru.orangesoftware.financisto.model.Currency
import ru.orangesoftware.financisto.model.TransactionStatus
import ru.orangesoftware.financisto.report.CategoryReport
import ru.orangesoftware.financisto.report.IncomeExpense
import ru.orangesoftware.financisto.report.PeriodReport
import ru.orangesoftware.financisto.report.ReportType
import timber.log.Timber

@RunWith(RobolectricTestRunner::class)
class FilterEnumCodecTest {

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
    fun whereFilterOperation_codecRoundTripAndFallback() {
        WhereFilter.Operation.entries.forEach { op ->
            assertEquals(op, WhereFilter.Operation.fromCodeOrNull(op.dbCode))
            assertEquals(op, WhereFilter.Operation.fromCode(" ${op.dbCode} "))
        }
        assertNull(WhereFilter.Operation.fromCodeOrNull(null))
        assertNull(WhereFilter.Operation.fromCodeOrNull("  "))
        assertNull(WhereFilter.Operation.fromCodeOrNull("UNKNOWN_OP"))

        assertEquals(WhereFilter.Operation.NOPE, WhereFilter.Operation.fromCode(null))
        assertEquals(WhereFilter.Operation.NOPE, WhereFilter.Operation.fromCode(" "))
        assertTrue(warnings.isEmpty())

        assertEquals(WhereFilter.Operation.NOPE, WhereFilter.Operation.fromCode("UNKNOWN_OP"))
        assertEquals(
            listOf("Unrecognized persisted Operation code 'UNKNOWN_OP'; falling back to 'NOPE'"),
            warnings,
        )
    }

    @Test
    fun periodType_codecRoundTripAndFallback() {
        PeriodType.entries.forEach { period ->
            assertEquals(period, PeriodType.fromCodeOrNull(period.dbCode))
            assertEquals(period, PeriodType.fromCode(" ${period.dbCode} "))
        }
        assertNull(PeriodType.fromCodeOrNull(null))
        assertNull(PeriodType.fromCodeOrNull("INVALID_PERIOD"))

        assertEquals(PeriodType.THIS_MONTH, PeriodType.fromCode(null))
        assertEquals(PeriodType.THIS_MONTH, PeriodType.fromCode(""))
        assertTrue(warnings.isEmpty())

        assertEquals(PeriodType.THIS_MONTH, PeriodType.fromCode("INVALID_PERIOD"))
        assertEquals(
            listOf("Unrecognized persisted PeriodType code 'INVALID_PERIOD'; falling back to 'THIS_MONTH'"),
            warnings,
        )
    }

    @Test
    fun reportType_codecRoundTripAndFallback() {
        ReportType.entries.forEach { reportType ->
            assertEquals(reportType, ReportType.fromCodeOrNull(reportType.dbCode))
            assertEquals(reportType, ReportType.fromCode(" ${reportType.dbCode} "))
        }
        assertNull(ReportType.fromCodeOrNull(null))
        assertNull(ReportType.fromCodeOrNull("UNKNOWN_REPORT"))

        assertEquals(ReportType.BY_PERIOD, ReportType.fromCode(null))
        assertEquals(ReportType.BY_PERIOD, ReportType.fromCode("  "))
        assertTrue(warnings.isEmpty())

        assertEquals(ReportType.BY_PERIOD, ReportType.fromCode("UNKNOWN_REPORT"))
        assertEquals(
            listOf("Unrecognized persisted ReportType code 'UNKNOWN_REPORT'; falling back to 'BY_PERIOD'"),
            warnings,
        )
    }

    @Test
    fun incomeExpense_codecRoundTripAndFallback() {
        IncomeExpense.entries.forEach { ie ->
            assertEquals(ie, IncomeExpense.fromCodeOrNull(ie.dbCode))
            assertEquals(ie, IncomeExpense.fromCode(" ${ie.dbCode} "))
        }
        assertNull(IncomeExpense.fromCodeOrNull(null))
        assertNull(IncomeExpense.fromCodeOrNull("UNKNOWN_IE"))

        assertEquals(IncomeExpense.BOTH, IncomeExpense.fromCode(null))
        assertEquals(IncomeExpense.BOTH, IncomeExpense.fromCode(" "))
        assertTrue(warnings.isEmpty())

        assertEquals(IncomeExpense.BOTH, IncomeExpense.fromCode("UNKNOWN_IE"))
        assertEquals(
            listOf("Unrecognized persisted IncomeExpense code 'UNKNOWN_IE'; falling back to 'BOTH'"),
            warnings,
        )
    }

    @Test
    fun criteria_roundTripsAndNormalizesLegacyStatusAndSkipsUnsupportedOperation() {
        val eqCriteria = Criteria.eq(BlotterFilter.FROM_ACCOUNT_ID, "42")
        val restoredEq = Criteria.fromStringExtra(eqCriteria.toStringExtra())
        assertEquals(eqCriteria, restoredEq)

        val legacyStatusExtra = "${BlotterFilter.STATUS},EQ,CL"
        val restoredStatus = Criteria.fromStringExtra(legacyStatusExtra)
        requireNotNull(restoredStatus)
        assertEquals(WhereFilter.Operation.EQ, restoredStatus.operation)
        assertEquals(TransactionStatus.CLEARED.dbCode, restoredStatus.stringValue)
        assertTrue(warnings.isEmpty())

        val rawNope = Criteria.raw("from_account_id > 0")
        val restoredRawNope = Criteria.fromStringExtra(rawNope.toStringExtra())
        requireNotNull(restoredRawNope)
        assertEquals(WhereFilter.Operation.NOPE, restoredRawNope.operation)
        assertEquals("(from_account_id > 0) ", restoredRawNope.selection)
        assertArrayEquals(emptyArray<String>(), restoredRawNope.selectionArgs)

        assertNull(Criteria.fromStringExtra("${BlotterFilter.FROM_ACCOUNT_ID},BAD_OP,12"))
        assertNull(Criteria.fromStringExtra("${BlotterFilter.FROM_ACCOUNT_ID},NOPE,12"))
        assertEquals(
            listOf(
                "Unrecognized persisted Operation code 'BAD_OP'; skipping criteria for 'from_account_id'",
                "Skipping NOPE criteria for 'from_account_id' with unexpected arguments",
            ),
            warnings,
        )

        val prefs = RuntimeEnvironment.getApplication()
            .getSharedPreferences("filter_codec_test", Context.MODE_PRIVATE)
        prefs.edit(commit = true) {
            clear()
            putString(WhereFilter.FILTER_TITLE_PREF, "Saved")
            putInt(WhereFilter.FILTER_LENGTH_PREF, 4)
            putString("${WhereFilter.FILTER_CRITERIA_PREF}0", eqCriteria.toStringExtra())
            putString("${WhereFilter.FILTER_CRITERIA_PREF}1", "${BlotterFilter.PROJECT_ID},BAD_OP,99")
            putString("${WhereFilter.FILTER_CRITERIA_PREF}2", "${BlotterFilter.PAYEE_ID},NOPE,77")
            putString("${WhereFilter.FILTER_CRITERIA_PREF}3", rawNope.toStringExtra())
        }
        val restoredFilter = WhereFilter.fromSharedPreferences(prefs)
        assertEquals("from_account_id =? AND (from_account_id > 0)", restoredFilter.selection)
        assertArrayEquals(arrayOf("42"), restoredFilter.selectionArgs)
        assertNull(restoredFilter.get(BlotterFilter.PROJECT_ID))
        assertNull(restoredFilter.get(BlotterFilter.PAYEE_ID))
    }

    @Test
    fun dateTimeCriteria_roundTripsAndFallsBackSafely() {
        val lastMonth = DateTimeCriteria(PeriodType.LAST_MONTH)
        assertEquals("datetime,#,LAST_MONTH", lastMonth.toStringExtra())
        val restoredLastMonth = Criteria.fromStringExtra(lastMonth.toStringExtra()) as DateTimeCriteria
        assertEquals(PeriodType.LAST_MONTH, restoredLastMonth.period.type)

        val custom = DateTimeCriteria(Period(PeriodType.CUSTOM, 1_000L, 2_000L))
        assertEquals("datetime,#,CUSTOM,1000,2000", custom.toStringExtra())
        val restoredCustom = Criteria.fromStringExtra(custom.toStringExtra()) as DateTimeCriteria
        assertEquals(PeriodType.CUSTOM, restoredCustom.period.type)
        assertEquals(1_000L, restoredCustom.period.start)
        assertEquals(2_000L, restoredCustom.period.end)

        val legacyGte = Criteria.fromStringExtra("datetime,GTE,5000") as DateTimeCriteria
        assertEquals(PeriodType.CUSTOM, legacyGte.period.type)
        assertEquals(5_000L, legacyGte.period.start)
        assertEquals(DateTimeCriteria.END_OF_ERA, legacyGte.period.end)
        assertTrue(warnings.isEmpty())

        val unknownPeriod = Criteria.fromStringExtra("datetime,#,UNKNOWN_PERIOD") as DateTimeCriteria
        assertEquals(PeriodType.THIS_MONTH, unknownPeriod.period.type)
        assertEquals(
            listOf("Unrecognized persisted PeriodType code 'UNKNOWN_PERIOD'; falling back to 'THIS_MONTH'"),
            warnings,
        )
    }

    @Test
    fun whereFilterDateTimeFromIntent_andCreateReport_usePersistableEnumCodecs() {
        val standardIntent = Intent().apply {
            putExtra(DateFilterActivity.EXTRA_FILTER_PERIOD_TYPE, PeriodType.LAST_WEEK.dbCode)
        }
        assertEquals(PeriodType.LAST_WEEK, WhereFilter.dateTimeFromIntent(standardIntent).period.type)

        val customIntent = Intent().apply {
            putExtra(DateFilterActivity.EXTRA_FILTER_PERIOD_TYPE, PeriodType.CUSTOM.dbCode)
            putExtra(DateFilterActivity.EXTRA_FILTER_PERIOD_FROM, 100L)
            putExtra(DateFilterActivity.EXTRA_FILTER_PERIOD_TO, 200L)
        }
        val customCriteria = WhereFilter.dateTimeFromIntent(customIntent)
        assertEquals(PeriodType.CUSTOM, customCriteria.period.type)
        assertEquals(100L, customCriteria.period.start)
        assertEquals(200L, customCriteria.period.end)

        val fallbackIntent = Intent().apply {
            putExtra(DateFilterActivity.EXTRA_FILTER_PERIOD_TYPE, "BAD_PERIOD")
        }
        assertEquals(PeriodType.THIS_MONTH, WhereFilter.dateTimeFromIntent(fallbackIntent).period.type)

        val em = mock(MyEntityManager::class.java)
        whenever(em.homeCurrency).thenReturn(Currency.EMPTY)

        val categoryExtras = Bundle().apply {
            putString(ReportsListActivity.EXTRA_REPORT_TYPE, ReportType.BY_CATEGORY.dbCode)
        }
        assertTrue(ReportsListActivity.createReport(em, categoryExtras, false, 1f) is CategoryReport)

        val fallbackExtras = Bundle().apply {
            putString(ReportsListActivity.EXTRA_REPORT_TYPE, "BAD_REPORT")
        }
        assertTrue(ReportsListActivity.createReport(em, fallbackExtras, false, 1f) is PeriodReport)
    }
}
