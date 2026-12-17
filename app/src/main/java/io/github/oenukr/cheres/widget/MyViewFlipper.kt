// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.widget

import android.content.Context
import android.util.AttributeSet
import android.widget.ViewFlipper
import io.github.oenukr.cheres.app.DependenciesHolder
import io.github.oenukr.cheres.utils.Logger

class MyViewFlipper @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet,
    defStyleAttr: Int = 0,
) : ViewFlipper(context, attrs) {

    private val logger: Logger = DependenciesHolder().logger

    override fun onDetachedFromWindow() {
        try {
            super.onDetachedFromWindow()
        } catch (e: IllegalArgumentException) {
            logger.w("Android project issue 6191 workaround.")
        } finally {
            super.stopFlipping()
        }
    }
}
