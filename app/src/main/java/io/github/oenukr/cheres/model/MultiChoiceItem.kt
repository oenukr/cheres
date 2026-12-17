// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.model

interface MultiChoiceItem {
    fun getId(): Long
    fun getTitle(): String
    fun isChecked(): Boolean
    fun setChecked(checked: Boolean)
}
