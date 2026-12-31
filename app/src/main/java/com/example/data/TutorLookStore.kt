package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Optional visual avatar looks for the 4 locked tutors (Koda, Polaris, Eris, Equinox).
 * Changing a tutor's look NEVER changes its locked GeminiVoiceId or backend voice binding.
 */
enum class TutorLook(val id: String, val label: String) {
    CLASSIC_ORB("classic_orb", "Classic Orb"),
    HEART("heart", "Heart"),
    GENTLEMAN("gentleman", "Gentleman"),
    FROG("frog", "Frog"),
    MUSIC_LOVER("music_lover", "Music lover"),
    CLASSIC_DOT("classic_dot", "Classic Dot");

    companion object {
        fun fromId(raw: String?): TutorLook =
            entries.firstOrNull { it.id == raw } ?: CLASSIC_ORB
    }
}

/**
 * Lightweight per-tutor look persistence backed by `journal_v1` SharedPreferences
 * and a reactive StateFlow so wardrobe changes reflect instantaneously across screens.
 */
object TutorLookStore {
    private const val PREFS_NAME = "journal_v1"
    private const val KEY_PREFIX = "tutor_look_"

    private val _looks = MutableStateFlow<Map<String, TutorLook>>(emptyMap())
    val looks: StateFlow<Map<String, TutorLook>> = _looks.asStateFlow()

    @Volatile
    private var loaded = false

    private fun canonicalCoachKey(coachId: String): String =
        (GeminiVoiceId.fromRawOrNull(coachId) ?: GeminiVoiceId.KODA).coachId

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val map = GeminiVoiceId.entries.associate { v ->
                v.coachId to TutorLook.fromId(prefs.getString(KEY_PREFIX + v.coachId, null))
            }
            _looks.value = map
            loaded = true
        }
    }

    fun get(coachId: String, map: Map<String, TutorLook> = _looks.value): TutorLook =
        map[canonicalCoachKey(coachId)] ?: TutorLook.CLASSIC_ORB

    fun set(context: Context, coachId: String, look: TutorLook) {
        val key = canonicalCoachKey(coachId)
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PREFIX + key, look.id)
            .apply()
        _looks.value = _looks.value + (key to look)
        loaded = true
    }

    /** Test helper to reset in-memory cache cleanly between unit tests. */
    internal fun resetForTest() {
        _looks.value = emptyMap()
        loaded = false
    }
}
