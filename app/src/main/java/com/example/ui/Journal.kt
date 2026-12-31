package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.*

enum class Page {
    LANGUAGE, GENDER, GOALS, TUTOR_SELECT, AVATAR_SELECT, EDIT_PROFILE, READY,
    HOME, LEARN, LIVE, WORD, PRACTICE, STORIES_FEED, STORY, LIBRARY, INTERVIEW,
    PROGRESS, PROFILE, GRAMMAR_GUIDE, VOCABULARY, TRANSLATE_STUDIO, LISTENING_STUDIO,
    AI_CHAT, READING_MODE, TUTOR_COACH, LEARNING_PREFS, ABOUT_SPEAKX, SAVED_COLLECTION, AI_TOOLS, KNOWLEDGE_HUB
}

@Composable
fun Journal(vm: SpeakXViewModel, p: UserProfile, logout: () -> Unit) {
    val catalog by vm.catalog.collectAsStateWithLifecycle()
    val dailyTasks by vm.dailyTasks.collectAsStateWithLifecycle()
    val selectedStory by vm.selectedStory.collectAsStateWithLifecycle()
    var path by rememberSaveable {
        mutableStateOf(listOf(if (p.onboardingCompleted) Page.HOME else Page.LANGUAGE))
    }
    var editDraft by remember { mutableStateOf<EditProfileDraft?>(null) }
    var editDraftTint by remember { mutableStateOf<Int?>(null) }
    var activeJournalStory by remember { mutableStateOf(JournalStories.all.first()) }
    val tutorSession = remember(vm) { TutorSession() }
    val here = path.last()
    val tab = when (here) {
        Page.HOME -> SxTab.HOME
        Page.LEARN -> SxTab.LEARN
        Page.PRACTICE -> SxTab.PRACTICE
        Page.PROFILE -> SxTab.PROFILE
        else -> null
    }
    fun back() {
        when (here) {
            Page.LANGUAGE -> { logout(); return }
            Page.LIVE -> { vm.endLive(); tutorSession.clear() }
            Page.STORY -> { vm.pauseStory(); vm.clearLookup() }
            Page.WORD -> { vm.stopRecording(); vm.voice.stopSpeaking() }
            else -> Unit
        }
        if (path.size > 1) path = path.dropLast(1)
    }
    fun go(page: Page, lesson: Lesson? = null) {
        if (here == Page.LIVE && page != Page.LIVE) {
            if (page == Page.AI_CHAT) vm.recentVoiceTurns().forEach { (mine, text) ->
                tutorSession.messages.add(ChatItem.Msg(mine, text))
            }
            vm.endLive()
        }
        when (page) {
            Page.LIVE -> vm.prepareLive(when {
                here == Page.INTERVIEW -> LiveMode.Interview
                lesson != null -> vm.lessonLiveMode(lesson)
                else -> LiveMode.Tutor(catalog.tutor.defaultPrompt)
            })
            Page.WORD -> vm.openWord(lesson?.word, lesson?.id)
            Page.PRACTICE -> vm.loadChallenge(lessonId = lesson?.id)
            Page.STORY -> if (lesson != null) vm.openStory(catalog.story)
            Page.EDIT_PROFILE -> if (editDraft == null) editDraft = EditProfileDraft.fromProfile(p)
            else -> Unit
        }
        path = path + page
    }
    fun lesson(item: Lesson) {
        val target = when (item.mode) {
            LessonMode.SPEAK -> Page.LIVE
            LessonMode.LISTEN -> Page.STORIES_FEED
            LessonMode.PRACTICE -> Page.PRACTICE
            LessonMode.PRONOUNCE -> Page.WORD
        }
        go(target, item)
    }
    val open: (Page) -> Unit = { go(it) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val osReducedMotionState = remember { mutableStateOf(false) }
    DisposableEffect(ctx) {
        val resolver = ctx.contentResolver
        val uri = android.provider.Settings.Global.getUriFor(android.provider.Settings.Global.ANIMATOR_DURATION_SCALE)
        fun readScale(): Boolean = runCatching {
            android.provider.Settings.Global.getFloat(
                resolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
        osReducedMotionState.value = readScale()
        val observer = object : android.database.ContentObserver(android.os.Handler(android.os.Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { osReducedMotionState.value = readScale() }
        }
        runCatching { resolver.registerContentObserver(uri, false, observer) }
        onDispose { runCatching { resolver.unregisterContentObserver(observer) } }
    }
    val osReducedMotion = osReducedMotionState.value
    BackHandler(here != Page.HOME) { back() }
    SpeakXTheme(reducedMotion = p.reducedMotion || osReducedMotion) {
        val background = when (here) {
            Page.LANGUAGE -> SetupScene.LANGUAGE.paper
            Page.GENDER -> SetupScene.ABOUT.paper
            Page.GOALS -> SetupScene.GOALS.paper
            Page.TUTOR_SELECT -> if (p.onboardingCompleted) Sx.Paper else SetupScene.TUTOR.paper
            Page.READY -> SetupScene.READY.paper
            Page.LIVE -> Sx.Paper
            Page.STORY, Page.STORIES_FEED, Page.LIBRARY -> Sx.Paper
            else -> Sx.Paper
        }
        val reduced = LocalReducedMotion.current
        val animatedBackground by animateColorAsState(
            targetValue = background,
            animationSpec = if (reduced) tween(0) else tween(380, easing = EaseOutStrong),
            label = "PageBackground"
        )
        Box(Modifier.fillMaxSize().background(animatedBackground), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 560.dp).fillMaxSize().statusBarsPadding()
                .then(if (tab == null) Modifier.navigationBarsPadding() else Modifier)) {
                val mainTabs = remember { setOf(Page.HOME, Page.LEARN, Page.PRACTICE, Page.PROFILE) }
                val setupOrder = remember {
                    listOf(Page.LANGUAGE, Page.GENDER, Page.GOALS, Page.TUTOR_SELECT, Page.READY)
                }
                AnimatedContent(
                    targetState = here,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    transitionSpec = {
                        if (reduced) {
                            fadeIn(tween(120)) togetherWith fadeOut(tween(90))
                        } else if (initialState in mainTabs && targetState in mainTabs) {
                            fadeIn(tween(160, easing = EaseOutStrong)) togetherWith
                                fadeOut(tween(120, easing = EaseOutStrong))
                        } else {
                            val fromIdx = setupOrder.indexOf(initialState)
                            val toIdx = setupOrder.indexOf(targetState)
                            val forward = when {
                                fromIdx >= 0 && toIdx >= 0 -> toIdx >= fromIdx
                                else -> targetState.ordinal >= initialState.ordinal
                            }
                            val dir = if (forward) 1 else -1
                            (fadeIn(tween(260, easing = EaseOutStrong)) +
                                slideInHorizontally(tween(300, easing = EaseOutStrong)) { w -> (dir * w * 0.14f).toInt() } +
                                scaleIn(tween(280, easing = EaseOutStrong), initialScale = 0.975f)) togetherWith
                                (fadeOut(tween(170, easing = EaseOutStrong)) +
                                    slideOutHorizontally(tween(200, easing = EaseOutStrong)) { w -> (-dir * w * 0.08f).toInt() })
                        }
                    },
                    label = "JournalPageTransition"
                ) { activePage ->
                    Box(Modifier.fillMaxSize().testTag(activePage.name)) {
                        when (activePage) {
                            Page.LANGUAGE -> Language(p.anchorLanguage, vm::setAnchorLanguage, ::back) { go(Page.GENDER) }
                            Page.GENDER -> AboutYouSetup(
                                nickname = p.nickname,
                                age = p.age,
                                gender = p.gender,
                                avatarId = p.avatarId,
                                selectedVoiceId = vm.selectedCoach.collectAsStateWithLifecycle().value.id,
                                onNicknameChange = vm::setNickname,
                                onAgeChange = vm::setAge,
                                onGenderChange = vm::setGender,
                                onSelectAvatar = vm::setAvatar,
                                onSelectVoice = vm::selectVoiceCoach,
                                onPreviewVoice = { opt ->
                                    vm.voice.speak(
                                        com.example.data.VoiceCoaches.previewLine(opt),
                                        opt.geminiVoice,
                                        p.slowSpeech,
                                        opt.id
                                    )
                                },
                                back = ::back
                            ) { go(Page.GOALS) }
                            Page.GOALS -> Goals(p.goals, vm::setGoals, ::back) { go(Page.TUTOR_SELECT) }
                            Page.TUTOR_SELECT -> TutorSelectionScreen(vm, p, ::back) {
                                if (p.onboardingCompleted) back() else go(Page.READY)
                            }
                            Page.AVATAR_SELECT -> {
                                val fromEdit = editDraft != null && path.size >= 2 && path[path.lastIndex - 1] == Page.EDIT_PROFILE
                                AvatarSelectionScreen(
                                    vm = vm,
                                    p = p,
                                    onBack = ::back,
                                    selectedTint = if (fromEdit) editDraftTint else null,
                                    selectedAvatarId = if (fromEdit) editDraft!!.avatarId else p.avatarId,
                                    onSelectAvatar = if (fromEdit) {
                                        { id, tint ->
                                            editDraft = editDraft?.copy(avatarId = id)
                                            editDraftTint = tint
                                        }
                                    } else null
                                )
                            }
                            Page.EDIT_PROFILE -> {
                                val activeDraft = editDraft ?: EditProfileDraft.fromProfile(p).also { editDraft = it }
                                val avatarTint by vm.avatarTintIndex.collectAsStateWithLifecycle()
                                EditProfileScreen(
                                    profile = p,
                                    draft = activeDraft,
                                    avatarTintIndex = editDraftTint ?: avatarTint,
                                    tintChanged = editDraftTint != null && editDraftTint != avatarTint,
                                    onDraftChange = { editDraft = it },
                                    onOpenAvatarSelect = { go(Page.AVATAR_SELECT) },
                                    onSave = { saved ->
                                        vm.saveProfileEdits(
                                            name = saved.name,
                                            age = saved.ageText.toIntOrNull() ?: 0,
                                            gender = saved.gender,
                                            cefrLevel = saved.cefrLevel,
                                            anchorLanguage = saved.anchorLanguage,
                                            dailyMinutes = saved.dailyMinutes,
                                            goals = saved.goals,
                                            avatarId = saved.avatarId
                                        )
                                        editDraftTint?.let { vm.setAvatarSelection(saved.avatarId, it) }
                                        editDraft = null
                                        editDraftTint = null
                                        vm.showToast("Profile updated.")
                                        back()
                                    },
                                    onCancel = {
                                        editDraft = null
                                        editDraftTint = null
                                        back()
                                    }
                                )
                            }
                            Page.READY -> Ready(p, vm.selectedCoach.collectAsStateWithLifecycle().value) { vm.finishOnboarding(); path = listOf(Page.HOME) }
                            Page.HOME -> HomeBlogFeed(
                                vm = vm,
                                p = p,
                                openProfile = { go(Page.PROFILE) },
                                openLearn = { go(Page.LEARN) },
                                openSavedLibrary = { go(Page.SAVED_COLLECTION) },
                                openStoryReader = { jStory ->
                                    activeJournalStory = jStory
                                    go(Page.READING_MODE)
                                }
                            )
                            Page.LEARN -> ChapterCourses(vm, p, catalog, open, ::back)
                            Page.PRACTICE -> Challenge(vm, p, open)
                            Page.LIVE -> Live(vm, catalog, open, { tutorSession.activity = it; go(Page.AI_CHAT) }, ::back)
                            Page.WORD -> Pronounce(vm, p, ::back)
                            Page.STORIES_FEED -> StoriesFeed(
                                vm = vm,
                                back = ::back,
                                openStory = { story -> vm.openStory(story); go(Page.STORY) },
                                openLibrary = { go(Page.LIBRARY) }
                            )
                            Page.STORY -> BookReaderScreen(
                                vm = vm,
                                book = selectedStory,
                                back = ::back,
                                userProfile = p,
                                onOpenCoach = { s ->
                                    activeJournalStory = s
                                    go(Page.TUTOR_COACH)
                                }
                            )
                            Page.LIBRARY -> SavedLibrary(vm, ::back) { go(Page.STORIES_FEED) }
                            Page.INTERVIEW -> Interview(vm, catalog.roleplay, ::back) { go(Page.LIVE) }
                            Page.PROGRESS -> Progress(p, open, ::back)
                            Page.PROFILE -> Profile(vm, p, open, logout)
                            Page.GRAMMAR_GUIDE -> GrammarGuideScreen(vm, p, ::back)
                            Page.VOCABULARY -> VocabularyBuilderScreen(vm, p, open, ::back)
                            Page.TRANSLATE_STUDIO -> TranslateStudioScreen(vm, p, ::back)
                            Page.LISTENING_STUDIO -> ListeningStudioScreen(vm, p, ::back)
                            Page.AI_CHAT -> LineArtTutorChatScreen(
                                session = tutorSession,
                                vm = vm,
                                p = p,
                                onBack = ::back,
                                onPickTutor = { go(Page.TUTOR_SELECT) },
                                onOpenHome = { path = listOf(Page.HOME) }
                            )
                            Page.READING_MODE -> ReadingModeScreen(
                                vm = vm,
                                p = p,
                                story = activeJournalStory,
                                onBack = ::back,
                                onOpenNextStory = { next -> activeJournalStory = next },
                                onOpenCoach = { s ->
                                    activeJournalStory = s
                                    go(Page.TUTOR_COACH)
                                }
                            )
                            Page.TUTOR_COACH -> TutorCoachActivitiesScreen(
                                vm = vm,
                                story = activeJournalStory,
                                onOpenTutorPicker = { go(Page.TUTOR_SELECT) },
                                onBackToStory = { back() },
                                onBack = ::back
                            )
                            Page.LEARNING_PREFS -> LearningPreferencesScreen(vm = vm, p = p, onBack = ::back)
                            Page.ABOUT_SPEAKX -> AboutSpeakXScreen(onBack = ::back)
                            Page.SAVED_COLLECTION -> JournalSavedCollectionScreen(
                                vm = vm,
                                onOpenStory = { s ->
                                    activeJournalStory = s
                                    go(Page.READING_MODE)
                                },
                                onBrowseStories = { path = listOf(Page.HOME) },
                                onBack = ::back
                            )
                            Page.AI_TOOLS -> AiToolsStudioScreen(vm = vm, p = p, back = ::back)
                            Page.KNOWLEDGE_HUB -> KnowledgeHubScreen(vm = vm, p = p, onBack = ::back)
                        }
                    }
                }
                if (tab != null) SxBottomBar(tab, { selected ->
                    if (selected != tab) {
                        if (selected == SxTab.SPEAK) go(Page.LIVE)
                        else {
                            path = listOf(Page.HOME)
                            if (selected != SxTab.HOME) go(Page.valueOf(selected.name))
                        }
                    }
                })
            }
            val toastMsg by vm.toast.collectAsStateWithLifecycle()
            SxPillToast(
                message = toastMsg,
                onDismiss = vm::clearToast,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp, vertical = if (tab != null) 88.dp else 44.dp)
            )
        }
    }
}

@Composable
fun Sheet(
    header: @Composable () -> Unit = {},
    footer: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        header()
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val available = maxHeight
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .heightIn(min = available).padding(horizontal = 20.dp), content = content)
        }
        footer()
    }
}

@Composable fun Gap(h: Int = 12) = Spacer(Modifier.height(h.dp))
@Composable fun Gutter(w: Int = 10) = Spacer(Modifier.width(w.dp))
@Composable fun ColumnScope.Spring() = Spacer(Modifier.weight(1f))

@Composable
fun Actions(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally, content = content)
}

@Composable
fun Top(back: () -> Unit, text: String, chip: Boolean = false) {
    SxTopBar(back) {
        if (chip) Chip(text, background = Sx.Well, foreground = Sx.Ink)
        else Text(text, style = SxType.TopBar)
    }
}

@Composable
fun DetailLink(title: String, onClick: () -> Unit) {
    Text(title, style = SxType.Body.copy(fontFamily = Serif, fontStyle = FontStyle.Italic),
        color = Sx.BlueInk, modifier = Modifier.clickable(onClick = onClick).padding(vertical = 8.dp))
}

@Composable
fun Cover(res: Int, ratio: Float) {
    Image(painterResource(res), null, Modifier.fillMaxWidth().aspectRatio(ratio)
        .clip(RoundedCornerShape(13.dp)).border(1.dp, Sx.Line, RoundedCornerShape(13.dp)))
}

@Composable
fun Hint(en: String, hi: String, language: AnchorLanguage) {
    Text(markup(en), style = SxType.Body)
    if (language != AnchorLanguage.ENGLISH && hi.isNotBlank()) {
        Gap(6)
        Text(hi, style = SxType.Hindi, color = Sx.Muted)
    }
}
