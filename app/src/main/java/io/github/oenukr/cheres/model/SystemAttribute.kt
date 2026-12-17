// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.model

import io.github.oenukr.cheres.R
import io.github.oenukr.cheres.utils.LocalizableEnum

enum class SystemAttribute(
    val id: Long,
    override val titleId: Int,
) : LocalizableEnum {
	
    DELETE_AFTER_EXPIRED(-1, R.string.system_attribute_delete_after_expired);

    companion object {
        @JvmStatic
        private val idToAttribute = mutableMapOf<Long, SystemAttribute>()

        @JvmStatic
        fun forId(attributeId: Long): SystemAttribute? {
            return idToAttribute[attributeId]
        }

        init {
            SystemAttribute.entries.forEach {
                idToAttribute[it.id] = it
            }
        }
    }
}
