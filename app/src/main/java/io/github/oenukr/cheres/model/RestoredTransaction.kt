// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.model

import java.util.Date

data class RestoredTransaction(
    val transactionId: Long,
    val dateTime: Date,
)
