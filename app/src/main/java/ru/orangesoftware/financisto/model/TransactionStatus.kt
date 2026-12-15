// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.model

import ru.orangesoftware.financisto.R
import ru.orangesoftware.financisto.utils.LocalizableEnum

enum class TransactionStatus(
    override val titleId: Int,
    val iconId: Int,
    val colorId: Int,
) : LocalizableEnum {
    RESTORED(
        R.string.transaction_status_restored,
        R.drawable.transaction_status_restored_2,
        R.color.restored_transaction_color
    ),
    PENDING(
        R.string.transaction_status_pending,
        R.drawable.transaction_status_pending_2,
        R.color.pending_transaction_color
    ),
    UNRECONCILED(
        R.string.transaction_status_unreconciled,
        R.drawable.transaction_status_unreconciled_2,
        R.color.unreconciled_transaction_color
    ),
    CLEARED(
        R.string.transaction_status_cleared,
        R.drawable.transaction_status_cleared_2,
        R.color.cleared_transaction_color
    ),
    RECONCILED(
        R.string.transaction_status_reconciled,
        R.drawable.transaction_status_reconciled_2,
        R.color.reconciled_transaction_color
    );

    companion object {
        @JvmStatic
        fun fromCodeOrNull(raw: String?): TransactionStatus? = when (raw?.trim()) {
            "RS", "RESTORED" -> RESTORED
            "PN", "PENDING" -> PENDING
            "UR", "UNRECONCILED" -> UNRECONCILED
            "CL", "CLEARED" -> CLEARED
            "RC", "RECONCILED" -> RECONCILED
            else -> null
        }

        @JvmStatic
        @JvmOverloads
        fun fromCode(
            raw: String?,
            default: TransactionStatus = UNRECONCILED,
        ): TransactionStatus = fromCodeOrNull(raw) ?: default
    }
}
