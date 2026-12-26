package com.example.data

/** Language SpeakX uses to explain tricky grammar ("anchor language"). */
enum class AnchorLanguage(val title: String, val subtitle: String, val short: String) {
    HINDI("Hindi", "", "Hindi"),
    HINGLISH("Hinglish", "Mix of Hindi & English", "Hinglish"),
    ENGLISH("English", "Full immersion mode", "English");

    companion object {
        fun parse(value: String?): AnchorLanguage = entries.firstOrNull { it.name == value } ?: HINGLISH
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
const val AvatarCount = 16

/** Optional learner gender (fetched quietly via Google OpenID/People API when granted). */
enum class UserGender(val title: String, val subtitle: String) {
    FEMALE("Female", ""),
    MALE("Male", ""),
    NON_BINARY("Non-binary", ""),
    PREFER_NOT_TO_SAY("Prefer not to say", "");

    companion object {
        fun parse(value: String?): UserGender =
            entries.firstOrNull { it.name == value } ?: PREFER_NOT_TO_SAY
    }
}

/** 16 unnamed editorial avatars: 1..8 girls, 9..16 boys (interleaved subtly when unfiltered). */
data class AvatarOption(
    val id: Int,
    val gender: UserGender
)

val SpeakXAvatars: List<AvatarOption> = listOf(
    AvatarOption(1, UserGender.FEMALE),
    AvatarOption(9, UserGender.MALE),
    AvatarOption(2, UserGender.FEMALE),
    AvatarOption(10, UserGender.MALE),
    AvatarOption(3, UserGender.FEMALE),
    AvatarOption(11, UserGender.MALE),
    AvatarOption(4, UserGender.FEMALE),
    AvatarOption(12, UserGender.MALE),
    AvatarOption(5, UserGender.FEMALE),
    AvatarOption(13, UserGender.MALE),
    AvatarOption(6, UserGender.FEMALE),
    AvatarOption(14, UserGender.MALE),
    AvatarOption(7, UserGender.FEMALE),
    AvatarOption(15, UserGender.MALE),
    AvatarOption(8, UserGender.FEMALE),
    AvatarOption(16, UserGender.MALE)
)

/**
 * If Google OpenID/People API provided MALE or FEMALE, quietly shows the matching 8 avatars;
 * otherwise shows all 16 interleaved with NO gender headers or names.
 */
fun avatarsForGender(gender: UserGender): List<AvatarOption> = when (gender) {
    UserGender.FEMALE -> SpeakXAvatars.filter { it.gender == UserGender.FEMALE }
    UserGender.MALE -> SpeakXAvatars.filter { it.gender == UserGender.MALE }
    else -> SpeakXAvatars
}

fun defaultAvatarForGender(gender: UserGender): Int =
    avatarsForGender(gender).firstOrNull()?.id ?: 1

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
    val anchorLanguage: AnchorLanguage = AnchorLanguage.HINGLISH,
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
    val gender: UserGender = UserGender.PREFER_NOT_TO_SAY,
    val nickname: String = "",
    val age: Int = 0,
    val phoneNumber: String = "",
    val createdAtMs: Long = 0L
) {
    val firstName: String
        get() = nickname.trim().ifBlank { displayName.trim().substringBefore(' ') }.ifBlank { "Learner" }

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

/** Typed content blocks for page-by-page editorial BookReaderScreen (text + embedded book illustrations!). */
sealed interface BookBlock {
    data class Paragraph(val text: String, val isHeading: Boolean = false) : BookBlock
    data class Illustration(val imageUrl: String, val caption: String = "", val altText: String = "Book illustration") : BookBlock
}

data class Story(
    val id: String,
    val issue: Int,
    val level: String,
    val minutesLabel: String,
    val durationSeconds: Int,
    val title: String,
    val summary: String,
    val paragraphs: List<String>,
    val author: String = "SpeakX Original",
    val source: String = "Curated",
    val category: String = "Short Stories",
    val sourceUrl: String = "",
    val coverUrl: String = "",
    val audioUrl: String = "",
    val readerUrl: String = "",
    val publishYear: Int = 0,
    val authorDeathYear: Int = 0,
    val isPublicDomainVerified: Boolean = true,
    val licenceLabel: String = "Public Domain",
    val downloadCount: Int = 0,
    val htmlUrl: String = "",
    val blocks: List<BookBlock> = emptyList(),
    val gutenbergId: Int = 0
)

data class CourseResource(
    val id: String,
    val level: String,
    val provider: String,
    val title: String,
    val topic: String,
    val durationLabel: String,
    val description: String,
    val url: String,
    val isFree: Boolean = true
)

data class SavedWord(
    val id: String,
    val word: String,
    val ipa: String = "",
    val partOfSpeech: String = "",
    val definition: String = "",
    val translation: String = "",
    val targetLanguage: String = "Hindi",
    val example: String = "",
    val sourceTitle: String = "",
    val savedAtMs: Long = 0L
)

data class DailyTask(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val minutes: Int,
    val route: String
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
