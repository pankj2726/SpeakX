package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DsQuestion
import com.example.data.QuizEngine
import com.example.data.SpeakXStore
import com.example.data.TutorError
import com.example.data.TutorModelTier
import com.example.data.TutorResult
import com.example.data.TutorSuggestedActivity
import com.example.data.UserProfile
import com.example.data.UserRepository
import com.example.data.WebAppContent
import com.example.ui.components.Hairline
import com.example.ui.components.MonoLabel
import com.example.ui.components.NoteBox
import com.example.ui.components.OutlineButton
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SxBottomSheet
import com.example.ui.components.SxCard
import com.example.ui.components.SxIcons
import com.example.ui.components.SxSheetHeader
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.Serif
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType
import com.example.viewmodel.SpeakXViewModel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

internal class TutorSession {
    val messages = mutableStateListOf<ChatItem>()
    val input = mutableStateOf("")
    var draft by input
    var activity by mutableStateOf("")
    var selectedModel by mutableStateOf(TutorModelTier.FAST)
    fun clear() { messages.clear(); draft = ""; activity = "" }
}

private fun modelTierDisplayLabel(modelUsed: String, fallbackLabel: String): String = when {
    modelUsed == "gemini-3.8-flash" -> "Flash"
    else -> TutorModelTier.entries.firstOrNull { it.modelName == modelUsed }?.label ?: fallbackLabel
}

internal sealed class ChatItem {
    data class Msg(
        val mine: Boolean,
        val text: String,
        val suggestedActivity: TutorSuggestedActivity? = null,
        val modelLabel: String = ""
    ) : ChatItem()
    data class QuizCard(val question: DsQuestion, var answered: String? = null) : ChatItem()
    data class ShuffleCard(val target: String, val tokens: List<String>, val picked: List<Int> = emptyList(), var done: String? = null) : ChatItem()
    data class WritingCard(val prompt: String, val keyword: String, val example: String, var done: Boolean = false) : ChatItem()
}

/**
 * Tutor Chat screen:
 * - Activities are driven by the tutor (via inline recommendation cards inside tutor bubbles),
 *   never via a learner-side "Choose an activity" modal.
 * - Clean bottom bar with Gemini model tier selector (`Fast` / `Balanced` / `Helium` / `Neon` / `Carbon`)
 *   and zero hardcoded `Hint` / `हिन्दी` buttons.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LineArtTutorChatScreen(
    session: TutorSession,
    vm: SpeakXViewModel,
    p: UserProfile,
    onBack: () -> Unit,
    onPickTutor: () -> Unit = {},
    onOpenHome: () -> Unit = {}
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val store = remember { SpeakXStore(context) }
    val coach by vm.selectedCoach.collectAsStateWithLifecycle()
    val pack by vm.contentPack.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()
    val activeLook = fixedLookForCoach(coach.id)
    val tutorAccent = tutorAccentForCoach(coach.id)
    val reduced = LocalReducedMotion.current
    var showTutorControls by remember { mutableStateOf(false) }
    var speakingChallengePrompt by remember { mutableStateOf<String?>(null) }
    var challengeIdx by remember { mutableIntStateOf(0) }
    var composeFocused by remember { mutableStateOf(false) }

    val items = session.messages
    var draft by remember(session) { session.input }
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf(false) }
    var chatError by remember { mutableStateOf<TutorResult.Failure?>(null) }
    var pendingRetryText by remember { mutableStateOf<String?>(null) }
    var pendingRetryItem by remember { mutableStateOf<ChatItem.Msg?>(null) }
    val playing by vm.voice.isSpeaking.collectAsStateWithLifecycle()
    var playingIdx by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(playing) {
        if (!playing) playingIdx = null
    }

    LaunchedEffect(items.size, pending, chatError) {
        if (items.size > 1 || pending || chatError != null) {
            withFrameNanos { }
            scrollState.scrollTo(scrollState.maxValue)
        }
    }
    DisposableEffect(Unit) { onDispose { vm.voice.stopSpeaking() } }

    fun sendToTutor(clean: String, outgoing: ChatItem.Msg) {
        chatError = null
        pendingRetryText = null
        pendingRetryItem = null
        val turns = items.filterIsInstance<ChatItem.Msg>().takeLast(14).map { it.mine to it.text }
        val chosenTier = session.selectedModel
        val activeChallenge = speakingChallengePrompt
        val lessonTopic = if (activeChallenge != null) {
            "Speaking Challenge Coach. The learner is responding to this prompt: \"$activeChallenge\". " +
                "Reply strictly using this concise Speaking Challenge feedback structure: " +
                "1) Score: X/100, " +
                "2) Fluency & Grammar tip (brief English + short Hindi), " +
                "3) More natural reply (one crisp rewritten sentence), " +
                "4) Next short speaking challenge prompt."
        } else {
            session.activity.ifBlank { "Everyday English practice" }
        }
        pending = true
        scope.launch {
            try {
                when (val result = vm.tutorService.replyWithActivity(
                    turns = turns,
                    level = UserRepository.cefrToProfileLevel(p.cefrLevel),
                    lessonTopic = lessonTopic,
                    anchor = p.anchorLanguage,
                    modelTier = chosenTier
                )) {
                    is TutorResult.Success -> {
                        items.add(
                            ChatItem.Msg(
                                mine = false,
                                text = result.value.text,
                                suggestedActivity = result.value.suggestedActivity,
                                modelLabel = modelTierDisplayLabel(result.value.modelUsed, chosenTier.label)
                            )
                        )
                    }
                    is TutorResult.Failure -> {
                        chatError = result
                        if (result.error.retryable || result.error is TutorError.Billing) {
                            pendingRetryText = clean
                            pendingRetryItem = outgoing
                        } else if (result.error is TutorError.SignedOut) {
                            val idx = items.indexOfLast { it === outgoing }
                            if (idx >= 0) items.removeAt(idx)
                            if (draft.isBlank()) draft = clean
                        }
                    }
                }
            } finally {
                pending = false
            }
        }
    }

    var showEndConfirm by remember { mutableStateOf(false) }
    var showRecap by remember { mutableStateOf(false) }
    var sessionStartMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var activitySeed by remember { mutableIntStateOf(0) }

    val shuffleBank = remember {
        listOf(
            "Could you help me please",
            "I usually walk to work",
            "We met at the station",
            "Please send the draft today",
            "I enjoy reading before sleep"
        )
    }
    val writingBank = remember {
        listOf(
            Triple("Tell me about a hobby using “because”.", "because", "I enjoy running because it clears my mind."),
            Triple("Ask for help politely using “could you”.", "could you", "Could you check this email before lunch?")
        )
    }

    fun launchQuiz() {
        activitySeed++
        val quizId = "quiz-tutor-chat"
        val pool = pack.questions.filter { QuizEngine.isChoiceType(it.type) && it.options.size >= 3 }
        val q = if (pool.isNotEmpty()) {
            QuizEngine.pickForQuiz(
                pool = pool,
                quizId = quizId,
                size = 1,
                seenIds = store.seenQuestionIds(quizId),
                seed = System.nanoTime() + activitySeed
            ).questions.firstOrNull()
        } else null
        if (q != null) {
            store.markQuestionsSeen(quizId, listOf(q.id))
            items.add(ChatItem.QuizCard(q))
        } else {
            scope.launch {
                when (val res = vm.tutorService.generateDailyChallenge(
                    level = UserRepository.cefrToProfileLevel(p.cefrLevel),
                    count = 1
                )) {
                    is TutorResult.Success -> {
                        val aiQ = res.value.firstOrNull()
                        if (aiQ != null) {
                            items.add(
                                ChatItem.QuizCard(
                                    DsQuestion(
                                        id = aiQ.id,
                                        lessonId = "gemini-quiz",
                                        type = "multiple_choice",
                                        prompt = aiQ.prompt,
                                        options = aiQ.options,
                                        correctAnswer = aiQ.options.getOrElse(aiQ.answer) { aiQ.options.first() },
                                        explanationEn = aiQ.whyEn,
                                        explanationHi = aiQ.whyHi
                                    )
                                )
                            )
                        } else {
                            chatError = TutorResult.Failure(TutorError.ModelError)
                        }
                    }
                    is TutorResult.Failure -> {
                        chatError = res
                    }
                }
            }
        }
    }

    fun launchShuffle() {
        activitySeed++
        val target = shuffleBank[activitySeed % shuffleBank.size]
        val shuffled = target.split(" ").shuffled(kotlin.random.Random(System.nanoTime() + activitySeed))
        items.add(ChatItem.ShuffleCard(target, shuffled))
    }

    fun launchWriting() {
        activitySeed++
        val (prompt, kw, ex) = writingBank[activitySeed % writingBank.size]
        items.add(ChatItem.WritingCard(prompt, kw, ex))
    }

    fun launchSuggested(activity: TutorSuggestedActivity) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        when (activity) {
            TutorSuggestedActivity.QUIZ -> launchQuiz()
            TutorSuggestedActivity.SHUFFLE -> launchShuffle()
            TutorSuggestedActivity.WRITING -> launchWriting()
        }
    }

    fun startSpeakingChallenge(advance: Boolean = false) {
        val prompts = WebAppContent.speakingPrompts
        if (prompts.isEmpty()) return
        if (advance) challengeIdx = (challengeIdx + 1) % prompts.size
        val prompt = prompts[challengeIdx % prompts.size]
        speakingChallengePrompt = prompt
        items.add(
            ChatItem.Msg(
                mine = false,
                text = "Speaking Challenge\n\n$prompt\n\nReply here (or switch to Voice) and I will score your clarity, share a quick English + Hindi tip, and suggest a more natural phrasing."
            )
        )
    }

    fun writingReply(input: String): String? {
        val lower = input.lowercase().trim()
        val wIdx = items.indexOfLast { it is ChatItem.WritingCard && !it.done }
        if (wIdx >= 0) {
            val card = items[wIdx] as ChatItem.WritingCard
            if (lower.contains(card.keyword.lowercase()) && input.split(Regex("\\s+")).size >= 4) {
                items[wIdx] = card.copy(done = true)
                return "Great sentence! You used “${card.keyword}” naturally. Try reading it aloud!"
            }
            return "Try a full sentence with “${card.keyword}”. Example: “${card.example}”"
        }
        return null
    }

    LaunchedEffect(session.activity) {
        if (items.isEmpty()) {
            items.add(
                ChatItem.Msg(
                    mine = false,
                    text = "Hi! Tell me about your day or ask any English question. I will suggest a quick practice activity whenever it helps."
                )
            )
        }
        when (session.activity) {
            "Quiz" -> launchQuiz()
            "Shuffle" -> launchShuffle()
            "Writing" -> launchWriting()
        }
        session.activity = ""
    }

    val isDark = Sx.isDark
    val userBubbleShape = RoundedCornerShape(topStart = 24.dp, topEnd = 7.dp, bottomEnd = 24.dp, bottomStart = 24.dp)
    val tutorBubbleShape = RoundedCornerShape(topStart = 7.dp, topEnd = 24.dp, bottomEnd = 24.dp, bottomStart = 24.dp)
    val userBubbleBrush = Brush.verticalGradient(
        listOf(
            if (isDark) tutorAccent.tone.copy(alpha = 0.34f) else tutorAccent.wash.copy(alpha = 0.88f),
            if (isDark) tutorAccent.shade.copy(alpha = 0.28f) else tutorAccent.tone.copy(alpha = 0.32f)
        )
    )
    val userBubbleBorder = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = if (isDark) 0.34f else 0.92f),
            tutorAccent.tone.copy(alpha = if (isDark) 0.50f else 0.58f)
        )
    )
    val tutorBubbleBrush = Brush.verticalGradient(
        listOf(
            if (isDark) Color(0x9E262B2B) else Color(0xC9FFFFFF),
            if (isDark) Color(0x8A1E2223) else Color(0xA8FFFFFF)
        )
    )
    val tutorBubbleBorder = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = if (isDark) 0.22f else 0.95f),
            tutorAccent.tone.copy(alpha = if (isDark) 0.26f else 0.34f)
        )
    )
    val glassPillFill = if (isDark) Color(0x88242929) else Color(0xB8FFFFFF)
    val glassPillBorder = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = if (isDark) 0.24f else 0.94f),
            tutorAccent.tone.copy(alpha = if (isDark) 0.28f else 0.38f)
        )
    )
    val geminiPhase = if (reduced) 0f else {
        rememberInfiniteTransition(label = "GeminiComposerGlow").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
            label = "GeminiPhase"
        ).value
    }
    val glowAngle = geminiPhase * 2f * PI.toFloat()
    val geminiBorderBrush = Brush.linearGradient(
        colors = listOf(
            tutorAccent.tone,
            Color(0xFF7CE7FF).copy(alpha = if (isDark) 0.92f else 0.85f),
            tutorAccent.shade,
            if (isDark) Color.White.copy(alpha = 0.72f) else tutorAccent.tone.copy(alpha = 0.78f),
            tutorAccent.tone
        ),
        start = Offset(
            x = 220f + cos(glowAngle) * 260f,
            y = 30f + sin(glowAngle) * 80f
        ),
        end = Offset(
            x = 220f - cos(glowAngle) * 260f,
            y = 30f - sin(glowAngle) * 80f
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Sx.Paper)
    ) {
        // Smooth full-screen ambient radial aura derived from the selected tutor avatar
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tutorAccent.tone.copy(alpha = if (isDark) 0.30f else 0.34f),
                        tutorAccent.wash.copy(alpha = if (isDark) 0.08f else 0.24f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.50f, h * 0.20f),
                    radius = w * 1.15f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tutorAccent.shade.copy(alpha = if (isDark) 0.26f else 0.18f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.88f, h * 0.62f),
                    radius = w * 0.92f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tutorAccent.tone.copy(alpha = if (isDark) 0.22f else 0.26f),
                        Color(0xFF7CE7FF).copy(alpha = if (isDark) 0.09f else 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.22f, h * 0.94f),
                    radius = w * 1.05f
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {
            TutorSharedHeader(
                tutorName = coach.name,
                isChatActive = true,
                onBack = onBack,
                onPickTutor = onPickTutor,
                onEndSession = { showEndConfirm = true },
                onSelectVoice = onBack,
                chatWash = tutorAccent.wash,
                tutorTone = tutorAccent.tone,
                onSelectChat = { }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 19.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Box(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(146.dp)
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        tutorAccent.tone.copy(alpha = if (isDark) 0.34f else 0.30f),
                                        Color.Transparent
                                    )
                                ),
                                CircleShape
                            )
                    )
                    TutorAvatarView(
                        modifier = Modifier.size(114.dp),
                        label = coach.name,
                        voiceId = coach.id,
                        look = activeLook,
                        speaking = playing,
                        thinking = pending
                    )
                }

                items.forEachIndexed { idx, item ->
                    val isFresh = idx == items.lastIndex && items.size > 1
                    when (item) {
                        is ChatItem.Msg -> {
                            val isUser = item.mine
                            if (isUser) {
                                Box(
                                    modifier = Modifier.fillMaxWidth().then(if (isFresh) Modifier.arrive(0, 11) else Modifier),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .widthIn(max = 280.dp)
                                            .shadow(if (isDark) 0.dp else 4.dp, userBubbleShape, clip = false)
                                            .clip(userBubbleShape)
                                            .background(userBubbleBrush)
                                            .border(1.dp, userBubbleBorder, userBubbleShape)
                                            .padding(horizontal = 17.dp, vertical = 12.dp)
                                    ) {
                                        Text(
                                            item.text,
                                            style = SxType.Body.copy(fontSize = 16.sp, lineHeight = 23.sp),
                                            color = if (isDark) Color(0xFFFFF9EF) else Color(0xFF191815)
                                        )
                                    }
                                }
                            } else {
                                // Glassmorphism assistant turn with inline playback
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(if (isFresh) Modifier.arrive(0, 11) else Modifier)
                                        .padding(vertical = 2.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        TutorAvatarView(
                                            modifier = Modifier.size(28.dp),
                                            label = coach.name,
                                            voiceId = coach.id,
                                            look = activeLook,
                                            speaking = playing && idx == items.lastIndex,
                                            thinking = false,
                                            interactive = false
                                        )
                                        Text(
                                            coach.name,
                                            style = SxType.BodySmall.copy(
                                                fontFamily = Serif,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp
                                            ),
                                            color = Sx.Ink
                                        )
                                        val isThisPlaying = playing && playingIdx == idx
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(if (isThisPlaying) tutorAccent.wash.copy(alpha = 0.85f) else glassPillFill)
                                                .border(1.dp, glassPillBorder, CircleShape)
                                                .clickable(role = Role.Button) {
                                                    if (isThisPlaying) {
                                                        vm.voice.stopSpeaking()
                                                        playingIdx = null
                                                    } else {
                                                        playingIdx = idx
                                                        vm.voice.speak(item.text, coach.geminiVoice, p.slowSpeech, coach.id)
                                                    }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                if (isThisPlaying) SxIcons.Pause else SxIcons.Volume,
                                                if (isThisPlaying) "Stop tutor response" else "Play tutor response",
                                                tint = if (isThisPlaying) tutorAccent.shade else Sx.Ink,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .padding(start = 32.dp, end = 6.dp)
                                            .shadow(if (isDark) 0.dp else 5.dp, tutorBubbleShape, clip = false)
                                            .clip(tutorBubbleShape)
                                            .background(tutorBubbleBrush)
                                            .border(1.dp, tutorBubbleBorder, tutorBubbleShape)
                                            .padding(horizontal = 16.dp, vertical = 13.dp)
                                    ) {
                                        Text(
                                            item.text,
                                            style = SxType.Body.copy(fontSize = 16.sp, lineHeight = 24.sp),
                                            color = Sx.Ink
                                        )
                                    }
                                    if (idx == 0 && items.size == 1) {
                                        FlowRow(
                                            modifier = Modifier.padding(start = 32.dp, top = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            listOf(
                                                "Practice daily conversation",
                                                "Translate a sentence to Hindi",
                                                "Quiz me on grammar",
                                                "Prepare for a job interview"
                                            ).forEach { prompt ->
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(glassPillFill)
                                                        .border(1.dp, glassPillBorder, CircleShape)
                                                        .clickable(enabled = !pending) {
                                                            draft = prompt
                                                        }
                                                        .padding(horizontal = 13.dp, vertical = 8.dp)
                                                ) {
                                                    Text(prompt, style = SxType.BodySmall, color = Sx.Ink)
                                                }
                                            }
                                        }
                                    }
                                    // Tutor-initiated activity suggestion (replaces learner-side activity picker modal)
                                    item.suggestedActivity?.let { suggested ->
                                        Row(
                                            modifier = Modifier
                                                .padding(start = 32.dp)
                                                .widthIn(max = 296.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(tutorBubbleBrush)
                                                .border(1.dp, userBubbleBorder, RoundedCornerShape(16.dp))
                                                .clickable(role = Role.Button) { launchSuggested(suggested) }
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(SxIcons.Tiles, null, tint = tutorAccent.shade, modifier = Modifier.size(18.dp))
                                            Column(Modifier.weight(1f)) {
                                                MonoLabel("TUTOR SUGGESTION", color = tutorAccent.shade)
                                                Text(suggested.label, style = SxType.ButtonSmall, color = Sx.Ink)
                                                Text(suggested.subtitle, style = SxType.BodySmall, color = Sx.Muted)
                                            }
                                            Text("Start ›", style = SxType.ButtonSmall, color = tutorAccent.shade)
                                        }
                                    }
                                }
                            }
                        }

                    is ChatItem.QuizCard -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(2.dp, RoundedCornerShape(20.dp))
                                .clip(RoundedCornerShape(20.dp))
                                .background(Sx.ProtoLav)
                                .border(1.dp, Sx.Line, RoundedCornerShape(20.dp))
                                .padding(17.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Quick quiz", style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold), color = Sx.BlueInk)
                            Text(item.question.prompt, style = SxType.Title.copy(fontFamily = Serif, fontSize = 22.sp), color = Sx.Ink)
                            if (item.answered != null) {
                                val ok = item.answered == item.question.correctAnswer
                                Text(
                                    if (ok) "Correct! ${item.question.explanationEn}" else "Answer: ${item.question.correctAnswer}. ${item.question.explanationEn}",
                                    style = SxType.Body,
                                    color = Sx.InkSoft
                                )
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(Sx.White)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            launchQuiz()
                                        }
                                        .padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Next round →", style = SxType.ButtonSmall, color = Sx.BlueInk)
                                }
                            } else {
                                item.question.options.forEachIndexed { oIdx, opt ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(Sx.White)
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                items[idx] = item.copy(answered = opt)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${'A' + oIdx}", style = SxType.ButtonSmall, color = Sx.BlueInk, modifier = Modifier.width(24.dp))
                                        Text(opt, style = SxType.Body.copy(fontWeight = FontWeight.SemiBold), color = Sx.Ink)
                                    }
                                }
                            }
                        }
                    }

                    is ChatItem.ShuffleCard -> {
                        val built = item.picked.joinToString(" ") { item.tokens[it] }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(2.dp, RoundedCornerShape(20.dp))
                                .clip(RoundedCornerShape(20.dp))
                                .background(Sx.GreenSoft)
                                .border(1.dp, Sx.Line, RoundedCornerShape(20.dp))
                                .padding(17.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Text("Word shuffle", style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold), color = Sx.Ink)
                            Text("Put the words in order.", style = SxType.Title.copy(fontFamily = Serif, fontSize = 22.sp), color = Sx.Ink)
                            if (item.done != null) {
                                Text(item.done!!, style = SxType.Body, color = Sx.InkSoft)
                            } else {
                                Text(
                                    built.ifBlank { "Tap a word to begin" },
                                    style = SxType.Body.copy(fontWeight = FontWeight.Medium),
                                    color = Sx.Ink,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                )
                                Hairline(color = Color(0xFF678879))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    item.tokens.forEachIndexed { tIdx, tok ->
                                        val used = tIdx in item.picked
                                        Box(
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(13.dp))
                                                .background(if (used) Sx.White.copy(alpha = .4f) else Sx.White)
                                                .clickable(enabled = !used) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    items[idx] = item.copy(picked = item.picked + tIdx)
                                                }
                                                .padding(horizontal = 14.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(tok, style = SxType.ButtonSmall, color = Sx.Ink.copy(alpha = if (used) 0.35f else 1f))
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(Sx.VoiceForest)
                                            .clickable {
                                                if (item.picked.isNotEmpty()) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    items[idx] = item.copy(picked = item.picked.dropLast(1))
                                                }
                                            }
                                            .padding(horizontal = 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) { Text("Undo", style = SxType.ButtonSmall, color = Sx.VoiceForestInk) }
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(Sx.VoiceForest)
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                if (built.equals(item.target, ignoreCase = true)) {
                                                    items[idx] = item.copy(done = "Correct! ${item.target}.")
                                                } else {
                                                    vm.showToast("Try starting with “${item.target.split(" ").first()}”.")
                                                    items[idx] = item.copy(picked = emptyList())
                                                }
                                            }
                                            .padding(horizontal = 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) { Text("Check", style = SxType.ButtonSmall, color = Sx.VoiceForestInk) }
                                }
                            }
                        }
                    }

                    is ChatItem.WritingCard -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(2.dp, RoundedCornerShape(20.dp))
                                .clip(RoundedCornerShape(20.dp))
                                .background(Sx.ProtoLav)
                                .border(1.dp, Sx.Line, RoundedCornerShape(20.dp))
                                .padding(17.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Writing task", style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold), color = Sx.BlueInk)
                            Text(item.prompt, style = SxType.Title.copy(fontFamily = Serif, fontSize = 21.sp), color = Sx.Ink)
                            if (item.done) {
                                Text("Task complete!", style = SxType.Body, color = Sx.InkSoft)
                            } else {
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(Sx.White)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            draft = item.example
                                        }
                                        .padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Show example", style = SxType.ButtonSmall, color = Sx.BlueInk)
                                }
                            }
                        }
                    }
                }
            }

            if (pending) {
                TypingDotsIndicator(dotColor = tutorAccent.tone, reduced = reduced)
            }

            if (!vm.cloud) {
                NoteBox("Sign in for AI chat", labelColor = Sx.BlueInk, color = Sx.WellSoft) {
                    Text(
                        "Free-form AI tutor chat requires Google Sign-In. Offline lessons, quizzes, and writing drills stay available.",
                        style = SxType.BodySmall,
                        color = Sx.Muted
                    )
                }
            }

            chatError?.let { failure ->
                val err = failure.error
                val diagHint = failure.diagnostic
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Sx.WellSoft)
                        .border(1.dp, Sx.Red.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                        .testTag("chat_error_card"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(failure.message, style = SxType.BodySmall, color = Sx.Red)
                    if (diagHint.isNotBlank()) {
                        Text(
                            diagHint,
                            style = SxType.MonoBody.copy(fontSize = 11.sp),
                            color = Sx.Muted,
                            modifier = Modifier.testTag("chat_error_diagnostic")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (err is TutorError.Billing && session.selectedModel != TutorModelTier.FAST &&
                            pendingRetryText != null && pendingRetryItem != null
                        ) {
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Sx.Ink)
                                    .clickable(enabled = !pending, role = Role.Button) {
                                        session.selectedModel = TutorModelTier.FAST
                                        val retryText = pendingRetryText ?: return@clickable
                                        val retryItem = pendingRetryItem ?: return@clickable
                                        sendToTutor(retryText, retryItem)
                                    }
                                    .padding(horizontal = 16.dp)
                                    .testTag("chat_try_fast_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Try Fast", style = SxType.ButtonSmall, color = Sx.Paper)
                            }
                        } else if (err.retryable && pendingRetryText != null && pendingRetryItem != null) {
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Sx.Ink)
                                    .clickable(enabled = !pending, role = Role.Button) {
                                        val retryText = pendingRetryText ?: return@clickable
                                        val retryItem = pendingRetryItem ?: return@clickable
                                        sendToTutor(retryText, retryItem)
                                    }
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Retry", style = SxType.ButtonSmall, color = Sx.Paper)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .border(1.dp, Sx.Line, RoundedCornerShape(18.dp))
                                .clickable(role = Role.Button) {
                                    chatError = null
                                    pendingRetryText = null
                                    pendingRetryItem = null
                                }
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Dismiss", style = SxType.ButtonSmall, color = Sx.Ink)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        // Gemini Assistant wake-up-like frosted glass bottom composer bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 15.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            speakingChallengePrompt?.let {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(glassPillFill)
                        .border(1.dp, userBubbleBorder, CircleShape)
                        .padding(start = 14.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Speaking Challenge active",
                        style = SxType.ButtonSmall.copy(fontSize = 12.sp),
                        color = if (isDark) tutorAccent.tone else tutorAccent.shade,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "Next",
                        style = SxType.ButtonSmall.copy(fontSize = 12.sp),
                        color = Sx.Ink,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(role = Role.Button) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                startSpeakingChallenge(advance = true)
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                    Icon(
                        SxIcons.Close,
                        "Exit speaking challenge",
                        tint = Sx.Muted,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button) { speakingChallengePrompt = null }
                            .padding(6.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 62.dp)
                    .shadow(if (composeFocused) 12.dp else 6.dp, RoundedCornerShape(32.dp), ambientColor = tutorAccent.tone, spotColor = tutorAccent.shade)
                    .clip(RoundedCornerShape(32.dp))
                    .background(geminiBorderBrush)
                    .padding(if (composeFocused) 2.2.dp else 1.5.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .clip(RoundedCornerShape(30.5.dp))
                        .background(if (isDark) Color(0xD61B1F1F) else Color(0xDBFFFFFF))
                        .padding(horizontal = 7.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        SxIcons.Sliders,
                        "Tutor controls, model ${session.selectedModel.label}",
                        tint = if (speakingChallengePrompt != null || showTutorControls) tutorAccent.shade else Sx.Ink,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (speakingChallengePrompt != null || showTutorControls) {
                                    tutorAccent.wash.copy(alpha = if (isDark) 0.24f else 0.72f)
                                } else {
                                    Color.Transparent
                                }
                            )
                            .clickable(role = Role.Button) { showTutorControls = true }
                            .padding(12.dp)
                    )
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (draft.isEmpty()) {
                            Text(
                                when {
                                    pending -> "Thinking…"
                                    speakingChallengePrompt != null -> "Answer the challenge…"
                                    else -> "Ask ${coach.name}…"
                                },
                                style = SxType.Body.copy(fontSize = 16.sp),
                                color = Sx.Muted
                            )
                        }
                        BasicTextField(
                            value = draft,
                            onValueChange = { draft = it.take(600) },
                            textStyle = SxType.Body.copy(fontSize = 16.sp, color = Sx.Ink),
                            cursorBrush = SolidColor(tutorAccent.shade),
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { composeFocused = it.isFocused }
                                .padding(vertical = 8.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color(0x66363C3C) else tutorAccent.wash.copy(alpha = 0.65f))
                            .border(1.dp, glassPillBorder, CircleShape)
                            .clickable(role = Role.Button, onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(SxIcons.Wave, "Switch to live voice", tint = Sx.Ink, modifier = Modifier.size(19.dp))
                    }
                    val canSend = draft.isNotBlank() && !pending
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (canSend) {
                                    Brush.linearGradient(listOf(tutorAccent.tone, tutorAccent.shade))
                                } else {
                                    Brush.linearGradient(listOf(Sx.Control.copy(alpha = 0.55f), Sx.Control.copy(alpha = 0.55f)))
                                }
                            )
                            .testTag("chat_send_button")
                            .clickable(enabled = canSend, role = Role.Button) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val clean = draft.trim()
                                if (clean.isNotEmpty()) {
                                    draft = ""
                                    val outgoing = ChatItem.Msg(true, clean)
                                    items.add(outgoing)
                                    val local = writingReply(clean)
                                    if (local != null) {
                                        chatError = null
                                        items.add(ChatItem.Msg(false, local))
                                    } else if (!vm.cloud) {
                                        items.removeAt(items.lastIndex)
                                        draft = clean
                                        chatError = TutorResult.Failure(TutorError.SignedOut)
                                    } else {
                                        sendToTutor(clean, outgoing)
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            SxIcons.SendUp,
                            "Send message",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
    }

    if (showTutorControls) {
        SxBottomSheet(onDismissRequest = { showTutorControls = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 21.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SxSheetHeader("Tutor controls", onClose = { showTutorControls = false })

                // Speaking Challenge (shifted from Practice into Tutor Chat Sliders)
                SxCard(
                    modifier = Modifier.fillMaxWidth(),
                    color = if (isDark) Sx.LiveSurface else tutorAccent.wash.copy(alpha = 0.55f),
                    borderColor = tutorAccent.tone.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MonoLabel("SPEAKING CHALLENGE", color = if (isDark) tutorAccent.tone else tutorAccent.shade)
                        val previewPrompt = speakingChallengePrompt ?: WebAppContent.speakingPrompts.getOrElse(challengeIdx % WebAppContent.speakingPrompts.size) {
                            "Describe your morning routine in 3–4 calm sentences."
                        }
                        Text(previewPrompt, style = SxType.Body.copy(fontFamily = Serif, fontSize = 18.sp, lineHeight = 24.sp), color = Sx.Ink)
                        Text(
                            "${coach.name} scores your reply out of 100, adds a fluency tip, and rewrites it naturally.",
                            style = SxType.BodySmall,
                            color = Sx.Muted
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.weight(1f)) {
                                PrimaryButton(
                                    text = if (speakingChallengePrompt == null) "Start challenge" else "New prompt",
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        startSpeakingChallenge(advance = speakingChallengePrompt != null)
                                        showTutorControls = false
                                    }
                                )
                            }
                            if (speakingChallengePrompt != null) {
                                OutlineButton(
                                    text = "Exit",
                                    onClick = {
                                        speakingChallengePrompt = null
                                        showTutorControls = false
                                    },
                                    borderColor = Sx.Line
                                )
                            }
                        }
                    }
                }

                // Gemini Model Tier selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MonoLabel("GEMINI MODEL", color = Sx.Muted)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TutorModelTier.entries.forEach { tier ->
                            val active = session.selectedModel == tier
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .clip(CircleShape)
                                    .background(if (active) Sx.VoiceModeActive else Sx.Well)
                                    .border(1.dp, if (active) Color.Transparent else Sx.Line, CircleShape)
                                    .clickable(role = Role.RadioButton) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        session.selectedModel = tier
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    tier.label,
                                    style = SxType.ButtonSmall.copy(fontSize = 13.sp),
                                    color = if (active) Sx.VoiceModeActiveInk else Sx.Ink
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }

    if (showEndConfirm) {
        EndSessionConfirmSheet(
            onConfirmEnd = {
                val turns = items.count { it is ChatItem.Msg && it.mine }
                val drills = items.count {
                    (it is ChatItem.QuizCard && it.answered != null) ||
                        (it is ChatItem.ShuffleCard && it.done != null) ||
                        (it is ChatItem.WritingCard && it.done)
                }
                if (turns > 0 || drills > 0) {
                    showRecap = true
                } else {
                    session.clear()
                    onBack()
                }
            },
            onDismiss = { showEndConfirm = false }
        )
    }
    if (showRecap) {
        val turns = items.count { it is ChatItem.Msg && it.mine }
        val drills = items.count {
            (it is ChatItem.QuizCard && it.answered != null) ||
                (it is ChatItem.ShuffleCard && it.done != null) ||
                (it is ChatItem.WritingCard && it.done)
        }
        SessionRecapSheet(
            tutorName = coach.name,
            durationSec = ((System.currentTimeMillis() - sessionStartMs) / 1000L).toInt().coerceAtLeast(1),
            turnCount = turns,
            exercisesDone = drills,
            onPracticeAgain = {
                showRecap = false
                sessionStartMs = System.currentTimeMillis()
                session.clear()
            },
            onDone = {
                showRecap = false
                session.clear()
                onBack()
            }
        )
    }
}

/** Prototype-04 3-dot hopping typing indicator shown while waiting for a tutor reply. */
@Composable
private fun TypingDotsIndicator(dotColor: Color, reduced: Boolean) {
    val phase = if (reduced) 0f else {
        rememberInfiniteTransition(label = "TypingDots").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(520, easing = LinearEasing), RepeatMode.Restart),
            label = "TypingPhase"
        ).value
    }
    Row(
        modifier = Modifier
            .padding(start = 32.dp, top = 2.dp, bottom = 4.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (Sx.isDark) Sx.LiveSurface else Sx.Soft)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0..2) {
            val t = ((phase - i * 0.22f) + 1f) % 1f
            val lift = if (reduced) 0f else max(0f, sin(t * PI.toFloat() * 2f)) * 5.5f
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .graphicsLayer { translationY = -lift.dp.toPx() }
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
    }
}
