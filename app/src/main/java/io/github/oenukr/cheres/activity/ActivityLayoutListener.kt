// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.activity

import android.view.View.OnClickListener
import io.github.oenukr.cheres.model.MultiChoiceItem

interface ActivityLayoutListener : OnClickListener {

    fun onSelectedPos(id: Int, selectedPos: Int)
    fun onSelectedId(id: Int, selectedId: Long)
    fun onSelected(id: Int, items: List<MultiChoiceItem>)
}
