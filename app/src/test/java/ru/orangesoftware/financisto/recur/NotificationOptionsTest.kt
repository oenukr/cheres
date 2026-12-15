// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.recur

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import ru.orangesoftware.financisto.recur.NotificationOptions.LedColor
import ru.orangesoftware.financisto.recur.NotificationOptions.VibrationPattern
import timber.log.Timber

@RunWith(RobolectricTestRunner::class)
class NotificationOptionsTest {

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
    fun vibrationPatternAndLedColor_resolveDbCodesAndFallbacks() {
        VibrationPattern.entries.forEach { pattern ->
            assertEquals(pattern.name, pattern.dbCode)
            assertEquals(pattern, VibrationPattern.fromCodeOrNull(pattern.dbCode))
            assertEquals(pattern, VibrationPattern.fromCode(" ${pattern.dbCode} "))
        }
        assertNull(VibrationPattern.fromCodeOrNull(null))
        assertNull(VibrationPattern.fromCodeOrNull("  "))
        assertNull(VibrationPattern.fromCodeOrNull("UNKNOWN"))
        assertEquals(VibrationPattern.DEFAULT, VibrationPattern.fromCode(null))
        assertEquals(VibrationPattern.DEFAULT, VibrationPattern.fromCode("  "))

        LedColor.entries.forEach { color ->
            assertEquals(color.name, color.dbCode)
            assertEquals(color, LedColor.fromCodeOrNull(color.dbCode))
            assertEquals(color, LedColor.fromCode(" ${color.dbCode} "))
        }
        assertNull(LedColor.fromCodeOrNull(null))
        assertNull(LedColor.fromCodeOrNull("UNKNOWN"))
        assertEquals(LedColor.DEFAULT, LedColor.fromCode(null))
        assertEquals(LedColor.DEFAULT, LedColor.fromCode("  "))
        assertTrue(warnings.isEmpty())

        assertEquals(VibrationPattern.DEFAULT, VibrationPattern.fromCode("PULSE"))
        assertEquals(LedColor.DEFAULT, LedColor.fromCode("CYAN"))
        assertEquals(
            listOf(
                "Unrecognized persisted VibrationPattern code 'PULSE'; falling back to 'DEFAULT'",
                "Unrecognized persisted LedColor code 'CYAN'; falling back to 'DEFAULT'",
            ),
            warnings,
        )
    }

    @Test
    fun parseAndStateToString_roundTripDefaultOffAndCustom() {
        val defaultOptions = NotificationOptions.createDefault()
        assertTrue(defaultOptions.isDefault())
        val parsedDefault = NotificationOptions.parse(defaultOptions.stateToString())
        assertTrue(parsedDefault.isDefault())

        val offOptions = NotificationOptions.createOff()
        assertTrue(offOptions.isOff())
        assertEquals(";OFF;OFF;", offOptions.stateToString())
        val parsedOff = NotificationOptions.parse(offOptions.stateToString())
        assertTrue(parsedOff.isOff())

        val custom = NotificationOptions.parse("content://media/external/audio/1;SHORT_SHORT;PINK;")
        assertFalse(custom.isDefault())
        assertFalse(custom.isOff())
        assertEquals("content://media/external/audio/1", custom.sound)
        assertEquals(VibrationPattern.SHORT_SHORT, custom.vibration)
        assertEquals(LedColor.PINK, custom.ledColor)
        assertEquals("content://media/external/audio/1;SHORT_SHORT;PINK;", custom.stateToString())
        assertTrue(warnings.isEmpty())
    }

    @Test
    fun parse_guardsMissingSegmentsAndUnknownCodes() {
        val blankSegments = NotificationOptions.parse(";;")
        assertNull(blankSegments.sound)
        assertEquals(VibrationPattern.DEFAULT, blankSegments.vibration)
        assertEquals(LedColor.DEFAULT, blankSegments.ledColor)
        assertTrue(warnings.isEmpty())

        val missingLed = NotificationOptions.parse("content://ringtone;LONG")
        assertEquals("content://ringtone", missingLed.sound)
        assertEquals(VibrationPattern.LONG, missingLed.vibration)
        assertEquals(LedColor.DEFAULT, missingLed.ledColor)
        assertTrue(warnings.isEmpty())

        val soundOnly = NotificationOptions.parse("content://ringtone")
        assertEquals("content://ringtone", soundOnly.sound)
        assertEquals(VibrationPattern.DEFAULT, soundOnly.vibration)
        assertEquals(LedColor.DEFAULT, soundOnly.ledColor)
        assertTrue(warnings.isEmpty())

        val unknownValues = NotificationOptions.parse("content://ringtone;BAD_VIB;BAD_LED;")
        assertEquals("content://ringtone", unknownValues.sound)
        assertEquals(VibrationPattern.DEFAULT, unknownValues.vibration)
        assertEquals(LedColor.DEFAULT, unknownValues.ledColor)
        assertEquals(
            listOf(
                "Unrecognized persisted VibrationPattern code 'BAD_VIB'; falling back to 'DEFAULT'",
                "Unrecognized persisted LedColor code 'BAD_LED'; falling back to 'DEFAULT'",
            ),
            warnings,
        )
    }
}
