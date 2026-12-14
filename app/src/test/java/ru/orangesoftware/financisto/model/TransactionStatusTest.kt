// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TransactionStatusTest {

    @Test
    fun fromCode_mapsCanonicalNames() {
        assertEquals(TransactionStatus.RESTORED, TransactionStatus.fromCode("RESTORED"))
        assertEquals(TransactionStatus.PENDING, TransactionStatus.fromCode("PENDING"))
        assertEquals(TransactionStatus.UNRECONCILED, TransactionStatus.fromCode("UNRECONCILED"))
        assertEquals(TransactionStatus.CLEARED, TransactionStatus.fromCode("CLEARED"))
        assertEquals(TransactionStatus.RECONCILED, TransactionStatus.fromCode("RECONCILED"))
    }

    @Test
    fun fromCode_mapsLegacyAliasesAndTrimsWhitespace() {
        assertEquals(TransactionStatus.RESTORED, TransactionStatus.fromCode("RS"))
        assertEquals(TransactionStatus.PENDING, TransactionStatus.fromCode("PN"))
        assertEquals(TransactionStatus.UNRECONCILED, TransactionStatus.fromCode("UR"))
        assertEquals(TransactionStatus.CLEARED, TransactionStatus.fromCode("CL"))
        assertEquals(TransactionStatus.RECONCILED, TransactionStatus.fromCode("RC"))
        assertEquals(TransactionStatus.RESTORED, TransactionStatus.fromCode(" RS "))
        assertEquals(TransactionStatus.PENDING, TransactionStatus.fromCode(" PN "))
        assertEquals(TransactionStatus.UNRECONCILED, TransactionStatus.fromCode(" UR "))
        assertEquals(TransactionStatus.CLEARED, TransactionStatus.fromCode(" CL "))
        assertEquals(TransactionStatus.RECONCILED, TransactionStatus.fromCode(" RC "))
    }

    @Test
    fun fromCode_fallsBackToDefaultOnNullBlankOrUnknown() {
        assertEquals(TransactionStatus.UNRECONCILED, TransactionStatus.fromCode(null))
        assertEquals(TransactionStatus.UNRECONCILED, TransactionStatus.fromCode(""))
        assertEquals(TransactionStatus.UNRECONCILED, TransactionStatus.fromCode("   "))
        assertEquals(TransactionStatus.UNRECONCILED, TransactionStatus.fromCode("UNKNOWN"))
        assertEquals(TransactionStatus.UNRECONCILED, TransactionStatus.fromCode("cl"))

        assertEquals(TransactionStatus.PENDING, TransactionStatus.fromCode(null, TransactionStatus.PENDING))
        assertEquals(TransactionStatus.PENDING, TransactionStatus.fromCode("", TransactionStatus.PENDING))
        assertEquals(TransactionStatus.PENDING, TransactionStatus.fromCode("UNKNOWN", TransactionStatus.PENDING))
    }

    @Test
    fun fromCodeOrNull_returnsExpectedStatusOrNull() {
        assertEquals(TransactionStatus.RESTORED, TransactionStatus.fromCodeOrNull("RS"))
        assertEquals(TransactionStatus.RESTORED, TransactionStatus.fromCodeOrNull("RESTORED"))
        assertEquals(TransactionStatus.PENDING, TransactionStatus.fromCodeOrNull("PN"))
        assertEquals(TransactionStatus.PENDING, TransactionStatus.fromCodeOrNull("PENDING"))
        assertEquals(TransactionStatus.UNRECONCILED, TransactionStatus.fromCodeOrNull("UR"))
        assertEquals(TransactionStatus.UNRECONCILED, TransactionStatus.fromCodeOrNull("UNRECONCILED"))
        assertEquals(TransactionStatus.CLEARED, TransactionStatus.fromCodeOrNull("CL"))
        assertEquals(TransactionStatus.CLEARED, TransactionStatus.fromCodeOrNull("CLEARED"))
        assertEquals(TransactionStatus.RECONCILED, TransactionStatus.fromCodeOrNull("RC"))
        assertEquals(TransactionStatus.RECONCILED, TransactionStatus.fromCodeOrNull("RECONCILED"))
        assertNull(TransactionStatus.fromCodeOrNull(null))
        assertNull(TransactionStatus.fromCodeOrNull(""))
        assertNull(TransactionStatus.fromCodeOrNull("   "))
        assertNull(TransactionStatus.fromCodeOrNull("INVALID"))
    }
}
