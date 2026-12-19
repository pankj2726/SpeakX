package com.example.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Pure-Kotlin JSON codec & SharedPreferences-backed local cache (Section 5.1, 6.2, 8.2, 8.3).
 * Does not use org.json so pure JVM unit tests can exercise serialization & transcript search without Android stubs.
 */
object LocalCacheJson {
    fun escape(value: String): String = buildString(value.length + 4) {
        for (c in value) {
            when (c) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(c)
            }
        }
    }

    fun extractStringField(jsonObj: String, key: String): String? {
        val pattern = "\"${Regex.escape(key)}\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"".toRegex()
        val match = pattern.find(jsonObj) ?: return null
        return unescape(match.groupValues[1])
    }

    fun extractLongField(jsonObj: String, key: String): Long? {
        val pattern = "\"${Regex.escape(key)}\"\\s*:\\s*(-?\\d+)".toRegex()
        return pattern.find(jsonObj)?.groupValues?.getOrNull(1)?.toLongOrNull()
    }

    fun splitTopLevelObjects(jsonArray: String): List<String> {
        val objects = mutableListOf<String>()
        var depth = 0
        var inString = false
        var escaped = false
        var objStart = -1

        for (i in jsonArray.indices) {
            val c = jsonArray[i]
            if (escaped) {
                escaped = false
                continue
            }
            if (c == '\\' && inString) {
                escaped = true
                continue
            }
            if (c == '"') {
                inString = !inString
                continue
            }
            if (inString) continue
            if (c == '{') {
                if (depth == 0) objStart = i
                depth++
            } else if (c == '}') {
                depth--
                if (depth == 0 && objStart >= 0) {
                    objects.add(jsonArray.substring(objStart, i + 1))
                    objStart = -1
                }
            }
        }
        return objects
    }

    private fun unescape(raw: String): String = buildString(raw.length) {
        var i = 0
        while (i < raw.length) {
            val c = raw[i]
            if (c == '\\' && i + 1 < raw.length) {
                when (val next = raw[i + 1]) {
                    '\\' -> append('\\')
                    '"' -> append('"')
                    'n' -> append('\n')
                    'r' -> append('\r')
                    't' -> append('\t')
                    else -> append(next)
                }
                i += 2
            } else {
                append(c)
                i++
            }
        }
    }
}

data class CachedSessionSummary(
    val id: String,
    val title: String,
    val register: String,
    val durationSeconds: Int,
    val overallScore: Int,
    val updatedAtEpochMs: Long
)

data class CachedTranscriptEntry(
    val sessionId: String,
    val title: String,
    val register: String,
    val combinedText: String,
    val savedAtEpochMs: Long
)

data class PendingSyncOperation(
    val id: String,
    val kind: String,
    val payloadJson: String,
    val createdAtEpochMs: Long
)

data class ReminderPreferences(
    val enabled: Boolean = false,
    val hour: Int = 20,
    val minute: Int = 30,
    val pausedUntilEpochMs: Long = 0L,
    val lastSentDateKey: String = ""
)

class InMemoryKeyValueStore : SpeakXLocalCache.KeyValueStore {
    private val map = linkedMapOf<String, Any>()
    override fun getBoolean(key: String, defaultValue: Boolean): Boolean =
        (map[key] as? Boolean) ?: defaultValue

    override fun putBoolean(key: String, value: Boolean) {
        map[key] = value
    }

    override fun getInt(key: String, defaultValue: Int): Int =
        (map[key] as? Int) ?: defaultValue

    override fun putInt(key: String, value: Int) {
        map[key] = value
    }

    override fun getLong(key: String, defaultValue: Long): Long =
        (map[key] as? Long) ?: defaultValue

    override fun putLong(key: String, value: Long) {
        map[key] = value
    }

    override fun getString(key: String, defaultValue: String?): String? =
        (map[key] as? String) ?: defaultValue

    override fun putString(key: String, value: String) {
        map[key] = value
    }

    override fun remove(key: String) {
        map.remove(key)
    }
}

class SharedPrefsKeyValueStore(private val prefs: SharedPreferences) : SpeakXLocalCache.KeyValueStore {
    override fun getBoolean(key: String, defaultValue: Boolean): Boolean =
        prefs.getBoolean(key, defaultValue)

    override fun putBoolean(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }

    override fun getInt(key: String, defaultValue: Int): Int =
        prefs.getInt(key, defaultValue)

    override fun putInt(key: String, value: Int) {
        prefs.edit().putInt(key, value).apply()
    }

    override fun getLong(key: String, defaultValue: Long): Long =
        prefs.getLong(key, defaultValue)

    override fun putLong(key: String, value: Long) {
        prefs.edit().putLong(key, value).apply()
    }

    override fun getString(key: String, defaultValue: String?): String? =
        prefs.getString(key, defaultValue)

    override fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    override fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }
}

class SpeakXLocalCache(private val store: KeyValueStore) {

    interface KeyValueStore {
        fun getBoolean(key: String, defaultValue: Boolean): Boolean
        fun putBoolean(key: String, value: Boolean)
        fun getInt(key: String, defaultValue: Int): Int
        fun putInt(key: String, value: Int)
        fun getLong(key: String, defaultValue: Long): Long
        fun putLong(key: String, value: Long)
        fun getString(key: String, defaultValue: String?): String?
        fun putString(key: String, value: String)
        fun remove(key: String)
    }

    companion object {
        private const val PREF_NAME = "speakx_local_cache_v1"
        private const val KEY_OFFLINE_LESSONS_READY = "offline_lessons_ready"
        private const val KEY_OFFLINE_CURRICULUM_VER = "offline_curriculum_ver"
        private const val KEY_LOW_DATA_MODE = "low_data_mode"
        private const val KEY_REDUCED_MOTION = "reduced_motion_override"
        private const val KEY_THEME_MODE = "app_theme_mode"
        private const val KEY_LIVE_PRESENTATION_MODE = "live_presentation_mode"
        private const val KEY_SESSION_SUMMARIES = "cached_session_summaries"
        private const val KEY_LOCAL_TRANSCRIPTS = "local_transcripts_index"
        private const val KEY_PENDING_WRITES = "pending_sync_writes"
        private const val KEY_VOICE_USED_DATE = "voice_used_date"
        private const val KEY_VOICE_USED_SECONDS = "voice_used_seconds"
        private const val KEY_REMINDER_ENABLED = "reminder_enabled"
        private const val KEY_REMINDER_HOUR = "reminder_hour"
        private const val KEY_REMINDER_MINUTE = "reminder_minute"
        private const val KEY_REMINDER_PAUSED_UNTIL = "reminder_paused_until"
        private const val KEY_REMINDER_LAST_DATE = "reminder_last_date"
        private const val KEY_USER_GENDER = "user_gender"
        private const val KEY_USER_AVATAR_ID = "user_avatar_id"
        private const val MAX_CACHED_SESSIONS = 20

        fun fromContext(context: Context): SpeakXLocalCache {
            val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            return SpeakXLocalCache(SharedPrefsKeyValueStore(prefs))
        }
    }

    fun isOfflineLessonsReady(): Boolean = store.getBoolean(KEY_OFFLINE_LESSONS_READY, true)

    fun setOfflineLessonsReady(ready: Boolean, curriculumVersion: String = "v1.0") {
        store.putBoolean(KEY_OFFLINE_LESSONS_READY, ready)
        store.putString(KEY_OFFLINE_CURRICULUM_VER, curriculumVersion)
    }

    fun isLowDataMode(): Boolean = store.getBoolean(KEY_LOW_DATA_MODE, false)

    fun setLowDataMode(enabled: Boolean) {
        store.putBoolean(KEY_LOW_DATA_MODE, enabled)
    }

    fun isReducedMotionOverride(): Boolean = store.getBoolean(KEY_REDUCED_MOTION, false)

    fun setReducedMotionOverride(enabled: Boolean) {
        store.putBoolean(KEY_REDUCED_MOTION, enabled)
    }

    fun getThemeMode(): String = store.getString(KEY_THEME_MODE, "light") ?: "light"

    fun setThemeMode(mode: String) {
        store.putString(KEY_THEME_MODE, mode)
    }

    fun getLivePresentationMode(): String = store.getString(KEY_LIVE_PRESENTATION_MODE, "call") ?: "call"

    fun setLivePresentationMode(mode: String) {
        store.putString(KEY_LIVE_PRESENTATION_MODE, mode)
    }

    fun getUserGender(): String = store.getString(KEY_USER_GENDER, "prefer_not_to_say") ?: "prefer_not_to_say"

    fun setUserGender(gender: String) {
        store.putString(KEY_USER_GENDER, gender)
    }

    fun getUserAvatarId(): String = store.getString(KEY_USER_AVATAR_ID, "avatar_neutral_1") ?: "avatar_neutral_1"

    fun setUserAvatarId(avatarId: String) {
        store.putString(KEY_USER_AVATAR_ID, avatarId)
    }

    fun getVoiceUsedSecondsToday(dateKey: String): Int {
        val storedDate = store.getString(KEY_VOICE_USED_DATE, "")
        return if (storedDate == dateKey) store.getInt(KEY_VOICE_USED_SECONDS, 0) else 0
    }

    fun addVoiceUsedSecondsToday(dateKey: String, deltaSeconds: Int): Int {
        val current = getVoiceUsedSecondsToday(dateKey)
        val updated = current + deltaSeconds.coerceAtLeast(0)
        store.putString(KEY_VOICE_USED_DATE, dateKey)
        store.putInt(KEY_VOICE_USED_SECONDS, updated)
        return updated
    }

    fun getReminderPreferences(): ReminderPreferences = ReminderPreferences(
        enabled = store.getBoolean(KEY_REMINDER_ENABLED, false),
        hour = store.getInt(KEY_REMINDER_HOUR, 20),
        minute = store.getInt(KEY_REMINDER_MINUTE, 30),
        pausedUntilEpochMs = store.getLong(KEY_REMINDER_PAUSED_UNTIL, 0L),
        lastSentDateKey = store.getString(KEY_REMINDER_LAST_DATE, "").orEmpty()
    )

    fun saveReminderPreferences(prefs: ReminderPreferences) {
        store.putBoolean(KEY_REMINDER_ENABLED, prefs.enabled)
        store.putInt(KEY_REMINDER_HOUR, prefs.hour.coerceIn(0, 23))
        store.putInt(KEY_REMINDER_MINUTE, prefs.minute.coerceIn(0, 59))
        store.putLong(KEY_REMINDER_PAUSED_UNTIL, prefs.pausedUntilEpochMs)
        store.putString(KEY_REMINDER_LAST_DATE, prefs.lastSentDateKey)
    }

    fun cacheSessionSummary(summary: CachedSessionSummary) {
        val existing = getCachedSessionSummaries()
            .filterNot { it.id == summary.id }
            .toMutableList()
        existing.add(0, summary)
        val trimmed = existing.take(MAX_CACHED_SESSIONS)
        val encoded = trimmed.joinToString(prefix = "[", postfix = "]", separator = ",") { s ->
            "{\"id\":\"${LocalCacheJson.escape(s.id)}\"," +
                "\"title\":\"${LocalCacheJson.escape(s.title)}\"," +
                "\"register\":\"${LocalCacheJson.escape(s.register)}\"," +
                "\"durationSeconds\":${s.durationSeconds}," +
                "\"overallScore\":${s.overallScore}," +
                "\"updatedAtEpochMs\":${s.updatedAtEpochMs}}"
        }
        store.putString(KEY_SESSION_SUMMARIES, encoded)
    }

    fun getCachedSessionSummaries(): List<CachedSessionSummary> {
        val raw = store.getString(KEY_SESSION_SUMMARIES, null) ?: return emptyList()
        return LocalCacheJson.splitTopLevelObjects(raw).mapNotNull { obj ->
            val id = LocalCacheJson.extractStringField(obj, "id") ?: return@mapNotNull null
            CachedSessionSummary(
                id = id,
                title = LocalCacheJson.extractStringField(obj, "title").orEmpty(),
                register = LocalCacheJson.extractStringField(obj, "register").orEmpty(),
                durationSeconds = (LocalCacheJson.extractLongField(obj, "durationSeconds") ?: 0L).toInt(),
                overallScore = (LocalCacheJson.extractLongField(obj, "overallScore") ?: 0L).toInt(),
                updatedAtEpochMs = LocalCacheJson.extractLongField(obj, "updatedAtEpochMs") ?: 0L
            )
        }
    }

    fun saveLocalTranscript(entry: CachedTranscriptEntry) {
        val all = getAllLocalTranscripts()
            .filterNot { it.sessionId == entry.sessionId }
            .toMutableList()
        all.add(0, entry)
        persistTranscripts(all.take(100))
    }

    fun getAllLocalTranscripts(): List<CachedTranscriptEntry> {
        val raw = store.getString(KEY_LOCAL_TRANSCRIPTS, null) ?: return emptyList()
        return LocalCacheJson.splitTopLevelObjects(raw).mapNotNull { obj ->
            val id = LocalCacheJson.extractStringField(obj, "sessionId") ?: return@mapNotNull null
            CachedTranscriptEntry(
                sessionId = id,
                title = LocalCacheJson.extractStringField(obj, "title").orEmpty(),
                register = LocalCacheJson.extractStringField(obj, "register").orEmpty(),
                combinedText = LocalCacheJson.extractStringField(obj, "combinedText").orEmpty(),
                savedAtEpochMs = LocalCacheJson.extractLongField(obj, "savedAtEpochMs") ?: 0L
            )
        }
    }

    /**
     * Runs strictly on-device without transmitting transcripts or search queries over the network.
     */
    fun searchLocalTranscripts(query: String): List<CachedTranscriptEntry> {
        val clean = query.trim()
        if (clean.isEmpty()) return emptyList()
        return getAllLocalTranscripts().filter { entry ->
            entry.title.contains(clean, ignoreCase = true) ||
                entry.combinedText.contains(clean, ignoreCase = true) ||
                entry.register.contains(clean, ignoreCase = true)
        }
    }

    fun deleteSessionLocal(sessionId: String) {
        val summaries = getCachedSessionSummaries().filterNot { it.id == sessionId }
        val encodedSummaries = summaries.joinToString(prefix = "[", postfix = "]", separator = ",") { s ->
            "{\"id\":\"${LocalCacheJson.escape(s.id)}\"," +
                "\"title\":\"${LocalCacheJson.escape(s.title)}\"," +
                "\"register\":\"${LocalCacheJson.escape(s.register)}\"," +
                "\"durationSeconds\":${s.durationSeconds}," +
                "\"overallScore\":${s.overallScore}," +
                "\"updatedAtEpochMs\":${s.updatedAtEpochMs}}"
        }
        store.putString(KEY_SESSION_SUMMARIES, encodedSummaries)

        val transcripts = getAllLocalTranscripts().filterNot { it.sessionId == sessionId }
        persistTranscripts(transcripts)
    }

    private fun persistTranscripts(list: List<CachedTranscriptEntry>) {
        val encoded = list.joinToString(prefix = "[", postfix = "]", separator = ",") { t ->
            "{\"sessionId\":\"${LocalCacheJson.escape(t.sessionId)}\"," +
                "\"title\":\"${LocalCacheJson.escape(t.title)}\"," +
                "\"register\":\"${LocalCacheJson.escape(t.register)}\"," +
                "\"combinedText\":\"${LocalCacheJson.escape(t.combinedText)}\"," +
                "\"savedAtEpochMs\":${t.savedAtEpochMs}}"
        }
        store.putString(KEY_LOCAL_TRANSCRIPTS, encoded)
    }

    fun enqueuePendingWrite(op: PendingSyncOperation) {
        val current = getPendingWrites().filterNot { it.id == op.id }.toMutableList()
        current.add(op)
        persistPendingWrites(current)
    }

    fun getPendingWrites(): List<PendingSyncOperation> {
        val raw = store.getString(KEY_PENDING_WRITES, null) ?: return emptyList()
        return LocalCacheJson.splitTopLevelObjects(raw).mapNotNull { obj ->
            val id = LocalCacheJson.extractStringField(obj, "id") ?: return@mapNotNull null
            PendingSyncOperation(
                id = id,
                kind = LocalCacheJson.extractStringField(obj, "kind").orEmpty(),
                payloadJson = LocalCacheJson.extractStringField(obj, "payloadJson").orEmpty(),
                createdAtEpochMs = LocalCacheJson.extractLongField(obj, "createdAtEpochMs") ?: 0L
            )
        }
    }

    fun markPendingWriteSynced(opId: String) {
        persistPendingWrites(getPendingWrites().filterNot { it.id == opId })
    }

    private fun persistPendingWrites(list: List<PendingSyncOperation>) {
        val encoded = list.joinToString(prefix = "[", postfix = "]", separator = ",") { w ->
            "{\"id\":\"${LocalCacheJson.escape(w.id)}\"," +
                "\"kind\":\"${LocalCacheJson.escape(w.kind)}\"," +
                "\"payloadJson\":\"${LocalCacheJson.escape(w.payloadJson)}\"," +
                "\"createdAtEpochMs\":${w.createdAtEpochMs}}"
        }
        store.putString(KEY_PENDING_WRITES, encoded)
    }

    /**
     * Clears personal transcripts, cached session summaries, pending writes, and voice counters
     * on sign-out or account deletion while keeping non-personal offline curriculum toggle.
     */
    fun clearPersonalDataOnSignOut() {
        store.remove(KEY_SESSION_SUMMARIES)
        store.remove(KEY_LOCAL_TRANSCRIPTS)
        store.remove(KEY_PENDING_WRITES)
        store.remove(KEY_VOICE_USED_DATE)
        store.remove(KEY_VOICE_USED_SECONDS)
        store.remove(KEY_USER_GENDER)
        store.remove(KEY_USER_AVATAR_ID)
    }
}
