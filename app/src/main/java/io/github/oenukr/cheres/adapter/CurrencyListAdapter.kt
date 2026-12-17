// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.adapter

import android.content.Context
import android.database.Cursor
import io.github.oenukr.cheres.R
import io.github.oenukr.cheres.db.DatabaseAdapter
import io.github.oenukr.cheres.db.toCurrency
import io.github.oenukr.cheres.utils.Utils

class CurrencyListAdapter(
    db: DatabaseAdapter,
    context: Context,
    c: Cursor
) : AbstractGenericListAdapter(db, context, c) {
    override fun bindView(v: GenericViewHolder?, context: Context?, cursor: Cursor?) {
        val c = cursor?.toCurrency() ?: return
        v?.lineView?.text = c.title
        v?.numberView?.text = c.name
        v?.amountView?.text = Utils.amountToString(c, 100000)
        if (c.isDefault) {
            v?.iconView?.setImageResource(R.drawable.ic_home_currency)
        } else {
            v?.iconView?.setImageDrawable(null)
        }
    }
}
