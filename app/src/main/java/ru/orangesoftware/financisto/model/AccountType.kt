// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.model

import ru.orangesoftware.financisto.R
import ru.orangesoftware.financisto.utils.EntityEnum
import ru.orangesoftware.financisto.utils.PersistableEnum
import ru.orangesoftware.financisto.utils.PersistableEnums

enum class AccountType(
    override val titleId: Int,
    override val iconId: Int,
    val hasIssuer: Boolean,
    val hasNumber: Boolean,
    val isCard: Boolean,
    val isCreditCard: Boolean,
    val isElectronic: Boolean,
    override val dbCode: String,
    override val legacyCodes: Set<String> = emptySet(),
) : EntityEnum, PersistableEnum {

    CASH(
        titleId = R.string.account_type_cash,
        iconId = R.drawable.account_type_cash,
        hasIssuer = false,
        hasNumber = false,
        isCard = false,
        isCreditCard = false,
        isElectronic = false,
        dbCode = "CASH",
    ),
    BANK(
        titleId = R.string.account_type_bank,
        iconId = R.drawable.account_type_bank,
        hasIssuer = true,
        hasNumber = false,
        isCard = false,
        isCreditCard = false,
        isElectronic = false,
        dbCode = "BANK",
    ),
    DEBIT_CARD(
        titleId = R.string.account_type_debit_card,
        iconId = R.drawable.account_type_card,
        hasIssuer = true,
        hasNumber = true,
        isCard = true,
        isCreditCard = false,
        isElectronic = false,
        dbCode = "DEBIT_CARD",
    ),
    CREDIT_CARD(
        titleId = R.string.account_type_credit_card,
        iconId = R.drawable.account_type_card,
        hasIssuer = true,
        hasNumber = true,
        isCard = true,
        isCreditCard = true,
        isElectronic = false,
        dbCode = "CREDIT_CARD",
    ),
    ELECTRONIC(
        titleId = R.string.account_type_electronic,
        iconId = R.drawable.account_type_electronic,
        hasIssuer = false,
        hasNumber = false,
        isCard = false,
        isCreditCard = false,
        isElectronic = true,
        dbCode = "ELECTRONIC",
        legacyCodes = setOf("PAYPAL"),
    ),
    ASSET(
        titleId = R.string.account_type_asset,
        iconId = R.drawable.account_type_asset,
        hasIssuer = false,
        hasNumber = false,
        isCard = false,
        isCreditCard = false,
        isElectronic = false,
        dbCode = "ASSET",
    ),
    LIABILITY(
        titleId = R.string.account_type_liability,
        iconId = R.drawable.account_type_liability,
        hasIssuer = false,
        hasNumber = false,
        isCard = false,
        isCreditCard = false,
        isElectronic = false,
        dbCode = "LIABILITY",
    ),
    OTHER(
        titleId = R.string.account_type_other,
        iconId = R.drawable.account_type_other,
        hasIssuer = false,
        hasNumber = false,
        isCard = false,
        isCreditCard = false,
        isElectronic = false,
        dbCode = "OTHER",
    );

    companion object {
        @JvmStatic
        fun fromCodeOrNull(raw: String?): AccountType? =
            PersistableEnums.fromCodeOrNull(entries.toTypedArray(), raw)

        @JvmStatic
        @JvmOverloads
        fun fromCode(
            raw: String?,
            default: AccountType = CASH,
        ): AccountType =
            PersistableEnums.fromCode(entries.toTypedArray(), raw, default, "AccountType")
    }
}
