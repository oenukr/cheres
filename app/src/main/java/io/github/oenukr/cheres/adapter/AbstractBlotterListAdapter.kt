// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.adapter

import android.content.Context
import android.database.Cursor
import android.graphics.drawable.Drawable
import androidx.core.content.ContextCompat
import io.github.oenukr.cheres.R
import io.github.oenukr.cheres.db.DatabaseAdapter

abstract class AbstractBlotterListAdapter(
    db: DatabaseAdapter,
    context: Context,
    c: Cursor,
) : AbstractGenericListAdapter(db, context, c) {

    protected val transferColor: Int = ContextCompat.getColor(context, R.color.transfer_color)
    protected val futureColor: Int = ContextCompat.getColor(context, R.color.future_color)
    protected val icBlotterIncome: Drawable? = ContextCompat.getDrawable(context, R.drawable.ic_blotter_income)
    protected val icBlotterExpense: Drawable? = ContextCompat.getDrawable(context, R.drawable.ic_blotter_expense)
    protected val icBlotterTransfer: Drawable? = ContextCompat.getDrawable(context, R.drawable.ic_blotter_transfer)

    abstract override fun bindView(v: GenericViewHolder?, context: Context?, cursor: Cursor?)
	
    protected fun setIcon(v: GenericViewHolder, amount: Long, transfer: Boolean) {
        // do nothing
    }
}
