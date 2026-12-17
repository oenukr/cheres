// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.activity

import android.content.Context
import android.widget.ImageButton
import androidx.core.content.ContextCompat
import io.github.oenukr.cheres.R
import io.github.oenukr.cheres.filter.WhereFilter

object FilterState {
    @JvmStatic
    fun updateFilterColor(context: Context, filter: WhereFilter, button: ImageButton) {
        val color = if (filter.isEmpty) {
            ContextCompat.getColor(context, R.color.bottom_bar_tint)
        } else {
            ContextCompat.getColor(context, R.color.holo_blue_dark)
        }
        button.setColorFilter(color)
    }
}
