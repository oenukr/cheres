// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.utils

import android.content.ContentValues
import android.database.MatrixCursor
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import ru.orangesoftware.financisto.model.SymbolFormat
import ru.orangesoftware.financisto.model.TransactionStatus
import ru.orangesoftware.orb.FieldType
import timber.log.Timber

@RunWith(RobolectricTestRunner::class)
class PersistableEnumTest {

    private enum class SamplePersistableEnum(
        override val dbCode: String,
        override val legacyCodes: Set<String> = emptySet(),
    ) : PersistableEnum {
        ALPHA("ALPHA_CODE", setOf("A_OLD")),
        BETA("BETA_CODE", setOf("B_OLD")),
    }

    private enum class NonPersistableEnum {
        FIRST,
        SECOND,
    }

    private val warnings = mutableListOf<String>()

    private val recordingTree = object : Timber.Tree() {
        override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
            if (priority == WARN_PRIORITY) {
                warnings += message
            }
        }
    }

    private companion object {
        private const val WARN_PRIORITY = 5
    }

    @Before
    fun setUp() {
        warnings.clear()
        Timber.plant(recordingTree)
    }

    @After
    fun tearDown() {
        Timber.uproot(recordingTree)
    }

    @Test
    fun fromCodeOrNull_matchesCanonicalLegacyAndTrimmedCodes() {
        val entries = SamplePersistableEnum.entries.toTypedArray()

        assertEquals(SamplePersistableEnum.ALPHA, PersistableEnums.fromCodeOrNull(entries, "ALPHA_CODE"))
        assertEquals(SamplePersistableEnum.BETA, PersistableEnums.fromCodeOrNull(entries, "B_OLD"))
        assertEquals(SamplePersistableEnum.ALPHA, PersistableEnums.fromCodeOrNull(entries, " \tA_OLD\n "))

        assertNull(PersistableEnums.fromCodeOrNull(entries, null))
        assertNull(PersistableEnums.fromCodeOrNull(entries, ""))
        assertNull(PersistableEnums.fromCodeOrNull(entries, "   "))
        assertNull(PersistableEnums.fromCodeOrNull(entries, "ALPHA"))
        assertTrue(warnings.isEmpty())
    }

    @Test
    fun fromCode_returnsSilentlyOnNullOrBlankAndLogsWarningOnUnknown() {
        val entries = SamplePersistableEnum.entries.toTypedArray()

        assertEquals(SamplePersistableEnum.BETA, PersistableEnums.fromCode(entries, null, SamplePersistableEnum.BETA))
        assertEquals(SamplePersistableEnum.BETA, PersistableEnums.fromCode(entries, "", SamplePersistableEnum.BETA))
        assertEquals(SamplePersistableEnum.BETA, PersistableEnums.fromCode(entries, "   ", SamplePersistableEnum.BETA))
        assertTrue(warnings.isEmpty())

        val fallback = PersistableEnums.fromCode(entries, "BAD_VALUE", SamplePersistableEnum.BETA)
        assertEquals(SamplePersistableEnum.BETA, fallback)
        assertEquals(
            listOf("Unrecognized persisted SamplePersistableEnum code 'BAD_VALUE'; falling back to 'BETA_CODE'"),
            warnings,
        )
    }

    @Test
    fun fromCode_withClass_resolvesAndLogsClassSimpleName() {
        assertEquals(
            SymbolFormat.LS,
            PersistableEnums.fromCode(SymbolFormat::class.java, " LS ", SymbolFormat.RS),
        )
        assertEquals(
            SymbolFormat.RS,
            PersistableEnums.fromCode(SymbolFormat::class.java, "   ", SymbolFormat.RS),
        )
        assertTrue(warnings.isEmpty())

        assertEquals(
            SymbolFormat.R,
            PersistableEnums.fromCode(SymbolFormat::class.java, "UNKNOWN", SymbolFormat.R),
        )
        assertEquals(
            listOf("Unrecognized persisted SymbolFormat code 'UNKNOWN'; falling back to 'R'"),
            warnings,
        )
    }

    @Test
    fun symbolFormat_fromCodeAndFromCodeOrNull_behaveAsExpected() {
        SymbolFormat.entries.forEach { format ->
            assertEquals(format, SymbolFormat.fromCodeOrNull(format.dbCode))
            assertEquals(format, SymbolFormat.fromCode(" ${format.dbCode} "))
        }
        assertNull(SymbolFormat.fromCodeOrNull(null))
        assertNull(SymbolFormat.fromCodeOrNull(""))
        assertNull(SymbolFormat.fromCodeOrNull("   "))
        assertNull(SymbolFormat.fromCodeOrNull("rs"))

        assertEquals(SymbolFormat.RS, SymbolFormat.fromCode(null))
        assertEquals(SymbolFormat.RS, SymbolFormat.fromCode("   "))
        assertTrue(warnings.isEmpty())

        assertEquals(SymbolFormat.L, SymbolFormat.fromCode("INVALID", SymbolFormat.L))
        assertEquals(
            listOf("Unrecognized persisted SymbolFormat code 'INVALID'; falling back to 'L'"),
            warnings,
        )
    }

    @Test
    fun enumUtilsSelectEnum_delegatesPersistableEnumsAndPreservesLegacyEnumBehavior() {
        assertEquals(
            TransactionStatus.CLEARED,
            EnumUtils.selectEnum(TransactionStatus::class.java, " CL ", TransactionStatus.PENDING),
        )
        assertEquals(
            TransactionStatus.PENDING,
            EnumUtils.selectEnum(TransactionStatus::class.java, null, TransactionStatus.PENDING),
        )
        assertEquals(
            TransactionStatus.PENDING,
            EnumUtils.selectEnum(TransactionStatus::class.java, "   ", TransactionStatus.PENDING),
        )
        assertTrue(warnings.isEmpty())

        assertEquals(
            TransactionStatus.PENDING,
            EnumUtils.selectEnum(TransactionStatus::class.java, "BOGUS", TransactionStatus.PENDING),
        )
        assertEquals(
            listOf("Unrecognized persisted TransactionStatus code 'BOGUS'; falling back to 'PENDING'"),
            warnings,
        )

        warnings.clear()
        assertEquals(
            NonPersistableEnum.SECOND,
            EnumUtils.selectEnum(NonPersistableEnum::class.java, "SECOND", NonPersistableEnum.FIRST),
        )
        assertEquals(
            NonPersistableEnum.FIRST,
            EnumUtils.selectEnum(NonPersistableEnum::class.java, "BOGUS", NonPersistableEnum.FIRST),
        )
        assertTrue(warnings.isEmpty())
    }

    @Test
    fun encodeAndDecodeOrbEnum_enforceContractAndDefaults() {
        assertEquals("RECONCILED", PersistableEnums.encodeOrbEnum(TransactionStatus.RECONCILED))
        assertEquals("LS", PersistableEnums.encodeOrbEnum(SymbolFormat.LS))
        assertEquals("ALPHA_CODE", PersistableEnums.encodeOrbEnum(SamplePersistableEnum.ALPHA))

        assertThrows(IllegalArgumentException::class.java) {
            PersistableEnums.encodeOrbEnum(NonPersistableEnum.FIRST)
        }
        assertThrows(IllegalArgumentException::class.java) {
            PersistableEnums.decodeOrbEnum(NonPersistableEnum::class.java, "FIRST")
        }
        assertThrows(IllegalArgumentException::class.java) {
            PersistableEnums.decodeOrbEnum(NonPersistableEnum::class.java, null)
        }

        assertNull(PersistableEnums.decodeOrbEnum(TransactionStatus::class.java, null))
        assertEquals(TransactionStatus.UNRECONCILED, PersistableEnums.decodeOrbEnum(TransactionStatus::class.java, ""))
        assertEquals(
            TransactionStatus.UNRECONCILED,
            PersistableEnums.decodeOrbEnum(TransactionStatus::class.java, "  ")
        )
        assertEquals(SymbolFormat.RS, PersistableEnums.decodeOrbEnum(SymbolFormat::class.java, "  "))
        assertEquals(SamplePersistableEnum.ALPHA, PersistableEnums.decodeOrbEnum(SamplePersistableEnum::class.java, ""))
        assertTrue(warnings.isEmpty())

        assertEquals(
            TransactionStatus.CLEARED,
            PersistableEnums.decodeOrbEnum(TransactionStatus::class.java, " CL "),
        )
        assertEquals(
            TransactionStatus.UNRECONCILED,
            PersistableEnums.decodeOrbEnum(TransactionStatus::class.java, "NOPE"),
        )
        assertEquals(
            SymbolFormat.RS,
            PersistableEnums.decodeOrbEnum(SymbolFormat::class.java, "NOPE"),
        )
        assertEquals(
            SamplePersistableEnum.ALPHA,
            PersistableEnums.decodeOrbEnum(SamplePersistableEnum::class.java, "NOPE"),
        )
        assertEquals(
            listOf(
                "Unrecognized persisted TransactionStatus code 'NOPE'; falling back to 'UNRECONCILED'",
                "Unrecognized persisted SymbolFormat code 'NOPE'; falling back to 'RS'",
                "Unrecognized persisted SamplePersistableEnum code 'NOPE'; falling back to 'ALPHA_CODE'",
            ),
            warnings,
        )
    }

    @Test
    @Suppress("UNCHECKED_CAST")
    fun fieldTypeEnum_roundTripsPersistableEnumsAndRejectsNonPersistableEnums() {
        val statusFieldType = FieldType.ENUM(TransactionStatus::class.java as Class<Enum<*>>)
        val symbolFieldType = FieldType.ENUM(SymbolFormat::class.java as Class<Enum<*>>)
        val nonPersistableFieldType = FieldType.ENUM(NonPersistableEnum::class.java as Class<Enum<*>>)

        val values = ContentValues()
        statusFieldType.setValue(values, "status", TransactionStatus.RECONCILED)
        assertEquals("RECONCILED", values.getAsString("status"))
        statusFieldType.setValue(values, "nullable_status", null)
        assertTrue(values.containsKey("nullable_status"))
        assertNull(values.get("nullable_status"))

        symbolFieldType.setValue(values, "symbol_format", SymbolFormat.LS)
        assertEquals("LS", values.getAsString("symbol_format"))

        assertThrows(IllegalArgumentException::class.java) {
            nonPersistableFieldType.setValue(values, "bad", NonPersistableEnum.FIRST)
        }

        val cursor = MatrixCursor(
            arrayOf(
                "status_canonical",
                "status_legacy",
                "status_null",
                "status_blank",
                "status_bad",
                "sym_ok",
                "sym_bad",
                "non_persistable"
            ),
        )
        cursor.addRow(arrayOf<Any?>("RECONCILED", "PN", null, "   ", "WEIRD", "L", "BAD_SYM", "FIRST"))
        assertTrue(cursor.moveToFirst())

        assertEquals(TransactionStatus.RECONCILED, statusFieldType.getValueFromCursor(cursor, "status_canonical"))
        assertEquals(TransactionStatus.PENDING, statusFieldType.getValueFromCursor(cursor, "status_legacy"))
        assertNull(statusFieldType.getValueFromCursor(cursor, "status_null"))
        assertEquals(TransactionStatus.UNRECONCILED, statusFieldType.getValueFromCursor(cursor, "status_blank"))
        assertEquals(SymbolFormat.L, symbolFieldType.getValueFromCursor(cursor, "sym_ok"))
        assertTrue(warnings.isEmpty())

        assertEquals(TransactionStatus.UNRECONCILED, statusFieldType.getValueFromCursor(cursor, "status_bad"))
        assertEquals(SymbolFormat.RS, symbolFieldType.getValueFromCursor(cursor, "sym_bad"))
        assertEquals(
            listOf(
                "Unrecognized persisted TransactionStatus code 'WEIRD'; falling back to 'UNRECONCILED'",
                "Unrecognized persisted SymbolFormat code 'BAD_SYM'; falling back to 'RS'",
            ),
            warnings,
        )

        assertThrows(IllegalArgumentException::class.java) {
            nonPersistableFieldType.getValueFromCursor(cursor, "non_persistable")
        }
        cursor.close()
    }
}
