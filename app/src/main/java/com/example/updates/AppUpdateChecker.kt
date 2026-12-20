package com.example.updates

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class AppUpdateInfo(
    val tagName: String,
    val title: String,
    val notes: String,
    val apkDownloadUrl: String?,
    val releasePageUrl: String,
    val apkSizeBytes: Long,
    val isPrerelease: Boolean
) {
    val preferredUrl: String
        get() = apkDownloadUrl?.takeIf { it.isNotBlank() } ?: releasePageUrl
}

sealed interface AppUpdateCheckResult {
    data class UpdateAvailable(val info: AppUpdateInfo) : AppUpdateCheckResult
    data class UpToDate(val currentVersion: String) : AppUpdateCheckResult
    data class Failed(val message: String) : AppUpdateCheckResult
}

/**
 * Checks public GitHub Releases for `pankj2726/SpeakX` and surfaces an in-app update dialog
 * when a newer version (including `-test` pre-releases) is published.
 */
object AppUpdateChecker {
    private const val TAG = "SpeakXUpdates"
    private const val RELEASES_API_URL =
        "https://api.github.com/repos/pankj2726/SpeakX/releases?per_page=10"
    private const val PREFS_NAME = "speakx_app_updates"
    private const val KEY_SKIPPED_TAG = "skipped_release_tag"
    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 8_000

    suspend fun checkForUpdate(
        currentVersion: String,
        includePrereleases: Boolean = currentVersion.contains("-test", ignoreCase = true) ||
            currentVersion.contains("-beta", ignoreCase = true) ||
            currentVersion.contains("-alpha", ignoreCase = true) ||
            currentVersion.contains("-rc", ignoreCase = true)
    ): AppUpdateCheckResult = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(RELEASES_API_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("User-Agent", "SpeakX-Android/$currentVersion")
            }

            val code = connection.responseCode
            if (code !in 200..299) {
                Log.w(TAG, "GitHub release check returned HTTP $code")
                return@withContext AppUpdateCheckResult.Failed("Could not check for updates right now (HTTP $code).")
            }

            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val newest = parseLatestApplicableRelease(
                json = body,
                currentVersion = currentVersion,
                includePrereleases = includePrereleases
            )
            if (newest != null) {
                AppUpdateCheckResult.UpdateAvailable(newest)
            } else {
                AppUpdateCheckResult.UpToDate(currentVersion)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Update check failed: ${e.javaClass.simpleName}: ${e.message}")
            AppUpdateCheckResult.Failed("No connection available to check for updates.")
        } finally {
            connection?.disconnect()
        }
    }

    internal fun parseLatestApplicableRelease(
        json: String,
        currentVersion: String,
        includePrereleases: Boolean
    ): AppUpdateInfo? {
        val array = JSONArray(json)
        var best: AppUpdateInfo? = null
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            if (obj.optBoolean("draft", false)) continue
            val isPrerelease = obj.optBoolean("prerelease", false)
            if (isPrerelease && !includePrereleases) continue

            val tagName = obj.optString("tag_name").trim()
            if (tagName.isBlank()) continue
            if (!isNewerVersion(tagName, currentVersion)) continue

            val releasePageUrl = obj.optString("html_url").trim()
            if (releasePageUrl.isBlank()) continue

            var apkUrl: String? = null
            var apkSize = 0L
            val assets = obj.optJSONArray("assets")
            if (assets != null) {
                for (a in 0 until assets.length()) {
                    val asset = assets.optJSONObject(a) ?: continue
                    val name = asset.optString("name")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url").takeIf { it.isNotBlank() }
                        apkSize = asset.optLong("size", 0L).coerceAtLeast(0L)
                        break
                    }
                }
            }

            val candidate = AppUpdateInfo(
                tagName = tagName,
                title = obj.optString("name").trim().ifBlank { "SpeakX $tagName" },
                notes = obj.optString("body").trim(),
                apkDownloadUrl = apkUrl,
                releasePageUrl = releasePageUrl,
                apkSizeBytes = apkSize,
                isPrerelease = isPrerelease
            )
            if (best == null || compareVersions(candidate.tagName, best.tagName) > 0) {
                best = candidate
            }
        }
        return best
    }

    fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean =
        compareVersions(remoteTag, currentVersion) > 0

    internal fun compareVersions(rawA: String, rawB: String): Int {
        val a = parseVersion(rawA)
        val b = parseVersion(rawB)
        for (i in 0..2) {
            val diff = a.core[i].compareTo(b.core[i])
            if (diff != 0) return diff
        }
        return when {
            a.prerelease == b.prerelease -> 0
            a.prerelease == null -> 1 // stable > pre-release with same numeric core
            b.prerelease == null -> -1
            else -> a.prerelease.compareTo(b.prerelease, ignoreCase = true)
        }
    }

    private data class ParsedVersion(val core: IntArray, val prerelease: String?)

    private fun parseVersion(raw: String): ParsedVersion {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
        val dashIdx = cleaned.indexOf('-')
        val corePart = if (dashIdx >= 0) cleaned.substring(0, dashIdx) else cleaned
        val prePart = if (dashIdx >= 0) cleaned.substring(dashIdx + 1).trim().takeIf { it.isNotEmpty() } else null
        val nums = corePart.split('.').mapNotNull { seg ->
            seg.takeWhile { it.isDigit() }.toIntOrNull()
        }
        val core = intArrayOf(
            nums.getOrElse(0) { 0 },
            nums.getOrElse(1) { 0 },
            nums.getOrElse(2) { 0 }
        )
        return ParsedVersion(core = core, prerelease = prePart)
    }

    fun formatApkSize(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f MB", mb)
    }

    fun cleanReleaseNotes(raw: String, maxChars: Int = 520): String {
        if (raw.isBlank()) return "Bug fixes, stability improvements, and the latest SpeakX updates."
        val cleaned = raw.lines()
            .map { it.trim() }
            .filterNot { it.isBlank() || it.startsWith(">") }
            .map { line ->
                line.removePrefix("### ")
                    .removePrefix("## ")
                    .removePrefix("# ")
                    .replace("`", "")
                    .replace("**", "")
            }
            .joinToString("\n")
        return if (cleaned.length <= maxChars) cleaned else cleaned.take(maxChars).trimEnd() + "…"
    }

    fun getSkippedVersion(context: Context): String? =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SKIPPED_TAG, null)

    fun skipVersion(context: Context, tagName: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SKIPPED_TAG, tagName)
            .apply()
    }

    fun clearSkippedVersion(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_SKIPPED_TAG)
            .apply()
    }

    fun openUpdateLink(context: Context, info: AppUpdateInfo): Boolean {
        val candidates = listOfNotNull(info.apkDownloadUrl, info.releasePageUrl).distinct()
        for (url in candidates) {
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                return true
            } catch (_: Exception) {
                // Fall back to release page URL if direct APK handler isn't available
            }
        }
        return false
    }
}
