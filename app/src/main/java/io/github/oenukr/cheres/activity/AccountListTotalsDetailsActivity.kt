// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.activity

import io.github.oenukr.cheres.R
import io.github.oenukr.cheres.model.Total

class AccountListTotalsDetailsActivity : AbstractTotalsDetailsActivity(
    R.string.account_total_in_currency,
) {

    override fun getTotalInHomeCurrency(): Total = db.getAccountsTotalInHomeCurrency()

    override fun getTotals(): Array<Total> = db.getAccountsTotal()
}
