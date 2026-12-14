// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.transaction.model

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test

class TransactionStatusOptionSerializationTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun transactionDraft_decodesLegacyAndCanonicalStatusNames() {
        val cases = listOf(
            "RS" to TransactionStatusOption.RESTORED,
            "PN" to TransactionStatusOption.PENDING,
            "UR" to TransactionStatusOption.UNRECONCILED,
            "CL" to TransactionStatusOption.CLEARED,
            "RC" to TransactionStatusOption.RECONCILED,
            "RESTORED" to TransactionStatusOption.RESTORED,
            "PENDING" to TransactionStatusOption.PENDING,
            "UNRECONCILED" to TransactionStatusOption.UNRECONCILED,
            "CLEARED" to TransactionStatusOption.CLEARED,
            "RECONCILED" to TransactionStatusOption.RECONCILED,
        )

        cases.forEach { (rawStatus, expected) ->
            val payload = """
                {
                  "draftId": "draft-1",
                  "mode": "EXPENSE",
                  "dateTimeMillis": 1700000000000,
                  "status": "$rawStatus"
                }
            """.trimIndent()

            val decoded = json.decodeFromString<TransactionDraft>(payload)
            assertEquals(expected, decoded.status)
        }
    }

    @Test
    fun transactionDraft_encodesCanonicalStatusNames() {
        TransactionStatusOption.entries.forEach { option ->
            val draft = TransactionDraft(
                draftId = "draft-1",
                mode = TransactionMode.EXPENSE,
                dateTimeMillis = 1_700_000_000_000L,
                status = option,
            )

            val encodedStatus = json.encodeToJsonElement(draft).jsonObject["status"]?.jsonPrimitive?.content
            assertEquals(option.name, encodedStatus)
        }
    }

    @Test
    fun fromCode_mapsLegacyCanonicalAndFallbackValues() {
        assertEquals(TransactionStatusOption.RESTORED, TransactionStatusOption.fromCode("RS"))
        assertEquals(TransactionStatusOption.PENDING, TransactionStatusOption.fromCode("PN"))
        assertEquals(TransactionStatusOption.UNRECONCILED, TransactionStatusOption.fromCode("UR"))
        assertEquals(TransactionStatusOption.CLEARED, TransactionStatusOption.fromCode("CL"))
        assertEquals(TransactionStatusOption.RECONCILED, TransactionStatusOption.fromCode("RC"))
        assertEquals(TransactionStatusOption.RESTORED, TransactionStatusOption.fromCode(" RESTORED "))
        assertEquals(TransactionStatusOption.PENDING, TransactionStatusOption.fromCode("PENDING"))
        assertEquals(TransactionStatusOption.UNRECONCILED, TransactionStatusOption.fromCode(null))
        assertEquals(TransactionStatusOption.UNRECONCILED, TransactionStatusOption.fromCode(""))
        assertEquals(TransactionStatusOption.UNRECONCILED, TransactionStatusOption.fromCode("UNKNOWN"))
        assertEquals(
            TransactionStatusOption.PENDING,
            TransactionStatusOption.fromCode("UNKNOWN", TransactionStatusOption.PENDING),
        )
    }
}
