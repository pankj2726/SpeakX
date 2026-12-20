package com.example.data

/** Language SpeakX uses to explain tricky grammar ("anchor language"). */
enum class AnchorLanguage(val title: String, val subtitle: String, val short: String) {
    HINDI("Hindi", "हिन्दी · सोचने की भाषा", "Hindi"),
    HINGLISH("Hinglish", "Mix of Hindi & English", "Hinglish"),
    ENGLISH("English", "Full immersion mode", "English");

    companion object {
        fun parse(value: String?): AnchorLanguage = entries.firstOrNull { it.name == value } ?: HINDI
    }
}

enum class Goal(val title: String, val subtitle: String) {
    JOB_CAREER("Job & Career", "Interviews & workplace fluency"),
    TRAVEL("Travel", "Airports, directions, daily talk"),
    STUDY_ABROAD("Study Abroad", "Campus talks & presentations"),
    CONFIDENCE("Confidence", "Speak without translating first"),
    OTHERS("Others", "Reading, films & personal growth");

    companion object {
        fun parse(value: String?): Goal? = entries.firstOrNull { it.name == value }
    }
}

enum class Skill(val title: String) {
    SPEAKING("Speaking"),
    GRAMMAR("Grammar"),
    VOCABULARY("Vocabulary")
}

enum class LessonMode {
    SPEAK, PRACTICE, PRONOUNCE, LISTEN;

    companion object {
        fun parse(value: String?): LessonMode = entries.firstOrNull { it.name == value } ?: SPEAK
    }
}

val CefrLevels = listOf("A1", "A2", "B1", "B2", "C1", "C2")
const val AvatarCount = 12

/**
 * The single Firestore document (`users/{uid}/journals/v1`) behind every screen. Field names here are the
 * Firestore field names; `firestore.rules` validates the same shape.
 */
data class UserProfile(
    val userId: String = "",
    val displayName: String = "Learner",
    val email: String = "",
    val isGuest: Boolean = true,
    val avatarId: Int = 4,
    val anchorLanguage: AnchorLanguage = AnchorLanguage.HINDI,
    val goals: Set<Goal> = emptySet(),
    val dailyMinutes: Int = 15,
    val cefrLevel: String = "A1",
    val onboardingCompleted: Boolean = false,
    val streakDays: Int = 0,
    val lastActiveDate: String = "",
    val totalSeconds: Int = 0,
    val totalSessions: Int = 0,
    /** Practice seconds per local day (`yyyy-MM-dd`), pruned to the most recent 14 days. */
    val daily: Map<String, Int> = emptyMap(),
    val speaking: Int = 0,
    val grammar: Int = 0,
    val vocabulary: Int = 0,
    val weekKey: String = "",
    val weekStartScore: Int = 0,
    val completedLessons: List<String> = emptyList(),
    val slowSpeech: Boolean = false,
    val reducedMotion: Boolean = false,
    val createdAtMs: Long = 0L
) {
    val firstName: String
        get() = displayName.trim().substringBefore(' ').ifBlank { "Learner" }

    fun skill(skill: Skill): Int = when (skill) {
        Skill.SPEAKING -> speaking
        Skill.GRAMMAR -> grammar
        Skill.VOCABULARY -> vocabulary
    }
}

// ---- Content catalog (backend/functions/content/catalog-v1.json) ----------------------------

data class Lesson(
    val id: String,
    val title: String,
    val minutes: Int,
    val mode: LessonMode,
    val icon: String,
    val prompt: String,
    val word: String
)

data class CourseLevel(
    val code: String,
    val index: Int,
    val name: String,
    val unitTitle: String,
    val tagline: String,
    val units: Int,
    val lessons: List<Lesson>
)

data class Story(
    val id: String,
    val issue: Int,
    val level: String,
    val minutesLabel: String,
    val durationSeconds: Int,
    val title: String,
    val summary: String,
    val paragraphs: List<String>
)

data class Roleplay(
    val id: String,
    val title: String,
    val summary: String,
    val openingQuestion: String,
    val duration: String,
    val rubric: List<String>,
    val questions: List<String>
)

data class Tutor(
    val name: String,
    val accentLabel: String,
    val voice: String,
    val tagline: String,
    val defaultPrompt: String
)

data class PracticeWord(
    val word: String,
    val ipa: String,
    val slip: String,
    val noteEn: String,
    val noteHi: String
)

data class ChallengeQuestion(
    val id: String,
    val kind: String,
    val prompt: String,
    val options: List<String>,
    val answer: Int,
    val whyEn: String,
    val whyHi: String
)

data class Catalog(
    val tutor: Tutor,
    val levels: List<CourseLevel>,
    val story: Story,
    val roleplay: Roleplay,
    val words: List<PracticeWord>,
    val challenges: Map<String, List<ChallengeQuestion>>,
    val prompts: Map<String, String>
) {
    fun level(code: String): CourseLevel = levels.firstOrNull { it.code == code } ?: levels.first()
    fun word(word: String): PracticeWord = words.firstOrNull { it.word == word } ?: words.first()
    fun lesson(id: String): Lesson? = levels.firstNotNullOfOrNull { l -> l.lessons.firstOrNull { it.id == id } }
}

// ---- AI results -----------------------------------------------------------------------------

data class PronunciationResult(
    val word: String,
    val matchPercent: Int,
    val heardAs: String,
    val noteEn: String,
    val noteHi: String,
    /** "gemini" when a model listened to the recording, "seed" for the built-in coaching note. */
    val source: String
)

data class TranscriptTurn(val speaker: String, val text: String)

data class RoleplayFeedback(
    val clarity: Int,
    val tone: Int,
    val summary: String,
    val tips: List<String>,
    val source: String
)
