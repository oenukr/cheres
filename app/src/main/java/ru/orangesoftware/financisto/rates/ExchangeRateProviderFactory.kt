// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.rates

import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import ru.orangesoftware.financisto.utils.PersistableEnum
import ru.orangesoftware.financisto.utils.PersistableEnums

@Suppress("EnumNaming")
enum class ExchangeRateProviderFactory(
    override val dbCode: String,
) : KoinComponent, PersistableEnum {

    webservicex("webservicex") {
        override fun createProvider(): ExchangeRateProvider {
            return get<WebserviceXConversionRateDownloader>()
        }
    },
    openexchangerates("openexchangerates") {
        override fun createProvider(): ExchangeRateProvider {
            return get<OpenExchangeRatesDownloader>()
        }
    },
    freeCurrency("freeCurrency") {
        override val legacyCodes: Set<String> = setOf("flowzr")

        override fun createProvider(): ExchangeRateProvider {
            return get<FreeCurrencyRateDownloader>()
        }
    };

    abstract fun createProvider(): ExchangeRateProvider

    companion object {
        @JvmStatic
        fun fromCodeOrNull(raw: String?): ExchangeRateProviderFactory? =
            PersistableEnums.fromCodeOrNull(entries.toTypedArray(), raw)

        @JvmStatic
        @JvmOverloads
        fun fromCode(
            raw: String?,
            default: ExchangeRateProviderFactory = freeCurrency,
        ): ExchangeRateProviderFactory =
            PersistableEnums.fromCode(
                entries.toTypedArray(),
                raw,
                default,
                "ExchangeRateProviderFactory",
            )
    }
}
