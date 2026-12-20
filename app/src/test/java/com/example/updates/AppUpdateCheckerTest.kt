package com.example.updates

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppUpdateCheckerTest {

    @Test
    fun versionComparisonHandlesPrefixSuffixAndTwoPartVersions() {
        assertTrue(AppUpdateChecker.isNewerVersion("v1.0.1-test", "1.0-test"))
        assertTrue(AppUpdateChecker.isNewerVersion("v1.0.2-test", "1.0.1-test"))
        assertTrue(AppUpdateChecker.isNewerVersion("v1.1.0-test", "1.0.9-test"))
        assertTrue(AppUpdateChecker.isNewerVersion("v2.0.0", "1.9.9-test"))
        assertTrue(AppUpdateChecker.isNewerVersion("v1.0.2", "1.0.2-test"))

        assertFalse(AppUpdateChecker.isNewerVersion("v1.0.2-test", "1.0.2-test"))
        assertFalse(AppUpdateChecker.isNewerVersion("v1.0.1-test", "1.0.2-test"))
        assertFalse(AppUpdateChecker.isNewerVersion("v1.0.0-test", "1.0-test"))
    }

    @Test
    fun parseLatestApplicableReleasePicksHighestNonDraftAndExtractsApk() {
        val sampleJson = """
            [
              {
                "tag_name": "v1.0.3-test",
                "name": "Draft",
                "draft": true,
                "prerelease": true,
                "html_url": "https://github.com/pankj2726/SpeakX/releases/tag/v1.0.3-test",
                "body": "Unpublished draft",
                "assets": []
              },
              {
                "tag_name": "v1.0.1-test",
                "name": "Older",
                "draft": false,
                "prerelease": true,
                "html_url": "https://github.com/pankj2726/SpeakX/releases/tag/v1.0.1-test",
                "body": "Older release",
                "assets": []
              },
              {
                "tag_name": "v1.0.2-test",
                "name": "SpeakX v1.0.2-test",
                "draft": false,
                "prerelease": true,
                "html_url": "https://github.com/pankj2726/SpeakX/releases/tag/v1.0.2-test",
                "body": "### Highlights\n- In-app update popup\n> internal note",
                "assets": [
                  {
                    "name": "checksums.txt",
                    "size": 120,
                    "browser_download_url": "https://example.com/checksums.txt"
                  },
                  {
                    "name": "SpeakX-1.0.2-test-qaRelease.apk",
                    "size": 30155517,
                    "browser_download_url": "https://example.com/SpeakX-1.0.2-test-qaRelease.apk"
                  }
                ]
              }
            ]
        """.trimIndent()

        val found = AppUpdateChecker.parseLatestApplicableRelease(
            json = sampleJson,
            currentVersion = "1.0.1-test",
            includePrereleases = true
        )
        assertNotNull(found)
        assertEquals("v1.0.2-test", found!!.tagName)
        assertEquals("https://example.com/SpeakX-1.0.2-test-qaRelease.apk", found.apkDownloadUrl)
        assertEquals(30155517L, found.apkSizeBytes)

        val excluded = AppUpdateChecker.parseLatestApplicableRelease(
            json = sampleJson,
            currentVersion = "1.0.1",
            includePrereleases = false
        )
        assertNull(excluded)
    }

    @Test
    fun formattingHelpersProduceCleanCopy() {
        assertEquals("28.8 MB", AppUpdateChecker.formatApkSize(30155517L))
        assertEquals("", AppUpdateChecker.formatApkSize(0L))
        val cleaned = AppUpdateChecker.cleanReleaseNotes("### Notes\n- Added `popup`\n> hidden blockquote")
        assertFalse(cleaned.contains("###"))
        assertFalse(cleaned.contains("`"))
        assertFalse(cleaned.contains("hidden blockquote"))
        assertTrue(cleaned.contains("Added popup"))
    }
}
