package com.example

import com.example.data.DocumentTextExtractor
import com.example.updates.AppUpdateChecker
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityHardeningTest {

    @Test
    fun updaterAllowsOnlyTrustedHttpsHostsWithoutUserInfo() {
        assertTrue(AppUpdateChecker.isAllowedDownloadUrl("https://github.com/pankj2726/SpeakX/releases/download/v3.9.6/SpeakX.apk"))
        assertTrue(AppUpdateChecker.isAllowedDownloadUrl("https://objects.githubusercontent.com/github-production-release-asset/123"))
        assertTrue(AppUpdateChecker.isAllowedDownloadUrl("https://release-assets.githubusercontent.com/asset"))

        assertFalse(AppUpdateChecker.isAllowedDownloadUrl("http://github.com/pankj2726/SpeakX/releases/download/v3.9.6/SpeakX.apk"))
        assertFalse(AppUpdateChecker.isAllowedDownloadUrl("https://evil.example.com/SpeakX.apk"))
        assertFalse(AppUpdateChecker.isAllowedDownloadUrl("https://github.com@evil.example.com/SpeakX.apk"))
        assertFalse(AppUpdateChecker.isAllowedDownloadUrl("https://github.com.evil.example.com/SpeakX.apk"))
    }

    @Test
    fun documentExtractorRejectsOversizedPayloadsAndArchiveEntryBombs() {
        val plain = DocumentTextExtractor.extractText("notes.txt", "text/plain", "Hello SpeakX".toByteArray())
        assertEquals("Hello SpeakX", plain)

        val oversized = ByteArray(DocumentTextExtractor.MAX_FILE_BYTES + 1)
        assertNull(DocumentTextExtractor.extractText("big.txt", "text/plain", oversized))

        // Build a zip with > 200 entries to confirm entry-count limit rejects bombs
        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { zos ->
            repeat(205) { idx ->
                zos.putNextEntry(ZipEntry("word/part$idx.xml"))
                zos.write("<w:t>x</w:t>".toByteArray())
                zos.closeEntry()
            }
        }
        assertNull(DocumentTextExtractor.extractText("bomb.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", bos.toByteArray()))
    }
}
