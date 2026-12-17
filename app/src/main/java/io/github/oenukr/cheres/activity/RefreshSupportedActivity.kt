// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.activity

interface RefreshSupportedActivity {
    fun recreateCursor()
    fun integrityCheck()
}
