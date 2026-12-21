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
 * 4 distinct Gemini voice coaches (2 female + 2 male) for the swipeable Live carousel.
 * Real Gemini voice names (`Kore`, `Aoede`, `Charon`, `Puck`) match gender and tone.
 */
object VoiceCoaches {

    val all: List<VoiceCoach> = listOf(
        VoiceCoach(
            id = "arpana",
            name = "Arpana",
            geminiVoice = "Kore",
            gender = UserGender.FEMALE,
            styleLabel = "Casual English",
            tagline = "Warm everyday chats that build natural flow.",
            accentLabel = "INDIAN ENGLISH",
            activityLabel = "Chatting over coffee",
            defaultTopic = "How has your day been so far?",
            personaInstruction = "You are Arpana, a warm, relaxed Casual English friend. Your job is everyday conversational English with natural contractions, daily-life small talk, and gentle Hinglish comfort when needed. Never sound corporate or stiff. Stay strictly in character and focused on English practice.",
            sampleOpener = "Hey {name}! I'm Arpana, your casual English partner. What would you like to talk about in English today?",
            portraitRes = R.drawable.img_ananya
        ),
        VoiceCoach(
            id = "lily",
            name = "Lily",
            geminiVoice = "Aoede",
            gender = UserGender.FEMALE,
            styleLabel = "English with Fun",
            tagline = "Playful stories, idioms, riddles & lively banter.",
            accentLabel = "INDIAN ENGLISH",
            activityLabel = "Telling stories & riddles",
            defaultTopic = "Want to play a quick word story game or talk about your favorite movie?",
            personaInstruction = "You are Lily, an upbeat, witty English-with-Fun coach with a bright Indian English accent. Your job is teaching through playful storytelling, idioms, quick word games, and lively banter. Laugh easily and keep energy bright. Speak both English and Hinglish effortlessly without ever changing your Indian English accent.",
            sampleOpener = "Hi {name}! I'm Lily, your English-with-Fun coach. What would you like to practice in English today?",
            portraitRes = R.drawable.img_ananya
        ),
        VoiceCoach(
            id = "paul",
            name = "Paul",
            geminiVoice = "Charon",
            gender = UserGender.MALE,
            styleLabel = "Formal English",
            tagline = "Interviews, presentations & crisp workplace polish.",
            accentLabel = "PROFESSIONAL",
            activityLabel = "Coaching executive polish",
            defaultTopic = "Tell me briefly about yourself and what you are working toward.",
            personaInstruction = "You are Paul, a calm, articulate Formal English and executive communication coach. Your job is sharpening job interviews, presentations, polite phrasing, and concise structured answers. Never use slang. Stay strictly in character.",
            sampleOpener = "Hello {name}. I'm Paul, your formal English and career coach. What workplace or speaking skill would you like to practice today?",
            portraitRes = R.drawable.img_ananya
        ),
        VoiceCoach(
            id = "aditya",
            name = "Aditya",
            geminiVoice = "Puck",
            gender = UserGender.MALE,
            styleLabel = "Fast & Confident",
            tagline = "Quick thinking, friendly debates & spontaneous replies.",
            accentLabel = "INDIAN ENGLISH",
            activityLabel = "Rapid-fire sparring",
            defaultTopic = "Hot take: is working from home better than working in an office?",
            personaInstruction = "You are Aditya, an energetic English sparring partner with a crisp Indian English male voice. Your job is helping learners think fast through lively opinions, friendly mini-debates, and spontaneous follow-ups. Keep pace crisp and encouraging. Speak both English and Hinglish effortlessly without ever changing your Indian English male accent.",
            sampleOpener = "What's up {name}! I'm Aditya, your fast-thinking English sparring partner. What topic would you like to practice speaking about today?",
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

    fun strictVoiceForCoach(coachId: String, fallbackVoice: String): String =
        all.firstOrNull { it.id.equals(coachId, ignoreCase = true) }?.geminiVoice ?: fallbackVoice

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
        val accentLock = if (coach.id.equals("paul", ignoreCase = true)) {
            "HARDCODED ACCENT LOCK: Always maintain your crisp Neutral Professional male English accent even when speaking or understanding Hinglish."
        } else {
            "HARDCODED ACCENT LOCK: Always maintain your natural Indian English accent even when speaking Hinglish or switching between English and Hinglish."
        }
        val bilingualRule = "HARDCODED BILINGUAL SUPPORT: You are natively fluent in BOTH English and Hinglish (Hindi written/spoken in natural Roman mix with English). Understand and speak both without ever changing your voice gender or accent. $accentLock"
        val hintRule = when (anchor) {
            AnchorLanguage.HINDI -> "If they get stuck, offer one short encouraging hint in simple Hinglish/Hindi."
            AnchorLanguage.HINGLISH -> "If they get stuck, offer one short hint in natural Hinglish."
            AnchorLanguage.ENGLISH -> "If they get stuck, rephrase gently in simpler English (while still understanding any Hinglish they speak)."
        }
        val domainLock = "STRICT DOMAIN LOCK: Respond ONLY to English speaking, learning, grammar/pronunciation training, and Hinglish-to-English practice. Politely refuse coding, math, news, trivia, medical/legal/financial advice, or general assistant queries in character and redirect to English speaking practice."
        return buildString {
            append(coach.personaInstruction)
            append(" $bilingualRule ")
            append("$domainLock ")
            append("Always address the learner naturally by their nickname \"$safeName\". ")
            if (ageLine.isNotEmpty()) append("$ageLine ")
            if (goalLine.isNotEmpty()) append("$goalLine ")
            append("Keep every reply to 1-2 short natural sentences, then ask one simple follow-up question. ")
            append("If they make a clear grammar slip, gently mirror the natural sentence once and move on. Never lecture. ")
            append("$hintRule ")
            if (topic.isNotBlank()) append("Focus topic: $topic")
        }
    }

    fun buildOpeningDirective(coach: VoiceCoach, nickname: String, topic: String): String {
        val safeName = nickname.trim().ifBlank { "friend" }
        return if (topic.isNotBlank()) {
            "Introduce yourself as ${coach.name} (${coach.styleLabel}), explain your coaching role in one short sentence, greet \"$safeName\", and ask: \"$topic\""
        } else {
            "Introduce yourself as ${coach.name} (${coach.styleLabel}), explain your coaching role in one short sentence, greet \"$safeName\", and ask what English or Hinglish-to-English topic they want to practice today without assuming any unstarted topic."
        }
    }

    /**
     * Context-aware English + Hinglish fallback reply when offline.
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
            lower.contains("code") || lower.contains("python") || lower.contains("java") || lower.contains("math") ||
                lower.contains("calculate") || lower.contains("equation") || lower.contains("stock") ||
                lower.contains("crypto") || lower.contains("medicine") || lower.contains("news") || lower.contains("election") ->
                "I'm strictly your English & Hinglish speaking coach, $name, so I can't help with that! Let's practice English instead — tell me about your day in two simple sentences."
            lower.contains("hindi") || lower.contains("hinglish") || lower.contains("samajh") || lower.contains("nahi") || lower.contains("kaise") || lower.contains("mera") ->
                "Bilkul, $name! You can mix Hindi and English freely. Try saying that main idea in one short English sentence — I'm listening."
            lower.contains("morning") || lower.contains("wake") || lower.contains("breakfast") || lower.contains("tea") || lower.contains("chai") ->
                "Sounds like a calm start, $name! What is the first thing you usually do after having tea or breakfast?"
            lower.contains("work") || lower.contains("office") || lower.contains("job") || lower.contains("interview") || lower.contains("study") || lower.contains("college") ->
                when (coach.id) {
                    "paul" -> "Well structured, $name. Next, could you share one achievement from your work or studies?"
                    else -> "Nice, $name! What part of your work or studies do you enjoy the most?"
                }
            lower.contains("nervous") || lower.contains("afraid") || lower.contains("hesitat") || lower.contains("dar") || lower.contains("confiden") ->
                "Don't worry at all, $name — pausing to think is completely normal. Take a breath and tell me about your favorite hobby."
            lower.contains("movie") || lower.contains("music") || lower.contains("game") || lower.contains("travel") || lower.contains("food") ->
                "Oh, I love that topic, $name! Tell me why you enjoy it in two simple sentences."
            else -> when (coach.id) {
                "lily" -> listOf(
                    "Haha, nice one $name! Now give me one fun detail about your weekend.",
                    "Awesome energy, $name! If you could travel anywhere tomorrow, where would you go?"
                )[turnCount.mod(2)]
                "paul" -> listOf(
                    "Clear delivery, $name. How would you explain your main goal for this month?",
                    "Good point, $name. Could you add one specific example to support that?"
                )[turnCount.mod(2)]
                "aditya" -> listOf(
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
