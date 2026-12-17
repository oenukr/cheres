// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.activity

import android.database.Cursor
import android.os.Bundle
import android.widget.ListAdapter
import androidx.core.view.isVisible
import io.github.oenukr.cheres.adapter.TransactionsListAdapter
import io.github.oenukr.cheres.blotter.BlotterTotalCalculationTask
import io.github.oenukr.cheres.blotter.TotalCalculationTask

class SplitsBlotterActivity : BlotterActivity() {

    override fun internalOnCreate(savedInstanceState: Bundle?) {
        super.internalOnCreate(savedInstanceState)
        bFilter?.isVisible = false
    }

    override fun createCursor(): Cursor? = db.getBlotterForAccountWithSplits(blotterFilter)

    override fun createAdapter(cursor: Cursor?): ListAdapter? =
        TransactionsListAdapter(this, db, cursor)

    override fun createTotalCalculationTask(): TotalCalculationTask =
        BlotterTotalCalculationTask(this, db, blotterFilter, totalText)
}
