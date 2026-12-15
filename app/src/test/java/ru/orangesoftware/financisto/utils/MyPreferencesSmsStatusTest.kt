// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.utils

import android.content.Context
import android.preference.ListPreference
import android.preference.PreferenceManager
import androidx.core.content.edit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import ru.orangesoftware.financisto.R
import ru.orangesoftware.financisto.activity.PreferencesActivity
import ru.orangesoftware.financisto.blotter.BlotterFilter
import ru.orangesoftware.financisto.filter.WhereFilter
import ru.orangesoftware.financisto.model.TransactionStatus

@RunWith(RobolectricTestRunner::class)
@Suppress("DEPRECATION")
class MyPreferencesSmsStatusTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        PreferenceManager.getDefaultSharedPreferences(context).edit(commit = true) {
            remove("sms_transaction_status")
            putBoolean("pin_protection", false)
        }
    }

    @Test
    fun getSmsTransactionStatus_defaultsToPendingWhenUnset() {
        assertEquals(TransactionStatus.PENDING, MyPreferences.getSmsTransactionStatus(context))
    }

    @Test
    fun getSmsTransactionStatus_parsesAllCanonicalValues() {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        TransactionStatus.entries.forEach { expected ->
            prefs.edit(commit = true) { putString("sms_transaction_status", expected.name) }
            assertEquals(expected, MyPreferences.getSmsTransactionStatus(context))
        }
    }

    @Test
    fun getSmsTransactionStatus_parsesAllLegacyShortCodesWithoutMutatingPreferences() {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val legacyCases = listOf(
            "RS" to TransactionStatus.RESTORED,
            "PN" to TransactionStatus.PENDING,
            "UR" to TransactionStatus.UNRECONCILED,
            "CL" to TransactionStatus.CLEARED,
            "RC" to TransactionStatus.RECONCILED,
        )

        legacyCases.forEach { (legacyCode, expectedStatus) ->
            prefs.edit(commit = true) { putString("sms_transaction_status", legacyCode) }
            assertEquals(expectedStatus, MyPreferences.getSmsTransactionStatus(context))
            assertEquals(legacyCode, prefs.getString("sms_transaction_status", null))
        }
    }

    @Test
    fun getSmsTransactionStatus_fallsBackToPendingOnInvalidOrBlankValue() {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)

        prefs.edit(commit = true) { putString("sms_transaction_status", "INVALID") }
        assertEquals(TransactionStatus.PENDING, MyPreferences.getSmsTransactionStatus(context))

        prefs.edit(commit = true) { putString("sms_transaction_status", "") }
        assertEquals(TransactionStatus.PENDING, MyPreferences.getSmsTransactionStatus(context))
    }

    @Test
    fun smsTransactionStatusResources_matchCanonicalTransactionStatusNames() {
        val entries = context.resources.getStringArray(R.array.pref_sms_transaction_statuses)
        val values = context.resources.getStringArray(R.array.pref_sms_transaction_status_values)

        assertEquals(TransactionStatus.entries.size, entries.size)
        assertEquals(entries.size, values.size)
        TransactionStatus.entries.forEach { status ->
            assertTrue(values.contains(status.name))
        }
        listOf("RS", "PN", "UR", "CL", "RC").forEach { legacyCode ->
            assertFalse(values.contains(legacyCode))
        }

        values.forEach { value ->
            val parsed = TransactionStatus.fromCodeOrNull(value)
            assertNotNull("Expected valid TransactionStatus for '$value'", parsed)
            assertEquals(parsed?.name, value)
        }
    }

    @Test
    fun preferencesActivity_normalizesAllLegacySmsStatusCodesBeforeBindingListPreference() {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val legacyCases = listOf(
            "RS" to ("RESTORED" to R.string.transaction_status_restored),
            "PN" to ("PENDING" to R.string.transaction_status_pending),
            "UR" to ("UNRECONCILED" to R.string.transaction_status_unreconciled),
            "CL" to ("CLEARED" to R.string.transaction_status_cleared),
            "RC" to ("RECONCILED" to R.string.transaction_status_reconciled),
        )
        PinProtection.pinUnlock(context)

        legacyCases.forEach { (legacyCode, expected) ->
            val (expectedName, expectedLabelRes) = expected
            prefs.edit(commit = true) { putString("sms_transaction_status", legacyCode) }

            val activity = Robolectric.buildActivity(PreferencesActivity::class.java).setup().get()
            val listPreference = activity.preferenceScreen.findPreference("sms_transaction_status") as ListPreference

            assertEquals(expectedName, listPreference.value)
            assertEquals(context.getString(expectedLabelRes), listPreference.entry?.toString())
            assertEquals(expectedName, prefs.getString("sms_transaction_status", null))
        }
    }

    @Test
    fun preferencesActivity_andGetter_preserveExplicitCanonicalSelection() {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        prefs.edit(commit = true) { putString("sms_transaction_status", "RECONCILED") }
        PinProtection.pinUnlock(context)

        assertEquals(TransactionStatus.RECONCILED, MyPreferences.getSmsTransactionStatus(context))
        val activity = Robolectric.buildActivity(PreferencesActivity::class.java).setup().get()
        val listPreference = activity.preferenceScreen.findPreference("sms_transaction_status") as ListPreference

        assertEquals("RECONCILED", listPreference.value)
        assertEquals(
            context.getString(R.string.transaction_status_reconciled),
            listPreference.entry?.toString(),
        )
        assertEquals("RECONCILED", prefs.getString("sms_transaction_status", null))
    }

    @Test
    fun whereFilterFromSharedPreferences_normalizesAllLegacyShortStatusCriteria() {
        val filterPrefs = context.getSharedPreferences("legacy_filter_test", Context.MODE_PRIVATE)
        val legacyCases = listOf(
            "RS" to "RESTORED",
            "PN" to "PENDING",
            "UR" to "UNRECONCILED",
            "CL" to "CLEARED",
            "RC" to "RECONCILED",
        )

        legacyCases.forEach { (legacyCode, expectedName) ->
            filterPrefs.edit(commit = true) {
                clear()
                putString(WhereFilter.FILTER_TITLE_PREF, "Test")
                putInt(WhereFilter.FILTER_LENGTH_PREF, 1)
                putString("${WhereFilter.FILTER_CRITERIA_PREF}0", "${BlotterFilter.STATUS},EQ,$legacyCode")
            }
            val filter = WhereFilter.fromSharedPreferences(filterPrefs)
            assertEquals(expectedName, filter.get(BlotterFilter.STATUS)?.stringValue)
        }
    }
}
