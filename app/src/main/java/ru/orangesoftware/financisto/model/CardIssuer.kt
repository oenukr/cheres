// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.model

import ru.orangesoftware.financisto.R
import ru.orangesoftware.financisto.utils.EntityEnum
import ru.orangesoftware.financisto.utils.PersistableEnum
import ru.orangesoftware.financisto.utils.PersistableEnums

enum class CardIssuer(
    override val titleId: Int,
    override val iconId: Int,
    override val dbCode: String,
) : EntityEnum, PersistableEnum {
    DEFAULT(R.string.card_issuer_default, R.drawable.account_type_card_default, "DEFAULT"),
    VISA(R.string.card_issuer_visa, R.drawable.account_type_card_visa, "VISA"),
    VISA_ELECTRON(R.string.card_issuer_electron, R.drawable.account_type_card_visa_electron, "VISA_ELECTRON"),
    MASTERCARD(R.string.card_issuer_mastercard, R.drawable.account_type_card_mastercard, "MASTERCARD"),
    MAESTRO(R.string.card_issuer_maestro, R.drawable.account_type_card_maestro, "MAESTRO"),
    CIRRUS(R.string.card_issuer_cirrus, R.drawable.account_type_card_cirrus, "CIRRUS"),
    AMEX(R.string.card_issuer_amex, R.drawable.account_type_card_amex, "AMEX"),
    JCB(R.string.card_issuer_jcb, R.drawable.account_type_card_jcb, "JCB"),
    DINERS(R.string.card_issuer_diners, R.drawable.account_type_card_diners, "DINERS"),
    DISCOVER(R.string.card_issuer_discover, R.drawable.account_type_card_discover, "DISCOVER"),
    MIR(R.string.card_issuer_mir, R.drawable.account_type_card_mir, "MIR"),
    NETS(R.string.card_issuer_nets, R.drawable.account_type_card_nets, "NETS"),
    UNIONPAY(R.string.card_issuer_unionpay, R.drawable.account_type_card_unionpay, "UNIONPAY");

    companion object {
        @JvmStatic
        fun fromCodeOrNull(raw: String?): CardIssuer? =
            PersistableEnums.fromCodeOrNull(entries.toTypedArray(), raw)

        @JvmStatic
        @JvmOverloads
        fun fromCode(
            raw: String?,
            default: CardIssuer = DEFAULT,
        ): CardIssuer =
            PersistableEnums.fromCode(entries.toTypedArray(), raw, default, "CardIssuer")
    }
}
