package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.billing.BillingEntitlements
import com.example.billing.PlanTier
import com.example.billing.UserEntitlement
import com.example.data.CachedSessionSummary
import com.example.data.CachedTranscriptEntry
import com.example.data.ChapterCatalog
import com.example.data.CurriculumCatalog
import com.example.data.InMemoryKeyValueStore
import com.example.data.LiveTranscriptReducer
import com.example.data.PendingPlacementStore
import com.example.data.PracticeGradeResult
import com.example.data.ReadingCatalog
import com.example.data.ReminderPreferences
import com.example.data.SpeakXLocalCache
import com.example.data.SpeakXRepository
import com.example.data.SpeakXTelemetry
import com.example.data.TutorAiRepository
import com.example.data.VoiceScenario
import com.example.data.WeeklyReportCalculator
import com.example.model.AccentTarget
import com.example.model.CefrLevel
import com.example.model.ChapterLesson
import com.example.model.ChapterProgressRecord
import com.example.model.ConfidenceChallenge
import com.example.model.ConfidenceGradeResult
import com.example.model.DailyTaskItem
import com.example.model.DailyTaskSet
import com.example.model.DictionaryEntry
import com.example.model.DoubtChatMessage
import com.example.model.EnglishRegister
import com.example.model.ExplanationLanguage
import com.example.model.FeedbackReport
import com.example.model.GeneratedLesson
import com.example.model.GuidedTranslationResult
import com.example.model.LanguageSkill
import com.example.model.LearningGoal
import com.example.model.LiveChatTurn
import com.example.model.PlacementResult
import com.example.model.PronunciationDrill
import com.example.model.PronunciationResult
import com.example.model.ReadingStory
import com.example.model.SavedWordItem
import com.example.model.SkillProgress
import com.example.model.SrsQuality
import com.example.model.SrsReviewCard
import com.example.model.StoryRetellResult
import com.example.model.SuperFluencyStep
import com.example.model.TutorSession
import com.example.model.UserProfile
import com.example.model.VoiceOption
import com.example.model.WeeklyReportSummary
import com.example.model.WordOfTheDayItem
import com.example.model.WordQuickExplain
import com.example.model.WritingFixItem
import com.example.model.WritingPolishResult
import com.example.model.WritingTone
import com.example.model.jumbleSentence
import com.example.model.resolveGeminiAiModel
import com.example.model.resolveGeminiVoice
import com.example.model.resolveProfileAvatar
import com.example.model.translationPromptCue
import com.example.notifications.DailyReminderScheduler
import com.example.ui.theme.AppThemeMode
import com.example.voice.LiveConnectionState
import com.example.voice.VoiceController
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "SpeakXViewModel"

sealed interface DataState<out T> {
    data object Loading : DataState<Nothing>
    data class Success<T>(val data: T) : DataState<T>
    data class Error(val message: String) : DataState<Nothing>
}

data class VoiceSessionUiState(
    val activeScenario: VoiceScenario = CurriculumCatalog.voiceScenarios.first(),
    val activeRegister: EnglishRegister = EnglishRegister.INTERVIEW,
    val turns: List<LiveChatTurn> = emptyList(),
    val rollingSummary: String = "",
    val elapsedSeconds: Int = 0,
    val plannedMinutes: Int = 5,
    val currentStage: String = "Setup",
    val isRunning: Boolean = false,
    val isThinking: Boolean = false,
    val isGeneratingReport: Boolean = false,
    val latestReport: FeedbackReport? = null,
    val error: String? = null,
    val autoSpeakReplies: Boolean = true
)

data class ChapterLessonUiState(
    val activeLesson: ChapterLesson? = null,
    val currentStep: SuperFluencyStep = SuperFluencyStep.PATTERN_RULE,
    val explanationOverride: ExplanationLanguage? = null,
    val jumbleSolved: Boolean = false,
    val isGradingTranslation: Boolean = false,
    val translationResult: GuidedTranslationResult? = null,
    val isGradingPractice: Boolean = false,
    val practiceResult: PracticeGradeResult? = null,
    val srsEnrolledCount: Int = 0,
    val aiExtraLesson: GeneratedLesson? = null,
    val isGeneratingExtra: Boolean = false,
    val error: String? = null
)

data class ReadingStudioUiState(
    val activeStory: ReadingStory? = null,
    val isLookingUpWord: Boolean = false,
    val tappedWord: String? = null,
    val wordExplain: WordQuickExplain? = null,
    val wordError: String? = null,
    val isGradingRetell: Boolean = false,
    val retellResult: StoryRetellResult? = null,
    val retellError: String? = null
)

data class AiCoachUiState(
    val activeSubMode: Int = 0, // 0 = Ask Doubt, 1 = Polish Writing
    val doubtMessages: List<DoubtChatMessage> = emptyList(),
    val isDoubtStreaming: Boolean = false,
    val doubtError: String? = null,
    val writingTone: WritingTone = WritingTone.BUSINESS,
    val isPolishingWriting: Boolean = false,
    val polishResult: WritingPolishResult? = null,
    val polishError: String? = null
)

data class AdaptivePlanUiState(
    val isGenerating: Boolean = false,
    val error: String? = null
)

data class SrsSessionUiState(
    val isOpen: Boolean = false,
    val reviewedCount: Int = 0,
    val completedBanner: String? = null
)

data class DictionaryUiState(
    val query: String = "",
    val isLoading: Boolean = false,
    val entry: DictionaryEntry? = null,
    val recentSearches: List<String> = listOf("Articulate", "Prepone", "Proactive", "Bite the bullet", "No-brainer"),
    val error: String? = null
)

data class ConfidenceUiState(
    val challengeOffset: Int = 0,
    val challenge: ConfidenceChallenge = ChapterCatalog.todayConfidenceChallenge(0),
    val isGrading: Boolean = false,
    val result: ConfidenceGradeResult? = null,
    val error: String? = null
)

data class WordOfDayUiState(
    val dayOffset: Int = 0,
    val word: WordOfTheDayItem = ChapterCatalog.todayWordOfTheDay(0),
    val isGradingUsage: Boolean = false,
    val usageResult: PracticeGradeResult? = null,
    val error: String? = null
)

data class PronunciationUiState(
    val currentDrill: PronunciationDrill = CurriculumCatalog.pronunciationDrills.first(),
    val spokenText: String = "",
    val isGrading: Boolean = false,
    val result: PronunciationResult? = null,
    val error: String? = null
)

data class PlacementUiState(
    val isGrading: Boolean = false,
    val result: PlacementResult? = null,
    val error: String? = null
)

class SpeakXViewModel(
    private val repository: SpeakXRepository,
    private val aiRepository: TutorAiRepository,
    val voiceController: VoiceController,
    private val pendingPlacementStore: PendingPlacementStore? = null,
    private val telemetry: SpeakXTelemetry = SpeakXTelemetry(),
    private val localCache: SpeakXLocalCache = SpeakXLocalCache(InMemoryKeyValueStore())
) : ViewModel() {

    val profileState: StateFlow<DataState<UserProfile?>> = repository.observeUserProfile()
        .map<UserProfile?, DataState<UserProfile?>> { DataState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(DataState.Error((fsErr ?: error).message ?: "Failed to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataState.Loading)

    val progressState: StateFlow<DataState<List<SkillProgress>>> = repository.observeProgress()
        .map<List<SkillProgress>, DataState<List<SkillProgress>>> { DataState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(DataState.Error((fsErr ?: error).message ?: "Failed to load progress"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataState.Loading)

    val chapterProgressState: StateFlow<DataState<List<ChapterProgressRecord>>> = repository.observeChapterProgress()
        .map<List<ChapterProgressRecord>, DataState<List<ChapterProgressRecord>>> { DataState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(DataState.Error((fsErr ?: error).message ?: "Failed to load chapter progress"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataState.Loading)

    val savedWordsState: StateFlow<DataState<List<SavedWordItem>>> = repository.observeSavedWords()
        .map<List<SavedWordItem>, DataState<List<SavedWordItem>>> { DataState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(DataState.Error((fsErr ?: error).message ?: "Failed to load saved words"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataState.Loading)

    val dailyTasksState: StateFlow<DataState<DailyTaskSet?>> = repository.observeTodayTasks()
        .map<DailyTaskSet?, DataState<DailyTaskSet?>> { DataState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(DataState.Error((fsErr ?: error).message ?: "Failed to load daily tasks"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataState.Loading)

    val sessionsState: StateFlow<DataState<List<TutorSession>>> = repository.observeSessions()
        .map<List<TutorSession>, DataState<List<TutorSession>>> { DataState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(DataState.Error((fsErr ?: error).message ?: "Failed to load sessions"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataState.Loading)

    val feedbackState: StateFlow<DataState<List<FeedbackReport>>> = repository.observeFeedbackReports()
        .map<List<FeedbackReport>, DataState<List<FeedbackReport>>> { DataState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(DataState.Error((fsErr ?: error).message ?: "Failed to load feedback reports"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataState.Loading)

    // Optimistic voice ID override — prevents card vs. spoken voice mismatch during async Firestore sync
    private val _optimisticVoiceId = MutableStateFlow<String?>(null)

    val activeVoice: StateFlow<VoiceOption> = combine(profileState, _optimisticVoiceId) { pState, overrideId ->
        val profileVoiceId = (pState as? DataState.Success)?.data?.voiceId
        resolveGeminiVoice(overrideId ?: profileVoiceId)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, resolveGeminiVoice("Kore"))

    // Derived Confidence Score (0-100) reflecting real chapter milestones, confidence drills, and voice reports
    /**
     * Headline confidence score. The weighting lives in [ConfidenceScorer] so it can be
     * unit-tested; this is now pure plumbing over the three upstream flows.
     */
    val confidenceIndex: StateFlow<Int> = combine(
        chapterProgressState,
        sessionsState,
        feedbackState
    ) { chState, sessState, fbState ->
        ConfidenceScorer.score(
            chapters = (chState as? DataState.Success)?.data.orEmpty(),
            sessions = (sessState as? DataState.Success)?.data.orEmpty(),
            reports = (fbState as? DataState.Success)?.data.orEmpty()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ConfidenceScorer.BASELINE)

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _chapterLessonState = MutableStateFlow(ChapterLessonUiState())
    val chapterLessonState: StateFlow<ChapterLessonUiState> = _chapterLessonState.asStateFlow()

    private val _wordOfDayState = MutableStateFlow(WordOfDayUiState())
    val wordOfDayState: StateFlow<WordOfDayUiState> = _wordOfDayState.asStateFlow()

    private val _confidenceState = MutableStateFlow(ConfidenceUiState())
    val confidenceState: StateFlow<ConfidenceUiState> = _confidenceState.asStateFlow()

    private val _dictionaryState = MutableStateFlow(DictionaryUiState())
    val dictionaryState: StateFlow<DictionaryUiState> = _dictionaryState.asStateFlow()

    private val _voiceState = MutableStateFlow(VoiceSessionUiState())
    val voiceState: StateFlow<VoiceSessionUiState> = _voiceState.asStateFlow()

    private val _pronunciationState = MutableStateFlow(PronunciationUiState())
    val pronunciationState: StateFlow<PronunciationUiState> = _pronunciationState.asStateFlow()

    private val _placementState = MutableStateFlow(PlacementUiState())
    val placementState: StateFlow<PlacementUiState> = _placementState.asStateFlow()

    val srsCardsState: StateFlow<DataState<List<SrsReviewCard>>> = repository.observeSrsCards()
        .map<List<SrsReviewCard>, DataState<List<SrsReviewCard>>> { DataState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(DataState.Error((fsErr ?: error).message ?: "Failed to load review deck"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataState.Loading)

    private val _readingState = MutableStateFlow(ReadingStudioUiState())
    val readingState: StateFlow<ReadingStudioUiState> = _readingState.asStateFlow()

    private val _aiCoachState = MutableStateFlow(AiCoachUiState())
    val aiCoachState: StateFlow<AiCoachUiState> = _aiCoachState.asStateFlow()

    private val _adaptivePlanState = MutableStateFlow(AdaptivePlanUiState())
    val adaptivePlanState: StateFlow<AdaptivePlanUiState> = _adaptivePlanState.asStateFlow()

    private val _srsSessionState = MutableStateFlow(SrsSessionUiState())
    val srsSessionState: StateFlow<SrsSessionUiState> = _srsSessionState.asStateFlow()

    private val _toolkitModuleSelection = MutableStateFlow(0)
    val toolkitModuleSelection: StateFlow<Int> = _toolkitModuleSelection.asStateFlow()

    private val _pendingPlacement = MutableStateFlow(pendingPlacementStore?.load())
    val pendingPlacement: StateFlow<PlacementResult?> = _pendingPlacement.asStateFlow()

    private val _exportedJson = MutableStateFlow<String?>(null)
    val exportedJson: StateFlow<String?> = _exportedJson.asStateFlow()

    val entitlementState: StateFlow<UserEntitlement> = repository.observeUserEntitlement()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserEntitlement())

    val weeklyReportState: StateFlow<WeeklyReportSummary> = combine(sessionsState, feedbackState) { sState, fState ->
        WeeklyReportCalculator.compute(
            sessions = (sState as? DataState.Success)?.data.orEmpty(),
            feedback = (fState as? DataState.Success)?.data.orEmpty()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), WeeklyReportSummary())

    private val _offlineLessonsReady = MutableStateFlow(localCache.isOfflineLessonsReady())
    val offlineLessonsReady: StateFlow<Boolean> = _offlineLessonsReady.asStateFlow()

    private val _lowDataMode = MutableStateFlow(localCache.isLowDataMode())
    val lowDataMode: StateFlow<Boolean> = _lowDataMode.asStateFlow()

    private val _reducedMotionOverride = MutableStateFlow(localCache.isReducedMotionOverride())
    val reducedMotionOverride: StateFlow<Boolean> = _reducedMotionOverride.asStateFlow()

    private val _themeMode = MutableStateFlow(AppThemeMode.fromStorage(localCache.getThemeMode()))
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private val _livePresentationMode = MutableStateFlow(localCache.getLivePresentationMode())
    val livePresentationMode: StateFlow<String> = _livePresentationMode.asStateFlow()

    private val _reminderPreferences = MutableStateFlow(localCache.getReminderPreferences())
    val reminderPreferences: StateFlow<ReminderPreferences> = _reminderPreferences.asStateFlow()

    private val _voiceUsedSecondsToday = MutableStateFlow(localCache.getVoiceUsedSecondsToday(repository.todayDateKey()))
    val voiceUsedSecondsToday: StateFlow<Int> = _voiceUsedSecondsToday.asStateFlow()

    private val _localTranscriptMatches = MutableStateFlow<List<CachedTranscriptEntry>>(emptyList())
    val localTranscriptMatches: StateFlow<List<CachedTranscriptEntry>> = _localTranscriptMatches.asStateFlow()

    private var timerJob: Job? = null

    init {
        voiceController.onLatencyMeasured = { stage, latencyMs ->
            telemetry.logVoiceLatencySampled(currentProfile(), stage, latencyMs)
        }
        viewModelScope.launch {
            repository.ensureUserProfileExists()
                .onSuccess { existingProfile ->
                    if (existingProfile.onboardingCompleted && existingProfile.themeMode.isNotBlank()) {
                        val cloudTheme = AppThemeMode.fromStorage(existingProfile.themeMode)
                        localCache.setThemeMode(cloudTheme.storageKey)
                        _themeMode.value = cloudTheme
                    }
                    val pending = _pendingPlacement.value
                    if (pending != null && existingProfile.onboardingCompleted && !existingProfile.placementCompleted) {
                        syncPendingPlacement(existingProfile, pending)
                    }
                }
                .onFailure { err ->
                    Log.e(TAG, "Profile bootstrap failed", err)
                    _statusBanner.value = err.localizedMessage ?: "Unable to initialize profile."
                }
        }
    }

    private suspend fun syncPendingPlacement(profile: UserProfile, pending: PlacementResult) {
        val areas = pending.weakAreas.ifEmpty { profile.weakAreas }.take(10)
        repository.updateProfileFields(
            fields = mapOf(
                "cefrLevel" to pending.cefrLevel.name,
                "weakAreas" to areas,
                "placementCompleted" to true
            ),
            enforceMinorSafety = profile.isMinor
        ).onSuccess {
            repository.awardXpAndUpdateStreak(profile, 100, areas)
            pendingPlacementStore?.clear()
            _pendingPlacement.value = null
            _statusBanner.value = "Saved your pre-sign-in placement (${pending.cefrLevel.code}) • +100 XP!"
        }
    }

    fun currentProfile(): UserProfile =
        (profileState.value as? DataState.Success)?.data ?: UserProfile()

    fun currentActiveVoice(): VoiceOption = activeVoice.value

    fun dismissBanner() {
        _statusBanner.value = null
    }

    fun clearExportedJson() {
        _exportedJson.value = null
    }

    // --- Onboarding & Placement ---
    fun completeOnboarding(
        displayName: String = currentProfile().displayName,
        avatarId: String = currentProfile().avatarId,
        goal: LearningGoal,
        cefrLevel: CefrLevel,
        dailyMinutes: Int,
        explanationLanguage: ExplanationLanguage,
        voiceId: String,
        preferredAiModel: String = "gemini-4-hydrogen",
        themeMode: AppThemeMode = _themeMode.value,
        accentTarget: AccentTarget,
        storeTranscripts: Boolean,
        analyticsOptIn: Boolean,
        ageConfirmed: Boolean,
        isMinor: Boolean = false,
        uiLanguage: String = "en"
    ) {
        val voice = resolveGeminiVoice(voiceId)
        val aiModel = resolveGeminiAiModel(preferredAiModel)
        val resolvedAvatar = resolveProfileAvatar(avatarId).id
        val safeNickname = displayName.trim().ifBlank { "Learner" }.take(50)
        _optimisticVoiceId.value = voice.id
        localCache.setThemeMode(themeMode.storageKey)
        _themeMode.value = themeMode
        val effectiveStoreTranscripts = storeTranscripts && !isMinor
        val effectiveAnalyticsOptIn = analyticsOptIn && !isMinor
        val pending = _pendingPlacement.value

        viewModelScope.launch {
            val profile = currentProfile()
            val appliedWeakAreas = pending?.weakAreas?.ifEmpty { null }
            val fields = mutableMapOf<String, Any>(
                "displayName" to safeNickname,
                "avatarId" to resolvedAvatar,
                "goal" to goal.name,
                "cefrLevel" to (pending?.cefrLevel ?: cefrLevel).name,
                "dailyMinutes" to dailyMinutes.coerceIn(5, 120),
                "explanationLanguage" to explanationLanguage.name,
                "voiceId" to voice.id,
                "preferredAiModel" to aiModel.id,
                "themeMode" to themeMode.storageKey,
                "accentTarget" to accentTarget.name,
                "coreConsentAccepted" to true,
                "storeTranscripts" to effectiveStoreTranscripts,
                "analyticsOptIn" to effectiveAnalyticsOptIn,
                "ageConfirmed" to ageConfirmed,
                "isMinor" to isMinor,
                "onboardingCompleted" to true
            )
            if (pending != null) {
                fields["placementCompleted"] = true
                if (appliedWeakAreas != null) {
                    fields["weakAreas"] = appliedWeakAreas
                }
            }
            repository.updateProfileFields(fields, enforceMinorSafety = isMinor)
                .onSuccess {
                    repository.recordConsentLog(
                        consentVersion = "v1.0",
                        coreAccepted = true,
                        isMinor = isMinor,
                        storeTranscripts = effectiveStoreTranscripts,
                        analyticsOptIn = effectiveAnalyticsOptIn,
                        ageConfirmed = ageConfirmed,
                        uiLanguage = uiLanguage,
                        action = "ONBOARDING"
                    )
                    if (pending != null) {
                        repository.awardXpAndUpdateStreak(profile, 100, appliedWeakAreas)
                        pendingPlacementStore?.clear()
                        _pendingPlacement.value = null
                        _statusBanner.value = "Welcome, $safeNickname! Placement ${pending.cefrLevel.code} synced (+100 XP)."
                    } else {
                        _statusBanner.value = "Welcome, $safeNickname! ${voice.name} on ${aiModel.label} is ready."
                    }
                }
                .onFailure { e ->
                    _statusBanner.value = e.localizedMessage ?: "Failed to save onboarding settings."
                }
        }
    }

    fun submitPlacementTest(
        listeningAnswer: String,
        readingAnswer: String,
        speakingAnswer: String,
        writingAnswer: String
    ) {
        viewModelScope.launch {
            _placementState.value = PlacementUiState(isGrading = true)
            val profile = currentProfile()
            aiRepository.gradePlacementTest(
                profile = profile,
                listeningAnswer = listeningAnswer,
                readingAnswer = readingAnswer,
                speakingAnswer = speakingAnswer,
                writingAnswer = writingAnswer
            ).onSuccess { result ->
                _placementState.value = PlacementUiState(isGrading = false, result = result)
                repository.updateProfileFields(
                    mapOf(
                        "cefrLevel" to result.cefrLevel.name,
                        "weakAreas" to result.weakAreas.ifEmpty { profile.weakAreas }.take(10),
                        "placementCompleted" to true
                    )
                )
                repository.awardXpAndUpdateStreak(profile, 100, result.weakAreas)
                _statusBanner.value = "Placement complete! Calibrated to CEFR ${result.cefrLevel.code} (+100 XP)"
            }.onFailure { e ->
                _placementState.value = PlacementUiState(
                    isGrading = false,
                    error = e.localizedMessage ?: "Placement grading failed. Please try again."
                )
            }
        }
    }

    fun resetPlacementUi() {
        _placementState.value = PlacementUiState()
    }

    // --- Chapter-Wise 5-Step SuperFluency Studio ---
    fun openChapterLesson(lesson: ChapterLesson) {
        _chapterLessonState.value = ChapterLessonUiState(
            activeLesson = lesson,
            currentStep = SuperFluencyStep.PATTERN_RULE
        )
    }

    fun openChapterLessonById(lessonId: String) {
        val found = ChapterCatalog.chapters
            .flatMap { it.lessons }
            .firstOrNull { it.id == lessonId }
            ?: ChapterCatalog.chapters.first().lessons.first()
        openChapterLesson(found)
    }

    fun closeChapterLesson() {
        voiceController.stopSpeaking()
        _chapterLessonState.value = ChapterLessonUiState()
    }

    fun setChapterExplanationOverride(lang: ExplanationLanguage) {
        _chapterLessonState.value = _chapterLessonState.value.copy(explanationOverride = lang)
    }

    fun goToSuperFluencyStep(step: SuperFluencyStep) {
        _chapterLessonState.value = _chapterLessonState.value.copy(currentStep = step, error = null)
    }

    fun markJumbleSolved() {
        _chapterLessonState.value = _chapterLessonState.value.copy(jumbleSolved = true, error = null)
    }

    fun submitGuidedTranslation(attempt: String) {
        val lesson = _chapterLessonState.value.activeLesson ?: return
        val clean = attempt.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            _chapterLessonState.value = _chapterLessonState.value.copy(isGradingTranslation = true, error = null)
            val profile = currentProfile()
            val effectiveProfile = _chapterLessonState.value.explanationOverride?.let {
                profile.copy(explanationLanguage = it.name)
            } ?: profile
            aiRepository.evaluateGuidedTranslation(
                profile = effectiveProfile,
                lessonTitle = lesson.title,
                promptCue = lesson.translationPromptCue(),
                referenceTarget = lesson.jumbleSentence(),
                learnerAttempt = clean
            ).onSuccess { res ->
                _chapterLessonState.value = _chapterLessonState.value.copy(
                    isGradingTranslation = false,
                    translationResult = res
                )
            }.onFailure { err ->
                _chapterLessonState.value = _chapterLessonState.value.copy(
                    isGradingTranslation = false,
                    error = err.localizedMessage ?: "Translation check failed. Please retry."
                )
            }
        }
    }

    fun submitChapterLessonPractice(answer: String) {
        val lesson = _chapterLessonState.value.activeLesson ?: return
        if (answer.isBlank()) return
        viewModelScope.launch {
            _chapterLessonState.value = _chapterLessonState.value.copy(isGradingPractice = true, error = null)
            val profile = currentProfile()
            val effectiveProfile = _chapterLessonState.value.explanationOverride?.let {
                profile.copy(explanationLanguage = it.name)
            } ?: profile
            aiRepository.evaluatePracticeResponse(
                profile = effectiveProfile,
                register = lesson.register,
                promptText = lesson.practicePrompt,
                learnerAnswer = answer
            ).onSuccess { graded ->
                var enrolled = 0
                // Enroll primary lesson pattern into SM-2 Spaced Repetition Deck
                val primaryCmp = lesson.comparisons.firstOrNull()
                if (primaryCmp != null) {
                    val note = when (effectiveProfile.explanationLangEnum()) {
                        ExplanationLanguage.ENGLISH -> primaryCmp.englishNote
                        ExplanationLanguage.HINDI -> primaryCmp.hindiNote
                        else -> primaryCmp.hinglishNote
                    }
                    repository.upsertSrsCard(
                        cardId = "lesson_${lesson.id}_pattern",
                        prompt = "Upgrade naturally: \"${primaryCmp.commonOrIndian}\"",
                        answer = primaryCmp.naturalTarget,
                        explanation = note,
                        sourceType = "LESSON",
                        dueNow = false
                    ).onSuccess { enrolled++ }
                }
                // Enroll learner's upgraded sentence if score < 92 so weak spots repeat automatically
                if (graded.score < 92 && graded.improvedSentence.isNotBlank()) {
                    repository.upsertSrsCard(
                        cardId = "mistake_${lesson.id}",
                        prompt = lesson.practicePrompt,
                        answer = graded.improvedSentence,
                        explanation = graded.feedbackInUserLanguage,
                        sourceType = "MISTAKE",
                        dueNow = true
                    ).onSuccess { enrolled++ }
                }

                _chapterLessonState.value = _chapterLessonState.value.copy(
                    isGradingPractice = false,
                    practiceResult = graded,
                    srsEnrolledCount = enrolled,
                    currentStep = SuperFluencyStep.LOCK_IN_SRS
                )
                repository.recordChapterLessonCompleted(lesson.chapterId, lesson.id, graded.score, confidenceGain = 6)
                repository.recordSkillProgress(lesson.register.name, lesson.skill.name, graded.score)
                repository.awardXpAndUpdateStreak(profile, lesson.xpReward)
                telemetry.logLessonCompleted(profile, lesson.register.name, profile.cefrLevel)
                _statusBanner.value = "SuperFluency lesson complete (${graded.score}/100) · +${lesson.xpReward} XP!"
            }.onFailure { err ->
                _chapterLessonState.value = _chapterLessonState.value.copy(
                    isGradingPractice = false,
                    error = err.localizedMessage ?: "Practice grading failed. Please retry."
                )
            }
        }
    }

    fun markChapterLessonStudied(lesson: ChapterLesson) {
        viewModelScope.launch {
            val profile = currentProfile()
            val primaryCmp = lesson.comparisons.firstOrNull()
            if (primaryCmp != null) {
                repository.upsertSrsCard(
                    cardId = "lesson_${lesson.id}_pattern",
                    prompt = "Upgrade naturally: \"${primaryCmp.commonOrIndian}\"",
                    answer = primaryCmp.naturalTarget,
                    explanation = primaryCmp.hinglishNote,
                    sourceType = "LESSON",
                    dueNow = true
                )
            }
            repository.recordChapterLessonCompleted(lesson.chapterId, lesson.id, score = 85, confidenceGain = 5)
            repository.recordSkillProgress(lesson.register.name, lesson.skill.name, 85)
            repository.awardXpAndUpdateStreak(profile, lesson.xpReward)
            telemetry.logLessonCompleted(profile, lesson.register.name, profile.cefrLevel)
            _statusBanner.value = "Lesson completed & saved to Smart Review • +${lesson.xpReward} XP!"
        }
    }

    fun generateAiBonusExamplesForLesson() {
        val lesson = _chapterLessonState.value.activeLesson ?: return
        viewModelScope.launch {
            _chapterLessonState.value = _chapterLessonState.value.copy(isGeneratingExtra = true, error = null)
            val profile = currentProfile()
            aiRepository.generateRegisterLesson(
                profile = profile,
                register = lesson.register,
                skill = lesson.skill,
                level = profile.cefrEnum()
            ).onSuccess { generated ->
                _chapterLessonState.value = _chapterLessonState.value.copy(
                    isGeneratingExtra = false,
                    aiExtraLesson = generated
                )
            }.onFailure { err ->
                _chapterLessonState.value = _chapterLessonState.value.copy(
                    isGeneratingExtra = false,
                    error = err.localizedMessage ?: "Could not generate extra examples."
                )
            }
        }
    }

    // --- SM-2 Spaced Repetition Deck ---
    fun openSrsReviewOverlay() {
        _srsSessionState.value = SrsSessionUiState(isOpen = true, reviewedCount = 0)
    }

    fun closeSrsReviewOverlay() {
        voiceController.stopSpeaking()
        val count = _srsSessionState.value.reviewedCount
        _srsSessionState.value = SrsSessionUiState(isOpen = false)
        if (count > 0) {
            viewModelScope.launch {
                val xp = (count * 10).coerceIn(15, 80)
                repository.awardXpAndUpdateStreak(currentProfile(), xp)
                repository.saveSessionAndFeedback(
                    sessionType = "REVIEW",
                    title = "Smart Review Deck ($count cards)",
                    register = EnglishRegister.CASUAL.name,
                    durationSeconds = (count * 18).coerceIn(20, 600),
                    rollingSummary = "Reviewed $count spaced-repetition cards using SM-2 recall intervals.",
                    turns = emptyList(),
                    storeTranscripts = false,
                    xpEarned = xp,
                    feedback = null
                )
                _statusBanner.value = "Reviewed $count cards • +$xp XP!"
            }
        }
    }

    fun submitSrsReview(card: SrsReviewCard, quality: SrsQuality) {
        viewModelScope.launch {
            repository.reviewSrsCard(card, quality)
                .onSuccess { days ->
                    _srsSessionState.value = _srsSessionState.value.copy(
                        reviewedCount = _srsSessionState.value.reviewedCount + 1,
                        completedBanner = if (quality == SrsQuality.AGAIN) {
                            "Scheduled again shortly for reinforcement"
                        } else {
                            "Locked in! Next review in ${days}d"
                        }
                    )
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Could not update review schedule."
                }
        }
    }

    fun deleteSrsCard(cardId: String) {
        viewModelScope.launch {
            repository.deleteSrsCard(cardId)
                .onSuccess { _statusBanner.value = "Removed card from Smart Review Deck" }
        }
    }

    fun addQuickSrsCard(prompt: String, answer: String, explanation: String, sourceType: String) {
        viewModelScope.launch {
            val id = "${sourceType.lowercase()}_${answer.lowercase().replace(Regex("[^a-z0-9]"), "_").take(45)}"
            repository.upsertSrsCard(id, prompt, answer, explanation, sourceType, dueNow = true)
                .onSuccess { _statusBanner.value = "Added to your Smart Review Deck!" }
                .onFailure { err -> _statusBanner.value = err.localizedMessage ?: "Failed to add review card." }
        }
    }

    // --- Adaptive Weak-Spot Daily Study Plan ---
    fun refreshAdaptiveDailyPlan() {
        viewModelScope.launch {
            _adaptivePlanState.value = AdaptivePlanUiState(isGenerating = true, error = null)
            val profile = currentProfile()
            val nowMs = System.currentTimeMillis()
            val allCards = (srsCardsState.value as? DataState.Success)?.data.orEmpty()
            val dueCount = allCards.count { it.dueEpochMs <= nowMs }

            val chapMap = (chapterProgressState.value as? DataState.Success)?.data
                ?.associateBy { it.chapterId }.orEmpty()
            val nextLesson = ChapterCatalog.chapters
                .flatMap { ch ->
                    val done = chapMap[ch.id]?.completedLessonIds.orEmpty().toSet()
                    ch.lessons.filterNot { it.id in done }
                }
                .firstOrNull() ?: ChapterCatalog.chapters.first().lessons.first()

            val suggestedStory = ReadingCatalog.stories.firstOrNull {
                it.cefrLevel.ordinal >= profile.cefrEnum().ordinal
            } ?: ReadingCatalog.stories.first()

            val skills = (progressState.value as? DataState.Success)?.data.orEmpty()
            val lowestSkill = skills.minByOrNull { it.masteryScore }?.let { "${it.skill} (${it.masteryScore}%)" }
                ?: profile.weakAreas.firstOrNull() ?: "Grammar & Flow"

            aiRepository.generateAdaptiveDailyPlan(
                profile = profile,
                dueSrsCount = dueCount,
                nextLessonId = nextLesson.id,
                nextLessonTitle = nextLesson.title,
                suggestedStoryId = suggestedStory.id,
                suggestedStoryTitle = suggestedStory.title,
                lowestSkillLabel = lowestSkill
            ).onSuccess { tasks ->
                repository.saveDailyTasks(repository.todayDateKey(), tasks)
                _adaptivePlanState.value = AdaptivePlanUiState(isGenerating = false)
                _statusBanner.value = "Today's Adaptive Study Plan refreshed!"
            }.onFailure { err ->
                _adaptivePlanState.value = AdaptivePlanUiState(
                    isGenerating = false,
                    error = err.localizedMessage ?: "Could not generate study plan."
                )
            }
        }
    }

    fun markDailyPlanTaskDone(task: DailyTaskItem) {
        val currentSet = (dailyTasksState.value as? DataState.Success)?.data ?: return
        if (task.taskId in currentSet.completedIds) return
        viewModelScope.launch {
            val profile = currentProfile()
            repository.markDailyTaskCompleted(currentSet.dateKey, task.taskId, currentSet.completedIds)
                .onSuccess {
                    repository.awardXpAndUpdateStreak(profile, task.xpReward)
                    val doneCount = (currentSet.completedIds + task.taskId).distinct().size
                    if (doneCount >= currentSet.tasks.size) {
                        telemetry.logDailyPlanCompleted(profile, doneCount, currentSet.tasks.size)
                    }
                    _statusBanner.value = "Completed '${task.title}' • +${task.xpReward} XP!"
                }
        }
    }

    // --- Interactive Reading & Listening Stories ---
    fun selectToolkitModule(index: Int) {
        _toolkitModuleSelection.value = index
    }

    fun openStory(story: ReadingStory) {
        voiceController.stopSpeaking()
        _readingState.value = ReadingStudioUiState(activeStory = story)
    }

    fun openStoryById(storyId: String) {
        val found = ReadingCatalog.stories.firstOrNull { it.id == storyId } ?: ReadingCatalog.stories.first()
        openStory(found)
    }

    fun closeStory() {
        voiceController.stopSpeaking()
        _readingState.value = ReadingStudioUiState()
    }

    fun lookupStoryWord(word: String, contextSentence: String) {
        val clean = word.trim().trim { !it.isLetterOrDigit() && it != '\'' && it != '-' }
        if (clean.length < 2) return
        viewModelScope.launch {
            _readingState.value = _readingState.value.copy(
                isLookingUpWord = true,
                tappedWord = clean,
                wordExplain = null,
                wordError = null
            )
            aiRepository.quickExplainStoryWord(currentProfile(), clean, contextSentence)
                .onSuccess { info ->
                    _readingState.value = _readingState.value.copy(
                        isLookingUpWord = false,
                        wordExplain = info
                    )
                }
                .onFailure { err ->
                    _readingState.value = _readingState.value.copy(
                        isLookingUpWord = false,
                        wordError = err.localizedMessage ?: "Could not explain '$clean'."
                    )
                }
        }
    }

    fun dismissStoryWordExplain() {
        _readingState.value = _readingState.value.copy(
            tappedWord = null,
            wordExplain = null,
            wordError = null,
            isLookingUpWord = false
        )
    }

    fun saveStoryWordToWordbookAndSrs(explain: WordQuickExplain) {
        viewModelScope.launch {
            val id = "story_word_${explain.word.lowercase()}"
            repository.saveWordToWordbook(
                wordId = id,
                term = explain.word,
                category = "WORD",
                phonetic = explain.ipa,
                meaning = explain.simpleEnglishMeaning,
                example = explain.exampleSentence
            )
            repository.upsertSrsCard(
                cardId = id,
                prompt = "Meaning & natural use of \"${explain.word}\" (${explain.partOfSpeech})",
                answer = "${explain.word}: ${explain.simpleEnglishMeaning}",
                explanation = "${explain.nativeLanguageMeaning} · e.g. \"${explain.exampleSentence}\"",
                sourceType = "STORY",
                dueNow = true
            )
            _statusBanner.value = "Saved '${explain.word}' to Wordbook & Smart Review Deck!"
        }
    }

    fun submitStoryRetell(retellText: String) {
        val story = _readingState.value.activeStory ?: return
        val clean = retellText.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            _readingState.value = _readingState.value.copy(isGradingRetell = true, retellError = null)
            val profile = currentProfile()
            aiRepository.evaluateStoryRetell(profile, story, clean)
                .onSuccess { graded ->
                    _readingState.value = _readingState.value.copy(
                        isGradingRetell = false,
                        retellResult = graded
                    )
                    val avg = ((graded.comprehensionScore + graded.fluencyScore) / 2).coerceIn(0, 100)
                    repository.recordSkillProgress(EnglishRegister.STORYTELLING.name, LanguageSkill.LISTENING.name, avg)
                    repository.awardXpAndUpdateStreak(profile, story.xpReward)
                    repository.saveSessionAndFeedback(
                        sessionType = "READING",
                        title = story.title,
                        register = EnglishRegister.STORYTELLING.name,
                        durationSeconds = story.readMinutes * 60,
                        rollingSummary = graded.feedbackInNativeLang,
                        turns = emptyList(),
                        storeTranscripts = false,
                        xpEarned = story.xpReward,
                        feedback = null
                    )
                    if (graded.keyTakeaway.isNotBlank()) {
                        repository.upsertSrsCard(
                            cardId = "story_takeaway_${story.id}",
                            prompt = "Key phrase from \"${story.title}\"",
                            answer = graded.keyTakeaway,
                            explanation = graded.feedbackInNativeLang,
                            sourceType = "STORY",
                            dueNow = false
                        )
                    }
                    _statusBanner.value = "Story retell graded ($avg/100) • +${story.xpReward} XP!"
                }
                .onFailure { err ->
                    _readingState.value = _readingState.value.copy(
                        isGradingRetell = false,
                        retellError = err.localizedMessage ?: "Story retell grading failed."
                    )
                }
        }
    }

    // --- 24/7 AI Doubt Solver & Writing Polisher ("AI Coach") ---
    fun setAiCoachSubMode(mode: Int) {
        _aiCoachState.value = _aiCoachState.value.copy(activeSubMode = mode.coerceIn(0, 1))
    }

    fun askEnglishDoubt(question: String) {
        val clean = question.trim()
        if (clean.isBlank() || _aiCoachState.value.isDoubtStreaming) return

        val userMsg = DoubtChatMessage(id = UUID.randomUUID().toString(), isUser = true, text = clean)
        val replyId = UUID.randomUUID().toString()
        val placeholder = DoubtChatMessage(id = replyId, isUser = false, text = "", isStreaming = true)
        val historyBefore = _aiCoachState.value.doubtMessages

        _aiCoachState.value = _aiCoachState.value.copy(
            doubtMessages = historyBefore + userMsg + placeholder,
            isDoubtStreaming = true,
            doubtError = null
        )

        viewModelScope.launch {
            try {
                var finalRaw = ""
                aiRepository.streamDoubtSolverReply(currentProfile(), historyBefore, clean).collect { partial ->
                    finalRaw = partial
                    val (body, example) = splitDoubtExample(partial)
                    _aiCoachState.value = _aiCoachState.value.copy(
                        doubtMessages = _aiCoachState.value.doubtMessages.map { msg ->
                            if (msg.id == replyId) msg.copy(text = body, speakableExample = example, isStreaming = true)
                            else msg
                        }
                    )
                }
                val (finalBody, finalExample) = splitDoubtExample(finalRaw)
                _aiCoachState.value = _aiCoachState.value.copy(
                    doubtMessages = _aiCoachState.value.doubtMessages.map { msg ->
                        if (msg.id == replyId) msg.copy(text = finalBody, speakableExample = finalExample, isStreaming = false)
                        else msg
                    },
                    isDoubtStreaming = false
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Doubt solver failed", e)
                _aiCoachState.value = _aiCoachState.value.copy(
                    doubtMessages = _aiCoachState.value.doubtMessages.filterNot { it.id == replyId },
                    isDoubtStreaming = false,
                    doubtError = e.localizedMessage ?: "AI Coach could not respond right now. Please retry."
                )
            }
        }
    }

    fun clearDoubtChat() {
        _aiCoachState.value = _aiCoachState.value.copy(doubtMessages = emptyList(), doubtError = null)
    }

    fun setWritingTone(tone: WritingTone) {
        _aiCoachState.value = _aiCoachState.value.copy(writingTone = tone)
    }

    fun polishWritingDraft(draftText: String) {
        val clean = draftText.trim()
        if (clean.isBlank()) return
        val tone = _aiCoachState.value.writingTone
        viewModelScope.launch {
            _aiCoachState.value = _aiCoachState.value.copy(isPolishingWriting = true, polishError = null)
            val profile = currentProfile()
            aiRepository.polishUserWriting(profile, clean, tone)
                .onSuccess { res ->
                    _aiCoachState.value = _aiCoachState.value.copy(
                        isPolishingWriting = false,
                        polishResult = res
                    )
                    repository.recordSkillProgress(EnglishRegister.EMAIL.name, LanguageSkill.WRITING.name, res.clarityScore)
                    repository.awardXpAndUpdateStreak(profile, 25)
                    _statusBanner.value = "Polished for ${tone.title} tone • +25 XP!"
                }
                .onFailure { err ->
                    _aiCoachState.value = _aiCoachState.value.copy(
                        isPolishingWriting = false,
                        polishError = err.localizedMessage ?: "Could not polish draft. Tap retry."
                    )
                }
        }
    }

    fun enrollWritingFixInSrs(fix: WritingFixItem) {
        addQuickSrsCard(
            prompt = "Polish this phrase: \"${fix.original}\"",
            answer = fix.improved,
            explanation = fix.reason,
            sourceType = "MISTAKE"
        )
    }

    private fun splitDoubtExample(raw: String): Pair<String, String> = TutorReplyParser.splitDoubtExample(raw)

    // --- Word of the Day ---
    fun stepWordOfTheDay(delta: Int) {
        val nextOffset = _wordOfDayState.value.dayOffset + delta
        _wordOfDayState.value = WordOfDayUiState(
            dayOffset = nextOffset,
            word = ChapterCatalog.todayWordOfTheDay(nextOffset)
        )
    }

    fun testWordOfTheDaySentence(sentence: String) {
        val clean = sentence.trim()
        if (clean.isBlank()) return
        val word = _wordOfDayState.value.word
        viewModelScope.launch {
            _wordOfDayState.value = _wordOfDayState.value.copy(isGradingUsage = true, error = null)
            val profile = currentProfile()
            aiRepository.evaluateWordUsage(profile, word, clean)
                .onSuccess { res ->
                    _wordOfDayState.value = _wordOfDayState.value.copy(
                        isGradingUsage = false,
                        usageResult = res
                    )
                    repository.awardXpAndUpdateStreak(profile, 30)
                    _statusBanner.value = "'${word.word}' mastered (${res.score}/100) • +30 XP!"
                }
                .onFailure { err ->
                    _wordOfDayState.value = _wordOfDayState.value.copy(
                        isGradingUsage = false,
                        error = err.localizedMessage ?: "Could not check your sentence right now."
                    )
                }
        }
    }

    // --- Daily Confidence Builder ---
    fun nextConfidenceChallenge() {
        val next = _confidenceState.value.challengeOffset + 1
        _confidenceState.value = ConfidenceUiState(
            challengeOffset = next,
            challenge = ChapterCatalog.todayConfidenceChallenge(next)
        )
    }

    fun submitConfidenceAttempt(spokenText: String, durationSeconds: Int) {
        val clean = spokenText.trim()
        if (clean.isBlank()) return
        val challenge = _confidenceState.value.challenge
        viewModelScope.launch {
            _confidenceState.value = _confidenceState.value.copy(isGrading = true, error = null)
            val profile = currentProfile()
            aiRepository.evaluateConfidenceSpeech(profile, challenge, clean, durationSeconds)
                .onSuccess { graded ->
                    _confidenceState.value = _confidenceState.value.copy(
                        isGrading = false,
                        result = graded
                    )
                    repository.awardXpAndUpdateStreak(profile, challenge.xpReward)
                    repository.saveSessionAndFeedback(
                        sessionType = "CONFIDENCE",
                        title = challenge.title,
                        register = EnglishRegister.CASUAL.name,
                        durationSeconds = durationSeconds.coerceIn(5, 300),
                        rollingSummary = graded.flowNote,
                        turns = emptyList(),
                        storeTranscripts = false,
                        xpEarned = challenge.xpReward,
                        feedback = null
                    )
                    _statusBanner.value = "Confidence Score ${graded.confidenceScore}/100 • +${challenge.xpReward} XP!"
                }
                .onFailure { err ->
                    _confidenceState.value = _confidenceState.value.copy(
                        isGrading = false,
                        error = err.localizedMessage ?: "Confidence analysis failed. Tap retry."
                    )
                }
        }
    }

    // --- Smart AI Dictionary & Personal Wordbook ---
    fun lookupDictionary(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            val updatedRecent = (listOf(clean) + _dictionaryState.value.recentSearches.filterNot { it.equals(clean, true) }).take(8)
            _dictionaryState.value = _dictionaryState.value.copy(
                query = clean,
                isLoading = true,
                recentSearches = updatedRecent,
                error = null
            )
            aiRepository.lookupDictionaryTerm(currentProfile(), clean)
                .onSuccess { entry ->
                    _dictionaryState.value = _dictionaryState.value.copy(
                        isLoading = false,
                        entry = entry
                    )
                }
                .onFailure { err ->
                    _dictionaryState.value = _dictionaryState.value.copy(
                        isLoading = false,
                        error = err.localizedMessage ?: "Dictionary lookup failed. Tap retry."
                    )
                }
        }
    }

    fun toggleSavedWord(
        wordId: String,
        term: String,
        category: String,
        phonetic: String,
        meaning: String,
        example: String
    ) {
        val safeId = wordId.lowercase().replace(Regex("[^a-z0-9_\\-]"), "_").trim('_').take(100)
        val saved = (savedWordsState.value as? DataState.Success)?.data.orEmpty()
        val alreadySaved = saved.any { it.id == safeId || it.term.equals(term, ignoreCase = true) }
        viewModelScope.launch {
            if (alreadySaved) {
                val targetId = saved.firstOrNull { it.id == safeId || it.term.equals(term, ignoreCase = true) }?.id ?: safeId
                repository.removeSavedWord(targetId)
                    .onSuccess { _statusBanner.value = "Removed '$term' from Wordbook" }
            } else {
                repository.saveWordToWordbook(safeId, term, category, phonetic, meaning, example)
                    .onSuccess {
                        repository.upsertSrsCard(
                            cardId = "wb_$safeId",
                            prompt = "Recall meaning & natural use of \"$term\"",
                            answer = if (example.isNotBlank()) "$term — $example" else "$term: $meaning",
                            explanation = meaning,
                            sourceType = "WORDBOOK",
                            dueNow = true
                        )
                        _statusBanner.value = "Saved '$term' to Wordbook & Smart Review Deck!"
                    }
                    .onFailure { err -> _statusBanner.value = err.localizedMessage ?: "Could not save word." }
            }
        }
    }

    fun recordToolkitQuizWin(topicTitle: String, xp: Int = 25) {
        viewModelScope.launch {
            repository.awardXpAndUpdateStreak(currentProfile(), xp)
            _statusBanner.value = "$topicTitle nailed! +$xp XP"
        }
    }

    // --- Real-Time Google Gemini Live Voice Conversation (Dedicated Live Tab) ---
    fun selectVoiceScenario(scenario: VoiceScenario) {
        val wasLive = voiceController.liveState.value is LiveConnectionState.Connected
        _voiceState.value = _voiceState.value.copy(
            activeScenario = scenario,
            activeRegister = scenario.register,
            error = null
        )
        if (wasLive) {
            startGeminiLiveSession(scenario)
        }
    }

    fun setVoiceSessionPlannedMinutes(minutes: Int) {
        val bounded = if (minutes in listOf(5, 10, 20, 30, 60)) minutes else 5
        _voiceState.value = _voiceState.value.copy(plannedMinutes = bounded)
    }

    fun toggleSlowAudioPlayback() {
        voiceController.toggleSlowPlayback()
    }

    fun startGeminiLiveSession(
        scenario: VoiceScenario = _voiceState.value.activeScenario,
        voiceIdOverride: String? = null
    ) {
        val profile = currentProfile()
        val entitlement = entitlementState.value
        val usedToday = localCache.getVoiceUsedSecondsToday(repository.todayDateKey())
        _voiceUsedSecondsToday.value = usedToday
        if (BillingEntitlements.isVoiceQuotaExceeded(usedToday, entitlement)) {
            _voiceState.value = _voiceState.value.copy(
                error = "Daily voice limit reached (${entitlement.dailyVoiceMinutesCap} mins). Text coach replies remain open today."
            )
            return
        }
        val voice = if (voiceIdOverride != null) resolveGeminiVoice(voiceIdOverride) else currentActiveVoice()
        val systemPrompt = aiRepository.buildLiveVoiceSystemPrompt(profile, scenario, voice)
        val openingDirective =
            "You are ${voice.name}. Begin our '${scenario.title}' English voice practice right now. Briefly introduce yourself by your exact name (${voice.name}) and open with: ${scenario.opener}"

        timerJob?.cancel()
        _voiceState.value = VoiceSessionUiState(
            activeScenario = scenario,
            activeRegister = scenario.register,
            turns = emptyList(),
            plannedMinutes = _voiceState.value.plannedMinutes,
            currentStage = "Warm-up",
            isRunning = true,
            autoSpeakReplies = _voiceState.value.autoSpeakReplies
        )
        startSessionTimer()
        telemetry.logSessionStarted(profile, "CONVERSATION", _voiceState.value.plannedMinutes)

        voiceController.startGeminiLiveCall(
            voiceOption = voice,
            systemPrompt = systemPrompt,
            openingDirective = openingDirective,
            onTranscriptChunk = { speaker, chunkText ->
                appendLiveTranscriptChunk(speaker, chunkText)
            }
        )
    }

    /**
     * Folds a streamed transcript chunk into the live turn list.
     *
     * Delegates to [LiveTranscriptReducer] so the hot path allocates one list per chunk instead of
     * two, short-circuits empty chunks, and caps retained history. Skipping emission when nothing
     * changed avoids re-running the transcript `LazyColumn` on silent audio frames.
     */
    private fun appendLiveTranscriptChunk(speaker: String, chunkText: String) {
        val fold = LiveTranscriptReducer.append(
            current = _voiceState.value.turns,
            speaker = speaker,
            chunkText = chunkText,
            newTurnId = { UUID.randomUUID().toString() }
        )
        if (!fold.changed) return
        _voiceState.value = _voiceState.value.copy(turns = fold.turns)
    }

    /**
     * Switches the Gemini HD voice immediately via optimistic in-memory state + Firestore persistence
     * so voice cards, previews, and Live calls NEVER desynchronize.
     */
    fun switchGeminiVoice(voiceId: String) {
        val voice = resolveGeminiVoice(voiceId)
        _optimisticVoiceId.value = voice.id
        voiceController.stopSpeaking()

        updateVoiceAndToneSetting(
            mapOf("voiceId" to voice.id, "accentTarget" to voice.accent.name),
            "Active Gemini Voice: ${voice.name} (${voice.gender} · ${voice.toneTag})"
        )
        if (voiceController.liveState.value is LiveConnectionState.Connected) {
            startGeminiLiveSession(_voiceState.value.activeScenario, voiceIdOverride = voice.id)
        }
    }

    fun endLiveCallOnly() {
        voiceController.disconnectGeminiLive()
        timerJob?.cancel()
        _voiceState.value = _voiceState.value.copy(isRunning = false)
    }

    fun sendVoiceUtterance(utterance: String) {
        val clean = utterance.trim()
        if (clean.isBlank()) return

        if (voiceController.liveState.value is LiveConnectionState.Connected) {
            val userTurn = LiveChatTurn(
                id = UUID.randomUUID().toString(),
                speaker = "USER",
                text = clean
            )
            _voiceState.value = _voiceState.value.copy(
                turns = _voiceState.value.turns + userTurn,
                error = null
            )
            voiceController.sendTextToLiveSession(clean)
            return
        }

        voiceController.stopSpeaking()
        if (!_voiceState.value.isRunning) {
            _voiceState.value = _voiceState.value.copy(isRunning = true)
            startSessionTimer()
        }

        val userTurn = LiveChatTurn(id = UUID.randomUUID().toString(), speaker = "USER", text = clean)
        val tutorTurnId = UUID.randomUUID().toString()
        val placeholderTutorTurn = LiveChatTurn(id = tutorTurnId, speaker = "TUTOR", text = "", isStreaming = true)
        val updatedTurns = _voiceState.value.turns + userTurn + placeholderTutorTurn
        _voiceState.value = _voiceState.value.copy(turns = updatedTurns, isThinking = true, error = null)

        viewModelScope.launch {
            val profile = currentProfile()
            val voice = currentActiveVoice()
            val activeRegister = _voiceState.value.activeRegister
            // Run structured turn analysis in parallel without blocking streamed tutor audio/text
            val turnAnalysisJob = launch {
                val suggestion = aiRepository.analyzeUserTurn(profile, activeRegister, clean)
                val concise = suggestion?.conciseLines(2)?.joinToString(" · ").orEmpty()
                if (concise.isNotBlank()) {
                    _voiceState.value = _voiceState.value.copy(
                        turns = _voiceState.value.turns.map { t ->
                            if (t.id == tutorTurnId && t.coachTip.isBlank()) t.copy(coachTip = concise) else t
                        }
                    )
                }
            }
            var finalRaw = ""
            try {
                aiRepository.streamVoiceTurn(
                    profile = profile,
                    register = activeRegister,
                    scenarioTitle = _voiceState.value.activeScenario.title,
                    rollingSummary = _voiceState.value.rollingSummary,
                    recentTurns = updatedTurns.dropLast(1),
                    userUtterance = clean,
                    activeVoice = voice
                ).collect { partial ->
                    finalRaw = partial
                    val (spokenPart, tipPart) = splitCoachTip(partial)
                    _voiceState.value = _voiceState.value.copy(
                        currentStage = if (_voiceState.value.turns.size >= 4) "Core" else "Warm-up",
                        turns = _voiceState.value.turns.map {
                            if (it.id == tutorTurnId) {
                                it.copy(
                                    text = spokenPart,
                                    coachTip = tipPart.ifBlank { it.coachTip },
                                    isStreaming = true
                                )
                            } else it
                        }
                    )
                }

                val (spokenFinal, tipFinal) = splitCoachTip(finalRaw)
                _voiceState.value = _voiceState.value.copy(
                    turns = _voiceState.value.turns.map {
                        if (it.id == tutorTurnId) {
                            it.copy(
                                text = spokenFinal,
                                coachTip = tipFinal.ifBlank { it.coachTip },
                                isStreaming = false
                            )
                        } else it
                    },
                    isThinking = false
                )

                if (_voiceState.value.autoSpeakReplies && spokenFinal.isNotBlank()) {
                    speakWithProfile(spokenFinal, audioTag = tutorTurnId)
                }

                val finishedTurns = _voiceState.value.turns
                if (finishedTurns.size >= 6 && finishedTurns.size % 6 == 0) {
                    aiRepository.updateRollingSummary(_voiceState.value.rollingSummary, finishedTurns)
                        .onSuccess { summary ->
                            _voiceState.value = _voiceState.value.copy(rollingSummary = summary)
                        }
                }
            } catch (e: CancellationException) {
                turnAnalysisJob.cancel()
                throw e
            } catch (e: Exception) {
                turnAnalysisJob.cancel()
                Log.e(TAG, "Voice turn stream failed", e)
                _voiceState.value = _voiceState.value.copy(
                    turns = _voiceState.value.turns.filterNot { it.id == tutorTurnId },
                    isThinking = false,
                    error = e.localizedMessage ?: "Tutor response failed. Please retry."
                )
            }
        }
    }

    fun finishVoiceSessionAndGenerateReport() {
        voiceController.disconnectGeminiLive()
        voiceController.stopSpeaking()
        timerJob?.cancel()

        val state = _voiceState.value
        val meaningfulTurns = state.turns.filter { it.text.isNotBlank() }
        val userTurnsCount = meaningfulTurns.count { it.speaker == "USER" }

        if (meaningfulTurns.isEmpty()) {
            _voiceState.value = state.copy(
                isRunning = false,
                currentStage = "Setup",
                error = "Have a short conversation with Gemini first to generate a personalized feedback report."
            )
            return
        }

        viewModelScope.launch {
            _voiceState.value = _voiceState.value.copy(
                isRunning = false,
                isGeneratingReport = true,
                currentStage = "Wrap-up",
                error = null
            )
            val profile = currentProfile()
            aiRepository.generateSessionFeedback(
                profile = profile,
                register = state.activeRegister,
                sessionTitle = state.activeScenario.title,
                turns = meaningfulTurns
            ).onSuccess { report ->
                val xp = (45 + userTurnsCount.coerceAtLeast(1) * 12).coerceIn(50, 180)
                val avgScore = (report.fluencyScore + report.grammarScore + report.intelligibilityScore + report.registerScore) / 4
                val todayKey = repository.todayDateKey()
                _voiceUsedSecondsToday.value = localCache.addVoiceUsedSecondsToday(todayKey, state.elapsedSeconds)

                repository.saveSessionAndFeedback(
                    sessionType = "CONVERSATION",
                    title = state.activeScenario.title,
                    register = state.activeRegister.name,
                    durationSeconds = state.elapsedSeconds,
                    rollingSummary = state.rollingSummary.ifBlank { report.summary },
                    turns = meaningfulTurns,
                    storeTranscripts = profile.storeTranscripts,
                    xpEarned = xp,
                    feedback = report,
                    isMinor = profile.isMinor
                ).onSuccess { sessionId ->
                    localCache.cacheSessionSummary(
                        CachedSessionSummary(
                            id = sessionId,
                            title = state.activeScenario.title,
                            register = state.activeRegister.name,
                            durationSeconds = state.elapsedSeconds,
                            overallScore = avgScore,
                            updatedAtEpochMs = System.currentTimeMillis()
                        )
                    )
                    if (profile.storeTranscripts && !profile.isMinor) {
                        localCache.saveLocalTranscript(
                            CachedTranscriptEntry(
                                sessionId = sessionId,
                                title = state.activeScenario.title,
                                register = state.activeRegister.name,
                                combinedText = meaningfulTurns.joinToString("\n") { "${it.speaker}: ${it.text}" },
                                savedAtEpochMs = System.currentTimeMillis()
                            )
                        )
                    }
                }
                repository.awardXpAndUpdateStreak(profile, xp, completedSpeakingSession = true)
                repository.recordSkillProgress(state.activeRegister.name, LanguageSkill.SPEAKING.name, avgScore)
                telemetry.logSessionCompleted(profile, "CONVERSATION", state.elapsedSeconds, report.intelligibilityScore)
                _voiceState.value = _voiceState.value.copy(
                    isRunning = false,
                    isGeneratingReport = false,
                    currentStage = "Wrap-up",
                    latestReport = report
                )
                _statusBanner.value = "Session report ready! +$xp XP earned"
            }.onFailure { err ->
                _voiceState.value = _voiceState.value.copy(
                    isGeneratingReport = false,
                    error = err.localizedMessage ?: "Failed to generate feedback report."
                )
            }
        }
    }

    fun dismissLatestReport() {
        _voiceState.value = _voiceState.value.copy(latestReport = null)
    }

    // --- Pronunciation Drills ---
    fun selectPronunciationDrill(drill: PronunciationDrill) {
        _pronunciationState.value = PronunciationUiState(currentDrill = drill)
    }

    fun evaluatePronunciationAttempt(spokenText: String) {
        if (spokenText.isBlank()) return
        val drill = _pronunciationState.value.currentDrill
        viewModelScope.launch {
            _pronunciationState.value = _pronunciationState.value.copy(
                spokenText = spokenText,
                isGrading = true,
                error = null
            )
            val profile = currentProfile()
            aiRepository.evaluatePronunciation(profile, drill, spokenText)
                .onSuccess { res ->
                    _pronunciationState.value = _pronunciationState.value.copy(
                        isGrading = false,
                        result = res
                    )
                    repository.recordSkillProgress(EnglishRegister.BUSINESS.name, LanguageSkill.PRONUNCIATION.name, res.intelligibilityScore)
                    repository.awardXpAndUpdateStreak(profile, 30)
                    _statusBanner.value = "Intelligibility ${res.intelligibilityScore}/100 • +30 XP!"
                }
                .onFailure { err ->
                    _pronunciationState.value = _pronunciationState.value.copy(
                        isGrading = false,
                        error = err.localizedMessage ?: "Pronunciation check failed."
                    )
                }
        }
    }

    // --- Game Rewards & AI Game Helpers ---
    fun recordGameCompletion(gameTitle: String, register: EnglishRegister, scorePercent: Int, xpReward: Int) {
        viewModelScope.launch {
            val profile = currentProfile()
            repository.awardXpAndUpdateStreak(profile, xpReward)
            repository.recordSkillProgress(register.name, LanguageSkill.VOCABULARY.name, scorePercent)
            repository.saveSessionAndFeedback(
                sessionType = "GAME",
                title = gameTitle,
                register = register.name,
                durationSeconds = 90,
                rollingSummary = "Completed $gameTitle with $scorePercent% accuracy.",
                turns = emptyList(),
                storeTranscripts = false,
                xpEarned = xpReward,
                feedback = null,
                isMinor = profile.isMinor
            )
            telemetry.logGameCompleted(profile, gameTitle, rounds = 5, accuracyPercent = scorePercent)
            _statusBanner.value = "$gameTitle cleared! +$xpReward XP"
        }
    }

    suspend fun evaluateGameTextResponse(
        register: EnglishRegister,
        promptText: String,
        learnerAnswer: String
    ): Result<PracticeGradeResult> {
        return aiRepository.evaluatePracticeResponse(
            profile = currentProfile(),
            register = register,
            promptText = promptText,
            learnerAnswer = learnerAnswer
        )
    }

    suspend fun evaluateGameConfidenceSpeech(
        challenge: ConfidenceChallenge,
        spokenText: String,
        durationSeconds: Int
    ): Result<ConfidenceGradeResult> {
        return aiRepository.evaluateConfidenceSpeech(
            profile = currentProfile(),
            challenge = challenge,
            spokenText = spokenText,
            durationSeconds = durationSeconds
        )
    }

    // --- Personalization, Gemini HD Audio & Privacy ---
    fun updateVoiceAndToneSetting(fields: Map<String, Any>, toast: String? = null) {
        viewModelScope.launch {
            val profile = currentProfile()
            if (profile.isMinor && (fields.containsKey("storeTranscripts") || fields.containsKey("analyticsOptIn"))) {
                _statusBanner.value = "Under-18 protection active: optional data controls remain locked off."
                return@launch
            }
            repository.updateProfileFields(fields, enforceMinorSafety = profile.isMinor)
                .onSuccess {
                    if (fields.containsKey("storeTranscripts") || fields.containsKey("analyticsOptIn")) {
                        val nextTranscripts = (fields["storeTranscripts"] as? Boolean) ?: profile.storeTranscripts
                        val nextAnalytics = (fields["analyticsOptIn"] as? Boolean) ?: profile.analyticsOptIn
                        repository.recordConsentLog(
                            consentVersion = "v1.0",
                            coreAccepted = profile.coreConsentAccepted,
                            isMinor = profile.isMinor,
                            storeTranscripts = nextTranscripts,
                            analyticsOptIn = nextAnalytics,
                            ageConfirmed = profile.ageConfirmed,
                            uiLanguage = "en",
                            action = "PRIVACY_UPDATE"
                        )
                    }
                    if (!toast.isNullOrBlank()) _statusBanner.value = toast
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to update settings."
                }
        }
    }

    fun speakWithProfile(text: String, audioTag: String? = null) {
        val profile = currentProfile()
        val voice = currentActiveVoice()
        val speedCue = when {
            profile.speakingSpeed <= 0.85 -> "slowly and clearly"
            profile.speakingSpeed >= 1.2 -> "at a crisp natural pace"
            else -> "clearly and naturally"
        }
        voiceController.speakWithGeminiVoice(
            text = text,
            voiceOption = voice,
            styleDirection = "Speak $speedCue",
            audioTag = audioTag
        )
    }

    fun previewVoiceOption(voiceId: String) {
        val voice = resolveGeminiVoice(voiceId)
        val tag = "preview_${voice.id}"
        if (voiceController.activeAudioTag.value == tag && (voiceController.isSpeaking.value || voiceController.isSynthesizing.value)) {
            voiceController.stopSpeaking()
            return
        }
        voiceController.speakWithGeminiVoice(
            text = voice.previewSample,
            voiceOption = voice,
            styleDirection = "Speak naturally with a ${voice.toneTag.lowercase()} tone",
            audioTag = tag
        )
    }

    fun searchLocalTranscripts(query: String) {
        _localTranscriptMatches.value = localCache.searchLocalTranscripts(query)
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            localCache.deleteSessionLocal(sessionId)
            _localTranscriptMatches.value = _localTranscriptMatches.value.filterNot { it.sessionId == sessionId }
            repository.deleteSessionAndTurns(sessionId)
                .onSuccess { _statusBanner.value = "Session deleted." }
                .onFailure { err -> _statusBanner.value = err.localizedMessage ?: "Could not delete session." }
        }
    }

    fun setOfflineLessonsReady(ready: Boolean) {
        localCache.setOfflineLessonsReady(ready)
        _offlineLessonsReady.value = ready
        _statusBanner.value = if (ready) "Offline lesson pack enabled." else "Offline lesson pack paused."
    }

    fun setLowDataMode(enabled: Boolean) {
        localCache.setLowDataMode(enabled)
        _lowDataMode.value = enabled
        _statusBanner.value = if (enabled) "Low-data audio mode active." else "Standard audio quality active."
    }

    fun setReducedMotionOverride(enabled: Boolean) {
        localCache.setReducedMotionOverride(enabled)
        _reducedMotionOverride.value = enabled
    }

    fun setThemeMode(mode: AppThemeMode, persistToCloud: Boolean = true) {
        localCache.setThemeMode(mode.storageKey)
        _themeMode.value = mode
        if (persistToCloud) {
            val profile = (profileState.value as? DataState.Success)?.data
            if (profile != null && profile.onboardingCompleted) {
                viewModelScope.launch {
                    repository.updateProfileFields(
                        mapOf("themeMode" to mode.storageKey),
                        enforceMinorSafety = profile.isMinor
                    )
                }
            }
        }
    }

    fun updateIdentity(displayName: String, avatarId: String) {
        val cleanName = displayName.trim().take(50)
        if (cleanName.isBlank()) {
            _statusBanner.value = "Please enter a valid nickname."
            return
        }
        val resolvedAvatar = resolveProfileAvatar(avatarId)
        updateVoiceAndToneSetting(
            mapOf("displayName" to cleanName, "avatarId" to resolvedAvatar.id),
            "Profile updated for $cleanName (${resolvedAvatar.label})"
        )
    }

    fun switchAiModel(modelId: String) {
        val model = resolveGeminiAiModel(modelId)
        updateVoiceAndToneSetting(
            mapOf("preferredAiModel" to model.id),
            "Active AI Model: ${model.label}"
        )
    }

    fun setLivePresentationMode(mode: String) {
        val normalized = if (mode == "tutor") "tutor" else "call"
        localCache.setLivePresentationMode(normalized)
        _livePresentationMode.value = normalized
    }

    fun updateReminderSettings(context: Context, enabled: Boolean, hour: Int, minute: Int) {
        val next = _reminderPreferences.value.copy(
            enabled = enabled,
            hour = hour.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59),
            pausedUntilEpochMs = if (enabled) 0L else _reminderPreferences.value.pausedUntilEpochMs
        )
        localCache.saveReminderPreferences(next)
        _reminderPreferences.value = next
        DailyReminderScheduler.applySchedule(
            context = context.applicationContext,
            prefs = next,
            nextSmallStep = weeklyReportState.value.nextStep
        )
        _statusBanner.value = if (enabled) {
            "Daily reminder scheduled for ${next.hour.toString().padStart(2, '0')}:${next.minute.toString().padStart(2, '0')}."
        } else {
            "Daily reminders turned off."
        }
    }

    fun pauseRemindersForDays(context: Context, days: Int) {
        val pausedUntil = DailyReminderScheduler.pauseUntilEpochMs(days)
        val next = _reminderPreferences.value.copy(pausedUntilEpochMs = pausedUntil)
        localCache.saveReminderPreferences(next)
        _reminderPreferences.value = next
        DailyReminderScheduler.applySchedule(
            context = context.applicationContext,
            prefs = next,
            nextSmallStep = weeklyReportState.value.nextStep
        )
        _statusBanner.value = "Reminders paused for $days days."
    }

    fun logPaywallViewed(placement: String) {
        telemetry.logPaywallViewed(
            profile = currentProfile(),
            placement = placement,
            planShown = if (entitlementState.value.isPlusActive) PlanTier.PLUS.name else PlanTier.FREE.name
        )
    }

    fun refreshEntitlements() {
        val ent = entitlementState.value
        _statusBanner.value = if (ent.isPlusActive) {
            "SpeakX Plus active (${ent.dailyVoiceMinutesCap} mins/day voice access)."
        } else {
            "Free Core plan (${ent.dailyVoiceMinutesCap} mins/day voice access)."
        }
    }

    fun exportUserData() {
        viewModelScope.launch {
            repository.exportUserDataJson()
                .onSuccess { json -> _exportedJson.value = json }
                .onFailure { err -> _statusBanner.value = err.localizedMessage ?: "Export failed." }
        }
    }

    fun clearPersonalLocalCacheOnSignOut() {
        localCache.clearPersonalDataOnSignOut()
        _localTranscriptMatches.value = emptyList()
        _voiceUsedSecondsToday.value = 0
    }

    fun deleteAllMyData(onDeleted: () -> Unit) {
        viewModelScope.launch {
            pendingPlacementStore?.clear()
            _pendingPlacement.value = null
            localCache.clearPersonalDataOnSignOut()
            _localTranscriptMatches.value = emptyList()
            _voiceUsedSecondsToday.value = 0
            repository.deleteAllUserData()
                .onSuccess {
                    _statusBanner.value = "All SpeakX data deleted from Firestore."
                    onDeleted()
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to delete data."
                }
        }
    }

    private fun startSessionTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val nextSeconds = _voiceState.value.elapsedSeconds + 1
                val plannedSec = (_voiceState.value.plannedMinutes * 60).coerceAtLeast(60)
                val nextStage = when {
                    nextSeconds >= (plannedSec * 0.85f) -> "Wrap-up"
                    _voiceState.value.turns.size >= 4 || nextSeconds >= 45 -> "Core"
                    else -> "Warm-up"
                }
                _voiceState.value = _voiceState.value.copy(
                    elapsedSeconds = nextSeconds,
                    currentStage = nextStage
                )
            }
        }
    }

    private fun splitCoachTip(raw: String): Pair<String, String> = TutorReplyParser.splitCoachTip(raw)

    override fun onCleared() {
        timerJob?.cancel()
        voiceController.release()
        super.onCleared()
    }

    companion object {
        /**
         * Production wiring.
         *
         * Note the three dependencies are already constructor parameters — only this factory
         * hard-coded their construction, which is what made the ViewModel impossible to
         * instantiate in a test. [createForTest] is the seam; it exists so a host-side test can
         * build a real ViewModel over fakes without touching Firebase or the microphone.
         */
        fun provideFactory(context: Context): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val appCtx = context.applicationContext
                SpeakXViewModel(
                    repository = SpeakXRepository(appCtx),
                    aiRepository = TutorAiRepository(),
                    voiceController = VoiceController(appCtx),
                    pendingPlacementStore = PendingPlacementStore(appCtx),
                    telemetry = SpeakXTelemetry(),
                    localCache = SpeakXLocalCache.fromContext(appCtx)
                )
            }
        }

        /**
         * Test/DI seam: build a ViewModel from caller-supplied collaborators.
         *
         * Deliberately not marked `internal` — instrumentation tests in a different module need
         * it, and the alternative (reaching into the production factory) is worse.
         */
        fun createForTest(
            repository: SpeakXRepository,
            aiRepository: TutorAiRepository,
            voiceController: VoiceController,
            pendingPlacementStore: PendingPlacementStore? = null,
            telemetry: SpeakXTelemetry = SpeakXTelemetry(),
            localCache: SpeakXLocalCache = SpeakXLocalCache(InMemoryKeyValueStore())
        ): SpeakXViewModel = SpeakXViewModel(
            repository = repository,
            aiRepository = aiRepository,
            voiceController = voiceController,
            pendingPlacementStore = pendingPlacementStore,
            telemetry = telemetry,
            localCache = localCache
        )
    }
}
