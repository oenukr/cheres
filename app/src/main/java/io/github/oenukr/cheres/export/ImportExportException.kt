// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.export

class ImportExportException @JvmOverloads constructor(
    val errorResId: Int,
    override val cause: Exception? = null,
    vararg val formatArgs: Any?
) : Exception()
