// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.utils

import android.content.Context
import io.github.oenukr.cheres.R
import io.github.oenukr.cheres.db.DatabaseAdapter
import io.github.oenukr.cheres.model.Account
import io.github.oenukr.cheres.utils.IntegrityCheck.Level
import io.github.oenukr.cheres.utils.IntegrityCheck.Result

class IntegrityCheckRunningBalance(private val db: DatabaseAdapter) : IntegrityCheck {

    override fun check(context: Context): Result = if (isRunningBalanceBroken()) {
        Result(
            Level.ERROR,
            context.getString(R.string.integrity_error)
        )
    } else {
        Result.OK
    }

    private fun isRunningBalanceBroken(): Boolean {
        val accounts: List<Account> = db.getAllAccountsList()
        accounts.forEach { account ->
            val totalFromAccount: Long = account.totalAmount
            val totalFromRunningBalance: Long = db.getLastRunningBalanceForAccount(account)
            if (totalFromAccount != totalFromRunningBalance) {
                return true
            }
        }
        return false
    }
}
