// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.utils

import io.github.oenukr.cheres.model.Total
import io.github.oenukr.cheres.model.TransactionInfo

class TransactionList(
    val transactions: List<TransactionInfo>,
    val totals: Array<Total>,
)
