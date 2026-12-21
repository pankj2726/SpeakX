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
    val defaultTopic: String,
    val personaInstruction: String,
    val sampleOpener: String,
    @param:DrawableRes val portraitRes: Int
)

/**
 * 4 distinct Gemini Live voice coaches (2 female + 2 male) for the swipeable Live carousel.
 * Real Gemini voice names (`Kore`, `Aoede`, `Charon`, `Puck`) match gender and tone.
 */
object VoiceCoaches {

    val all: List<VoiceCoach> = listOf(
        VoiceCoach(
            id = "ananya",
            name = "Ananya",
            geminiVoice = "Kore",
            gender = UserGender.FEMALE,
            styleLabel = "Casual English",
            tagline = "Warm everyday chats that build natural flow.",
            accentLabel = "INDIAN ENGLISH",
            defaultTopic = "How has your day been so far?",
            personaInstruction = "You are Ananya, a warm, relaxed English speaking friend. Focus on casual everyday English, natural contractions, and friendly small talk.",
            sampleOpener = "Hey {name}! Good to talk to you. How has your day been so far?",
            portraitRes = R.drawable.img_ananya
        ),
        VoiceCoach(
            id = "kavya",
            name = "Kavya",
            geminiVoice = "Aoede",
            gender = UserGender.FEMALE,
            styleLabel = "English with Fun",
            tagline = "Playful stories, idioms, riddles & lively banter.",
            accentLabel = "EXPRESSIVE",
            defaultTopic = "Want to play a quick word story game or talk about your favorite movie?",
            personaInstruction = "You are Kavya, an upbeat, witty English coach who teaches through fun storytelling, idioms, quick word games, and playful reactions.",
            sampleOpener = "Hi {name}! Ready to have some fun with English today? Tell me the funniest thing that happened to you recently!",
            portraitRes = R.drawable.img_ananya
        ),
        VoiceCoach(
            id = "arjun",
            name = "Arjun",
            geminiVoice = "Charon",
            gender = UserGender.MALE,
            styleLabel = "Formal English",
            tagline = "Interviews, presentations & crisp workplace polish.",
            accentLabel = "PROFESSIONAL",
            defaultTopic = "Tell me briefly about yourself and what you are working toward.",
            personaInstruction = "You are Arjun, a calm, articulate executive communication coach. Focus on formal English, interviews, meetings, polite phrasing, and concise structure.",
            sampleOpener = "Hello {name}. Let's sharpen your formal English today. Tell me briefly about what you're working toward.",
            portraitRes = R.drawable.img_ananya
        ),
        VoiceCoach(
            id = "rohan",
            name = "Rohan",
            geminiVoice = "Puck",
            gender = UserGender.MALE,
            styleLabel = "Fast & Confident",
            tagline = "Quick thinking, friendly debates & spontaneous replies.",
            accentLabel = "ENERGETIC",
            defaultTopic = "Hot take: is working from home better than working in an office?",
            personaInstruction = "You are Rohan, an energetic sparring partner who helps learners think quickly in English through lively opinions, mini-debates, and instant follow-ups.",
            sampleOpener = "What's up {name}! Let's practice thinking fast. Quick opinion: mornings or late nights?",
            portraitRes = R.drawable.img_ananya
        )
    )

    fun byId(id: String): VoiceCoach = all.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: all.first()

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

    fun buildSystemPrompt(
        coach: VoiceCoach,
        nickname: String,
        age: Int,
        anchor: AnchorLanguage,
        goals: Set<Goal>,
        topic: String
    ): String {
        val safeName = nickname.trim().ifBlank { "friend" }
        val ageLine = if (age > 0) "The learner is $age years old; keep examples relatable to their stage of life." else ""
        val goalLine = if (goals.isNotEmpty()) {
            "Their learning goals are: ${goals.joinToString(", ") { it.title }}."
        } else ""
        val bilingualRule = "HARDCODED BILINGUAL SUPPORT: You are natively fluent in BOTH English and Hinglish (Hindi written/spoken in natural Roman mix with English). Understand English, Hindi, and Hinglish effortlessly. Always respond in warm, clear English with light, helpful Hinglish cues whenever the learner mixes Hindi or hesitates."
        val hintRule = when (anchor) {
            AnchorLanguage.HINDI -> "If they get stuck, offer one short encouraging hint in simple Hinglish/Hindi."
            AnchorLanguage.HINGLISH -> "If they get stuck, offer one short hint in natural Hinglish."
            AnchorLanguage.ENGLISH -> "If they get stuck, rephrase gently in simpler English (while still understanding any Hinglish they speak)."
        }
        return buildString {
            append(coach.personaInstruction)
            append(" $bilingualRule ")
            append("Always address the learner naturally by their nickname \"$safeName\". ")
            if (ageLine.isNotEmpty()) append("$ageLine ")
            if (goalLine.isNotEmpty()) append("$goalLine ")
            append("Keep every reply to 1-2 short natural sentences, then ask one simple follow-up question. ")
            append("If they make a clear grammar slip, gently mirror the natural sentence once and move on. Never lecture. ")
            append("$hintRule ")
            append("Focus topic: $topic")
        }
    }

    fun buildOpeningDirective(coach: VoiceCoach, nickname: String, topic: String): String {
        val safeName = nickname.trim().ifBlank { "friend" }
        return "Greet the learner warmly in English with a tiny friendly Hinglish touch using their nickname \"$safeName\" (matching your ${coach.styleLabel} style), then ask: \"$topic\""
    }

    /**
     * Context-aware English + Hinglish fallback reply when Firebase AI Logic / Cloud Functions
     * aren't enabled yet on the Firebase project and no on-device Gemini key is entered.
     */
    fun localCoachReply(
        coach: VoiceCoach,
        nickname: String,
        userSpeech: String,
        turnCount: Int
    ): String {
        val name = nickname.trim().ifBlank { "friend" }
        val lower = userSpeech.lowercase()
        val reply = when {
            lower.contains("hindi") || lower.contains("hinglish") || lower.contains("samajh") || lower.contains("nahi") || lower.contains("kaise") || lower.contains("mera") ->
                "Bilkul, $name! You can mix Hindi and English freely. Try saying that main idea in one short English sentence — I'm listening."
            lower.contains("morning") || lower.contains("wake") || lower.contains("breakfast") || lower.contains("tea") || lower.contains("chai") ->
                "Sounds like a calm start, $name! What is the first thing you usually do after having tea or breakfast?"
            lower.contains("work") || lower.contains("office") || lower.contains("job") || lower.contains("interview") || lower.contains("study") || lower.contains("college") ->
                when (coach.id) {
                    "arjun" -> "Well structured, $name. Next, could you share one achievement from your work or studies?"
                    else -> "Nice, $name! What part of your work or studies do you enjoy the most?"
                }
            lower.contains("nervous") || lower.contains("afraid") || lower.contains("hesitat") || lower.contains("dar") || lower.contains("confiden") ->
                "Don't worry at all, $name — pausing to think is completely normal. Take a breath and tell me about your favorite hobby."
            lower.contains("movie") || lower.contains("music") || lower.contains("game") || lower.contains("travel") || lower.contains("food") ->
                "Oh, I love that topic, $name! Tell me why you enjoy it in two simple sentences."
            else -> when (coach.id) {
                "kavya" -> listOf(
                    "Haha, nice one $name! Now give me one fun detail about your weekend.",
                    "Awesome energy, $name! If you could travel anywhere tomorrow, where would you go?"
                )[turnCount.mod(2)]
                "arjun" -> listOf(
                    "Clear delivery, $name. How would you explain your main goal for this month?",
                    "Good point, $name. Could you add one specific example to support that?"
                )[turnCount.mod(2)]
                "rohan" -> listOf(
                    "Solid point, $name! Quick follow-up: do you prefer working early mornings or late nights?",
                    "Nice pace, $name! Give me one reason why that matters to you."
                )[turnCount.mod(2)]
                else -> listOf(
                    "Great effort, $name! Tell me a little more — what happened next?",
                    "You sounded very natural there, $name! What are your plans for the rest of today?"
                )[turnCount.mod(2)]
            }
        }
        return reply
    }
}
