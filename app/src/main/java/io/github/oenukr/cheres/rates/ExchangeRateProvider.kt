// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.rates

import io.github.oenukr.cheres.model.Currency

interface ExchangeRateProvider {
    fun getRate(fromCurrency: Currency, toCurrency: Currency): ExchangeRate
    fun getRate(fromCurrency: Currency, toCurrency: Currency, atTime: Long): ExchangeRate
    fun getRates(currencies: List<Currency>): List<ExchangeRate>
}
