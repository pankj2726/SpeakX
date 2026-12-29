package com.example.data

import android.content.Context
import androidx.annotation.DrawableRes
import com.example.R

/**
 * Canonical mapping between SpeakX tutor cards and the 4 official Gemini Live / TTS voices:
 * Koda, Polaris, Eris, and Equinox. Legacy saved IDs safely migrate to these 4 voices so
 * upgrading users never lose state, while every selector and active call stays strictly locked.
 */
enum class GeminiVoiceId(
    val coachId: String,
    val modelVoiceName: String,
    val tutorId: String,
    val isFemale: Boolean,
    val toneDescriptor: String
) {
    KODA("koda", "Koda", "speakx-tutor-koda", isFemale = false, toneDescriptor = "Warm & Relaxed"),
    POLARIS("polaris", "Polaris", "speakx-tutor-polaris", isFemale = false, toneDescriptor = "Crisp & Formal"),
    ERIS("eris", "Eris", "speakx-tutor-eris", isFemale = true, toneDescriptor = "Steady & Clear"),
    EQUINOX("equinox", "Equinox", "speakx-tutor-equinox", isFemale = true, toneDescriptor = "Expressive");

    companion object {
        private val LEGACY_MAP = mapOf(
            "charon" to KODA, "puck" to KODA, "arjun" to KODA, "rohan" to KODA,
            "orus" to POLARIS, "fenrir" to POLARIS,
            "kore" to ERIS, "zephyr" to ERIS, "ananya" to ERIS,
            "aoede" to EQUINOX, "leda" to EQUINOX, "kavya" to EQUINOX
        )

        fun fromRawOrNull(raw: String): GeminiVoiceId? {
            val clean = raw.trim().lowercase().removePrefix("speakx-tutor-")
            if (clean.isEmpty()) return null
            return entries.firstOrNull {
                it.coachId == clean || it.modelVoiceName.equals(clean, ignoreCase = true)
            } ?: LEGACY_MAP[clean]
        }
    }
}

/**
 * Immutable voice binding passed end-to-end across UI, ViewModel, pre-warm cache, and Gemini Live.
 * Guarantees coachId, tutorId, displayName, and modelVoiceName can never drift apart.
 */
data class TutorVoiceBinding(
    val coachId: String,
    val tutorId: String,
    val displayName: String,
    val modelVoiceName: String,
    val isFemale: Boolean
) {
    companion object {
        fun from(voiceId: GeminiVoiceId): TutorVoiceBinding = TutorVoiceBinding(
            coachId = voiceId.coachId,
            tutorId = voiceId.tutorId,
            displayName = voiceId.modelVoiceName,
            modelVoiceName = voiceId.modelVoiceName,
            isFemale = voiceId.isFemale
        )
    }
}

/** All live Gemini voice modes subject to strict Tutor ID-to-voice locking. */
enum class LiveSessionMode {
    TUTOR,
    INTERVIEW,
    TRANSLATOR
}

/** A selectable official Gemini prebuilt voice with a stable SpeakX Tutor ID. */
data class VoiceCoach(
    val id: String,
    val name: String,
    val geminiVoice: String,
    @param:DrawableRes val portraitRes: Int,
    val tutorId: String = "speakx-tutor-$id",
    val genderLabel: String = "Neutral",
    val toneDescriptor: String = "Clear",
    val roleTag: String = "Tutor",
    val description: String = "AI English tutor with optional Hindi/Hinglish hints.",
    val accentLocale: String = "en-GB",
    val voiceId: GeminiVoiceId = GeminiVoiceId.fromRawOrNull(id) ?: GeminiVoiceId.KODA
) {
    fun toVoiceBinding(): TutorVoiceBinding = TutorVoiceBinding.from(voiceId)
}

object VoiceCoaches {

    // Exactly 4 official Gemini Live / TTS voices requested: Koda, Polaris, Eris, Equinox
    val all = listOf(
        VoiceCoach(
            id = GeminiVoiceId.KODA.coachId,
            name = GeminiVoiceId.KODA.modelVoiceName,
            geminiVoice = GeminiVoiceId.KODA.modelVoiceName,
            portraitRes = R.drawable.img_avatar_09,
            tutorId = GeminiVoiceId.KODA.tutorId,
            genderLabel = "Male",
            toneDescriptor = GeminiVoiceId.KODA.toneDescriptor,
            roleTag = "Modern British · Daily Fluency",
            description = "Smooth, conversational English & Hindi coach for everyday speaking.",
            accentLocale = "en-GB",
            voiceId = GeminiVoiceId.KODA
        ),
        VoiceCoach(
            id = GeminiVoiceId.POLARIS.coachId,
            name = GeminiVoiceId.POLARIS.modelVoiceName,
            geminiVoice = GeminiVoiceId.POLARIS.modelVoiceName,
            portraitRes = R.drawable.img_avatar_14,
            tutorId = GeminiVoiceId.POLARIS.tutorId,
            genderLabel = "Male",
            toneDescriptor = GeminiVoiceId.POLARIS.toneDescriptor,
            roleTag = "British RP · Workplace",
            description = "Articulate, formal English & Hindi coach for interviews and presentations.",
            accentLocale = "en-GB",
            voiceId = GeminiVoiceId.POLARIS
        ),
        VoiceCoach(
            id = GeminiVoiceId.ERIS.coachId,
            name = GeminiVoiceId.ERIS.modelVoiceName,
            geminiVoice = GeminiVoiceId.ERIS.modelVoiceName,
            portraitRes = R.drawable.img_avatar_01,
            tutorId = GeminiVoiceId.ERIS.tutorId,
            genderLabel = "Female",
            toneDescriptor = GeminiVoiceId.ERIS.toneDescriptor,
            roleTag = "Scottish · Pronunciation",
            description = "Steady, grounded English & Hindi mentor with calm, clear pacing.",
            accentLocale = "en-GB",
            voiceId = GeminiVoiceId.ERIS
        ),
        VoiceCoach(
            id = GeminiVoiceId.EQUINOX.coachId,
            name = GeminiVoiceId.EQUINOX.modelVoiceName,
            geminiVoice = GeminiVoiceId.EQUINOX.modelVoiceName,
            portraitRes = R.drawable.img_avatar_04,
            tutorId = GeminiVoiceId.EQUINOX.tutorId,
            genderLabel = "Female",
            toneDescriptor = GeminiVoiceId.EQUINOX.toneDescriptor,
            roleTag = "Merseyside · Natural Chat",
            description = "Expressive, upbeat English & Hindi partner for real-world roleplay.",
            accentLocale = "en-GB",
            voiceId = GeminiVoiceId.EQUINOX
        )
    )

    fun byId(id: String): VoiceCoach {
        val resolved = GeminiVoiceId.fromRawOrNull(id) ?: return all.first()
        return all.firstOrNull { it.voiceId == resolved } ?: all.first()
    }

    /** Strictly resolves the exact official Gemini prebuilt voice name for the requested coach. */
    fun strictVoiceForCoach(coachId: String, fallbackVoice: String): String {
        val byCoach = GeminiVoiceId.fromRawOrNull(coachId)
        if (byCoach != null) return byCoach.modelVoiceName
        val byFallback = GeminiVoiceId.fromRawOrNull(fallbackVoice)
        return byFallback?.modelVoiceName ?: GeminiVoiceId.KODA.modelVoiceName
    }

    /** Returns the canonical immutable SpeakX Tutor ID locked to a coach or voice name. */
    fun strictTutorIdFor(coachIdOrVoice: String): String =
        (GeminiVoiceId.fromRawOrNull(coachIdOrVoice) ?: GeminiVoiceId.KODA).tutorId

    /** Resolves an immutable [TutorVoiceBinding] from any coach ID, tutor ID, or voice name. */
    fun bindingFor(coachIdOrVoice: String): TutorVoiceBinding =
        TutorVoiceBinding.from(GeminiVoiceId.fromRawOrNull(coachIdOrVoice) ?: GeminiVoiceId.KODA)

    /** Resolves a binding strictly from coachId first, falling back only if coachId is unrecognized. */
    fun strictBindingFor(coachId: String, fallbackVoice: String = ""): TutorVoiceBinding {
        val resolved = GeminiVoiceId.fromRawOrNull(coachId)
            ?: GeminiVoiceId.fromRawOrNull(fallbackVoice)
            ?: GeminiVoiceId.KODA
        return TutorVoiceBinding.from(resolved)
    }

    /** Returns true ONLY when the backend voice name matches the exact learner-selected tutor. */
    fun verifyLockedVoice(selectedCoachId: String, backendVoiceName: String): Boolean {
        val expected = GeminiVoiceId.fromRawOrNull(selectedCoachId) ?: return false
        val actual = GeminiVoiceId.fromRawOrNull(backendVoiceName) ?: return false
        return expected == actual
    }

    /** Wraps any mode prompt with the immutable Tutor ID, spoken name, and bilingual voice rules. */
    fun buildIdentityLockedPrompt(
        binding: TutorVoiceBinding,
        basePrompt: String,
        mode: LiveSessionMode,
        extraContext: String = ""
    ): String {
        val modeNote = when (mode) {
            LiveSessionMode.TUTOR -> "Mode: Live English & Hindi Tutor."
            LiveSessionMode.INTERVIEW -> "Mode: Live Job Interview Coach. Ask realistic interview questions one at a time, speak English by default with brief Hindi/Hinglish help only when needed."
            LiveSessionMode.TRANSLATOR -> "Mode: Live Spoken Translator. Translate immediately and naturally without chatting."
        }
        val extra = extraContext.trim().takeIf { it.isNotEmpty() }?.let { "\n$it" }.orEmpty()
        return "${basePrompt.trim()}\n\n$modeNote\nLOCKED TUTOR IDENTITY: Your name is ${binding.displayName} (ID: ${binding.tutorId}, Voice: ${binding.modelVoiceName}). Always identify yourself ONLY as ${binding.displayName}, never as any other voice or tutor. Speak both English and Hindi fluently. Never claim a native Indian English accent.$extra"
    }

    fun isFemaleVoice(voiceName: String): Boolean =
        (GeminiVoiceId.fromRawOrNull(voiceName) ?: GeminiVoiceId.KODA).isFemale

    /** Bilingual English + Hindi preview sample clearly introducing the locked AI voice. */
    fun previewLine(coach: VoiceCoach): String =
        "Hi! I am ${coach.geminiVoice}, your AI English tutor on SpeakX. मैं English और हिंदी दोनों में आपकी practice करवा सकता हूँ।"

    fun buildSystemPrompt(
        coach: VoiceCoach,
        nickname: String,
        age: Int,
        anchor: AnchorLanguage,
        goals: Set<Goal>,
        topic: String,
        context: Context? = null,
        level: String = UserRepository.DEFAULT_LEVEL,
        previousSummary: String = ""
    ): String {
        val binding = coach.toVoiceBinding()
        val base = TutorPromptConfig.build(
            context = context,
            level = level,
            lessonTopic = topic,
            anchor = anchor,
            previousSummary = previousSummary,
            voiceName = binding.modelVoiceName,
            tutorId = binding.tutorId
        )
        val extra = buildString {
            if (goals.isNotEmpty()) {
                append("Learner goals: ${goals.joinToString(", ") { it.title }}.")
            }
            nickname.trim().takeIf { it.isNotBlank() }?.let {
                if (isNotEmpty()) append('\n')
                append("Learner preferred name: $it (use respectfully, never ask for more personal details).")
            }
        }
        return if (base.contains("LOCKED TUTOR IDENTITY:")) {
            if (extra.isBlank()) base else "$base\n$extra"
        } else {
            buildIdentityLockedPrompt(binding, base, LiveSessionMode.TUTOR, extra)
        }
    }

    fun buildOpeningDirective(coach: VoiceCoach, nickname: String, topic: String): String {
        val binding = coach.toVoiceBinding()
        val safeName = nickname.trim().ifBlank { "there" }
        return if (topic.isNotBlank()) {
            "Greet the learner warmly right now in short simple English (with a brief welcoming Hindi phrase if helpful) and disclose you are an AI tutor. Say: Hi $safeName! I am ${binding.displayName}, your AI English tutor. Today we'll practice \"$topic\". Are you ready to start?"
        } else {
            "Greet the learner warmly right now in short simple English (and remind them you can help in Hindi anytime) and disclose you are an AI tutor. Say: Hi $safeName! I am ${binding.displayName}, your AI English tutor. What would you like to practice today?"
        }
    }

    /** Context-aware Hindi + English fallback reply when offline. */
    fun localCoachReply(
        coach: VoiceCoach,
        nickname: String,
        userSpeech: String,
        turnCount: Int
    ): String {
        val name = nickname.trim().ifBlank { "दोस्त" }
        val lower = userSpeech.lowercase()
        return when {
            lower.contains("code") || lower.contains("python") || lower.contains("java") || lower.contains("math") ||
                lower.contains("calculate") || lower.contains("equation") || lower.contains("stock") ||
                lower.contains("crypto") || lower.contains("medicine") || lower.contains("news") || lower.contains("election") ->
                "माफ़ कीजिए $name, मैं ${coach.geminiVoice} हूँ और केवल आपकी English speaking practice में मदद कर सकता हूँ। चलिए कोई English sentence बोलते हैं।"
            else ->
                "बहुत अच्छा $name! मैं ${coach.geminiVoice} हूँ। आप अपनी बात हिंदी में सोचकर एक आसान English sentence में बोलकर दिखाइए।"
        }
    }
}
