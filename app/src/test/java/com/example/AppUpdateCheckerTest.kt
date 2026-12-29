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
    fun stableReleaseUpgradesBothPreviousBuildsAndSameVersionQa() {
        assertTrue(AppUpdateChecker.isNewerVersion("v3.9.9", "3.9.8"))
        assertTrue(AppUpdateChecker.isNewerVersion("v3.9.9", "3.9.9-qa"))
        assertFalse(AppUpdateChecker.isNewerVersion("v3.9.9-qa", "3.9.9"))
        assertFalse(AppUpdateChecker.isNewerVersion("v3.9.9", "3.9.9"))
    }


    @Test
    fun versionComparisonHandlesStableAndPrerelease() {
        assertTrue(AppUpdateChecker.isNewerVersion("v1.0.7", "1.0.6-test"))
        assertTrue(AppUpdateChecker.isNewerVersion("v1.0.7", "1.0.2-test"))
        assertTrue(AppUpdateChecker.isNewerVersion("v1.0.7", "1.0.7-test"))
        assertFalse(AppUpdateChecker.isNewerVersion("v1.0.6-test", "1.0.6-test"))
        assertFalse(AppUpdateChecker.isNewerVersion("v1.0.5-test", "1.0.6-test"))
    }

    @Test
    fun parsesLatestApplicableReleaseAndExtractsApk() {
        val json = """
            [
              {
                "tag_name": "v1.0.7",
                "name": "SpeakX 1.0.7",
                "body": "### Highlights\n- Fixed Firebase Auth\n- In-app updates restored",
                "html_url": "https://github.com/pankj2726/SpeakX/releases/tag/v1.0.7",
                "draft": false,
                "prerelease": false,
                "assets": [
                  {
                    "name": "SpeakX-v1.0.7.apk",
                    "browser_download_url": "https://github.com/pankj2726/SpeakX/releases/download/v1.0.7/SpeakX-v1.0.7.apk",
                    "size": 21116000
                  }
                ]
              },
              {
                "tag_name": "v1.0.6-test",
                "name": "SpeakX v1.0.6-test",
                "body": "Older test release",
                "html_url": "https://github.com/pankj2726/SpeakX/releases/tag/v1.0.6-test",
                "draft": false,
                "prerelease": true,
                "assets": []
              }
            ]
        """.trimIndent()

        val result = AppUpdateChecker.parseLatestApplicableRelease(
            json = json,
            currentVersion = "1.0.6-test",
            includePrereleases = false
        )
        assertNotNull(result)
        assertEquals("v1.0.7", result?.tagName)
        assertEquals("20.1 MB", AppUpdateChecker.formatApkSize(result?.apkSizeBytes ?: 0L))
        assertTrue(result?.apkDownloadUrl?.endsWith(".apk") == true)

        val upToDate = AppUpdateChecker.parseLatestApplicableRelease(
            json = json,
            currentVersion = "1.0.7",
            includePrereleases = false
        )
        assertNull(upToDate)
    }

    @Test
    fun cachedApkIfReadyDetectsCompleteApkOnly() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val updatesDir = java.io.File(ctx.cacheDir, "updates").apply { mkdirs() }
        val info = AppUpdateInfo(
            tagName = "v1.0.13",
            title = "SpeakX v1.0.13",
            notes = "Test",
            apkDownloadUrl = "https://github.com/pankj2726/SpeakX/releases/download/v1.0.13/SpeakX-v1.0.13.apk",
            releasePageUrl = "https://github.com/pankj2726/SpeakX/releases/tag/v1.0.13",
            apkSizeBytes = 200_000L,
            isPrerelease = false
        )
        val file = java.io.File(updatesDir, "SpeakX-v1.0.13.apk")
        file.writeBytes(ByteArray(1_000))
        assertNull(AppUpdateChecker.cachedApkIfReady(ctx, info))
        // Unsigned/corrupt APK matching expected byte size must still be rejected & deleted.
        file.writeBytes(ByteArray(200_000))
        assertNull(AppUpdateChecker.cachedApkIfReady(ctx, info))
        assertFalse(file.exists())
        file.delete()
    }
}
