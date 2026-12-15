// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.utils

import android.content.Context
import android.preference.PreferenceManager
import androidx.core.content.edit
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import ru.orangesoftware.financisto.rates.ExchangeRateProviderFactory
import timber.log.Timber

@RunWith(RobolectricTestRunner::class)
@Suppress("DEPRECATION")
class MyPreferencesEnumCodecTest {

    private lateinit var context: Context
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
        context = RuntimeEnvironment.getApplication()
        PreferenceManager.getDefaultSharedPreferences(context).edit(commit = true) { clear() }
        warnings.clear()
        Timber.plant(recordingTree)
    }

    @After
    fun tearDown() {
        Timber.uproot(recordingTree)
    }

    @Test
    fun accountSortOrder_codecAndPreferences() {
        MyPreferences.AccountSortOrder.entries.forEach { order ->
            assertEquals(order, MyPreferences.AccountSortOrder.fromCodeOrNull(order.dbCode))
            assertEquals(order, MyPreferences.AccountSortOrder.fromCode(" ${order.dbCode} "))
        }
        assertNull(MyPreferences.AccountSortOrder.fromCodeOrNull(null))
        assertNull(MyPreferences.AccountSortOrder.fromCodeOrNull(" "))
        assertNull(MyPreferences.AccountSortOrder.fromCodeOrNull("UNKNOWN"))

        assertEquals(MyPreferences.AccountSortOrder.SORT_ORDER_DESC, MyPreferences.AccountSortOrder.fromCode(null))
        assertEquals(MyPreferences.AccountSortOrder.SORT_ORDER_DESC, MyPreferences.AccountSortOrder.fromCode("  "))
        assertEquals(MyPreferences.AccountSortOrder.SORT_ORDER_DESC, MyPreferences.getAccountSortOrder(context))
        assertTrue(warnings.isEmpty())

        assertEquals(
            MyPreferences.AccountSortOrder.SORT_ORDER_DESC,
            MyPreferences.AccountSortOrder.fromCode("BAD_ORDER")
        )
        assertEquals(
            listOf("Unrecognized persisted AccountSortOrder code 'BAD_ORDER'; falling back to 'SORT_ORDER_DESC'"),
            warnings,
        )

        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        prefs.edit(commit = true) { putString("sort_accounts", MyPreferences.AccountSortOrder.NAME.dbCode) }
        assertEquals(MyPreferences.AccountSortOrder.NAME, MyPreferences.getAccountSortOrder(context))

        prefs.edit(commit = true) { putString("sort_accounts", "BROKEN") }
        assertEquals(MyPreferences.AccountSortOrder.SORT_ORDER_DESC, MyPreferences.getAccountSortOrder(context))
    }

    @Test
    fun locationsSortOrder_codecLegacyNameAndPreferences() {
        assertEquals(
            MyPreferences.LocationsSortOrder.FREQUENCY,
            MyPreferences.LocationsSortOrder.fromCodeOrNull("FREQUENCY")
        )
        assertEquals(MyPreferences.LocationsSortOrder.TITLE, MyPreferences.LocationsSortOrder.fromCodeOrNull("TITLE"))
        assertEquals(MyPreferences.LocationsSortOrder.TITLE, MyPreferences.LocationsSortOrder.fromCodeOrNull(" NAME "))
        assertNull(MyPreferences.LocationsSortOrder.fromCodeOrNull(null))
        assertNull(MyPreferences.LocationsSortOrder.fromCodeOrNull("INVALID"))

        assertEquals(MyPreferences.LocationsSortOrder.TITLE, MyPreferences.LocationsSortOrder.fromCode(null))
        assertEquals(MyPreferences.LocationsSortOrder.TITLE, MyPreferences.LocationsSortOrder.fromCode("  "))
        assertEquals(MyPreferences.LocationsSortOrder.TITLE, MyPreferences.getLocationsSortOrder(context))
        assertTrue(warnings.isEmpty())

        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        prefs.edit(commit = true) { putString("sort_locations", "NAME") }
        assertEquals(MyPreferences.LocationsSortOrder.TITLE, MyPreferences.getLocationsSortOrder(context))

        prefs.edit(commit = true) { putString("sort_locations", MyPreferences.LocationsSortOrder.FREQUENCY.dbCode) }
        assertEquals(MyPreferences.LocationsSortOrder.FREQUENCY, MyPreferences.getLocationsSortOrder(context))
        assertTrue(warnings.isEmpty())

        prefs.edit(commit = true) { putString("sort_locations", "UNKNOWN") }
        assertEquals(MyPreferences.LocationsSortOrder.TITLE, MyPreferences.getLocationsSortOrder(context))
        assertEquals(
            listOf("Unrecognized persisted LocationsSortOrder code 'UNKNOWN'; falling back to 'TITLE'"),
            warnings,
        )
    }

    @Test
    fun templatesSortOrder_codecAndPreferences() {
        MyPreferences.TemplatesSortOrder.entries.forEach { order ->
            assertEquals(order, MyPreferences.TemplatesSortOrder.fromCodeOrNull(order.dbCode))
            assertEquals(order, MyPreferences.TemplatesSortOrder.fromCode(" ${order.dbCode} "))
        }
        assertNull(MyPreferences.TemplatesSortOrder.fromCodeOrNull("BOGUS"))
        assertEquals(MyPreferences.TemplatesSortOrder.DATE, MyPreferences.TemplatesSortOrder.fromCode(null))
        assertEquals(MyPreferences.TemplatesSortOrder.DATE, MyPreferences.getTemplatesSortOrder(context))
        assertTrue(warnings.isEmpty())

        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        prefs.edit(commit = true) { putString("sort_templates", MyPreferences.TemplatesSortOrder.ACCOUNT.dbCode) }
        assertEquals(MyPreferences.TemplatesSortOrder.ACCOUNT, MyPreferences.getTemplatesSortOrder(context))

        prefs.edit(commit = true) { putString("sort_templates", "BOGUS") }
        assertEquals(MyPreferences.TemplatesSortOrder.DATE, MyPreferences.getTemplatesSortOrder(context))
        assertEquals(
            listOf("Unrecognized persisted TemplatesSortOrder code 'BOGUS'; falling back to 'DATE'"),
            warnings,
        )
    }

    @Test
    fun budgetsSortOrder_codecAndPreferences() {
        MyPreferences.BudgetsSortOrder.entries.forEach { order ->
            assertEquals(order, MyPreferences.BudgetsSortOrder.fromCodeOrNull(order.dbCode))
            assertEquals(order, MyPreferences.BudgetsSortOrder.fromCode(" ${order.dbCode} "))
        }
        assertNull(MyPreferences.BudgetsSortOrder.fromCodeOrNull("BOGUS"))
        assertEquals(MyPreferences.BudgetsSortOrder.DATE, MyPreferences.BudgetsSortOrder.fromCode(""))
        assertEquals(MyPreferences.BudgetsSortOrder.DATE, MyPreferences.getBudgetsSortOrder(context))
        assertTrue(warnings.isEmpty())

        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        prefs.edit(commit = true) { putString("sort_budgets", MyPreferences.BudgetsSortOrder.AMOUNT.dbCode) }
        assertEquals(MyPreferences.BudgetsSortOrder.AMOUNT, MyPreferences.getBudgetsSortOrder(context))

        prefs.edit(commit = true) { putString("sort_budgets", "BOGUS") }
        assertEquals(MyPreferences.BudgetsSortOrder.DATE, MyPreferences.getBudgetsSortOrder(context))
        assertEquals(
            listOf("Unrecognized persisted BudgetsSortOrder code 'BOGUS'; falling back to 'DATE'"),
            warnings,
        )
    }

    @Test
    fun startupScreen_codecAndPreferences() {
        MyPreferences.StartupScreen.entries.forEach { screen ->
            assertEquals(screen, MyPreferences.StartupScreen.fromCodeOrNull(screen.dbCode))
            assertEquals(screen, MyPreferences.StartupScreen.fromCode(" ${screen.dbCode} "))
        }
        assertNull(MyPreferences.StartupScreen.fromCodeOrNull("BOGUS"))
        assertEquals(MyPreferences.StartupScreen.ACCOUNTS, MyPreferences.StartupScreen.fromCode(null))
        assertEquals(MyPreferences.StartupScreen.ACCOUNTS, MyPreferences.getStartupScreen(context))
        assertTrue(warnings.isEmpty())

        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        prefs.edit(commit = true) { putString("startup_screen", MyPreferences.StartupScreen.REPORTS.dbCode) }
        assertEquals(MyPreferences.StartupScreen.REPORTS, MyPreferences.getStartupScreen(context))

        prefs.edit(commit = true) { putString("startup_screen", "INVALID_SCREEN") }
        assertEquals(MyPreferences.StartupScreen.ACCOUNTS, MyPreferences.getStartupScreen(context))
        assertEquals(
            listOf("Unrecognized persisted StartupScreen code 'INVALID_SCREEN'; falling back to 'ACCOUNTS'"),
            warnings,
        )
    }

    @Test
    fun exchangeRateProviderFactory_codecLegacyFlowzrAndPreferences() {
        ExchangeRateProviderFactory.entries.forEach { factory ->
            assertEquals(factory, ExchangeRateProviderFactory.fromCodeOrNull(factory.dbCode))
            assertEquals(factory, ExchangeRateProviderFactory.fromCode(" ${factory.dbCode} "))
        }
        assertEquals(ExchangeRateProviderFactory.freeCurrency, ExchangeRateProviderFactory.fromCodeOrNull("flowzr"))
        assertEquals(ExchangeRateProviderFactory.freeCurrency, ExchangeRateProviderFactory.fromCode(" flowzr "))
        assertNull(ExchangeRateProviderFactory.fromCodeOrNull(null))
        assertNull(ExchangeRateProviderFactory.fromCodeOrNull("unknown"))

        assertEquals(ExchangeRateProviderFactory.freeCurrency, ExchangeRateProviderFactory.fromCode(null))
        assertEquals(ExchangeRateProviderFactory.freeCurrency, ExchangeRateProviderFactory.fromCode("   "))
        assertEquals(
            ExchangeRateProviderFactory.webservicex,
            ExchangeRateProviderFactory.fromCode(null, ExchangeRateProviderFactory.webservicex),
        )
        assertFalse(MyPreferences.isOpenExchangeRatesProviderSelected(context))
        assertTrue(warnings.isEmpty())

        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        prefs.edit(commit = true) {
            putString("exchange_rate_provider", ExchangeRateProviderFactory.openexchangerates.dbCode)
        }
        assertTrue(MyPreferences.isOpenExchangeRatesProviderSelected(context))

        prefs.edit(commit = true) { putString("exchange_rate_provider", "flowzr") }
        assertFalse(MyPreferences.isOpenExchangeRatesProviderSelected(context))
        assertTrue(warnings.isEmpty())

        prefs.edit(commit = true) { putString("exchange_rate_provider", "LEGACY_DEAD") }
        assertFalse(MyPreferences.isOpenExchangeRatesProviderSelected(context))
        assertEquals(
            listOf(
                "Unrecognized persisted ExchangeRateProviderFactory code 'LEGACY_DEAD'; falling back to 'freeCurrency'"
            ),
            warnings,
        )
    }
}
