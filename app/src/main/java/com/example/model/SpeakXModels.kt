package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

enum class CefrLevel(val code: String, val label: String, val minXp: Int) {
    A1("A1", "Beginner", 0),
    A2("A2", "Elementary", 300),
    B1("B1", "Intermediate", 800),
    B2("B2", "Upper Int.", 1600),
    C1("C1", "Advanced", 2800),
    C2("C2", "Mastery", 4500);

    companion object {
        fun safeValueOf(raw: String?): CefrLevel =
            entries.firstOrNull { it.name == raw } ?: B1

        fun fromXp(xp: Int, current: CefrLevel): CefrLevel {
            val byXp = entries.lastOrNull { xp >= it.minXp } ?: A1
            return if (byXp.ordinal > current.ordinal) byXp else current
        }
    }
}

enum class LearningGoal(val title: String, val subtitle: String) {
    JOB("Job Readiness", "Workplace fluency & daily confidence"),
    INTERVIEW("Crack Interviews", "HR, technical & behavioral answers"),
    OFFICE("Office Comm.", "Meetings, emails & stakeholder updates"),
    SCHOOL("School & College", "Presentations, essays & viva exams"),
    TRAVEL("Travel & Global", "Airports, hotels & global small talk"),
    DAILY_LIFE("Daily Confidence", "Natural conversations with anyone");

    companion object {
        fun safeValueOf(raw: String?): LearningGoal =
            entries.firstOrNull { it.name == raw } ?: JOB
    }
}

enum class AccentTarget(val title: String, val localeTag: String, val description: String) {
    INDIAN_ENGLISH("Modern Indian English", "en-IN", "Clear, natural Indian English (default)"),
    NEUTRAL("Global Neutral", "en-IN", "Balanced international clarity"),
    AMERICAN("American English", "en-US", "US pronunciation model"),
    BRITISH("British English", "en-GB", "UK pronunciation model");

    companion object {
        fun safeValueOf(raw: String?): AccentTarget =
            entries.firstOrNull { it.name == raw } ?: INDIAN_ENGLISH
    }
}

enum class CoachPersona(val title: String, val tagline: String, val promptDirective: String) {
    FRIENDLY_COACH(
        "Friendly Coach",
        "Patient, encouraging & practical",
        "Be a warm, patient, encouraging English coach. Celebrate clarity and gently guide improvements."
    ),
    STRICT_TEACHER(
        "Strict Teacher",
        "Structured, precise & sharp",
        "Be a disciplined, structured English teacher. Point out grammar and register errors clearly with rules."
    ),
    CASUAL_FRIEND(
        "Casual Friend",
        "Relaxed chai-break vibe",
        "Talk like a supportive friend over chai. Keep energy relaxed, conversational, and relatable."
    ),
    INTERVIEW_COACH(
        "Interview Coach",
        "Crisp executive & HR mentor",
        "Act as a sharp hiring manager and interview mentor. Coach concise STAR-method answers and polished register."
    );

    companion object {
        fun safeValueOf(raw: String?): CoachPersona =
            entries.firstOrNull { it.name == raw } ?: FRIENDLY_COACH
    }
}

enum class CorrectionIntensity(val title: String, val directive: String) {
    GENTLE("Gentle", "Only fix major errors that affect clarity; keep flow smooth."),
    NORMAL("Normal", "Correct key grammar, phrasing, and register mismatches concisely."),
    STRICT("Strict", "Catch every grammar, article, tense, preposition, and register nuance.");

    companion object {
        fun safeValueOf(raw: String?): CorrectionIntensity =
            entries.firstOrNull { it.name == raw } ?: NORMAL
    }
}

enum class HumorLevel(val title: String, val directive: String) {
    LOW("Focused", "Keep tone direct, respectful, and businesslike."),
    BALANCED("Warm", "Add occasional light, relatable Indian workplace/everyday warmth."),
    PLAYFUL("Playful", "Use playful, upbeat wit and relatable analogies while staying helpful.");

    companion object {
        fun safeValueOf(raw: String?): HumorLevel =
            entries.firstOrNull { it.name == raw } ?: BALANCED
    }
}

enum class ExplanationLanguage(val title: String, val nativeLabel: String, val directive: String) {
    ENGLISH("English", "English", "Write and speak explanations in clear, simple English."),
    HINGLISH("Hinglish", "Hinglish", "Give explanations in natural Hinglish (Hindi in Roman script mixed with English), e.g., 'Prepone ki jagah move earlier bolein'."),
    HINDI("Hindi", "हिन्दी", "Give explanations in clear Hindi (हिन्दी) while keeping target English phrases in crisp English."),
    MARATHI("Marathi", "मराठी", "Give explanations in warm, natural Marathi (मराठी) while keeping target English phrases in crisp English."),
    TAMIL("Tamil", "தமிழ்", "Give explanations in clear, natural Tamil (தமிழ்) while keeping target English phrases in crisp English."),
    TELUGU("Telugu", "తెలుగు", "Give explanations in clear, natural Telugu (తెలుగు) while keeping target English phrases in crisp English."),
    BENGALI("Bengali", "বাংলা", "Give explanations in clear, natural Bengali (বাংলা) while keeping target English phrases in crisp English."),
    KANNADA("Kannada", "ಕನ್ನಡ", "Give explanations in clear, natural Kannada (ಕನ್ನಡ) while keeping target English phrases in crisp English."),
    MALAYALAM("Malayalam", "മലയാളം", "Give explanations in clear, natural Malayalam (മലയാളം) while keeping target English phrases in crisp English.");

    companion object {
        fun safeValueOf(raw: String?): ExplanationLanguage =
            entries.firstOrNull { it.name == raw } ?: HINGLISH
    }
}

enum class EnglishRegister(
    val title: String,
    val shortLabel: String,
    val description: String,
    val sampleComparison: String
) {
    CASUAL("Casual & Friends", "Casual", "Relaxed chats, hangouts & everyday warmth", "Hey, are you free later?"),
    FORMAL("Formal & Official", "Formal", "Official letters, requests & respectful tone", "Could you kindly confirm the schedule?"),
    BUSINESS("Business & Office", "Business", "Standups, meetings & stakeholder updates", "Let's align on the Q3 deliverables."),
    EMAIL("Email & Messages", "Email", "Crisp Slack pings, follow-ups & polite emails", "Following up on the proposal shared Monday."),
    INTERVIEW("Job Interviews", "Interview", "Self-intros, STAR answers & salary talks", "I led a cross-functional migration that cut latency by 30%."),
    PRESENTATIONS("Presentations", "Present", "Openings, signposting & handling Q&A", "Let me walk you through three key takeaways."),
    CUSTOMER_SUPPORT("Customer Support", "Support", "De-escalation, empathy & crisp resolutions", "I understand how frustrating that delay is—let's fix it right away."),
    ACADEMIC("Academic & Study", "Academic", "Essays, viva defense & seminar discussions", "The evidence strongly suggests a correlation."),
    STORYTELLING("Storytelling", "Story", "Engaging anecdotes, pacing & vivid verbs", "Just as the train pulled out, everything changed."),
    SOCIAL_MEDIA("Social Media", "Social", "LinkedIn posts, captions & crisp hooks", "Three lessons I learned shipping my first product."),
    TRAVEL("Travel & Global", "Travel", "Airports, directions, hotels & dining", "Could I get a window seat if one is available?"),
    INDIAN_TO_STANDARD("Indian -> Standard", "IN -> Global", "Convert Indianisms cleanly for global teams", "\"Prepone\" -> \"Move earlier\" | \"Revert back\" -> \"Reply\"");

    companion object {
        fun safeValueOf(raw: String?): EnglishRegister =
            entries.firstOrNull { it.name == raw } ?: BUSINESS
    }
}

enum class LanguageSkill(val title: String) {
    VOCABULARY("Vocabulary"),
    GRAMMAR("Grammar"),
    PRONUNCIATION("Pronunciation"),
    LISTENING("Listening"),
    SPEAKING("Speaking"),
    WRITING("Writing");

    companion object {
        fun safeValueOf(raw: String?): LanguageSkill =
            entries.firstOrNull { it.name == raw } ?: SPEAKING
    }
}

const val GEMINI_LIVE_MODEL_ID = "gemini-3.8-live"
const val GEMINI_LIVE_MODEL_FALLBACK_ID = "gemini-4-live"
const val GEMINI_LIVE_MODEL_LABEL = "Gemini 3.8 Live"
const val GEMINI_TTS_MODEL_ID = "gemini-3.8-flash-lite-tts"
const val GEMINI_TTS_MODEL_FALLBACK_ID = "gemini-3.8-flash-tts"
const val GEMINI_TTS_MODEL_LABEL = "Gemini 3.8 Flash Lite TTS"

data class GeminiAiModelOption(
    val id: String,
    val label: String,
    val shortLabel: String,
    val badge: String,
    val description: String,
    val usesMinimalThinking: Boolean = false
)

val SpeakXAiModelCatalog = listOf(
    GeminiAiModelOption(
        id = "gemini-4-hydrogen",
        label = "Gemini 4 Hydrogen",
        shortLabel = "G4 Hydrogen",
        badge = "Default",
        description = "Balanced reasoning for bilingual coaching, grammar fixes & structured feedback."
    ),
    GeminiAiModelOption(
        id = "gemini-3.5-flash-lite",
        label = "Gemini 3.5 Flash-Lite",
        shortLabel = "G3.5 Flash-Lite",
        badge = "Fastest",
        description = "Ultra-low-latency replies for quick chats, lookups & rapid drills.",
        usesMinimalThinking = true
    ),
    GeminiAiModelOption(
        id = "gemini-3.8-flash",
        label = "Gemini 3.8 Flash",
        shortLabel = "G3.8 Flash",
        badge = "Crisp",
        description = "High-clarity conversational phrasing, interview drills & writing polish."
    ),
    GeminiAiModelOption(
        id = "gemini-4-argon",
        label = "Gemini 4 Argon",
        shortLabel = "G4 Argon",
        badge = "Deep",
        description = "Deepest nuance for advanced C1/C2 coaching, reports & subtle register shifts."
    )
)

fun resolveGeminiAiModel(modelId: String?): GeminiAiModelOption =
    SpeakXAiModelCatalog.firstOrNull { it.id.equals(modelId, ignoreCase = true) }
        ?: SpeakXAiModelCatalog.first()

enum class UserGender(val storageKey: String, val label: String) {
    FEMALE("female", "Female"),
    MALE("male", "Male"),
    NEUTRAL("neutral", "Neutral"),
    PREFER_NOT_TO_SAY("prefer_not_to_say", "Skip");

    companion object {
        fun fromStorage(raw: String?): UserGender =
            entries.firstOrNull { it.storageKey.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: PREFER_NOT_TO_SAY
    }
}

data class ProfileAvatarOption(
    val id: String,
    val label: String,
    val tagline: String,
    val gender: UserGender
)

/**
 * 6 bespoke hand-drawn ink & pastel wash editorial user avatars matching the SpeakX design board.
 */
val SpeakXProfileAvatarCatalog = listOf(
    ProfileAvatarOption("avatar_female_1", "Meera", "Low bun · Lavender", UserGender.FEMALE),
    ProfileAvatarOption("avatar_female_2", "Riya", "Glasses · Butter", UserGender.FEMALE),
    ProfileAvatarOption("avatar_male_1", "Kabir", "Relaxed · Sage", UserGender.MALE),
    ProfileAvatarOption("avatar_male_2", "Aarav", "Glasses · Peach", UserGender.MALE),
    ProfileAvatarOption("avatar_neutral_1", "Sam", "Olive & notebook", UserGender.NEUTRAL),
    ProfileAvatarOption("avatar_neutral_2", "Noor", "Cup & fountain pen", UserGender.NEUTRAL)
)

private val LegacyAvatarMapping = mapOf(
    "owl" to "avatar_neutral_1",
    "book" to "avatar_neutral_1",
    "coffee" to "avatar_neutral_2",
    "spark" to "avatar_neutral_2",
    "star" to "avatar_female_2",
    "wave" to "avatar_female_1",
    "compass" to "avatar_male_1",
    "lion" to "avatar_male_2"
)

fun avatarsForGender(gender: UserGender): List<ProfileAvatarOption> = when (gender) {
    UserGender.FEMALE -> SpeakXProfileAvatarCatalog.filter { it.gender == UserGender.FEMALE } +
        SpeakXProfileAvatarCatalog.filter { it.gender != UserGender.FEMALE }
    UserGender.MALE -> SpeakXProfileAvatarCatalog.filter { it.gender == UserGender.MALE } +
        SpeakXProfileAvatarCatalog.filter { it.gender != UserGender.MALE }
    UserGender.NEUTRAL -> SpeakXProfileAvatarCatalog.filter { it.gender == UserGender.NEUTRAL } +
        SpeakXProfileAvatarCatalog.filter { it.gender != UserGender.NEUTRAL }
    UserGender.PREFER_NOT_TO_SAY -> SpeakXProfileAvatarCatalog
}

fun defaultAvatarIdForGender(gender: UserGender): String = when (gender) {
    UserGender.FEMALE -> "avatar_female_1"
    UserGender.MALE -> "avatar_male_1"
    UserGender.NEUTRAL, UserGender.PREFER_NOT_TO_SAY -> "avatar_neutral_1"
}

fun resolveProfileAvatar(avatarId: String?): ProfileAvatarOption {
    val normalized = LegacyAvatarMapping[avatarId?.lowercase()] ?: avatarId
    return SpeakXProfileAvatarCatalog.firstOrNull { it.id.equals(normalized, ignoreCase = true) }
        ?: SpeakXProfileAvatarCatalog.first { it.id == "avatar_neutral_1" }
}

/**
 * Authoritative Tutor profile backed by official Gemini Live prebuilt voices.
 * [name] and [geminiVoiceName] match the exact voice ID sent to Gemini Live / TTS.
 */
data class TutorProfile(
    val id: String,
    val name: String,
    val roleSubtitle: String,
    val gender: String,
    val accent: AccentTarget,
    val toneTag: String,
    val styleNote: String,
    val portraitKey: String,
    val geminiVoiceName: String,
    val previewSample: String
)

typealias VoiceOption = TutorProfile

/**
 * Single Source of Truth for SpeakX Gemini Live voices across Onboarding, Home, Speak,
 * Live Voice, AI Chat, Profile, and Gemini Live system prompts.
 */
object TutorRoster {
    val tutors: List<TutorProfile> = listOf(
        TutorProfile(
            id = "charon",
            name = "Charon",
            roleSubtitle = "Informative · Lower pitch",
            gender = "Male",
            accent = AccentTarget.INDIAN_ENGLISH,
            toneTag = "Informative",
            styleNote = "Calm, professional lower-pitch Gemini voice for interviews, meetings, and workplace clarity",
            portraitKey = "charon",
            geminiVoiceName = "Charon",
            previewSample = "Hi! I am Charon. Let us sharpen your workplace clarity, meetings, and interview answers together."
        ),
        TutorProfile(
            id = "kore",
            name = "Kore",
            roleSubtitle = "Firm · Clear & steady",
            gender = "Female",
            accent = AccentTarget.INDIAN_ENGLISH,
            toneTag = "Firm",
            styleNote = "Strong, clear middle-pitch Gemini voice for everyday speaking and hesitation-free flow",
            portraitKey = "kore",
            geminiVoiceName = "Kore",
            previewSample = "Hi! I am Kore. Let us build clear, confident English together, one natural conversation at a time."
        ),
        TutorProfile(
            id = "puck",
            name = "Puck",
            roleSubtitle = "Upbeat · Energetic & warm",
            gender = "Male",
            accent = AccentTarget.BRITISH,
            toneTag = "Upbeat",
            styleNote = "Upbeat, lively middle-pitch Gemini voice for fluency, rhythm, and energetic practice",
            portraitKey = "puck",
            geminiVoiceName = "Puck",
            previewSample = "Hello, I am Puck. Take your time—we will practice lively, natural English that feels comfortable anywhere."
        ),
        TutorProfile(
            id = "aoede",
            name = "Aoede",
            roleSubtitle = "Breezy · Relaxed & natural",
            gender = "Female",
            accent = AccentTarget.NEUTRAL,
            toneTag = "Breezy",
            styleNote = "Relaxed, natural middle-pitch Gemini voice for idioms, stories, and smooth small talk",
            portraitKey = "aoede",
            geminiVoiceName = "Aoede",
            previewSample = "Hello! I am Aoede. We will practice smooth, expressive conversations without judging your accent."
        )
    )

    val defaultTutor: TutorProfile
        get() = tutors.first { it.id == "kore" }

    private val legacyMapping = mapOf(
        // Canonical & extended Gemini voice IDs -> flagship 4 Gemini Live voices
        "charon" to "charon",
        "orus" to "charon",
        "kore" to "kore",
        "leda" to "kore",
        "puck" to "puck",
        "fenrir" to "puck",
        "aoede" to "aoede",
        "zephyr" to "aoede",
        // Previous persona & legacy IDs -> matching Gemini Live voices
        "arjun" to "charon",
        "ananya" to "kore",
        "david" to "puck",
        "sophia" to "aoede",
        "in_arjun" to "charon",
        "neutral_dev" to "charon",
        "in_priya" to "kore",
        "in_meera" to "kore",
        "in_kabir" to "puck",
        "uk_oliver" to "puck",
        "neutral_maya" to "aoede",
        "us_claire" to "aoede"
    )

    fun resolve(rawId: String?): TutorProfile {
        val cleaned = rawId?.trim()?.lowercase().orEmpty()
        if (cleaned.isEmpty()) return defaultTutor
        val mappedId = legacyMapping[cleaned] ?: cleaned
        return tutors.firstOrNull {
            it.id.equals(mappedId, ignoreCase = true) ||
                it.name.equals(cleaned, ignoreCase = true) ||
                it.geminiVoiceName.equals(cleaned, ignoreCase = true)
        } ?: defaultTutor
    }
}

val SpeakXVoiceCatalog: List<TutorProfile>
    get() = TutorRoster.tutors

fun resolveGeminiVoice(voiceId: String?): TutorProfile = TutorRoster.resolve(voiceId)

// --- Firestore Persisted Models ---

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val displayName: String = "Learner",
    val gender: String = UserGender.PREFER_NOT_TO_SAY.storageKey,
    val avatarId: String = "avatar_neutral_1",
    val email: String = "",
    val cefrLevel: String = CefrLevel.B1.name,
    val goal: String = LearningGoal.JOB.name,
    val dailyMinutes: Int = 15,
    val totalXp: Int = 0,
    val streakDays: Int = 1,
    val lastActiveDate: String = "",
    val dailyXpDateKey: String = "",
    val dailyXpEarned: Int = 0,
    val streakFreezeWeekKey: String = "",
    val sessionsAtCurrentLevel: Int = 0,
    val weakAreas: List<String> = listOf("Tenses & Flow", "Formal Register", "Indianisms to Global"),
    val voiceId: String = "kore",
    val preferredAiModel: String = "gemini-4-hydrogen",
    val themeMode: String = "light",
    val accentTarget: String = AccentTarget.INDIAN_ENGLISH.name,
    val speakingSpeed: Double = 1.0,
    val voiceWarmth: Double = 0.7,
    val voiceFormality: Double = 0.5,
    val persona: String = CoachPersona.FRIENDLY_COACH.name,
    val correctionIntensity: String = CorrectionIntensity.NORMAL.name,
    val humorLevel: String = HumorLevel.BALANCED.name,
    val explanationLanguage: String = ExplanationLanguage.HINGLISH.name,
    val coreConsentAccepted: Boolean = false,
    val storeTranscripts: Boolean = false,
    val analyticsOptIn: Boolean = false,
    /** Appearance & Accessibility: in-app reduced-motion override (ORed with the OS setting). */
    val reducedMotion: Boolean = false,
    val ageConfirmed: Boolean = false,
    @get:PropertyName("isMinor") @PropertyName("isMinor") val isMinor: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val placementCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun cefrEnum(): CefrLevel = CefrLevel.safeValueOf(cefrLevel)
    fun genderEnum(): UserGender = UserGender.fromStorage(gender)
    fun goalEnum(): LearningGoal = LearningGoal.safeValueOf(goal)
    fun accentEnum(): AccentTarget = AccentTarget.safeValueOf(accentTarget)
    fun personaEnum(): CoachPersona = CoachPersona.safeValueOf(persona)
    fun correctionEnum(): CorrectionIntensity = CorrectionIntensity.safeValueOf(correctionIntensity)
    fun humorEnum(): HumorLevel = HumorLevel.safeValueOf(humorLevel)
    fun explanationLangEnum(): ExplanationLanguage = ExplanationLanguage.safeValueOf(explanationLanguage)
    fun selectedVoice(): TutorProfile = TutorRoster.resolve(voiceId)
    fun selectedAiModel(): GeminiAiModelOption = resolveGeminiAiModel(preferredAiModel)
    fun selectedAvatar(): ProfileAvatarOption = resolveProfileAvatar(avatarId)
}

@Keep
@IgnoreExtraProperties
data class ConsentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val consentVersion: String = "v1.0",
    val coreAccepted: Boolean = false,
    @get:PropertyName("isMinor") @PropertyName("isMinor") val isMinor: Boolean = false,
    val storeTranscripts: Boolean = false,
    val analyticsOptIn: Boolean = false,
    val ageConfirmed: Boolean = false,
    val uiLanguage: String = "en",
    val action: String = "ONBOARDING",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SkillProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val register: String = "",
    val skill: String = "",
    val masteryScore: Int = 0,
    val attempts: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChapterProgressRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val chapterId: String = "",
    val completedLessonIds: List<String> = emptyList(),
    val bestScore: Int = 0,
    val confidenceGain: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedWordItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val term: String = "",
    val category: String = "WORD", // WORD, IDIOM, SLANG, TENSE
    val phonetic: String = "",
    val meaning: String = "",
    val example: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class DailyTaskItem(
    val taskId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val taskType: String = "VOICE", // LESSON, REVIEW, STORY, VOICE, POLISH, GAME
    val register: String = EnglishRegister.BUSINESS.name,
    val xpReward: Int = 40,
    val targetId: String = ""
)

@Keep
@IgnoreExtraProperties
data class DailyTaskSet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val tasks: List<Map<String, Any>> = emptyList(),
    val completedIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedTasks(): List<DailyTaskItem> = tasks.mapIndexed { idx, map ->
        DailyTaskItem(
            taskId = (map["taskId"] as? String) ?: "task_$idx",
            title = (map["title"] as? String) ?: "Practice Session",
            subtitle = (map["subtitle"] as? String) ?: "",
            taskType = (map["taskType"] as? String) ?: "VOICE",
            register = (map["register"] as? String) ?: EnglishRegister.BUSINESS.name,
            xpReward = (map["xpReward"] as? Number)?.toInt() ?: 40,
            targetId = (map["targetId"] as? String) ?: ""
        )
    }
}

@Keep
@IgnoreExtraProperties
data class TutorSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sessionType: String = "CONVERSATION", // CONVERSATION, LESSON, PRONUNCIATION, GAME, CONFIDENCE
    val title: String = "",
    val register: String = EnglishRegister.CASUAL.name,
    val durationSeconds: Int = 0,
    val rollingSummary: String = "",
    val turnCount: Int = 0,
    val xpEarned: Int = 0,
    val overallScore: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SessionTurn(
    @DocumentId val id: String = "",
    val userId: String = "",
    val speaker: String = "USER",
    val text: String = "",
    val explanation: String = "",
    val turnIndex: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FeedbackReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sessionId: String = "",
    val sessionTitle: String = "",
    val fluencyScore: Int = 0,
    val grammarScore: Int = 0,
    val intelligibilityScore: Int = 0,
    val registerScore: Int = 0,
    val summary: String = "",
    val priorityFixes: List<String> = emptyList(),
    val strengths: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

// --- Chapter-Wise Curriculum, Toolkit & Confidence Models ---

data class LessonComparison(
    val commonOrIndian: String,
    val naturalTarget: String,
    val hinglishNote: String,
    val hindiNote: String,
    val englishNote: String
)

data class LessonExercise(
    val id: String,
    val kind: String, // "ERROR_SPOT", "FILL_BLANK"
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class ChapterLesson(
    val id: String,
    val chapterId: String,
    val orderNumber: Int,
    val title: String,
    val estimatedMinutes: Int,
    val register: EnglishRegister,
    val skill: LanguageSkill,
    val conceptEnglish: String,
    val conceptHinglish: String,
    val conceptHindi: String,
    val comparisons: List<LessonComparison>,
    val practicePrompt: String,
    val modelAnswer: String,
    val xpReward: Int = 45,
    val cefrBadge: String = "",
    val objective: String = "",
    val acceptedAnswers: List<String> = emptyList(),
    val exercises: List<LessonExercise> = emptyList()
)

data class CourseChapter(
    val id: String,
    val number: Int,
    val title: String,
    val subtitle: String,
    val cefrRange: String,
    val methodTag: String,
    /** Explore-Courses filter bucket: "Grammar", "Conversation" or "Vocabulary". */
    val category: String = "",
    val lessons: List<ChapterLesson>
)

data class WordOfTheDayItem(
    val id: String,
    val word: String,
    val ipa: String,
    val partOfSpeech: String,
    val registerTag: String,
    val meaningEnglish: String,
    val meaningHinglish: String,
    val meaningHindi: String,
    val exampleSentence: String,
    val synonymTip: String
)

data class DictionaryEntry(
    val word: String,
    val ipa: String,
    val partOfSpeech: String,
    val englishDefinition: String,
    val hinglishMeaning: String,
    val hindiMeaning: String,
    val casualExample: String,
    val formalExample: String,
    val synonyms: List<String>,
    val antonyms: List<String>,
    val usageTip: String
)

enum class TenseTimeFrame(val label: String) {
    PRESENT("Present"),
    PAST("Past"),
    FUTURE("Future")
}

enum class TenseAspect(val label: String) {
    SIMPLE("Simple"),
    CONTINUOUS("Continuous"),
    PERFECT("Perfect"),
    PERFECT_CONTINUOUS("Perfect Cont.")
}

data class TenseGuide(
    val id: String,
    val name: String,
    val timeFrame: TenseTimeFrame,
    val aspect: TenseAspect,
    val formula: String,
    val hinglishCue: String,
    val hindiCue: String,
    val whenToUse: String,
    val timelinePosition: Float, // 0.0 (far past) .. 0.5 (now) .. 1.0 (future)
    val isSpan: Boolean,
    val examples: List<String>,
    val commonMistake: String,
    val correctedForm: String,
    val miniQuizPrompt: String,
    val miniQuizOptions: List<String>,
    val correctOptionIndex: Int
)

data class IdiomEntry(
    val id: String,
    val phrase: String,
    val category: String, // Everyday, Workplace, Confidence, Storytelling
    val literalTrap: String,
    val realMeaning: String,
    val hinglishNote: String,
    val hindiNote: String,
    val exampleSentence: String
)

data class SlangEntry(
    val id: String,
    val term: String,
    val category: String, // Casual & Friends, Social Media, Global Workplace
    val workSafe: Boolean,
    val safetyBadge: String, // "Safe at Work" or "Friends Only"
    val meaning: String,
    val hinglishNote: String,
    val exampleSentence: String,
    val formalAlternative: String
)

data class ConfidenceChallenge(
    val id: String,
    val title: String,
    val prompt: String,
    val starterHint: String,
    val targetSeconds: Int = 60,
    val xpReward: Int = 55
)

data class ConfidenceGradeResult(
    val confidenceScore: Int,
    val clarityScore: Int,
    val flowNote: String,
    val fillerOrHesitationTip: String,
    val upgradedPowerLine: String,
    val encouragement: String
)

data class GeneratedLesson(
    val title: String,
    val register: EnglishRegister,
    val skill: LanguageSkill,
    val level: CefrLevel,
    val overviewEnglish: String,
    val overviewHinglish: String,
    val overviewHindi: String,
    val comparisons: List<LessonComparison>,
    val practicePrompt: String,
    val modelAnswer: String
)

data class PronunciationDrill(
    val id: String,
    val focusArea: String,
    val targetPhrase: String,
    val phoneticGuide: String,
    val intelligibilityTipEnglish: String,
    val intelligibilityTipHinglish: String,
    val intelligibilityTipHindi: String
)

data class PronunciationResult(
    val intelligibilityScore: Int,
    val rhythmScore: Int,
    val clarityNote: String,
    val localLanguageTip: String,
    val encouragement: String,
    val clarityOfSounds: Int = intelligibilityScore,
    val rhythmAndStress: Int = rhythmScore,
    val paceAndPauses: Int = rhythmScore,
    val whatYouSaid: String = "",
    val whatTutorHeard: String = ""
)

data class TurnAnalysisSuggestion(
    val grammarFix: String? = null,
    val betterPhrasing: String? = null,
    val registerNote: String? = null,
    val vocabularyUpgrade: String? = null,
    val explanationText: String = ""
) {
    fun conciseLines(maxItems: Int = 2): List<String> {
        val out = mutableListOf<String>()
        grammarFix?.takeIf { it.isNotBlank() }?.let { out.add(it) }
        betterPhrasing?.takeIf { it.isNotBlank() }?.let { out.add("Try: \"$it\"") }
        vocabularyUpgrade?.takeIf { it.isNotBlank() }?.let { out.add(it) }
        registerNote?.takeIf { it.isNotBlank() }?.let { out.add(it) }
        if (out.isEmpty() && explanationText.isNotBlank()) out.add(explanationText)
        return out.take(maxItems.coerceIn(1, 2))
    }
}

data class WeeklyReportSummary(
    val windowDays: Int = 7,
    val totalMinutes: Int = 0,
    val sessionsCompleted: Int = 0,
    val avgIntelligibility: Int? = null,
    val intelligibilityTrendDelta: Int? = null,
    val strengths: List<String> = emptyList(),
    val focusAreas: List<String> = emptyList(),
    val nextStep: String = "Complete one 5-minute speaking session to start your weekly summary."
)

data class PlacementResult(
    val cefrLevel: CefrLevel,
    val listeningScore: Int,
    val readingScore: Int,
    val speakingScore: Int,
    val writingScore: Int,
    val weakAreas: List<String>,
    val summary: String
)

data class LiveChatTurn(
    val id: String,
    val speaker: String, // USER or TUTOR
    val text: String,
    val coachTip: String = "",
    val isStreaming: Boolean = false
)

enum class GameCategory(val label: String) {
    ALL("All Games"),
    GRAMMAR("Tenses & Grammar"),
    VOCAB("Idioms & Slang"),
    CONFIDENCE("Speaking & Real Life")
}

enum class GameType(
    val title: String,
    val subtitle: String,
    val category: GameCategory,
    val badge: String,
    val xpReward: Int
) {
    TENSE_TIME_MACHINE(
        "Tense Time Machine",
        "Lock the exact past, present, or future verb form on the timeline",
        GameCategory.GRAMMAR,
        "NEW · TENSES",
        55
    ),
    IDIOM_SLANG_DECODER(
        "Idiom & Slang Decoder",
        "Pick the natural idiom or modern slang for real-life situations",
        GameCategory.VOCAB,
        "NEW · NATIVE",
        55
    ),
    CONFIDENCE_SPEED_SPEAK(
        "Confidence Speed-Speak",
        "Speak for 60 seconds with zero hesitation & earn a Confidence Score",
        GameCategory.CONFIDENCE,
        "NEW · SPEAK",
        70
    ),
    REGISTER_SORTER(
        "Register Sorter",
        "Rapid-tag Casual, Formal, or Business English with combo streaks",
        GameCategory.VOCAB,
        "TONE",
        45
    ),
    HINGLISH_RACE(
        "Hinglish-to-English Blitz",
        "Beat the clock translating everyday Hinglish into crisp English",
        GameCategory.CONFIDENCE,
        "TIMED AI",
        60
    ),
    SPOT_MISTAKE(
        "Spot the Slip",
        "Tap the exact article, tense, or Indianism error to upgrade it",
        GameCategory.GRAMMAR,
        "PRECISION",
        50
    ),
    SENTENCE_SCRAMBLE(
        "Sentence Builder",
        "Assemble natural phrases tile-by-tile & hear Gemini speak it",
        GameCategory.GRAMMAR,
        "SYNTAX",
        45
    ),
    OFFICE_QUEST(
        "Workplace Boss Quest",
        "Handle an HR interview, global client call, or promotion review",
        GameCategory.CONFIDENCE,
        "ROLEPLAY",
        75
    )
}

// --- SuperFluency 5-Step Loop, SM-2 Spaced Repetition, Reading Stories & AI Coach Models ---

enum class SuperFluencyStep(val stepNumber: Int, val shortTitle: String, val badgeLabel: String) {
    PATTERN_RULE(1, "Pattern Rule", "STEP 1 · RULE"),
    LISTEN_JUMBLE(2, "Listen & Build", "STEP 2 · JUMBLE"),
    GUIDED_TRANSLATION(3, "Guided Translate", "STEP 3 · TRANSLATE"),
    FREE_SPEAKING(4, "Free Speaking", "STEP 4 · SPEAK"),
    LOCK_IN_SRS(5, "Lock In Memory", "STEP 5 · REVIEW DECK")
}

data class GuidedTranslationResult(
    val score: Int,
    val naturalEnglish: String,
    val correctedDiffNote: String,
    val explanationInNativeLang: String
)

enum class SrsQuality(val label: String, val hintDays: String, val qualityValue: Int) {
    AGAIN("Again", "Today", 1),
    HARD("Hard", "1d", 3),
    GOOD("Good", "3d+", 4),
    EASY("Easy", "7d+", 5)
}

@Keep
@IgnoreExtraProperties
data class SrsReviewCard(
    @DocumentId val id: String = "",
    val userId: String = "",
    val prompt: String = "",
    val answer: String = "",
    val explanation: String = "",
    val sourceType: String = "LESSON", // LESSON, WORDBOOK, MISTAKE, STORY
    val intervalDays: Int = 1,
    val easeFactor: Double = 2.5,
    val repetitions: Int = 0,
    val dueEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class StoryQuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class ReadingStory(
    val id: String,
    val title: String,
    val subtitle: String,
    val cefrLevel: CefrLevel,
    val category: String, // Everyday, Workplace, Travel, Leadership
    val readMinutes: Int,
    val paragraphs: List<String>,
    val keyWords: List<String>,
    val quiz: List<StoryQuizQuestion>,
    val retellPrompt: String,
    val xpReward: Int = 50
)

data class WordQuickExplain(
    val word: String,
    val ipa: String,
    val partOfSpeech: String,
    val simpleEnglishMeaning: String,
    val nativeLanguageMeaning: String,
    val exampleSentence: String
)

data class StoryRetellResult(
    val comprehensionScore: Int,
    val fluencyScore: Int,
    val improvedRetell: String,
    val feedbackInNativeLang: String,
    val keyTakeaway: String
)

data class DoubtChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val speakableExample: String = "",
    val isStreaming: Boolean = false
)

enum class WritingTone(val title: String, val description: String) {
    CASUAL("Casual", "Friendly & warm for peers or WhatsApp"),
    POLITE("Polite", "Kind, respectful & clear for everyday requests"),
    FORMAL("Formal", "Refined & official for applications or notices"),
    BUSINESS("Business", "Crisp, modern workplace email or Slack"),
    INTERVIEW("Interview", "Confident, impact-focused HR & hiring tone")
}

data class WritingFixItem(
    val original: String,
    val improved: String,
    val reason: String
)

data class WritingPolishResult(
    val polishedText: String,
    val clarityScore: Int,
    val toneSummary: String,
    val fixes: List<WritingFixItem>,
    val nativeCoachTip: String
)

fun ChapterLesson.jumbleSentence(): String =
    comparisons.firstOrNull()?.naturalTarget?.takeIf { it.isNotBlank() } ?: modelAnswer

fun ChapterLesson.translationPromptCue(): String {
    val firstCmp = comparisons.firstOrNull()
    return if (firstCmp != null) {
        "Upgrade this phrasing into crisp, natural English: \"${firstCmp.commonOrIndian}\""
    } else {
        practicePrompt
    }
}

