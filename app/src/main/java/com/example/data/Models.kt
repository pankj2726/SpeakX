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
const val AvatarCount = 64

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

/** 8 exact Avatar Studio pastel swatch labels (`SpeakX_Avatar_Studio.html`). */
val AvatarShadeLabels: List<String> = listOf(
    "Apricot", "Sky", "Mint", "Rose", "Lilac", "Coral", "Lemon", "Ice"
)

/** 64 Avatar Studio portraits: 1..32 People, 33..48 Animals, 49..64 Bubu & Dudu. */
data class AvatarOption(
    val id: Int,
    val label: String = "Avatar $id",
    val isAnimal: Boolean = id > 32,
    val defaultColorIndex: Int = (id - 1) % 8,
    val gender: UserGender = UserGender.NON_BINARY
)

val SpeakXAvatars: List<AvatarOption> = listOf(
    AvatarOption(1, "Blue hoodie", false, 0),
    AvatarOption(2, "Red tee and bun", false, 2),
    AvatarOption(3, "Yellow sweatshirt and glasses", false, 1),
    AvatarOption(4, "Violet bob", false, 3),
    AvatarOption(5, "Pink turban", false, 6),
    AvatarOption(6, "Teal braid", false, 5),
    AvatarOption(7, "Green cap", false, 4),
    AvatarOption(8, "Golden hoops", false, 7),
    AvatarOption(9, "Green collar", false, 0),
    AvatarOption(10, "Pink hijab", false, 1),
    AvatarOption(11, "Red sweater and glasses", false, 2),
    AvatarOption(12, "Yellow headband", false, 3),
    AvatarOption(13, "Orange headphones", false, 7),
    AvatarOption(14, "Silver bun", false, 6),
    AvatarOption(15, "Lilac hoodie", false, 5),
    AvatarOption(16, "Rose and freckles", false, 4),
    AvatarOption(17, "Lime turtleneck", false, 0),
    AvatarOption(18, "Silver moustache", false, 2),
    AvatarOption(19, "Lilac sari", false, 1),
    AvatarOption(20, "Top knot", false, 3),
    AvatarOption(21, "Red beret", false, 6),
    AvatarOption(22, "Mint jacket", false, 5),
    AvatarOption(23, "Coral shirt", false, 4),
    AvatarOption(24, "Navy turban", false, 7),
    AvatarOption(25, "Maroon kurta", false, 0),
    AvatarOption(26, "Orange polo", false, 1),
    AvatarOption(27, "Sky cap", false, 2),
    AvatarOption(28, "Pink jacket", false, 3),
    AvatarOption(29, "Green hijab", false, 7),
    AvatarOption(30, "Red beanie", false, 6),
    AvatarOption(31, "Pink denim", false, 5),
    AvatarOption(32, "Yellow tie", false, 4),
    AvatarOption(33, "Tiger", true, 0),
    AvatarOption(34, "Panda", true, 2),
    AvatarOption(35, "Fox", true, 1),
    AvatarOption(36, "Owl", true, 3),
    AvatarOption(37, "Elephant", true, 6),
    AvatarOption(38, "Labrador", true, 5),
    AvatarOption(39, "Rabbit", true, 4),
    AvatarOption(40, "Calico", true, 7),
    AvatarOption(41, "Lion", true, 0),
    AvatarOption(42, "Koala", true, 1),
    AvatarOption(43, "Parrot", true, 2),
    AvatarOption(44, "Bear", true, 3),
    AvatarOption(45, "Raccoon", true, 7),
    AvatarOption(46, "Frog", true, 6),
    AvatarOption(47, "Penguin", true, 5),
    AvatarOption(48, "Squirrel", true, 4),
    AvatarOption(49, "Bubu heart", true, 4),
    AvatarOption(50, "Bubu headphones", true, 2),
    AvatarOption(51, "Bubu strawberry", true, 0),
    AvatarOption(52, "Bubu reading", true, 3),
    AvatarOption(53, "Dudu heart", true, 4),
    AvatarOption(54, "Dudu headphones", true, 2),
    AvatarOption(55, "Dudu sprout", true, 0),
    AvatarOption(56, "Dudu reading", true, 3),
    AvatarOption(57, "Bubu bow", true, 1),
    AvatarOption(58, "Dudu hoodie", true, 5),
    AvatarOption(59, "Bubu milk tea", true, 2),
    AvatarOption(60, "Dudu sleepy", true, 6),
    AvatarOption(61, "Cheek to cheek", true, 3),
    AvatarOption(62, "A little kiss", true, 4),
    AvatarOption(63, "Bear hug", true, 2),
    AvatarOption(64, "Blanket buddies", true, 5)
)

fun avatarOption(id: Int): AvatarOption =
    SpeakXAvatars.firstOrNull { it.id == id } ?: SpeakXAvatars.first()

/** All three collections are available regardless of gender. */
fun avatarsForGender(gender: UserGender): List<AvatarOption> = SpeakXAvatars

fun defaultAvatarForGender(gender: UserGender): Int = 1

/**
 * UI and local practice state for a learner.
 * Only 5 identity fields (`name`, `email`, `photoUrl`, `createdAt`, `level`) are stored in
 * Firestore under `users/{uid}`; all quiz, writing, and progress fields stay strictly local.
 */
data class UserProfile(
    val userId: String = "",
    val displayName: String = "Learner",
    val email: String = "",
    val photoUrl: String = "",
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
    val source: String,
    val ipa: String = "",
    val commonSlip: String = ""
)

data class TranscriptTurn(val speaker: String, val text: String)

data class RoleplayFeedback(
    val clarity: Int,
    val tone: Int,
    val summary: String,
    val tips: List<String>,
    val source: String
)
