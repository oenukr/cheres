// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.model

import ru.orangesoftware.financisto.R
import ru.orangesoftware.financisto.utils.EntityEnum
import ru.orangesoftware.financisto.utils.PersistableEnum
import ru.orangesoftware.financisto.utils.PersistableEnums

enum class ElectronicPaymentType(
    override val titleId: Int,
    override val iconId: Int,
    override val dbCode: String,
) : EntityEnum, PersistableEnum {
    PAYPAL(R.string.electronic_type_paypal, R.drawable.electronic_type_paypal, "PAYPAL"),
    AMAZON(R.string.electronic_type_amazon, R.drawable.electronic_type_amazon, "AMAZON"),
    EBAY(R.string.electronic_type_ebay, R.drawable.electronic_type_ebay, "EBAY"),
    GOOGLE_WALLET(R.string.electronic_type_google_wallet, R.drawable.electronic_type_google_wallet, "GOOGLE_WALLET"),
    BITCOIN(R.string.electronic_type_bitcoin, R.drawable.electronic_type_bitcoin, "BITCOIN"),
    ALIPAY(R.string.electronic_type_alipay, R.drawable.electronic_type_alipay, "ALIPAY"),
    WEB_MONEY(R.string.electronic_type_web_money, R.drawable.electronic_type_webmoney, "WEB_MONEY"),
    YANDEX_MONEY(R.string.electronic_type_yandex_money, R.drawable.electronic_type_yandex_money, "YANDEX_MONEY");

    companion object {
        @JvmStatic
        fun fromCodeOrNull(raw: String?): ElectronicPaymentType? =
            PersistableEnums.fromCodeOrNull(entries.toTypedArray(), raw)

        @JvmStatic
        @JvmOverloads
        fun fromCode(
            raw: String?,
            default: ElectronicPaymentType = PAYPAL,
        ): ElectronicPaymentType =
            PersistableEnums.fromCode(entries.toTypedArray(), raw, default, "ElectronicPaymentType")
    }
}
