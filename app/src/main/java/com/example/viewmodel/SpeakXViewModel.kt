package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AnchorLanguage
import com.example.data.AvatarCount
import com.example.data.BlogFeedRepository
import com.example.data.BlogFeedState
import com.example.data.BlogPost
import com.example.data.BookBlock
import com.example.data.BookOfflineStore
import com.example.data.Catalog
import com.example.data.CatalogParser
import com.example.data.CefrLevels
import com.example.data.ChallengeQuestion
import com.example.data.ChapterCurriculum
import com.example.data.ChapterLesson
import com.example.data.ChapterProgress
import com.example.data.CoachBackend
import com.example.data.ContentDatastore
import com.example.data.ContentPack
import com.example.data.DailyTask
import com.example.data.FreshContentEngine
import com.example.data.Goal
import com.example.data.Lesson
import com.example.data.LiveSessionMode
import com.example.data.PracticeWord
import com.example.data.ProgressEngine
import com.example.data.PronunciationResult
import com.example.data.RoleplayFeedback
import com.example.data.SavedWord
import com.example.data.Skill
import com.example.data.Story
import com.example.data.FreeBooksRepository
import com.example.data.StoryFeedRepository
import com.example.data.TranscriptTurn
import com.example.data.TutorVoiceBinding
import com.example.data.UserGender
import com.example.data.UserProfile
import com.example.data.UserRepository
import com.example.data.VoiceCoach
import com.example.data.VoiceCoaches
import com.example.data.WordLookupHelper
import com.example.data.WordLookupResult
import com.example.data.avatarsForGender
import com.example.data.defaultAvatarForGender
import com.example.voice.LiveConnectionState
import com.example.voice.VoiceController
import com.example.voice.WordRecorder
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ProfileState {
    data object Loading : ProfileState
    data class Ready(val profile: UserProfile) : ProfileState
    data class Failed(val message: String) : ProfileState
}

data class ChallengeState(
    val loading: Boolean = true,
    val questions: List<ChallengeQuestion> = emptyList(),
    val index: Int = 0,
    val selected: Int? = null,
    val correctCount: Int = 0,
    val finished: Boolean = false,
    val lessonId: String? = null,
    val error: String? = null
) {
    val current: ChallengeQuestion? get() = questions.getOrNull(index)
}

enum class PronouncePhase { IDLE, RECORDING, ANALYZING, RESULT }

data class PronunciationState(
    val word: PracticeWord,
    val phase: PronouncePhase = PronouncePhase.IDLE,
    val level: Float = 0f,
    val envelope: List<Float> = emptyList(),
    val result: PronunciationResult? = null,
    val message: String? = null,
    val lessonId: String? = null
)

data class StoryState(
    val playing: Boolean = false,
    val paragraph: Int = 0,
    /** 0..1 across the whole story. */
    val progress: Float = 0f,
    val finished: Boolean = false
)

sealed interface LiveMode {
    data class Tutor(val topic: String, val lessonId: String? = null) : LiveMode
    data object Interview : LiveMode
}

data class RoleplayState(
    val analyzing: Boolean = false,
    val feedback: RoleplayFeedback? = null,
    val error: String? = null
)

class SpeakXViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = UserRepository(application)
    private val reviewPrefs = application.getSharedPreferences("word_reviews_v1", android.content.Context.MODE_PRIVATE)
    private val _reviews = MutableStateFlow<Map<String, com.example.data.WordReview>>(emptyMap())
    val reviews = _reviews.asStateFlow()

    private fun readReviews(): Map<String, com.example.data.WordReview> =
        reviewPrefs.getStringSet("ids_" + uid, emptySet()).orEmpty().associateWith { id ->
            com.example.data.WordReview(
                reviewPrefs.getLong("due_" + uid + ":" + id, 0L),
                reviewPrefs.getInt("streak_" + uid + ":" + id, 0)
            )
        }

    fun rateWord(id: String, remembered: Boolean) {
        val next = com.example.data.ReviewSchedule.rate(_reviews.value[id] ?: com.example.data.WordReview(), remembered, System.currentTimeMillis())
        reviewPrefs.edit()
            .putStringSet("ids_" + uid, (_reviews.value.keys + id).toSet())
            .putLong("due_" + uid + ":" + id, next.dueAt)
            .putInt("streak_" + uid + ":" + id, next.streak).apply()
        _reviews.value = _reviews.value + (id to next)
    }

    private val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull() ?: UserRepository.LOCAL
    init { _reviews.value = readReviews() }
    val cloud = uid != UserRepository.LOCAL
    val aiAvailable = cloud && runCatching { FirebaseApp.getApps(application).isNotEmpty() }.getOrDefault(false)
    val tutorService = com.example.data.SpeakXTutorService(application, aiAvailable)
    val tutorGateway = com.example.data.TutorGateway(tutorService)
    fun recentVoiceTurns() = liveTurns.takeLast(12).map { (it.speaker == "USER") to it.text.take(600) }
    val coachBackend = CoachBackend(cloud, aiAvailable, tutorService)
    private val coach get() = coachBackend
    private val voiceSessionRepository = com.example.data.VoiceSessionRepository(application)
    val voice = VoiceController(application, cloud, aiAvailable, tutorService, coachBackend)

    private val _catalog = MutableStateFlow(CatalogParser.loadBundled(application))
    val catalog: StateFlow<Catalog> = _catalog.asStateFlow()

    private val _contentPack = MutableStateFlow(ContentDatastore.loadLocal(application))
    val contentPack: StateFlow<ContentPack> = _contentPack.asStateFlow()

    private val _profileState = MutableStateFlow<ProfileState>(ProfileState.Loading)
    val profileState: StateFlow<ProfileState> = _profileState.asStateFlow()

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast.asStateFlow()

    private val _challenge = MutableStateFlow(ChallengeState())
    val challenge: StateFlow<ChallengeState> = _challenge.asStateFlow()

    private val _pronunciation = MutableStateFlow(PronunciationState(_catalog.value.words.first()))
    val pronunciation: StateFlow<PronunciationState> = _pronunciation.asStateFlow()

    private val _story = MutableStateFlow(StoryState())
    val story: StateFlow<StoryState> = _story.asStateFlow()

    private val _liveMode = MutableStateFlow<LiveMode>(LiveMode.Tutor(""))
    val liveMode: StateFlow<LiveMode> = _liveMode.asStateFlow()

    private val _roleplay = MutableStateFlow(RoleplayState())
    val roleplay: StateFlow<RoleplayState> = _roleplay.asStateFlow()

    private val _dailyTasks = MutableStateFlow(FreshContentEngine.nextTasks(application))
    val dailyTasks: StateFlow<List<DailyTask>> = _dailyTasks.asStateFlow()

    private val _storiesFeed = MutableStateFlow(FreeBooksRepository.loadCachedBooks(application))
    val storiesFeed: StateFlow<List<Story>> = _storiesFeed.asStateFlow()

    private val _selectedStory = MutableStateFlow(FreeBooksRepository.verifiedPublicDomainStarters.first())
    val selectedStory: StateFlow<Story> = _selectedStory.asStateFlow()

    private val _storyCategory = MutableStateFlow("All")
    val storyCategory: StateFlow<String> = _storyCategory.asStateFlow()

    private val _bookSource = MutableStateFlow("All")
    val bookSource: StateFlow<String> = _bookSource.asStateFlow()

    private val _bookSearchQuery = MutableStateFlow("")
    val bookSearchQuery: StateFlow<String> = _bookSearchQuery.asStateFlow()

    private val _storiesLoading = MutableStateFlow(false)
    val storiesLoading: StateFlow<Boolean> = _storiesLoading.asStateFlow()

    private val _storiesNotice = MutableStateFlow<String?>(null)
    val storiesNotice: StateFlow<String?> = _storiesNotice.asStateFlow()

    private val _savedWords = MutableStateFlow(repository.loadSavedWords(uid))
    val savedWords: StateFlow<List<SavedWord>> = _savedWords.asStateFlow()

    private val _lookupLoading = MutableStateFlow(false)
    val lookupLoading: StateFlow<Boolean> = _lookupLoading.asStateFlow()

    private val _lookupResult = MutableStateFlow<WordLookupResult?>(null)
    val lookupResult: StateFlow<WordLookupResult?> = _lookupResult.asStateFlow()

    private val _selectedCoach = MutableStateFlow(VoiceCoaches.byId(voice.selectedVoiceId()))
    val selectedCoach: StateFlow<VoiceCoach> = _selectedCoach.asStateFlow()

    private val studioStore = com.example.data.SpeakXStore(application)
    private val _avatarTintIndex = MutableStateFlow(
        studioStore.studioAvatarTint(uid) ?: com.example.data.avatarOption(
            studioStore.studioAvatarId(uid) ?: 1
        ).defaultColorIndex
    )
    val avatarTintIndex: StateFlow<Int> = _avatarTintIndex.asStateFlow()

    fun effectiveAvatarId(profileAvatarId: Int): Int =
        studioStore.studioAvatarId(uid) ?: profileAvatarId.coerceIn(1, AvatarCount)

    fun setAvatarSelection(id: Int, tintIndex: Int) {
        val safeId = id.coerceIn(1, AvatarCount)
        val safeTint = tintIndex.coerceIn(0, 7)
        studioStore.saveStudioAvatar(uid, safeId, safeTint)
        _avatarTintIndex.value = safeTint
        updateProfile { it.copy(avatarId = safeId) }
    }

    private val _chapterProgress = MutableStateFlow(ChapterCurriculum.loadProgress(application))
    val chapterProgress: StateFlow<ChapterProgress> = _chapterProgress.asStateFlow()

    private val _blogFeed = MutableStateFlow(
        BlogFeedState(
            posts = BlogFeedRepository.loadCachedPosts(application, emptySet()),
            likedIds = BlogFeedRepository.loadLikedIds(application),
            savedIds = BlogFeedRepository.loadSavedIds(application),
            interestScores = BlogFeedRepository.loadInterestScores(application)
        )
    )
    val blogFeed: StateFlow<BlogFeedState> = _blogFeed.asStateFlow()

    private var lookupJob: Job? = null

    private var observeJob: Job? = null
    private var challengeJob: Job? = null
    private var challengeLevel = ""
    private var createJob: Job? = null
    private var storyJob: Job? = null
    private var storyTicker: Job? = null
    private var recordJob: Job? = null
    private var vocabularyAnswered = false
    private var challengeStartedAt = 0L
    private var challengeDateKey = ""
    private var storyListenedSeconds = 0f
    private var liveConnectedAt = 0L
    private val liveTurns = ArrayList<TranscriptTurn>()

    private val profile: UserProfile?
        get() = (_profileState.value as? ProfileState.Ready)?.profile

    private fun clock() = ProgressEngine.clock(System.currentTimeMillis())

    init {
        observeProfile()
        viewModelScope.launch {
            coach.remoteCatalog()?.let { remote ->
                _catalog.value = CatalogParser.merge(_catalog.value, remote)
            }
        }
        viewModelScope.launch {
            ContentDatastore.syncFromGitHub(getApplication()).onSuccess { synced ->
                _contentPack.value = synced
            }
        }
    }

    // ---- Profile ----------------------------------------------------------------------------

    private fun hydrateStudioAvatar(p: UserProfile): UserProfile {
        val storedId = studioStore.studioAvatarId(uid) ?: return p
        return p.copy(avatarId = storedId.coerceIn(1, AvatarCount))
    }

    private fun observeProfile() {
        if (uid.isEmpty()) {
            _profileState.value = ProfileState.Failed("You are signed out.")
            return
        }
        // Local-first Google Sign-In fix (v2.3.0): emit cached or FirebaseUser-seeded profile
        // IMMEDIATELY so users NEVER get stuck on "Opening your journal..."!
        if (uid != UserRepository.LOCAL) {
            val instant = repository.loadCachedOrSeedProfile(uid, runCatching { Firebase.auth.currentUser }.getOrNull())
            _profileState.value = ProfileState.Ready(hydrateStudioAvatar(instant))
        }
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            repository.observe(uid).collect { event ->
                when (event) {
                    is UserRepository.ProfileEvent.Loaded -> {
                        val shouldKeepLocal = uid != UserRepository.LOCAL && repository.isProfileDirty(uid)
                        if (!shouldKeepLocal) {
                            _profileState.value = ProfileState.Ready(hydrateStudioAvatar(event.profile))
                        }
                        if (cloud && uid != UserRepository.LOCAL) {
                            viewModelScope.launch {
                                voice.provisionVoiceAccount(uid, false)
                            }
                        }
                    }
                    is UserRepository.ProfileEvent.Missing -> createProfile()
                    is UserRepository.ProfileEvent.Failed ->
                        if (profile == null) _profileState.value = ProfileState.Failed(event.message)
                }
            }
        }
    }

    private fun createProfile() {
        if (createJob?.isActive == true) return
        val user = Firebase.auth.currentUser ?: return
        createJob = viewModelScope.launch {
            try {
                _profileState.value = ProfileState.Ready(repository.create(user))
            } catch (e: Exception) {
                _profileState.value = ProfileState.Failed(
                    "We could not set up your journal. Check your internet connection and try again."
                )
            }
        }
    }

    fun retryProfile() {
        _profileState.value = ProfileState.Loading
        observeProfile()
    }

    private fun updateProfile(transform: (UserProfile) -> UserProfile) {
        val current = profile ?: return
        val updated = transform(current)
        if (updated == current) return
        _profileState.value = ProfileState.Ready(updated)
        repository.save(updated) { showToast("Could not save this change. Check your connection.") }
    }

    fun setAnchorLanguage(language: AnchorLanguage) = updateProfile { it.copy(anchorLanguage = language) }

    fun setGoals(goals: Set<Goal>) = updateProfile { it.copy(goals = goals) }

    fun finishOnboarding() = updateProfile { it.copy(onboardingCompleted = true) }

    fun setAvatar(id: Int) {
        val safeId = id.coerceIn(1, AvatarCount)
        studioStore.saveStudioAvatar(uid, safeId, _avatarTintIndex.value)
        updateProfile { it.copy(avatarId = safeId) }
    }

    fun setGender(gender: UserGender) = updateProfile { current ->
        val matchingIds = avatarsForGender(gender).map { it.id }
        val nextAvatar = if (current.avatarId in matchingIds) current.avatarId else defaultAvatarForGender(gender)
        current.copy(gender = gender, avatarId = nextAvatar)
    }

    fun setNickname(nickname: String) = updateProfile {
        it.copy(nickname = nickname.trim().take(40))
    }

    fun setAge(age: Int) = updateProfile {
        it.copy(age = age.coerceIn(0, 120))
    }

    /**
     * Atomic Edit Profile commit (single Firestore update + preferences write, 0ms UI reflection).
     * Unifies single Name field into displayName + nickname so UserProfile.firstName (#19) never lags.
     */
    fun saveProfileEdits(
        name: String,
        age: Int,
        gender: UserGender,
        cefrLevel: String,
        anchorLanguage: AnchorLanguage,
        dailyMinutes: Int,
        goals: Set<Goal>,
        avatarId: Int
    ) = updateProfile { current ->
        val nameChanged = name.trim() != current.displayName.trim()
        val cleanName = if (nameChanged) name.trim().take(40).ifBlank { current.firstName } else current.displayName
        val cleanAge = if (age <= 0) 0 else age.coerceIn(5, 120)
        val safeGoals = (if (current.onboardingCompleted && goals.isEmpty()) current.goals else goals)
            .take(5)
            .toSet()
        val safeAvatar = avatarId.coerceIn(1, AvatarCount)
        studioStore.saveStudioAvatar(uid, safeAvatar, _avatarTintIndex.value)
        current.copy(
            displayName = cleanName.take(100),
            nickname = if (nameChanged) cleanName.substringBefore(' ').take(40) else current.nickname,
            age = cleanAge,
            gender = gender,
            cefrLevel = cefrLevel.takeIf { it in CefrLevels } ?: current.cefrLevel,
            anchorLanguage = anchorLanguage,
            dailyMinutes = dailyMinutes.coerceIn(5, 120),
            goals = safeGoals,
            avatarId = safeAvatar
        )
    }

    fun selectedVoiceBinding(): TutorVoiceBinding = _selectedCoach.value.toVoiceBinding()

    fun selectVoiceCoach(coach: VoiceCoach) {
        val canonical = VoiceCoaches.byId(coach.id)
        if (_selectedCoach.value.id == canonical.id) return
        val wasLiveActive = voice.liveState.value == LiveConnectionState.Connected ||
            voice.liveState.value == LiveConnectionState.Connecting
        voice.invalidatePrewarmedSession()
        if (wasLiveActive) {
            voice.disconnectLive()
            liveTurns.clear()
            liveConnectedAt = 0L
        }
        voice.setSelectedVoiceId(canonical.id)
        _selectedCoach.value = canonical
        if (wasLiveActive) {
            startLive()
        }
    }

    // ---- Social Blogs Feed & Interests ------------------------------------------------------

    fun selectBlogFilter(filter: String) {
        _blogFeed.update { it.copy(selectedFilter = filter) }
    }

    fun syncContentPack() {
        viewModelScope.launch {
            ContentDatastore.syncFromGitHub(getApplication())
                .onSuccess { synced ->
                    _contentPack.value = synced
                    showToast("Lessons synced from GitHub (v${synced.packVersion}).")
                }
                .onFailure {
                    showToast("Offline — using cached lessons (v${_contentPack.value.packVersion}).")
                }
        }
    }

    private var cachedHomePosts: List<BlogPost> = emptyList()
    private var lastSearchQuery: String = ""

    /** Real multi-source article search engine (#10 in UI_FEEDBACK_LOCK.md). */
    fun searchBlogFeed(query: String) {
        val q = query.trim()
        if (q.isEmpty()) {
            clearBlogSearch()
            return
        }
        if (lastSearchQuery.isEmpty() && _blogFeed.value.posts.isNotEmpty()) {
            cachedHomePosts = _blogFeed.value.posts
        }
        lastSearchQuery = q
        _blogFeed.update { it.copy(loading = true, notice = null, posts = emptyList()) }
        viewModelScope.launch {
            val result = BlogFeedRepository.searchArticles(getApplication(), q)
            if (lastSearchQuery != q) return@launch
            result.onSuccess { posts ->
                _blogFeed.update {
                    it.copy(
                        posts = BlogFeedRepository.deduplicatePosts(posts),
                        loading = false,
                        page = 1,
                        notice = null
                    )
                }
            }.onFailure { err ->
                _blogFeed.update {
                    it.copy(
                        posts = emptyList(),
                        loading = false,
                        notice = err.message ?: "Could not search articles right now. Check your connection and retry."
                    )
                }
            }
        }
    }

    fun clearBlogSearch() {
        lastSearchQuery = ""
        if (cachedHomePosts.isNotEmpty()) {
            _blogFeed.update { it.copy(posts = cachedHomePosts, loading = false, notice = null) }
            cachedHomePosts = emptyList()
        } else {
            refreshBlogFeed()
        }
    }

    fun refreshBlogFeed(forceRotate: Boolean = true) {
        if (_blogFeed.value.loading) return
        lastSearchQuery = ""
        cachedHomePosts = emptyList()
        _blogFeed.update { it.copy(loading = true, notice = null, page = 1) }
        val goals = profile?.goals.orEmpty()
        viewModelScope.launch {
            val cursor = if (forceRotate) BlogFeedRepository.nextRefreshCursor(getApplication()) else 0
            val result = BlogFeedRepository.fetchFeedPage(getApplication(), goals, page = 1, cursorOffset = cursor)
            result.onSuccess { list ->
                val realOnly = BlogFeedRepository.deduplicatePosts(
                    list.filterNot { BlogFeedRepository.isDummyPost(it) || BlogFeedRepository.isBlockedPost(it) }
                )
                _blogFeed.update {
                    it.copy(
                        posts = realOnly,
                        loading = false,
                        page = 1,
                        notice = null
                    )
                }
            }.onFailure {
                val cachedReal = BlogFeedRepository.loadCachedPosts(getApplication(), goals)
                _blogFeed.update {
                    it.copy(
                        posts = if (it.posts.isNotEmpty()) it.posts else cachedReal,
                        loading = false,
                        notice = if (cachedReal.isNotEmpty() || it.posts.isNotEmpty()) "Offline — showing saved reads"
                        else "Offline — connect to load real news & articles"
                    )
                }
            }
        }
    }

    fun loadMoreBlogFeed() {
        val current = _blogFeed.value
        if (current.loading || current.loadingMore || lastSearchQuery.isNotEmpty()) return
        val nextPage = current.page + 1
        _blogFeed.update { it.copy(loadingMore = true) }
        val goals = profile?.goals.orEmpty()
        viewModelScope.launch {
            val existingIds = current.posts.map { it.id }.toSet()
            val result = BlogFeedRepository.fetchFeedPage(getApplication(), goals, nextPage, existingIds)
            result.onSuccess { more ->
                val cleanMore = more.filterNot { BlogFeedRepository.isDummyPost(it) || BlogFeedRepository.isBlockedPost(it) }
                val combined = BlogFeedRepository.deduplicatePosts(current.posts + cleanMore)
                _blogFeed.update {
                    it.copy(
                        posts = combined,
                        page = nextPage,
                        loadingMore = false
                    )
                }
            }.onFailure {
                _blogFeed.update { it.copy(loadingMore = false) }
            }
        }
    }

    private fun bumpInterest(topic: String, delta: Int) {
        val current = _blogFeed.value
        val nextInterests = current.interestScores.toMutableMap().apply {
            this[topic] = ((this[topic] ?: 0) + delta).coerceAtLeast(0)
        }
        val ranked = BlogFeedRepository.rankPosts(current.posts, profile?.goals.orEmpty(), nextInterests)
        _blogFeed.value = current.copy(posts = ranked, interestScores = nextInterests)
        BlogFeedRepository.persistEngagement(getApplication(), current.likedIds, current.savedIds, nextInterests)
    }

    fun toggleLikeBlog(post: BlogPost) {
        val cur = _blogFeed.value
        val already = post.id in cur.likedIds
        val nextLiked = if (already) cur.likedIds - post.id else cur.likedIds + post.id
        _blogFeed.value = cur.copy(likedIds = nextLiked)
        bumpInterest(post.topic, if (already) -1 else 2)
    }

    fun toggleSaveBlog(post: BlogPost) {
        val cur = _blogFeed.value
        val already = post.id in cur.savedIds
        val nextSaved = if (already) cur.savedIds - post.id else cur.savedIds + post.id
        _blogFeed.value = cur.copy(savedIds = nextSaved)
        bumpInterest(post.topic, if (already) -1 else 3)
        showToast(if (already) "Removed from Saved." else "Saved to your reading list.")
    }

    fun recordBlogRead(post: BlogPost) {
        bumpInterest(post.topic, 1)
    }

    // ---- Chapter Curriculum & Dual Mastery Gate ---------------------------------------------

    fun markWeakTopic(topic: String) {
        val cur = _chapterProgress.value
        val nextWeak = cur.weakTopics.toMutableMap().apply {
            this[topic] = (this[topic] ?: 0) + 1
        }
        val updated = cur.copy(weakTopics = nextWeak)
        _chapterProgress.value = updated
        ChapterCurriculum.saveProgress(getApplication(), updated)
    }

    fun completeChapterLesson(lesson: ChapterLesson, seenIds: Set<String>, scorePercent: Int) {
        val cur = _chapterProgress.value
        val updated = cur.copy(
            completedLessonIds = cur.completedLessonIds + lesson.id,
            seenQuestionIds = (cur.seenQuestionIds + seenIds).toList().takeLast(60).toSet()
        )
        _chapterProgress.value = updated
        ChapterCurriculum.saveProgress(getApplication(), updated)
        record(seconds = (lesson.minutes * 60).coerceAtLeast(60), skill = Skill.GRAMMAR, score = scorePercent)
        showToast("Lesson mastered! Next lesson unlocked.")
    }

    fun refreshDailyTasks() {
        _dailyTasks.value = FreshContentEngine.nextTasks(getApplication())
    }

    // ---- Real Free Books Feed (Google Books, Gutenberg, Standard Ebooks, Open Library, LibriVox) ----

    fun selectStoryCategory(category: String) {
        _storyCategory.value = category
        refreshStoriesFeed()
    }

    fun selectBookSource(source: String) {
        _bookSource.value = source
    }

    fun updateBookSearchQuery(query: String) {
        _bookSearchQuery.value = query
    }

    fun searchFreeBooks(query: String = _bookSearchQuery.value) {
        _bookSearchQuery.value = query
        refreshStoriesFeed()
    }

    private val _bookPage = MutableStateFlow(1)
    private val _booksLoadingMore = MutableStateFlow(false)
    val booksLoadingMore: StateFlow<Boolean> = _booksLoadingMore.asStateFlow()

    private val _downloadedBookIds = MutableStateFlow(BookOfflineStore.downloadedBookIds(application))
    val downloadedBookIds: StateFlow<Set<String>> = _downloadedBookIds.asStateFlow()

    private val _bookDownloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val bookDownloadProgress: StateFlow<Map<String, Float>> = _bookDownloadProgress.asStateFlow()

    fun refreshStoriesFeed() {
        if (_storiesLoading.value) return
        _storiesLoading.value = true
        _storiesNotice.value = null
        _bookPage.value = 1
        viewModelScope.launch {
            val result = FreeBooksRepository.fetchFreeBooks(
                context = getApplication(),
                category = _storyCategory.value,
                searchQuery = _bookSearchQuery.value,
                explicitPage = 1
            )
            result.onSuccess { list ->
                _storiesFeed.value = list
                _storiesNotice.value = if (_bookSearchQuery.value.isNotBlank()) {
                    "Found ${list.size} live books."
                } else {
                    "Synced ${list.size} public-domain books."
                }
            }.onFailure { err ->
                if (_bookSearchQuery.value.isNotBlank()) {
                    _storiesFeed.value = emptyList()
                    _storiesNotice.value = err.message ?: "No live books matched your search."
                } else {
                    _storiesFeed.value = FreeBooksRepository.loadCachedBooks(getApplication())
                    _storiesNotice.value = "Offline — showing cached public-domain classics."
                }
            }
            _storiesLoading.value = false
        }
    }

    /** True endless BookStore pagination across all 5 open providers (v2.3.0). */
    fun loadMoreFreeBooks() {
        if (_booksLoadingMore.value || _storiesLoading.value) return
        _booksLoadingMore.value = true
        val nextPage = _bookPage.value + 1
        viewModelScope.launch {
            val result = FreeBooksRepository.fetchFreeBooks(
                context = getApplication(),
                category = _storyCategory.value,
                searchQuery = _bookSearchQuery.value,
                explicitPage = nextPage
            )
            result.onSuccess { extra ->
                val merged = (_storiesFeed.value + extra).distinctBy { "${it.title.lowercase().take(28)}|${it.author.lowercase().take(18)}" }
                _storiesFeed.value = merged
                _bookPage.value = nextPage
                _storiesNotice.value = "Loaded page $nextPage · ${merged.size} books available"
            }
            _booksLoadingMore.value = false
        }
    }

    fun downloadBookOffline(book: Story) {
        if (_bookDownloadProgress.value.containsKey(book.id)) return
        viewModelScope.launch {
            _bookDownloadProgress.update { it + (book.id to 0.05f) }
            val res = BookOfflineStore.downloadFullBook(getApplication(), book) { p ->
                _bookDownloadProgress.update { it + (book.id to p) }
            }
            _bookDownloadProgress.update { it - book.id }
            res.onSuccess { blocks ->
                _downloadedBookIds.value = BookOfflineStore.downloadedBookIds(getApplication())
                val updated = book.copy(
                    blocks = blocks,
                    paragraphs = blocks.filterIsInstance<BookBlock.Paragraph>().map { it.text }.ifEmpty { book.paragraphs }
                )
                _storiesFeed.value = _storiesFeed.value.map { if (it.id == book.id) updated else it }
                if (_selectedStory.value.id == book.id) _selectedStory.value = updated
                showToast("Saved “${book.title.take(24)}” for offline reading.")
            }.onFailure {
                showToast("Offline download failed — check connection.")
            }
        }
    }

    fun deleteOfflineBook(book: Story) {
        BookOfflineStore.deleteDownloadedBook(getApplication(), book.id)
        _downloadedBookIds.value = BookOfflineStore.downloadedBookIds(getApplication())
        showToast("Removed offline copy of “${book.title.take(24)}”.")
    }

    fun openStory(story: Story) {
        pauseStory()
        val offlineBlocks = BookOfflineStore.loadOfflineBlocks(getApplication(), story.id)
        val initial = if (!offlineBlocks.isNullOrEmpty()) {
            story.copy(
                blocks = offlineBlocks,
                paragraphs = offlineBlocks.filterIsInstance<BookBlock.Paragraph>().map { it.text }.ifEmpty { story.paragraphs }
            )
        } else story
        _selectedStory.value = initial
        _story.value = StoryState(paragraph = 0, progress = 0f, finished = false)
        // Load entire book with real inline illustrations directly inside the app!
        if (offlineBlocks.isNullOrEmpty()) {
            viewModelScope.launch {
                val res = BookOfflineStore.downloadFullBook(getApplication(), story)
                res.onSuccess { blocks ->
                    _downloadedBookIds.value = BookOfflineStore.downloadedBookIds(getApplication())
                    if (_selectedStory.value.id == story.id && blocks.size >= story.paragraphs.size) {
                        val updated = story.copy(
                            blocks = blocks,
                            paragraphs = blocks.filterIsInstance<BookBlock.Paragraph>().map { it.text }.ifEmpty { story.paragraphs }
                        )
                        _selectedStory.value = updated
                        _storiesFeed.value = _storiesFeed.value.map { if (it.id == story.id) updated else it }
                    }
                }
            }
        }
    }

    // ---- Long-Press Word Lookup & Saved Library ---------------------------------------------

    fun lookupWord(rawText: String) = lookupWord(rawText, translatePhrase = false)

    fun lookupWord(rawText: String, translatePhrase: Boolean) {
        val trimmed = rawText.trim().replace(Regex("\\s+"), " ")
        if (trimmed.isEmpty()) return
        val isSentence = trimmed.contains(' ')
        val key = if (isSentence) trimmed.take(360) else WordLookupHelper.cleanWord(trimmed)
        if (key.isEmpty()) return
        lookupJob?.cancel()
        _lookupLoading.value = true
        _lookupResult.value = WordLookupResult(
            word = key,
            partOfSpeech = if (isSentence) "Selected sentence" else "Selected word",
            targetLanguage = (profile?.anchorLanguage ?: AnchorLanguage.HINDI).short
        )
        lookupJob = viewModelScope.launch {
            val lang = if (translatePhrase) AnchorLanguage.HINDI else profile?.anchorLanguage ?: AnchorLanguage.HINDI
            val script = WordLookupHelper.detectScript(key)
            if (translatePhrase && script != com.example.data.DetectedScript.HINGLISH) {
                val fromHindi = script == com.example.data.DetectedScript.HINDI
                val phrase = com.example.data.DeviceTranslator.translate(
                    trimmed.take(360), if (fromHindi) "hi" else "en", if (fromHindi) "en" else "hi"
                )
                _lookupResult.value = WordLookupResult(
                    word = key, translation = phrase.orEmpty(), detectedScript = script,
                    targetLanguage = if (fromHindi) "English" else "Hindi",
                    sourceLabel = "On device",
                    error = if (phrase == null) "Check your connection and storage for the language download, then retry." else null
                )
                _lookupLoading.value = false
                return@launch
            }
            val level = UserRepository.cefrToProfileLevel(profile?.cefrLevel.orEmpty())
            val result = if (cloud && aiAvailable) {
                when (val res = tutorService.lookupAndTranslate(key, lang, level)) {
                    is com.example.data.TutorResult.Success -> res.value
                    is com.example.data.TutorResult.Failure -> WordLookupResult(
                        word = key,
                        targetLanguage = lang.short,
                        sourceLabel = "Gemini AI",
                        error = res.error.userMessage
                    )
                }
            } else {
                WordLookupResult(
                    word = key,
                    targetLanguage = lang.short,
                    sourceLabel = "Sign in required",
                    error = com.example.data.TutorError.SignedOut.userMessage
                )
            }
            _lookupResult.value = result
            _lookupLoading.value = false
        }
    }

    fun clearLookup() {
        lookupJob?.cancel()
        _lookupLoading.value = false
        _lookupResult.value = null
    }

    fun pronounceWord(word: String) {
        val slow = profile?.slowSpeech ?: false
        voice.speak(word, _selectedCoach.value.geminiVoice, slow, _selectedCoach.value.id)
    }

    /** Plays native human MP3 pronunciation when available, falling back seamlessly to the locked Gemini/device voice. */
    fun pronounceWordWithAudio(word: String, audioUrl: String) {
        val cleanUrl = audioUrl.trim()
        if (!cleanUrl.startsWith("https://", ignoreCase = true) || !cleanUrl.endsWith(".mp3", ignoreCase = true)) {
            pronounceWord(word)
            return
        }
        val slow = profile?.slowSpeech ?: false
        val coach = _selectedCoach.value
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val played = runCatching {
                val player = android.media.MediaPlayer()
                player.setAudioAttributes(
                    android.media.AudioAttributes.Builder()
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                player.setDataSource(cleanUrl)
                player.setOnCompletionListener { mp -> runCatching { mp.release() } }
                player.setOnErrorListener { mp, _, _ -> runCatching { mp.release() }; true }
                player.prepare()
                player.start()
                true
            }.getOrDefault(false)
            if (!played) {
                voice.speak(word, coach.geminiVoice, slow, coach.id)
            }
        }
    }

    fun toggleSaveWord(result: WordLookupResult, sourceTitle: String) {
        val id = WordLookupHelper.cleanWord(result.word).ifBlank { result.word.lowercase() }
        val exists = _savedWords.value.any { it.id.equals(id, ignoreCase = true) }
        if (exists) {
            _savedWords.value = repository.removeWordFromLibrary(uid, id)
            showToast("Removed “${result.word}” from Library.")
        } else {
            val saved = SavedWord(
                id = id,
                word = result.word,
                ipa = result.ipa,
                partOfSpeech = result.partOfSpeech,
                definition = result.definition,
                translation = result.translation,
                targetLanguage = result.targetLanguage,
                example = result.example,
                sourceTitle = sourceTitle,
                savedAtMs = System.currentTimeMillis()
            )
            _savedWords.value = repository.saveWordToLibrary(uid, saved)
            showToast("Saved “${result.word}” to your Library.")
        }
    }

    fun removeSavedWord(wordId: String) {
        _savedWords.value = repository.removeWordFromLibrary(uid, wordId)
    }

    fun setLevel(code: String) {
        if (code in CefrLevels) updateProfile { it.copy(cefrLevel = code) }
    }

    fun setDailyMinutes(minutes: Int) = updateProfile { it.copy(dailyMinutes = minutes.coerceIn(5, 120)) }

    fun setSlowSpeech(enabled: Boolean) = updateProfile { it.copy(slowSpeech = enabled) }

    fun setReducedMotion(enabled: Boolean) = updateProfile { it.copy(reducedMotion = enabled) }

    /** Called after a user links or refreshes a Google account. */
    fun refreshIdentity() {
        val user = Firebase.auth.currentUser ?: return
        updateProfile {
            it.copy(
                isGuest = false,
                email = user.email.orEmpty().take(200),
                photoUrl = user.photoUrl?.toString().orEmpty().take(2048),
                displayName = user.displayName?.trim()?.take(120)?.ifBlank { null } ?: it.displayName
            )
        }
    }

    private fun record(seconds: Int, skill: Skill? = null, score: Int? = null, lessonId: String? = null) {
        updateProfile { ProgressEngine.recordActivity(it, clock(), seconds, skill, score, lessonId) }
    }

    fun showToast(message: String) {
        _toast.value = message
    }

    fun clearToast() {
        _toast.value = null
    }

    // ---- Practice: Today's Challenge --------------------------------------------------------

    fun loadChallenge(fresh: Boolean = false, lessonId: String? = null) {
        val p = profile ?: return
        val today = clock().today
        val state = _challenge.value
        val reusable = !fresh && challengeLevel == p.cefrLevel && state.lessonId == lessonId && state.questions.isNotEmpty() && !state.finished && challengeDateKey == today
        if (reusable || (!fresh && challengeJob?.isActive == true && state.lessonId == lessonId && challengeLevel == p.cefrLevel)) return
        _challenge.value = ChallengeState(loading = true, lessonId = lessonId)
        challengeJob?.cancel()
        challengeLevel = p.cefrLevel
        challengeJob = viewModelScope.launch {
            var errorMsg: String? = null
            val questions = if (fresh && cloud && aiAvailable) {
                when (val res = coach.dailyChallengeResult(UserRepository.cefrToProfileLevel(p.cefrLevel))) {
                    is com.example.data.TutorResult.Success -> res.value
                    is com.example.data.TutorResult.Failure -> {
                        errorMsg = res.error.userMessage
                        emptyList()
                    }
                }
            } else if (fresh) {
                errorMsg = com.example.data.TutorError.SignedOut.userMessage
                emptyList()
            } else if (cloud && aiAvailable) {
                when (val res = coach.dailyChallengeResult(UserRepository.cefrToProfileLevel(p.cefrLevel))) {
                    is com.example.data.TutorResult.Success -> res.value
                    is com.example.data.TutorResult.Failure -> {
                        errorMsg = res.error.userMessage
                        coach.dailyChallenge(_catalog.value, p.cefrLevel, today, false)
                    }
                }
            } else {
                coach.dailyChallenge(_catalog.value, p.cefrLevel, today, false)
            }
            challengeDateKey = today
            challengeStartedAt = System.currentTimeMillis()
            _challenge.value = ChallengeState(
                loading = false,
                questions = questions,
                lessonId = lessonId,
                error = errorMsg
            )
            if (errorMsg != null) showToast(errorMsg)
        }
    }

    fun answerChallenge(option: Int) {
        val state = _challenge.value
        val question = state.current ?: return
        if (state.selected != null || option !in question.options.indices) return
        _challenge.value = state.copy(
            selected = option,
            correctCount = state.correctCount + if (option == question.answer) 1 else 0
        )
    }

    fun nextChallenge() {
        val state = _challenge.value
        if (state.finished || state.selected == null) return
        if (state.index < state.questions.lastIndex) {
            _challenge.value = state.copy(index = state.index + 1, selected = null)
            return
        }
        val seconds = ((System.currentTimeMillis() - challengeStartedAt) / 1000).toInt().coerceIn(30, 900)
        val score = if (state.questions.isEmpty()) 0 else state.correctCount * 100 / state.questions.size
        record(seconds, Skill.GRAMMAR, score, state.lessonId)
        _challenge.value = state.copy(finished = true)
    }

    // ---- Pronunciation ----------------------------------------------------------------------

    fun openWord(word: String?, lessonId: String? = null) {
        val entry = if (word.isNullOrBlank()) _pronunciation.value.word else _catalog.value.word(word)
        recordJob?.cancel()
        _pronunciation.value = PronunciationState(word = entry, lessonId = lessonId)
    }

    fun stopRecording() {
        recordJob?.cancel()
        _pronunciation.update { it.copy(phase = if (it.result == null) PronouncePhase.IDLE else PronouncePhase.RESULT, level = 0f) }
    }

    fun nextWord() {
        val words = _catalog.value.words
        val index = words.indexOfFirst { it.word == _pronunciation.value.word.word }
        recordJob?.cancel()
        _pronunciation.value = PronunciationState(word = words[(index + 1).mod(words.size)])
    }

    fun playWord() {
        val p = profile ?: return
        val coach = _selectedCoach.value
        voice.speak(_pronunciation.value.word.word, coach.geminiVoice, p.slowSpeech, coach.id)
    }

    /** Records the learner saying the word, then asks the coach for feedback. */
    fun recordWord() {
        if (recordJob?.isActive == true) return
        if (!voice.hasMicPermission()) return
        voice.stopSpeaking()
        val startedAt = System.currentTimeMillis()
        _pronunciation.update { it.copy(phase = PronouncePhase.RECORDING, message = null, level = 0f) }
        recordJob = viewModelScope.launch {
            val recording = WordRecorder.record { level -> _pronunciation.update { it.copy(level = level) } }
            val state = _pronunciation.value
            if (recording == null) {
                _pronunciation.value = state.copy(
                    phase = if (state.result != null) PronouncePhase.RESULT else PronouncePhase.IDLE,
                    message = "The microphone is busy. Close other apps using it and try again."
                )
                return@launch
            }
            if (!recording.hadSpeech) {
                _pronunciation.value = state.copy(
                    phase = if (state.result != null) PronouncePhase.RESULT else PronouncePhase.IDLE,
                    message = "We could not hear you. Hold the phone closer and try again."
                )
                return@launch
            }
            _pronunciation.value = state.copy(phase = PronouncePhase.ANALYZING, envelope = recording.envelope)
            val level = UserRepository.cefrToProfileLevel(profile?.cefrLevel.orEmpty())
            when (val res = coach.analyzePronunciation(state.word, recording.wav, level)) {
                is com.example.data.TutorResult.Success -> {
                    val result = res.value
                    _pronunciation.update { it.copy(phase = PronouncePhase.RESULT, result = result, message = null, level = 0f) }
                    val seconds = ((System.currentTimeMillis() - startedAt) / 1000).toInt().coerceIn(5, 60)
                    record(seconds, Skill.SPEAKING, result.matchPercent, state.lessonId)
                }
                is com.example.data.TutorResult.Failure -> {
                    _pronunciation.update {
                        it.copy(
                            phase = PronouncePhase.IDLE,
                            result = null,
                            message = res.error.userMessage,
                            level = 0f
                        )
                    }
                }
            }
        }
    }

    // ---- Story ------------------------------------------------------------------------------

    fun checkVocabulary(correct: Boolean) {
        if (!_story.value.finished || vocabularyAnswered) return
        vocabularyAnswered = true
        updateProfile { it.copy(vocabulary = ProgressEngine.blend(it.vocabulary, if (correct) 100 else 0)) }
    }

    fun seekStory(paragraph: Int) {
        val resume = _story.value.playing
        if (resume) pauseStory()
        val index = paragraph.coerceIn(0, _selectedStory.value.paragraphs.lastIndex.coerceAtLeast(0))
        _story.value = StoryState(paragraph = index, progress = offsetOf(index))
        if (resume) playStory()
    }

    fun toggleStory() {
        if (_story.value.playing) pauseStory() else playStory()
    }

    private fun playStory() {
        val p = profile ?: return
        val story = _selectedStory.value
        if (story.paragraphs.isEmpty()) return
        val totalChars = story.paragraphs.sumOf { it.length }.coerceAtLeast(1)
        vocabularyAnswered = false
        val startAt = if (_story.value.finished) 0 else _story.value.paragraph
        _story.value = StoryState(playing = true, paragraph = startAt, progress = offsetOf(startAt))
        storyListenedSeconds = 0f

        storyJob = viewModelScope.launch {
            for (index in startAt until story.paragraphs.size) {
                val text = story.paragraphs[index]
                val base = offsetOf(index)
                val share = text.length.toFloat() / totalChars
                val estimatedSeconds = (share * story.durationSeconds).coerceAtLeast(1f)
                _story.update { it.copy(paragraph = index, progress = base) }

                storyTicker?.cancel()
                storyTicker = launch {
                    var elapsed = 0f
                    while (true) {
                        delay(200L)
                        if (voice.isSpeaking.value) {
                            elapsed += 0.2f
                            storyListenedSeconds += 0.2f
                            val within = (elapsed / estimatedSeconds).coerceAtMost(0.98f)
                            _story.update { it.copy(progress = base + share * within) }
                        }
                    }
                }
                val coach = _selectedCoach.value
                val ok = voice.speakAndAwait(text, coach.geminiVoice, p.slowSpeech, coach.id)
                storyTicker?.cancel()
                if (!ok) {
                    _story.update { it.copy(playing = false) }
                    showToast("Audio is unavailable right now. You can still read the story below.")
                    return@launch
                }
            }
            _story.value = StoryState(playing = false, paragraph = story.paragraphs.lastIndex, progress = 1f, finished = true)
            val lessonId = _catalog.value.level(p.cefrLevel).lessons.firstOrNull { it.mode.name == "LISTEN" }?.id
            record(storyListenedSeconds.toInt().coerceIn(1, story.durationSeconds * 2), lessonId = lessonId)
        }
    }

    private fun offsetOf(paragraph: Int): Float {
        val paragraphs = _selectedStory.value.paragraphs
        val total = paragraphs.sumOf { it.length }.coerceAtLeast(1)
        return paragraphs.take(paragraph).sumOf { it.length }.toFloat() / total
    }

    fun pauseStory() {
        val wasPlaying = _story.value.playing
        storyTicker?.cancel()
        storyJob?.cancel()
        voice.stopSpeaking()
        if (wasPlaying) {
            _story.update { it.copy(playing = false) }
            // Partial listening still counts as practice time, without changing skill scores.
            if (storyListenedSeconds >= 15f) record(storyListenedSeconds.toInt())
            storyListenedSeconds = 0f
        }
    }

    // ---- Live voice (Speak tab, lessons, Job Interview Simulator) ---------------------------

    fun prepareLive(mode: LiveMode) {
        endLive(save = false)
        _liveMode.value = mode
    }

    fun lessonLiveMode(lesson: Lesson): LiveMode =
        LiveMode.Tutor(lesson.prompt.ifBlank { _catalog.value.tutor.defaultPrompt }, lesson.id)

    private val _liveTurnBusy = MutableStateFlow(false)
    val liveTurnBusy: StateFlow<Boolean> = _liveTurnBusy.asStateFlow()

    private val _liveTurnRecording = MutableStateFlow(false)
    val liveTurnRecording: StateFlow<Boolean> = _liveTurnRecording.asStateFlow()

    private var liveTurnCounter = 0

    fun recordAndReplyLiveTurn() {
        if (_liveTurnBusy.value || _liveTurnRecording.value) return
        if (!voice.hasMicPermission()) return
        val p = profile ?: return
        val coach = _selectedCoach.value
        val binding = coach.toVoiceBinding()
        val systemPrompt = buildLiveSystemPrompt(p, coach)
        voice.clearLiveErrorState()
        voice.stopSpeaking()
        _liveTurnRecording.value = true
        viewModelScope.launch {
            if (!aiAvailable || !voice.hasCloudVoiceBroker()) {
                _liveTurnRecording.value = false
                showToast("Sign in to practice live with ${binding.displayName} (${binding.modelVoiceName}).")
                return@launch
            }
            val recording = WordRecorder.record { }
            _liveTurnRecording.value = false
            if (recording == null || !recording.hadSpeech) {
                showToast("Could not hear you. Speak closer to the mic and try again.")
                return@launch
            }
            _liveTurnBusy.value = true
            val result = voice.runLiveVoiceTurn(
                clientUid = uid.ifBlank { "guest" },
                coachId = binding.coachId,
                voiceName = binding.modelVoiceName,
                nickname = p.firstName,
                systemPrompt = systemPrompt,
                wavBytes = recording.wav,
                slow = p.slowSpeech
            )
            _liveTurnBusy.value = false
            if (result != null) {
                liveTurnCounter++
            } else {
                showToast(voice.voiceError.value ?: "Could not reach ${binding.displayName}. Please retry.")
            }
        }
    }

    private fun buildLiveSystemPrompt(p: com.example.data.UserProfile, activeCoach: VoiceCoach): String {
        val catalog = _catalog.value
        return when (val mode = _liveMode.value) {
            is LiveMode.Tutor -> VoiceCoaches.buildSystemPrompt(
                coach = activeCoach,
                nickname = p.firstName,
                age = p.age,
                anchor = p.anchorLanguage,
                goals = p.goals,
                topic = mode.topic,
                context = getApplication(),
                level = UserRepository.cefrToProfileLevel(p.cefrLevel)
            )
            LiveMode.Interview -> {
                val interviewBase = CoachBackend.fill(
                    catalog.prompts["interviewerSystem"].orEmpty(),
                    "level" to p.cefrLevel,
                    "questions" to catalog.roleplay.questions.joinToString(" | ")
                )
                VoiceCoaches.buildIdentityLockedPrompt(
                    binding = activeCoach.toVoiceBinding(),
                    basePrompt = interviewBase,
                    mode = LiveSessionMode.INTERVIEW
                )
            }
        }
    }

    private fun currentLiveSessionMode(): LiveSessionMode =
        if (_liveMode.value is LiveMode.Interview) LiveSessionMode.INTERVIEW else LiveSessionMode.TUTOR

    /** Pre-connects the Gemini Live WebSocket while the user is on the Live screen so Start connects instantly. */
    fun prewarmLive() {
        val p = profile ?: return
        if (!aiAvailable) return
        val activeCoach = _selectedCoach.value
        val binding = activeCoach.toVoiceBinding()
        val system = buildLiveSystemPrompt(p, activeCoach)
        voice.prewarmLiveSession(
            binding = binding,
            mode = currentLiveSessionMode(),
            systemPrompt = system
        )
    }

    fun startLive() {
        val p = profile ?: return
        val activeCoach = _selectedCoach.value
        val binding = activeCoach.toVoiceBinding()
        val catalog = _catalog.value
        liveTurns.clear()
        liveConnectedAt = 0L
        _roleplay.value = RoleplayState()

        val system = buildLiveSystemPrompt(p, activeCoach)
        val onChunk: (String, String) -> Unit = { speaker, text ->
            if (liveConnectedAt == 0L) liveConnectedAt = System.currentTimeMillis()
            val last = liveTurns.lastOrNull()
            if (last != null && last.speaker == speaker) {
                liveTurns[liveTurns.lastIndex] = last.copy(text = last.text + text)
            } else {
                liveTurns.add(TranscriptTurn(speaker, text))
            }
        }

        val openingDirective = when (val mode = _liveMode.value) {
            is LiveMode.Tutor -> VoiceCoaches.buildOpeningDirective(
                activeCoach,
                p.firstName,
                mode.topic
            )
            LiveMode.Interview -> CoachBackend.fill(
                catalog.prompts["interviewerOpening"].orEmpty(),
                "topic" to catalog.roleplay.openingQuestion
            ) + " Remember you are ${binding.displayName} (${binding.tutorId}), an AI interview coach."
        }

        // Strict single-path Gemini Live session locked to the selected TutorVoiceBinding.
        // Never falls back to an external voice broker or swaps to another voice.
        voice.startLiveCall(
            binding = binding,
            mode = currentLiveSessionMode(),
            systemPrompt = system,
            openingDirective = openingDirective,
            onTranscriptChunk = onChunk
        )
    }

    /** Ends the call. With [save] the session is added to the learner's progress. */
    fun endLive(save: Boolean = true) {
        val wasActive = voice.liveState.value != LiveConnectionState.Disconnected
        voice.disconnectLive()
        if (!wasActive || !save) {
            liveTurns.clear()
            return
        }
        val turns = liveTurns.toList()
        liveTurns.clear()
        val learnerWords = turns.filter { it.speaker == "USER" }
            .sumOf { t -> t.text.split(Regex("\\s+")).count { it.isNotBlank() } }
        val seconds = if (liveConnectedAt == 0L) 0 else ((System.currentTimeMillis() - liveConnectedAt) / 1000).toInt()
        if (learnerWords == 0 && seconds < 20) return

        val activeCoach = _selectedCoach.value
        val activeProfile = profile
        val sessionTopic = when (val m = _liveMode.value) {
            is LiveMode.Tutor -> m.topic.ifBlank { "Open Conversation" }
            LiveMode.Interview -> "Job Interview Practice"
        }
        val sessionLanguageMode = activeProfile?.anchorLanguage?.name ?: AnchorLanguage.HINGLISH.name
        val sessionLevel = UserRepository.cefrToProfileLevel(activeProfile?.cefrLevel.orEmpty())

        when (val mode = _liveMode.value) {
            is LiveMode.Tutor -> {
                val baseScore = if (learnerWords > 0) ProgressEngine.liveCallScore(learnerWords) else 0
                record(
                    seconds = seconds,
                    skill = if (learnerWords > 0) Skill.SPEAKING else null,
                    score = if (learnerWords > 0) baseScore else null,
                    lessonId = mode.lessonId.takeIf { learnerWords >= 3 }
                )
                if (cloud && turns.isNotEmpty()) {
                    viewModelScope.launch {
                        val aiScore = (tutorService.evaluateVoiceSession(turns, sessionLevel)
                            as? com.example.data.TutorResult.Success)?.value
                        val session = com.example.data.VoiceSession(
                            userId = uid,
                            tutorVoice = activeCoach.geminiVoice,
                            accentLabel = "EN & Hindi",
                            topic = sessionTopic,
                            languageMode = sessionLanguageMode,
                            durationSeconds = seconds,
                            fluencyScore = aiScore?.fluencyScore ?: baseScore,
                            grammarScore = aiScore?.grammarScore ?: baseScore,
                            pronunciationScore = aiScore?.pronunciationScore ?: baseScore,
                            summaryFeedback = aiScore?.summaryFeedback
                                ?: "Great live session with ${activeCoach.name}. Keep practicing in full sentences!",
                            transcriptLines = com.example.data.VoiceSessionRepository.formatTranscriptLines(turns)
                        )
                        voiceSessionRepository.saveSession(session)
                    }
                }
            }
            LiveMode.Interview -> {
                _roleplay.value = RoleplayState(analyzing = true)
                viewModelScope.launch {
                    when (val res = coach.roleplayFeedbackResult(
                        turns.map { TranscriptTurn(if (it.speaker == "USER") "CANDIDATE" else "INTERVIEWER", it.text) },
                        sessionLevel
                    )) {
                        is com.example.data.TutorResult.Success -> {
                            val feedback = res.value
                            _roleplay.value = RoleplayState(feedback = feedback)
                            val score = (feedback.clarity + feedback.tone) / 2
                            record(seconds, if (score > 0) Skill.SPEAKING else null, score.takeIf { it > 0 })
                            if (cloud && turns.isNotEmpty()) {
                                val session = com.example.data.VoiceSession(
                                    userId = uid,
                                    tutorVoice = activeCoach.geminiVoice,
                                    accentLabel = "EN & Hindi",
                                    topic = sessionTopic,
                                    languageMode = sessionLanguageMode,
                                    durationSeconds = seconds,
                                    fluencyScore = feedback.clarity,
                                    grammarScore = feedback.tone,
                                    pronunciationScore = score,
                                    summaryFeedback = feedback.summary,
                                    transcriptLines = com.example.data.VoiceSessionRepository.formatTranscriptLines(turns)
                                )
                                voiceSessionRepository.saveSession(session)
                            }
                        }
                        is com.example.data.TutorResult.Failure -> {
                            _roleplay.value = RoleplayState(error = res.error.userMessage)
                            if (cloud && turns.isNotEmpty()) {
                                val fallback = ProgressEngine.liveCallScore(learnerWords)
                                voiceSessionRepository.saveSession(
                                    com.example.data.VoiceSession(
                                        userId = uid,
                                        tutorVoice = activeCoach.geminiVoice,
                                        accentLabel = "EN & Hindi",
                                        topic = sessionTopic,
                                        languageMode = sessionLanguageMode,
                                        durationSeconds = seconds,
                                        fluencyScore = fallback,
                                        grammarScore = fallback,
                                        pronunciationScore = fallback,
                                        summaryFeedback = "Saved interview transcript for review.",
                                        transcriptLines = com.example.data.VoiceSessionRepository.formatTranscriptLines(turns)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun dismissRoleplayFeedback() {
        _roleplay.value = RoleplayState()
    }

    // ---- Account ----------------------------------------------------------------------------

    /** Erase only the current journal. Existing account data belongs to the previous app. */
    suspend fun eraseJournal(): Boolean {
        pauseStory()
        endLive(save = false)
        voice.clearProvisionedToken()
        if (!cloud) {
            repository.clearLocal()
            return true
        }
        observeJob?.cancel()
        val deleted = try {
            repository.erase(uid)
            true
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) { false }
        if (!deleted) observeProfile()
        return deleted
    }

    fun stopAudio() {
        stopRecording()
        pauseStory()
        endLive()
    }

    override fun onCleared() {
        voice.release()
        super.onCleared()
    }
}
