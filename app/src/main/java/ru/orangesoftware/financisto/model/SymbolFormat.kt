// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.model

import ru.orangesoftware.financisto.utils.PersistableEnum
import ru.orangesoftware.financisto.utils.PersistableEnums

enum class SymbolFormat(
    override val dbCode: String,
) : PersistableEnum {

    RS("RS") {
        override fun appendSymbol(sb: StringBuilder, symbol: String) {
            sb.append(" ").append(symbol)
        }
    },
    R("R") {
        override fun appendSymbol(sb: StringBuilder, symbol: String) {
            sb.append(symbol)
        }
    },
    LS("LS") {
        override fun appendSymbol(sb: StringBuilder, symbol: String) {
            val offset = getInsertIndex(sb)
            sb.insert(offset, " ").insert(offset, symbol)
        }
    },
    L("L") {
        override fun appendSymbol(sb: StringBuilder, symbol: String) {
            sb.insert(getInsertIndex(sb), symbol)
        }
    };

    companion object {
        @JvmStatic
        fun fromCodeOrNull(raw: String?): SymbolFormat? =
            PersistableEnums.fromCodeOrNull(entries.toTypedArray(), raw)

        @JvmStatic
        @JvmOverloads
        fun fromCode(
            raw: String?,
            default: SymbolFormat = RS,
        ): SymbolFormat =
            PersistableEnums.fromCode(entries.toTypedArray(), raw, default, "SymbolFormat")

        @JvmStatic
        private fun getInsertIndex(sb: StringBuilder): Int {
            if (sb.isNotEmpty()) {
                val c: Char = sb[0]
                return if (c == '+' || c == '-') 1 else 0
            }
            return 0
        }
    }

    abstract fun appendSymbol(sb: StringBuilder, symbol: String)
}
