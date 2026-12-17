// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.adapter.async

interface ItemSource<T> {
    fun clazz(): Class<T>
    fun getCount(): Int
    fun getItem(position: Int): T?
    fun close()
    fun setConstraint(constraint: CharSequence?)
}
