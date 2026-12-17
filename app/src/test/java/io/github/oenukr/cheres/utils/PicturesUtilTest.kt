// SPDX-License-Identifier: GPL-2.0-only
package io.github.oenukr.cheres.utils

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
class PicturesUtilTest {

    private val createdFiles = mutableListOf<File>()

    @After
    fun tearDown() {
        createdFiles.forEach { file ->
            if (file.exists()) {
                file.delete()
            }
        }
        createdFiles.clear()
    }

    @Test
    fun pictureFileWithoutFallbackResolvesUnderCheresPictures() {
        val fileName = "cheres_no_fallback_${UUID.randomUUID()}.jpg"
        val resolved = PicturesUtil.pictureFile(fileName, fallbackToLegacy = false)
        assertTrue(resolved.invariantSeparatorsPath.endsWith("/cheres/pictures/$fileName"))
    }

    @Test
    fun pictureFileWithFallbackPrefersCheresThenFinancistoThenLegacyPictures() {
        val fileName = "cheres_fallback_${UUID.randomUUID()}.jpg"
        val cheresDir = requireNotNull(PicturesUtil.pictureFile(fileName, fallbackToLegacy = false).parentFile)
        val externalRoot = requireNotNull(cheresDir.parentFile?.parentFile)
        val cheresFile = File(cheresDir, fileName)
        val financistoDir = File(externalRoot, "financisto/pictures")
        val financistoFile = File(financistoDir, fileName)

        createdFiles += listOf(cheresFile, financistoFile)

        // When missing from both cheres and financisto folders, falls back to system Pictures folder.
        val legacyFallback = PicturesUtil.pictureFile(fileName, fallbackToLegacy = true)
        assertEquals(fileName, legacyFallback.name)
        assertEquals("Pictures", legacyFallback.parentFile?.name)

        // When present in legacy financisto/pictures, prefers it over system Pictures folder.
        financistoDir.mkdirs()
        financistoFile.writeBytes(byteArrayOf(1))
        assertEquals(financistoFile, PicturesUtil.pictureFile(fileName, fallbackToLegacy = true))

        // When present in cheres/pictures, prefers cheres/pictures over financisto/pictures.
        cheresDir.mkdirs()
        cheresFile.writeBytes(byteArrayOf(2))
        assertEquals(cheresFile, PicturesUtil.pictureFile(fileName, fallbackToLegacy = true))
    }
}
