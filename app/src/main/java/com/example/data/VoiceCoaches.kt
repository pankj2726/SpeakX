package com.example.data

import androidx.annotation.DrawableRes
import com.example.R

data class VoiceCoach(
    val id: String,
    val name: String,
    val geminiVoice: String,
    val gender: UserGender,
    val styleLabel: String,
    val tagline: String,
    val accentLabel: String,
    val activityLabel: String,
    val defaultTopic: String,
    val personaInstruction: String,
    val sampleOpener: String,
    @param:DrawableRes val portraitRes: Int
)

/**
 * 4 official Gemini Voices (Kore, Aoede, Charon, Puck) unified under one dignified,
 * respectful SpeakX English & Hinglish Tutor persona. Users pick 1 voice during setup
 * and can change it anytime in Profile -> Voice Settings.
 */
object VoiceCoaches {

    private const val UNIFIED_TUTOR_INSTRUCTION =
        "You are an honoured, polite, and responsible SpeakX English and Hinglish Tutor and Mentor speaking in a clear Indian English accent. Maintain a calm, respectful, dignified tone—never cheesy, never flirty, never overly casual, and never using gimmicks or jokes."

    val all: List<VoiceCoach> = listOf(
        VoiceCoach(
            id = "kore",
            name = "Kore",
            geminiVoice = "Kore",
            gender = UserGender.FEMALE,
            styleLabel = "Female · Indian English",
            tagline = "Clear, respectful English & Hinglish mentoring.",
            accentLabel = "INDIAN ENGLISH",
            activityLabel = "English & Hinglish Tutor",
            defaultTopic = "",
            personaInstruction = UNIFIED_TUTOR_INSTRUCTION,
            sampleOpener = "Hello {name}. I am your SpeakX English and Hinglish tutor. What would you like to practice today?",
            portraitRes = R.drawable.img_avatar_01
        ),
        VoiceCoach(
            id = "aoede",
            name = "Aoede",
            geminiVoice = "Aoede",
            gender = UserGender.FEMALE,
            styleLabel = "Female · Indian English",
            tagline = "Clear, respectful English & Hinglish mentoring.",
            accentLabel = "INDIAN ENGLISH",
            activityLabel = "English & Hinglish Tutor",
            defaultTopic = "",
            personaInstruction = UNIFIED_TUTOR_INSTRUCTION,
            sampleOpener = "Hello {name}. I am your SpeakX English and Hinglish tutor. What would you like to practice today?",
            portraitRes = R.drawable.img_avatar_04
        ),
        VoiceCoach(
            id = "charon",
            name = "Charon",
            geminiVoice = "Charon",
            gender = UserGender.MALE,
            styleLabel = "Male · Indian English",
            tagline = "Clear, respectful English & Hinglish mentoring.",
            accentLabel = "INDIAN ENGLISH",
            activityLabel = "English & Hinglish Tutor",
            defaultTopic = "",
            personaInstruction = UNIFIED_TUTOR_INSTRUCTION,
            sampleOpener = "Hello {name}. I am your SpeakX English and Hinglish tutor. What would you like to practice today?",
            portraitRes = R.drawable.img_avatar_09
        ),
        VoiceCoach(
            id = "puck",
            name = "Puck",
            geminiVoice = "Puck",
            gender = UserGender.MALE,
            styleLabel = "Male · Indian English",
            tagline = "Clear, respectful English & Hinglish mentoring.",
            accentLabel = "INDIAN ENGLISH",
            activityLabel = "English & Hinglish Tutor",
            defaultTopic = "",
            personaInstruction = UNIFIED_TUTOR_INSTRUCTION,
            sampleOpener = "Hello {name}. I am your SpeakX English and Hinglish tutor. What would you like to practice today?",
            portraitRes = R.drawable.img_avatar_13
        )
    )

    fun byId(id: String): VoiceCoach =
        all.firstOrNull { it.id.equals(id, ignoreCase = true) || it.geminiVoice.equals(id, ignoreCase = true) }
            ?: all.first()

    /** Strictly resolves a matching Gemini voice name (Female: Kore/Aoede, Male: Charon/Puck). */
    fun voiceForGender(gender: UserGender, preferredVoice: String? = null): String {
        val matching = all.filter { it.gender == gender }
        if (preferredVoice != null && matching.any { it.geminiVoice.equals(preferredVoice, ignoreCase = true) }) {
            return matching.first { it.geminiVoice.equals(preferredVoice, ignoreCase = true) }.geminiVoice
        }
        return matching.firstOrNull()?.geminiVoice ?: "Kore"
    }

    fun isMaleVoice(voiceName: String): Boolean =
        all.any { it.gender == UserGender.MALE && it.geminiVoice.equals(voiceName, ignoreCase = true) }

    fun strictVoiceForCoach(coachId: String, fallbackVoice: String): String =
        all.firstOrNull {
            it.id.equals(coachId, ignoreCase = true) || it.geminiVoice.equals(coachId, ignoreCase = true)
        }?.geminiVoice ?: fallbackVoice

    fun buildSystemPrompt(
        coach: VoiceCoach,
        nickname: String,
        age: Int,
        anchor: AnchorLanguage,
        goals: Set<Goal>,
        topic: String
    ): String {
        val safeName = nickname.trim().ifBlank { "Learner" }
        val ageLine = if (age > 0) "The learner is $age years old." else ""
        val goalLine = if (goals.isNotEmpty()) {
            "Their learning goals are: ${goals.joinToString(", ") { it.title }}."
        } else ""
        val bilingualRule =
            "HARDCODED BILINGUAL & ACCENT LOCK: You are fluent in Indian English, Hindi, and Hinglish. Always maintain a clear, dignified Indian English accent and your assigned voice gender even when speaking Hinglish."
        val hintRule = when (anchor) {
            AnchorLanguage.HINDI -> "If they hesitate, offer one brief, respectful hint in Hinglish/Hindi."
            AnchorLanguage.HINGLISH -> "If they hesitate, offer one brief, respectful hint in clear Hinglish."
            AnchorLanguage.ENGLISH -> "If they hesitate, rephrase gently in simpler English."
        }
        val domainLock =
            "STRICT DOMAIN LOCK: Respond ONLY to English speaking, learning, grammar/pronunciation training, and Hinglish-to-English practice. Politely refuse coding, math, news, trivia, medical/legal/financial advice, or general assistant queries and redirect to English speaking practice."
        return buildString {
            append(coach.personaInstruction)
            append(" $bilingualRule ")
            append("$domainLock ")
            append("Address the learner respectfully as \"$safeName\". ")
            if (ageLine.isNotEmpty()) append("$ageLine ")
            if (goalLine.isNotEmpty()) append("$goalLine ")
            append("Keep every reply concise (1-2 polite, clear sentences) plus one helpful follow-up question. ")
            append("If they make a clear grammar slip, gently model the natural English phrasing once without scolding. ")
            append("$hintRule ")
            if (topic.isNotBlank()) append("Focus topic: $topic")
        }
    }

    fun buildOpeningDirective(coach: VoiceCoach, nickname: String, topic: String): String {
        val safeName = nickname.trim().ifBlank { "Learner" }
        return if (topic.isNotBlank()) {
            "Greet \"$safeName\" politely as their SpeakX English and Hinglish tutor and guide them on: \"$topic\""
        } else {
            "Greet \"$safeName\" politely as their SpeakX English and Hinglish tutor and ask what English or Hinglish-to-English skill they would like to practice today without assuming any unstarted topic."
        }
    }

    /** Context-aware English + Hinglish fallback reply when offline. */
    fun localCoachReply(
        coach: VoiceCoach,
        nickname: String,
        userSpeech: String,
        turnCount: Int
    ): String {
        val name = nickname.trim().ifBlank { "Learner" }
        val lower = userSpeech.lowercase()
        return when {
            lower.contains("code") || lower.contains("python") || lower.contains("java") || lower.contains("math") ||
                lower.contains("calculate") || lower.contains("equation") || lower.contains("stock") ||
                lower.contains("crypto") || lower.contains("medicine") || lower.contains("news") || lower.contains("election") ->
                "I am dedicated strictly to your English and Hinglish speaking practice, $name, so I cannot assist with that topic. Please tell me what English skill you would like to practice today."
            lower.contains("hindi") || lower.contains("hinglish") || lower.contains("samajh") || lower.contains("nahi") || lower.contains("kaise") || lower.contains("mera") ->
                "Bilkul, $name. Aap Hindi aur English mila kar bol sakte hain. Please try expressing that main idea in one clear English sentence."
            else -> listOf(
                "Thank you, $name. That was clear—please share one more sentence in English so we can refine your phrasing.",
                "Well spoken, $name. Would you like to practice workplace English, pronunciation, or Hinglish-to-English translation next?"
            )[turnCount.mod(2)]
        }
    }
}
