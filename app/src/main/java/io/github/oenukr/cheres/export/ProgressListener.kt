// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.export

fun interface ProgressListener {
    fun onProgress(percentage: Int)
}
