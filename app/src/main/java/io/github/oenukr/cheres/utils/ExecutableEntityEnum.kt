// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.utils

interface ExecutableEntityEnum<V> : EntityEnum {
    fun execute(value: V)
}
