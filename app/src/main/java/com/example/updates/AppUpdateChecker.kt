package com.example.updates

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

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
 * Checks public GitHub Releases for `pankj2726/SpeakX` and surfaces an in-app update popup
 * when a newer version is published. Pre-release channels automatically see `-test`/`-beta`
 * builds too; stable releases notify every installed user.
 */
object AppUpdateChecker {
    private const val TAG = "SpeakXUpdates"
    private const val RELEASES_API_URL =
        "https://api.github.com/repos/pankj2726/SpeakX/releases?per_page=10"
    private const val PREFS_NAME = "speakx_app_updates"
    private const val KEY_SKIPPED_TAG = "skipped_release_tag"
    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 8_000
    private const val PINNED_SIGNER_SHA256 =
        "2a0fe977d0064babbf0d4a09a138101a291c39da8f78ab631b463a3dc825d5a9"
    private val ALLOWED_DOWNLOAD_HOSTS = setOf(
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "github-releases.githubusercontent.com"
    )

    internal fun isAllowedDownloadUrl(rawUrl: String): Boolean {
        val uri = runCatching { URI(rawUrl) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return false
        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        return scheme == "https" && uri.userInfo == null && host in ALLOWED_DOWNLOAD_HOSTS
    }

    @Suppress("DEPRECATION")
    internal fun verifyApkSigner(context: Context, apkFile: File): Boolean {
        if (!apkFile.exists()) return false
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }
        val pkgInfo = runCatching { pm.getPackageArchiveInfo(apkFile.absolutePath, flags) }.getOrNull()
            ?: return false
        if (pkgInfo.packageName != context.packageName) return false
        val certs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pkgInfo.signingInfo ?: return false
            if (info.hasMultipleSigners()) info.apkContentsSigners else info.signingCertificateHistory
        } else {
            pkgInfo.signatures
        } ?: return false
        val digest = MessageDigest.getInstance("SHA-256")
        return certs.any { sig ->
            val hex = digest.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
            digest.reset()
            hex.equals(PINNED_SIGNER_SHA256, ignoreCase = true)
        }
    }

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
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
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
            if (newest != null) AppUpdateCheckResult.UpdateAvailable(newest)
            else AppUpdateCheckResult.UpToDate(currentVersion)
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
            if (tagName.isBlank() || !isNewerVersion(tagName, currentVersion)) continue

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
            a.prerelease == null -> 1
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
        return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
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

    fun cachedApkIfReady(context: Context, info: AppUpdateInfo): File? {
        val updatesDir = File(context.cacheDir, "updates")
        val safeTag = info.tagName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val target = File(updatesDir, "SpeakX-$safeTag.apk")
        val minExpected = if (info.apkSizeBytes > 0L) (info.apkSizeBytes * 0.95).toLong() else 100_000L
        if (!target.exists() || target.length() < minExpected) return null
        if (!verifyApkSigner(context, target)) {
            target.delete()
            return null
        }
        return target
    }

    /**
     * Downloads the release APK directly inside the app into `cacheDir/updates/`,
     * following allowlisted HTTPS redirects, verifying the pinned signing certificate,
     * and reporting throttled live byte progress (0f..1f).
     */
    suspend fun downloadApkInApp(
        context: Context,
        info: AppUpdateInfo,
        onProgress: (fraction: Float, downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val urlString = info.apkDownloadUrl?.takeIf { isAllowedDownloadUrl(it) }
            ?: return@withContext Result.failure(IllegalStateException("No trusted direct APK asset available."))
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val safeTag = info.tagName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val target = File(updatesDir, "SpeakX-$safeTag.apk")
        val temp = File(updatesDir, "SpeakX-$safeTag.apk.part")

        var connection: HttpURLConnection? = null
        try {
            var currentUrl = urlString
            var redirects = 0
            var reachedSuccess = false
            while (redirects < 6) {
                connection?.disconnect()
                connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    instanceFollowRedirects = false
                    setRequestProperty("User-Agent", "SpeakX-Android-Updater")
                }
                val code = connection.responseCode
                if (code in 301..308) {
                    val next = connection.getHeaderField("Location")
                        ?: return@withContext Result.failure(IllegalStateException("Invalid redirect."))
                    if (!isAllowedDownloadUrl(next)) {
                        return@withContext Result.failure(IllegalStateException("Blocked untrusted redirect."))
                    }
                    currentUrl = next
                    redirects++
                    continue
                }
                if (code !in 200..299) {
                    return@withContext Result.failure(IllegalStateException("Download failed (HTTP $code)."))
                }
                reachedSuccess = true
                break
            }
            if (!reachedSuccess) {
                return@withContext Result.failure(IllegalStateException("Too many redirects while downloading update."))
            }

            val conn = connection ?: return@withContext Result.failure(IllegalStateException("Connection failed."))
            val total = conn.contentLengthLong.takeIf { it > 0L } ?: info.apkSizeBytes
            var downloaded = 0L
            var lastNotifyBytes = 0L
            conn.inputStream.use { input ->
                FileOutputStream(temp).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (downloaded - lastNotifyBytes >= 131_072L || (total > 0L && downloaded >= total)) {
                            lastNotifyBytes = downloaded
                            val frac = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                            withContext(Dispatchers.Main) { onProgress(frac, downloaded, total) }
                        }
                    }
                    output.flush()
                }
            }

            if (temp.length() < 100_000L) {
                temp.delete()
                return@withContext Result.failure(IllegalStateException("Downloaded APK file appears incomplete."))
            }
            if (!verifyApkSigner(context, temp)) {
                temp.delete()
                return@withContext Result.failure(IllegalStateException("Update signature verification failed."))
            }
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
            Result.success(target)
        } catch (e: CancellationException) {
            temp.delete()
            throw e
        } catch (e: Exception) {
            temp.delete()
            Log.w(TAG, "In-app APK download failed: ${e.javaClass.simpleName}: ${e.message}")
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    /** Launches Android's package installer for a downloaded APK using FileProvider. */
    fun installApk(context: Context, apkFile: File): Boolean {
        if (!apkFile.exists()) return false
        if (!verifyApkSigner(context, apkFile)) {
            Log.w(TAG, "Blocked APK install: signature verification failed.")
            return false
        }
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                context.startActivity(permIntent)
                return false
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "installApk failed: ${e.javaClass.simpleName}: ${e.message}")
            false
        }
    }

    fun openUpdateLink(context: Context, info: AppUpdateInfo): Boolean {
        val candidates = listOfNotNull(info.apkDownloadUrl, info.releasePageUrl)
            .filter { it.startsWith("https://", ignoreCase = true) }
            .distinct()
        for (url in candidates) {
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                return true
            } catch (_: Exception) {
                // Fall back to release page URL
            }
        }
        return false
    }
}
