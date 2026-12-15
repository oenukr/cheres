// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.utils

import ru.orangesoftware.financisto.model.SymbolFormat
import ru.orangesoftware.financisto.model.TransactionStatus
import timber.log.Timber

interface PersistableEnum {
    val dbCode: String
    val legacyCodes: Set<String>
        get() = emptySet()
}

object PersistableEnums {

    @JvmStatic
    @Suppress("UNCHECKED_CAST")
    fun <E> fromCodeOrNull(
        entries: Array<E>,
        raw: String?,
    ): E? where E : Enum<E>, E : PersistableEnum =
        findByCode(entries, raw) as E?

    @JvmStatic
    @JvmOverloads
    @Suppress("UNCHECKED_CAST")
    fun <E> fromCode(
        entries: Array<E>,
        raw: String?,
        defaultValue: E,
        typeName: String = defaultValue.declaringJavaClass.simpleName,
    ): E where E : Enum<E>, E : PersistableEnum =
        resolveOrDefault(entries, raw, defaultValue, typeName) as E

    @JvmStatic
    fun <E> fromCode(
        enumClass: Class<E>,
        raw: String?,
        defaultValue: E,
    ): E where E : Enum<E>, E : PersistableEnum {
        val constants = enumClass.enumConstants
        require(!constants.isNullOrEmpty()) {
            "${enumClass.name} has no enum constants"
        }
        return fromCode(constants, raw, defaultValue, enumClass.simpleName)
    }

    @JvmStatic
    fun encodeOrbEnum(value: Any): String {
        require(value is PersistableEnum) {
            "ORB enum ${value.javaClass.name} must implement PersistableEnum"
        }
        return value.dbCode
    }

    @JvmStatic
    fun decodeOrbEnum(enumType: Class<*>, raw: String?): Any? {
        require(enumType.isEnum && PersistableEnum::class.java.isAssignableFrom(enumType)) {
            "ORB enum ${enumType.name} must be an enum implementing PersistableEnum"
        }
        if (raw == null) {
            return null
        }
        val constants = enumType.enumConstants
        require(!constants.isNullOrEmpty()) {
            "ORB enum ${enumType.name} has no enum constants"
        }
        val defaultValue = when (enumType) {
            TransactionStatus::class.java -> TransactionStatus.UNRECONCILED
            SymbolFormat::class.java -> SymbolFormat.RS
            else -> constants[0]
        } as PersistableEnum
        return resolveOrDefault(constants, raw, defaultValue, enumType.simpleName)
    }

    private fun findByCode(entries: Array<*>, raw: String?): PersistableEnum? {
        val normalized = raw?.trim()
        if (normalized.isNullOrEmpty()) {
            return null
        }
        return entries
            .asSequence()
            .filterIsInstance<PersistableEnum>()
            .firstOrNull { entry ->
                entry.dbCode == normalized || normalized in entry.legacyCodes
            }
    }

    private fun resolveOrDefault(
        entries: Array<*>,
        raw: String?,
        defaultValue: PersistableEnum,
        typeName: String,
    ): PersistableEnum {
        if (raw.isNullOrBlank()) {
            return defaultValue
        }
        return findByCode(entries, raw) ?: defaultValue.also {
            Timber.w(
                "Unrecognized persisted %s code '%s'; falling back to '%s'",
                typeName,
                raw,
                defaultValue.dbCode,
            )
        }
    }
}
