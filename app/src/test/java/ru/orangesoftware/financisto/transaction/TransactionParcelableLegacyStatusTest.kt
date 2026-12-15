// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.transaction

import android.content.Intent
import android.os.BadParcelableException
import android.os.Parcel
import android.os.Parcelable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import ru.orangesoftware.financisto.transaction.model.TransactionDraft
import ru.orangesoftware.financisto.transaction.model.TransactionIds
import ru.orangesoftware.financisto.transaction.model.TransactionLaunchArgs
import ru.orangesoftware.financisto.transaction.model.TransactionMode
import ru.orangesoftware.financisto.transaction.model.TransactionStatusOption
import ru.orangesoftware.financisto.transaction.mvi.TransactionFormState

@RunWith(RobolectricTestRunner::class)
@Suppress("DEPRECATION")
class TransactionParcelableLegacyStatusTest {

    @Test
    fun transactionDraftAndFormState_roundTripThroughParcel() {
        val draft = TransactionDraft(
            draftId = "draft-1",
            mode = TransactionMode.EXPENSE,
            amountMinor = 2500L,
            fromAccountId = 1L,
            dateTimeMillis = 1_700_000_000_000L,
            status = TransactionStatusOption.RECONCILED,
            note = "parcel round trip",
        )
        val aiDraft = TransactionLaunchArgs.AiDraft(draft)
        val formState = TransactionFormState(
            fromAccountId = 1L,
            status = TransactionStatusOption.PENDING,
            note = "form parcel round trip",
        )

        val parcel = Parcel.obtain()
        try {
            parcel.writeParcelable(aiDraft, 0)
            parcel.writeParcelable(formState, 0)
            parcel.setDataPosition(0)

            val restoredArgs = requireNotNull(
                parcel.readParcelable<TransactionLaunchArgs>(TransactionLaunchArgs::class.java.classLoader)
                    as? TransactionLaunchArgs.AiDraft,
            )
            val restoredForm = requireNotNull(
                parcel.readParcelable<TransactionFormState>(TransactionFormState::class.java.classLoader),
            )

            assertEquals(TransactionStatusOption.RECONCILED, restoredArgs.draft.status)
            assertEquals(TransactionStatusOption.PENDING, restoredForm.status)
        } finally {
            parcel.recycle()
        }
    }

    @Test
    fun unparcelingLegacyAndUnknownStatusStrings_mapsWithoutThrowing() {
        val draftCreator = creatorOf(TransactionDraft::class.java)
        val aiDraftCreator = creatorOf(TransactionLaunchArgs.AiDraft::class.java)
        val formCreator = creatorOf(TransactionFormState::class.java)

        val legacyCases = listOf(
            "RS" to TransactionStatusOption.RESTORED,
            "PN" to TransactionStatusOption.PENDING,
            "UR" to TransactionStatusOption.UNRECONCILED,
            "CL" to TransactionStatusOption.CLEARED,
            "RC" to TransactionStatusOption.RECONCILED,
            "UNKNOWN" to TransactionStatusOption.UNRECONCILED,
        )

        legacyCases.forEach { (statusCode, expected) ->
            val draftParcel = Parcel.obtain()
            val aiDraftParcel = Parcel.obtain()
            val formParcel = Parcel.obtain()
            try {
                writeLegacyTransactionDraftParcel(draftParcel, statusCode)
                draftParcel.setDataPosition(0)
                assertEquals(expected, draftCreator.createFromParcel(draftParcel).status)

                writeLegacyTransactionDraftParcel(aiDraftParcel, statusCode)
                aiDraftParcel.setDataPosition(0)
                assertEquals(expected, aiDraftCreator.createFromParcel(aiDraftParcel).draft.status)

                writeLegacyTransactionFormStateParcel(formParcel, statusCode)
                formParcel.setDataPosition(0)
                assertEquals(expected, formCreator.createFromParcel(formParcel).status)
            } finally {
                draftParcel.recycle()
                aiDraftParcel.recycle()
                formParcel.recycle()
            }
        }
    }

    @Test
    fun resolveLaunchArgs_ignoresBadParcelableExtra() {
        val intent = Intent().apply {
            putExtra(TransactionEntryRouter.EXTRA_LAUNCH_ARGS, ThrowingParcelable())
        }
        val resolved = TransactionEntryRouter.resolveLaunchArgs(intent)
        assertTrue(resolved is TransactionLaunchArgs.BlankNew)
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T : Parcelable> creatorOf(clazz: Class<T>): Parcelable.Creator<T> =
        clazz.getField("CREATOR").get(null) as Parcelable.Creator<T>

    private fun writeLegacyTransactionDraftParcel(parcel: Parcel, statusCode: String) {
        parcel.writeString("legacy-draft")
        parcel.writeString(TransactionMode.EXPENSE.name)
        parcel.writeInt(0) // amountMinor
        parcel.writeInt(0) // fromAccountId
        parcel.writeInt(0) // toAccountId
        parcel.writeInt(0) // originalCurrencyId
        parcel.writeInt(0) // originalAmountMinor
        parcel.writeInt(0) // toAmountMinor
        parcel.writeInt(0) // categoryId
        parcel.writeInt(0) // payeeId
        parcel.writeString(null) // pendingPayeeName
        parcel.writeLong(0L) // projectId
        parcel.writeLong(0L) // locationId
        parcel.writeLong(1_700_000_000_000L) // dateTimeMillis
        parcel.writeString(statusCode)
        parcel.writeString("legacy note")
        parcel.writeInt(0) // isCCardPayment
        parcel.writeString(null) // stagedReceiptFileName
        parcel.writeInt(0) // splits.size
        parcel.writeInt(0) // receiptAttachFailed
    }

    private fun writeLegacyTransactionFormStateParcel(parcel: Parcel, statusCode: String) {
        parcel.writeLong(TransactionIds.UNSAVED_TRANSACTION_ID)
        parcel.writeString(null) // aiDraftId
        parcel.writeString(TransactionMode.EXPENSE.name)
        parcel.writeLong(0L) // dateTimeMillis
        parcel.writeString(statusCode)
        parcel.writeLong(0L) // fromAccountId
        parcel.writeLong(0L) // toAccountId
        parcel.writeInt(0) // originalCurrencyId
        parcel.writeString("0") // primaryAmountInput
        parcel.writeLong(0L) // primaryAmountMinor
        parcel.writeString("0") // secondaryAmountInput
        parcel.writeLong(0L) // secondaryAmountMinor
        parcel.writeString("") // exchangeRateInput
        parcel.writeDouble(0.0) // exchangeRate
        parcel.writeLong(TransactionIds.NO_PAYEE_ID)
        parcel.writeString(null) // pendingPayeeName
        parcel.writeString("") // payeeQuery
        parcel.writeLong(TransactionIds.NO_CATEGORY_ID)
        parcel.writeInt(0) // isSplitMode
        parcel.writeInt(0) // splits.size
        parcel.writeLong(-1L) // nextSplitLocalId
        parcel.writeLong(TransactionIds.CURRENT_LOCATION_ID)
        parcel.writeString("") // locationQuery
        parcel.writeString("") // note
        parcel.writeLong(TransactionIds.NO_PROJECT_ID)
        parcel.writeString(null) // pendingProjectName
        parcel.writeString(null) // attachedPictureFileName
        parcel.writeString(null) // initialPersistedPictureFileName
        parcel.writeStringList(emptyList()) // newlyStagedPictureFiles
        parcel.writeInt(0) // isCCardPayment
        parcel.writeInt(1) // isFromNewBlankLaunch
        parcel.writeInt(0) // isDuplicateDraftConfirmed
    }

    private class ThrowingParcelable : Parcelable {
        override fun describeContents(): Int = 0
        override fun writeToParcel(dest: Parcel, flags: Int) {
            dest.writeInt(1)
        }

        companion object {
            @JvmField
            val CREATOR: Parcelable.Creator<ThrowingParcelable> =
                object : Parcelable.Creator<ThrowingParcelable> {
                    override fun createFromParcel(source: Parcel): ThrowingParcelable =
                        throw BadParcelableException("broken parcel")

                    override fun newArray(size: Int): Array<ThrowingParcelable?> = arrayOfNulls(size)
                }
        }
    }
}
