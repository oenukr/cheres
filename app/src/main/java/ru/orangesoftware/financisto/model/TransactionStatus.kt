// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.model

import ru.orangesoftware.financisto.R
import ru.orangesoftware.financisto.utils.LocalizableEnum
import ru.orangesoftware.financisto.utils.PersistableEnum
import ru.orangesoftware.financisto.utils.PersistableEnums

enum class TransactionStatus(
    override val titleId: Int,
    val iconId: Int,
    val colorId: Int,
    override val dbCode: String,
    override val legacyCodes: Set<String>,
) : LocalizableEnum, PersistableEnum {
    RESTORED(
        R.string.transaction_status_restored,
        R.drawable.transaction_status_restored_2,
        R.color.restored_transaction_color,
        dbCode = "RESTORED",
        legacyCodes = setOf("RS"),
    ),
    PENDING(
        R.string.transaction_status_pending,
        R.drawable.transaction_status_pending_2,
        R.color.pending_transaction_color,
        dbCode = "PENDING",
        legacyCodes = setOf("PN"),
    ),
    UNRECONCILED(
        R.string.transaction_status_unreconciled,
        R.drawable.transaction_status_unreconciled_2,
        R.color.unreconciled_transaction_color,
        dbCode = "UNRECONCILED",
        legacyCodes = setOf("UR"),
    ),
    CLEARED(
        R.string.transaction_status_cleared,
        R.drawable.transaction_status_cleared_2,
        R.color.cleared_transaction_color,
        dbCode = "CLEARED",
        legacyCodes = setOf("CL"),
    ),
    RECONCILED(
        R.string.transaction_status_reconciled,
        R.drawable.transaction_status_reconciled_2,
        R.color.reconciled_transaction_color,
        dbCode = "RECONCILED",
        legacyCodes = setOf("RC"),
    );

    companion object {
        @JvmStatic
        fun fromCodeOrNull(raw: String?): TransactionStatus? =
            PersistableEnums.fromCodeOrNull(entries.toTypedArray(), raw)

        @JvmStatic
        @JvmOverloads
        fun fromCode(
            raw: String?,
            default: TransactionStatus = UNRECONCILED,
        ): TransactionStatus =
            PersistableEnums.fromCode(entries.toTypedArray(), raw, default, "TransactionStatus")
    }
}
