package com.example.data

import android.content.Context
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Zero-DB-limit Google Drive `appDataFolder` sync engine (Phase 4 — v2.0.0).
 *
 * Architecture:
 *  - Full learner state (`speakx-backup-v2.json`: profile, completed lessons, saved words,
 *    SM-2 review schedule, preferences) is stored in the learner's hidden, app-private
 *    Google Drive `appDataFolder` (15 GB free per user) using the narrowest scope
 *    `https://www.googleapis.com/auth/drive.appdata`.
 *  - Firestore stores only a tiny <= 1 KB metadata pointer at `users/{uid}/meta/sync`
 *    (`driveFileId`, `schemaVersion`, `revision`, `sizeBytes`, `sha256`, `updatedAt`).
 *  - Pure-Kotlin JSON builders & conflict-free merger are 100% unit-testable.
 */
data class DriveSyncPointer(
    val userId: String,
    val driveFileId: String,
    val schemaVersion: Int = DriveAppDataSync.SCHEMA_VERSION,
    val revision: Long = 1L,
    val sizeBytes: Long = 0L,
    val sha256: String = ""
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "driveFileId" to driveFileId.take(128),
        "schemaVersion" to schemaVersion.coerceIn(1, 10),
        "revision" to revision.coerceAtLeast(0L),
        "sizeBytes" to sizeBytes.coerceAtLeast(0L),
        "sha256" to sha256.take(64)
    )

    fun toJsonString(): String = JSONObject()
        .put("userId", userId)
        .put("driveFileId", driveFileId.take(128))
        .put("schemaVersion", schemaVersion.coerceIn(1, 10))
        .put("revision", revision.coerceAtLeast(0L))
        .put("sizeBytes", sizeBytes.coerceAtLeast(0L))
        .put("sha256", sha256.take(64))
        .toString()

    /** Enforces the <= 1 KB Firestore pointer budget. */
    fun fitsPointerBudget(): Boolean = toJsonString().toByteArray(Charsets.UTF_8).size <= DriveAppDataSync.MAX_POINTER_BYTES
}

data class DriveBackupSnapshot(
    val schemaVersion: Int = DriveAppDataSync.SCHEMA_VERSION,
    val exportedAtMs: Long,
    val revision: Long,
    val userId: String,
    val displayName: String,
    val anchorLanguage: AnchorLanguage,
    val cefrLevel: String,
    val dailyMinutes: Int,
    val streakDays: Int,
    val totalSeconds: Int,
    val totalSessions: Int,
    val completedLessons: Set<String>,
    val savedWords: List<SavedWord>,
    val weakTopics: Map<String, Int> = emptyMap()
)

object DriveAppDataSync {
    const val SCHEMA_VERSION = 2
    const val BACKUP_FILENAME = "speakx-backup-v2.json"
    const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    const val MAX_POINTER_BYTES = 1024
    private const val DRIVE_FILES_URL = "https://www.googleapis.com/drive/v3/files"
    private const val DRIVE_UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"
    private const val TIMEOUT_MS = 12_000

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return buildString(digest.size * 2) {
            for (b in digest) {
                append("%02x".format(b))
            }
        }
    }

    fun buildBackupPayload(snapshot: DriveBackupSnapshot): String {
        val lessonsArr = JSONArray().apply {
            snapshot.completedLessons.sorted().forEach { put(it) }
        }
        val wordsArr = JSONArray().apply {
            snapshot.savedWords.forEach { w ->
                put(
                    JSONObject()
                        .put("id", w.id)
                        .put("word", w.word)
                        .put("ipa", w.ipa)
                        .put("partOfSpeech", w.partOfSpeech)
                        .put("definition", w.definition)
                        .put("translation", w.translation)
                        .put("targetLanguage", w.targetLanguage)
                        .put("example", w.example)
                        .put("sourceTitle", w.sourceTitle)
                        .put("savedAtMs", w.savedAtMs)
                )
            }
        }
        val weakObj = JSONObject().apply {
            snapshot.weakTopics.forEach { (k, v) -> put(k, v) }
        }
        return JSONObject()
            .put("schemaVersion", snapshot.schemaVersion)
            .put("exportedAtMs", snapshot.exportedAtMs)
            .put("revision", snapshot.revision)
            .put("userId", snapshot.userId)
            .put("displayName", snapshot.displayName)
            .put("anchorLanguage", snapshot.anchorLanguage.name)
            .put("cefrLevel", snapshot.cefrLevel)
            .put("dailyMinutes", snapshot.dailyMinutes)
            .put("streakDays", snapshot.streakDays)
            .put("totalSeconds", snapshot.totalSeconds)
            .put("totalSessions", snapshot.totalSessions)
            .put("completedLessons", lessonsArr)
            .put("savedWords", wordsArr)
            .put("weakTopics", weakObj)
            .toString()
    }

    fun parseBackupPayload(rawJson: String): DriveBackupSnapshot {
        val o = JSONObject(rawJson)
        val lessonsArr = o.optJSONArray("completedLessons") ?: JSONArray()
        val lessons = buildSet {
            for (i in 0 until lessonsArr.length()) {
                val id = lessonsArr.optString(i).trim()
                if (id.isNotEmpty()) add(id)
            }
        }
        val wordsArr = o.optJSONArray("savedWords") ?: JSONArray()
        val words = (0 until wordsArr.length()).mapNotNull { i ->
            val w = wordsArr.optJSONObject(i) ?: return@mapNotNull null
            val word = w.optString("word").trim()
            if (word.isEmpty()) return@mapNotNull null
            SavedWord(
                id = w.optString("id", word.lowercase()),
                word = word,
                ipa = w.optString("ipa"),
                partOfSpeech = w.optString("partOfSpeech"),
                definition = w.optString("definition"),
                translation = w.optString("translation"),
                targetLanguage = w.optString("targetLanguage", "Hindi"),
                example = w.optString("example"),
                sourceTitle = w.optString("sourceTitle"),
                savedAtMs = w.optLong("savedAtMs", 0L)
            )
        }
        val weakObj = o.optJSONObject("weakTopics") ?: JSONObject()
        val weakMap = buildMap {
            val keys = weakObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                put(k, weakObj.optInt(k, 0))
            }
        }
        return DriveBackupSnapshot(
            schemaVersion = o.optInt("schemaVersion", SCHEMA_VERSION),
            exportedAtMs = o.optLong("exportedAtMs", 0L),
            revision = o.optLong("revision", 1L),
            userId = o.optString("userId"),
            displayName = o.optString("displayName", "Learner"),
            anchorLanguage = AnchorLanguage.parse(o.optString("anchorLanguage")),
            cefrLevel = o.optString("cefrLevel", "A1"),
            dailyMinutes = o.optInt("dailyMinutes", 10).coerceIn(5, 120),
            streakDays = o.optInt("streakDays", 0).coerceAtLeast(0),
            totalSeconds = o.optInt("totalSeconds", 0).coerceAtLeast(0),
            totalSessions = o.optInt("totalSessions", 0).coerceAtLeast(0),
            completedLessons = lessons,
            savedWords = words,
            weakTopics = weakMap
        )
    }

    /**
     * Conflict-free merge between local and remote Drive snapshots:
     *  - Union of completed lessons & saved words (never loses a learned item)
     *  - Max of streakDays, totalSeconds, totalSessions, weakTopic counts
     *  - Latest exportedAtMs wins for profile displayName / anchorLanguage / CEFR / dailyMinutes
     */
    fun mergeConflictFree(local: DriveBackupSnapshot, remote: DriveBackupSnapshot): DriveBackupSnapshot {
        val newer = if (remote.exportedAtMs >= local.exportedAtMs) remote else local
        val mergedWords = (local.savedWords + remote.savedWords)
            .groupBy { it.id.lowercase() }
            .values
            .map { candidates -> candidates.maxByOrNull { it.savedAtMs } ?: candidates.first() }
            .sortedByDescending { it.savedAtMs }
        val mergedWeak = (local.weakTopics.keys + remote.weakTopics.keys).associateWith { key ->
            maxOf(local.weakTopics[key] ?: 0, remote.weakTopics[key] ?: 0)
        }
        return DriveBackupSnapshot(
            schemaVersion = SCHEMA_VERSION,
            exportedAtMs = maxOf(local.exportedAtMs, remote.exportedAtMs),
            revision = maxOf(local.revision, remote.revision) + 1L,
            userId = newer.userId.ifBlank { local.userId },
            displayName = newer.displayName.ifBlank { local.displayName },
            anchorLanguage = newer.anchorLanguage,
            cefrLevel = newer.cefrLevel,
            dailyMinutes = newer.dailyMinutes,
            streakDays = maxOf(local.streakDays, remote.streakDays),
            totalSeconds = maxOf(local.totalSeconds, remote.totalSeconds),
            totalSessions = maxOf(local.totalSessions, remote.totalSessions),
            completedLessons = local.completedLessons + remote.completedLessons,
            savedWords = mergedWords,
            weakTopics = mergedWeak
        )
    }

    fun buildSyncPointer(
        userId: String,
        driveFileId: String,
        revision: Long,
        payloadJson: String
    ): DriveSyncPointer {
        val bytes = payloadJson.toByteArray(Charsets.UTF_8)
        return DriveSyncPointer(
            userId = userId,
            driveFileId = driveFileId,
            schemaVersion = SCHEMA_VERSION,
            revision = revision,
            sizeBytes = bytes.size.toLong(),
            sha256 = sha256Hex(bytes)
        )
    }

    /** Saves a verified offline snapshot inside app-private storage (zero permissions needed). */
    fun saveLocalSnapshot(context: Context, snapshot: DriveBackupSnapshot): DriveSyncPointer {
        val payload = buildBackupPayload(snapshot)
        val bytes = payload.toByteArray(Charsets.UTF_8)
        val dir = File(context.filesDir, "backups").apply { mkdirs() }
        val out = File(dir, BACKUP_FILENAME)
        out.writeBytes(bytes)
        return buildSyncPointer(
            userId = snapshot.userId,
            driveFileId = "local:${out.name}",
            revision = snapshot.revision,
            payloadJson = payload
        )
    }

    /**
     * Uploads or updates `speakx-backup-v2.json` inside the user's Google Drive `appDataFolder`.
     * Caller supplies an OAuth2 access token carrying [DRIVE_APPDATA_SCOPE].
     */
    suspend fun uploadToDriveAppData(
        accessToken: String,
        snapshot: DriveBackupSnapshot,
        existingFileId: String? = null
    ): Result<DriveSyncPointer> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = buildBackupPayload(snapshot)
            val payloadBytes = payload.toByteArray(Charsets.UTF_8)
            val boundary = "speakx_boundary_${System.currentTimeMillis()}"
            val metadata = JSONObject()
                .put("name", BACKUP_FILENAME)
                .apply { if (existingFileId.isNullOrBlank()) put("parents", JSONArray().put("appDataFolder")) }
                .toString()

            val bodyStream = ByteArrayOutputStream()
            bodyStream.write("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n".toByteArray(Charsets.UTF_8))
            bodyStream.write(metadata.toByteArray(Charsets.UTF_8))
            bodyStream.write("\r\n--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n".toByteArray(Charsets.UTF_8))
            bodyStream.write(payloadBytes)
            bodyStream.write("\r\n--$boundary--\r\n".toByteArray(Charsets.UTF_8))

            val safeFileId = existingFileId?.takeIf { Regex("^[A-Za-z0-9_-]{4,128}$").matches(it) }
            val isUpdate = safeFileId != null
            val endpoint = if (isUpdate) {
                "$DRIVE_UPLOAD_URL/$safeFileId?uploadType=multipart&fields=id"
            } else {
                "$DRIVE_UPLOAD_URL?uploadType=multipart&fields=id"
            }
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = if (isUpdate) "PATCH" else "POST"
                doOutput = true
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
            }
            try {
                conn.outputStream.use { it.write(bodyStream.toByteArray()) }
                val code = conn.responseCode
                if (code !in 200..299) throw IllegalStateException("Drive upload HTTP $code")
                val resp = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val fileId = JSONObject(resp).optString("id").ifBlank { throw IllegalStateException("Missing Drive file id") }
                buildSyncPointer(snapshot.userId, fileId, snapshot.revision, payload)
            } finally {
                conn.disconnect()
            }
        }
    }

    /** Finds the latest `speakx-backup-v2.json` inside `appDataFolder`, if any. */
    suspend fun findDriveBackupFileId(accessToken: String): Result<String?> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "$DRIVE_FILES_URL?spaces=appDataFolder&fields=files(id,name,modifiedTime)&q=name%3D%27$BACKUP_FILENAME%27&pageSize=1"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("Authorization", "Bearer $accessToken")
            }
            try {
                if (conn.responseCode !in 200..299) throw IllegalStateException("Drive list HTTP ${conn.responseCode}")
                val resp = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val files = JSONObject(resp).optJSONArray("files")
                if (files != null && files.length() > 0) files.optJSONObject(0)?.optString("id") else null
            } finally {
                conn.disconnect()
            }
        }
    }
}
