package com.example.data

import android.content.Context
import androidx.annotation.DrawableRes
import com.example.R

/**
 * Canonical mapping between SpeakX frontend tutor cards and official Gemini prebuilt voice IDs.
 * Every Live WebSocket, TTS, and fallback call resolves through this enum so the wrong voice
 * can never speak for a selected tutor (e.g. Kore never speaks for Aoede, Charon never speaks for Puck).
 */
enum class GeminiVoiceId(
    val coachId: String,
    val modelVoiceName: String,
    val tutorId: String,
    val isFemale: Boolean,
    val toneDescriptor: String
) {
    KORE("kore", "Kore", "speakx-tutor-kore", isFemale = true, toneDescriptor = "Firm"),
    AOEDE("aoede", "Aoede", "speakx-tutor-aoede", isFemale = true, toneDescriptor = "Breezy"),
    CHARON("charon", "Charon", "speakx-tutor-charon", isFemale = false, toneDescriptor = "Informative"),
    PUCK("puck", "Puck", "speakx-tutor-puck", isFemale = false, toneDescriptor = "Upbeat"),
    ZEPHYR("zephyr", "Zephyr", "speakx-tutor-zephyr", isFemale = true, toneDescriptor = "Bright"),
    LEDA("leda", "Leda", "speakx-tutor-leda", isFemale = true, toneDescriptor = "Youthful"),
    FENRIR("fenrir", "Fenrir", "speakx-tutor-fenrir", isFemale = false, toneDescriptor = "Excitable"),
    ORUS("orus", "Orus", "speakx-tutor-orus", isFemale = false, toneDescriptor = "Firm");

    companion object {
        fun fromRawOrNull(raw: String): GeminiVoiceId? {
            val clean = raw.trim()
            if (clean.isEmpty()) return null
            return entries.firstOrNull {
                it.coachId.equals(clean, ignoreCase = true) ||
                    it.modelVoiceName.equals(clean, ignoreCase = true) ||
                    it.tutorId.equals(clean, ignoreCase = true)
            }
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
    val accentLocale: String = "en-IN",
    val voiceId: GeminiVoiceId = GeminiVoiceId.fromRawOrNull(id) ?: GeminiVoiceId.KORE
) {
    fun toVoiceBinding(): TutorVoiceBinding = TutorVoiceBinding.from(voiceId)
}

object VoiceCoaches {

    // 8 official Gemini prebuilt Voice IDs (verified against Gemini Live / TTS prebuiltVoiceConfig)
    val all = listOf(
        VoiceCoach(
            id = GeminiVoiceId.KORE.coachId,
            name = GeminiVoiceId.KORE.modelVoiceName,
            geminiVoice = GeminiVoiceId.KORE.modelVoiceName,
            portraitRes = R.drawable.img_avatar_01,
            tutorId = GeminiVoiceId.KORE.tutorId,
            genderLabel = "Female",
            toneDescriptor = GeminiVoiceId.KORE.toneDescriptor,
            roleTag = "Warm & Clear",
            description = "Calm Hindi & Indian English coach for daily fluency.",
            voiceId = GeminiVoiceId.KORE
        ),
        VoiceCoach(
            id = GeminiVoiceId.AOEDE.coachId,
            name = GeminiVoiceId.AOEDE.modelVoiceName,
            geminiVoice = GeminiVoiceId.AOEDE.modelVoiceName,
            portraitRes = R.drawable.img_avatar_04,
            tutorId = GeminiVoiceId.AOEDE.tutorId,
            genderLabel = "Female",
            toneDescriptor = GeminiVoiceId.AOEDE.toneDescriptor,
            roleTag = "Friendly & Bright",
            description = "Upbeat Hindi & English coach for everyday confidence.",
            voiceId = GeminiVoiceId.AOEDE
        ),
        VoiceCoach(
            id = GeminiVoiceId.CHARON.coachId,
            name = GeminiVoiceId.CHARON.modelVoiceName,
            geminiVoice = GeminiVoiceId.CHARON.modelVoiceName,
            portraitRes = R.drawable.img_avatar_09,
            tutorId = GeminiVoiceId.CHARON.tutorId,
            genderLabel = "Male",
            toneDescriptor = GeminiVoiceId.CHARON.toneDescriptor,
            roleTag = "Formal & Crisp",
            description = "Polished Hindi & English workplace and interview coach.",
            voiceId = GeminiVoiceId.CHARON
        ),
        VoiceCoach(
            id = GeminiVoiceId.PUCK.coachId,
            name = GeminiVoiceId.PUCK.modelVoiceName,
            geminiVoice = GeminiVoiceId.PUCK.modelVoiceName,
            portraitRes = R.drawable.img_avatar_13,
            tutorId = GeminiVoiceId.PUCK.tutorId,
            genderLabel = "Male",
            toneDescriptor = GeminiVoiceId.PUCK.toneDescriptor,
            roleTag = "Energetic & Sharp",
            description = "Fast-paced Hindi & English practice partner for fluency.",
            voiceId = GeminiVoiceId.PUCK
        ),
        VoiceCoach(
            id = GeminiVoiceId.ZEPHYR.coachId,
            name = GeminiVoiceId.ZEPHYR.modelVoiceName,
            geminiVoice = GeminiVoiceId.ZEPHYR.modelVoiceName,
            portraitRes = R.drawable.img_avatar_02,
            tutorId = GeminiVoiceId.ZEPHYR.tutorId,
            genderLabel = "Female",
            toneDescriptor = GeminiVoiceId.ZEPHYR.toneDescriptor,
            roleTag = "Clear & Encouraging",
            description = "Gentle Hindi & English pronunciation mentor for beginners.",
            voiceId = GeminiVoiceId.ZEPHYR
        ),
        VoiceCoach(
            id = GeminiVoiceId.LEDA.coachId,
            name = GeminiVoiceId.LEDA.modelVoiceName,
            geminiVoice = GeminiVoiceId.LEDA.modelVoiceName,
            portraitRes = R.drawable.img_avatar_05,
            tutorId = GeminiVoiceId.LEDA.tutorId,
            genderLabel = "Female",
            toneDescriptor = GeminiVoiceId.LEDA.toneDescriptor,
            roleTag = "Light & Natural",
            description = "Relaxed Hindi & English guide for social and campus talk.",
            voiceId = GeminiVoiceId.LEDA
        ),
        VoiceCoach(
            id = GeminiVoiceId.FENRIR.coachId,
            name = GeminiVoiceId.FENRIR.modelVoiceName,
            geminiVoice = GeminiVoiceId.FENRIR.modelVoiceName,
            portraitRes = R.drawable.img_avatar_10,
            tutorId = GeminiVoiceId.FENRIR.tutorId,
            genderLabel = "Male",
            toneDescriptor = GeminiVoiceId.FENRIR.toneDescriptor,
            roleTag = "Dynamic & Engaging",
            description = "Expressive Hindi & English roleplay and storytelling coach.",
            voiceId = GeminiVoiceId.FENRIR
        ),
        VoiceCoach(
            id = GeminiVoiceId.ORUS.coachId,
            name = GeminiVoiceId.ORUS.modelVoiceName,
            geminiVoice = GeminiVoiceId.ORUS.modelVoiceName,
            portraitRes = R.drawable.img_avatar_14,
            tutorId = GeminiVoiceId.ORUS.tutorId,
            genderLabel = "Male",
            toneDescriptor = GeminiVoiceId.ORUS.toneDescriptor,
            roleTag = "Executive & Direct",
            description = "Confident Hindi & English presentation and leadership coach.",
            voiceId = GeminiVoiceId.ORUS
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
        return byFallback?.modelVoiceName ?: GeminiVoiceId.KORE.modelVoiceName
    }

    /** Returns the canonical immutable SpeakX Tutor ID locked to a coach or voice name. */
    fun strictTutorIdFor(coachIdOrVoice: String): String =
        (GeminiVoiceId.fromRawOrNull(coachIdOrVoice) ?: GeminiVoiceId.KORE).tutorId

    /** Resolves an immutable [TutorVoiceBinding] from any coach ID, tutor ID, or voice name. */
    fun bindingFor(coachIdOrVoice: String): TutorVoiceBinding =
        TutorVoiceBinding.from(GeminiVoiceId.fromRawOrNull(coachIdOrVoice) ?: GeminiVoiceId.KORE)

    /** Resolves a binding strictly from coachId first, falling back only if coachId is unrecognized. */
    fun strictBindingFor(coachId: String, fallbackVoice: String = ""): TutorVoiceBinding {
        val resolved = GeminiVoiceId.fromRawOrNull(coachId)
            ?: GeminiVoiceId.fromRawOrNull(fallbackVoice)
            ?: GeminiVoiceId.KORE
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
        (GeminiVoiceId.fromRawOrNull(voiceName) ?: GeminiVoiceId.KORE).isFemale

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
