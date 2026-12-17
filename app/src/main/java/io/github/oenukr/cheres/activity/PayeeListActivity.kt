// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.activity

import io.github.oenukr.cheres.R
import io.github.oenukr.cheres.blotter.BlotterFilter
import io.github.oenukr.cheres.filter.Criteria
import io.github.oenukr.cheres.model.Payee

class PayeeListActivity : MyEntityListActivity<Payee>(
    Payee::class.java,
    R.string.no_payees,
) {

    override fun getEditActivityClass(): Class<PayeeActivity> = PayeeActivity::class.java

    override fun createBlotterCriteria(p: Payee): Criteria =
        Criteria.eq(BlotterFilter.PAYEE_ID, p.id.toString())
}
