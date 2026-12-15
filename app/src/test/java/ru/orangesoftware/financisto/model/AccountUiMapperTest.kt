// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.model

import android.content.Context
import android.content.res.Resources
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.mock
import org.robolectric.RobolectricTestRunner
import ru.orangesoftware.financisto.R
import timber.log.Timber

@RunWith(RobolectricTestRunner::class)
class AccountUiMapperTest {

    private lateinit var appContext: Context
    private val warnings = mutableListOf<String>()

    private val recordingTree = object : Timber.Tree() {
        override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
            if (priority == WARN_PRIORITY) {
                warnings += message
            }
        }
    }

    @Before
    fun setUp() {
        appContext = ApplicationProvider.getApplicationContext()
        warnings.clear()
        Timber.plant(recordingTree)
    }

    @After
    fun tearDown() {
        Timber.uproot(recordingTree)
    }

    @Test
    fun accountType_fromCodeAndFromCodeOrNull_resolveCanonicalAndLegacyCodes() {
        for (entry in AccountType.entries) {
            assertEquals(entry, AccountType.fromCode(entry.dbCode))
            assertEquals(entry, AccountType.fromCodeOrNull(entry.dbCode))
        }
        assertEquals(AccountType.ELECTRONIC, AccountType.fromCode("PAYPAL"))
        assertEquals(AccountType.ELECTRONIC, AccountType.fromCode(" PAYPAL "))
        assertEquals(AccountType.ELECTRONIC, AccountType.fromCodeOrNull("PAYPAL"))

        assertEquals(AccountType.CASH, AccountType.fromCode(null))
        assertEquals(AccountType.CASH, AccountType.fromCode(""))
        assertEquals(AccountType.CASH, AccountType.fromCode("   "))
        assertEquals(AccountType.CASH, AccountType.fromCode("UNKNOWN_TYPE"))
        assertEquals(AccountType.OTHER, AccountType.fromCode("UNKNOWN_TYPE", AccountType.OTHER))

        assertNull(AccountType.fromCodeOrNull(null))
        assertNull(AccountType.fromCodeOrNull(""))
        assertNull(AccountType.fromCodeOrNull("   "))
        assertNull(AccountType.fromCodeOrNull("UNKNOWN_TYPE"))
        assertEquals(2, warnings.size)
        assertTrue(warnings.all { it.contains("AccountType") })
    }

    @Test
    fun cardIssuerAndElectronicPaymentType_fromCodeAndFromCodeOrNull_resolveAndFallback() {
        for (entry in CardIssuer.entries) {
            assertEquals(entry, CardIssuer.fromCode(entry.dbCode))
            assertEquals(entry, CardIssuer.fromCodeOrNull(entry.dbCode))
        }
        assertEquals(CardIssuer.DEFAULT, CardIssuer.fromCode(null))
        assertEquals(CardIssuer.DEFAULT, CardIssuer.fromCode(" "))
        assertEquals(CardIssuer.DEFAULT, CardIssuer.fromCode("UNKNOWN_ISSUER"))
        assertEquals(CardIssuer.VISA, CardIssuer.fromCode("UNKNOWN_ISSUER", CardIssuer.VISA))
        assertNull(CardIssuer.fromCodeOrNull("UNKNOWN_ISSUER"))

        for (entry in ElectronicPaymentType.entries) {
            assertEquals(entry, ElectronicPaymentType.fromCode(entry.dbCode))
            assertEquals(entry, ElectronicPaymentType.fromCodeOrNull(entry.dbCode))
        }
        assertEquals(ElectronicPaymentType.PAYPAL, ElectronicPaymentType.fromCode(null))
        assertEquals(ElectronicPaymentType.PAYPAL, ElectronicPaymentType.fromCode(" "))
        assertEquals(ElectronicPaymentType.PAYPAL, ElectronicPaymentType.fromCode("UNKNOWN_WALLET"))
        assertEquals(
            ElectronicPaymentType.BITCOIN,
            ElectronicPaymentType.fromCode("UNKNOWN_WALLET", ElectronicPaymentType.BITCOIN),
        )
        assertNull(ElectronicPaymentType.fromCodeOrNull("UNKNOWN_WALLET"))
    }

    @Test
    fun accountExtensions_resolveAndAssignCanonicalDbCodes() {
        val account = Account()
        assertEquals(AccountType.CASH.dbCode, account.type)
        assertEquals(AccountType.CASH, account.resolvedAccountType())

        account.assignAccountType(AccountType.CREDIT_CARD)
        account.assignCardIssuer(CardIssuer.MASTERCARD)
        assertEquals("CREDIT_CARD", account.type)
        assertEquals("MASTERCARD", account.cardIssuer)
        assertEquals(AccountType.CREDIT_CARD, account.resolvedAccountType())
        assertEquals(CardIssuer.MASTERCARD, account.resolvedCardIssuer())

        account.assignAccountType(AccountType.ELECTRONIC)
        account.assignElectronicPaymentType(ElectronicPaymentType.BITCOIN)
        assertEquals("ELECTRONIC", account.type)
        assertEquals("BITCOIN", account.cardIssuer)
        assertEquals(AccountType.ELECTRONIC, account.resolvedAccountType())
        assertEquals(ElectronicPaymentType.BITCOIN, account.resolvedElectronicPaymentType())
    }

    @Test
    fun resolveTypeLabel_fallsBackToDbCodeWhenContextReturnsNullBlankOrThrows() {
        val account = Account().apply {
            assignAccountType(AccountType.CREDIT_CARD)
        }
        val unstubbedContext: Context = mock()
        assertEquals("CREDIT_CARD", account.resolveTypeLabel(unstubbedContext))

        val blankContext: Context = mock {
            on { getString(any()) } doReturn "   "
        }
        assertEquals("CREDIT_CARD", account.resolveTypeLabel(blankContext))

        val missingResContext: Context = mock {
            on { getString(any()) } doThrow Resources.NotFoundException("missing")
        }
        assertEquals("CREDIT_CARD", account.resolveTypeLabel(missingResContext))

        assertEquals(appContext.getString(R.string.account_type_credit_card), account.resolveTypeLabel(appContext))
    }

    @Test
    fun toUiState_mapsCardElectronicLegacyPaypalAndNonSubtypeAccounts() {
        val bank = Account().apply {
            assignAccountType(AccountType.BANK)
        }.toUiState(appContext)
        assertEquals(AccountType.BANK, bank.accountType)
        assertEquals(AccountSubtypeUiState.None, bank.subtype)
        assertEquals(AccountType.BANK.iconId, bank.iconResId)
        assertEquals(appContext.getString(R.string.account_type_bank), bank.typeLabel)
        assertNull(bank.subtypeLabel)

        val card = Account().apply {
            assignAccountType(AccountType.CREDIT_CARD)
            assignCardIssuer(CardIssuer.VISA)
        }.toUiState(appContext)
        assertEquals(AccountType.CREDIT_CARD, card.accountType)
        assertEquals(AccountSubtypeUiState.Card(CardIssuer.VISA), card.subtype)
        assertEquals(CardIssuer.VISA.iconId, card.iconResId)
        assertEquals(appContext.getString(R.string.account_type_credit_card), card.typeLabel)
        assertEquals(appContext.getString(R.string.card_issuer_visa), card.subtypeLabel)

        val legacyPaypal = Account().apply {
            type = "PAYPAL"
            cardIssuer = "VISA"
        }.toUiState(appContext)
        assertEquals(AccountType.ELECTRONIC, legacyPaypal.accountType)
        assertEquals(AccountSubtypeUiState.Electronic(ElectronicPaymentType.PAYPAL), legacyPaypal.subtype)
        assertEquals(ElectronicPaymentType.PAYPAL.iconId, legacyPaypal.iconResId)
        assertEquals(appContext.getString(R.string.account_type_electronic), legacyPaypal.typeLabel)
        assertEquals(appContext.getString(R.string.electronic_type_paypal), legacyPaypal.subtypeLabel)
        assertTrue(warnings.isEmpty())

        val corrupted = Account().apply {
            type = "NO_SUCH_TYPE"
            cardIssuer = "NO_SUCH_ISSUER"
        }.toUiState(appContext)
        assertEquals(AccountType.CASH, corrupted.accountType)
        assertEquals(AccountSubtypeUiState.None, corrupted.subtype)
        assertEquals(AccountType.CASH.iconId, corrupted.iconResId)
        assertNull(corrupted.subtypeLabel)
    }

    private companion object {
        private const val WARN_PRIORITY = 5
    }
}
