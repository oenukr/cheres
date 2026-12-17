// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.db

import io.github.oenukr.cheres.model.Currency

data class UnableToCalculateRateException(
    val fromCurrency: Currency,
    val toCurrency: Currency,
    val datetime: Long,
) : Exception()
