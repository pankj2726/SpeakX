package com.example.ui

import androidx.compose.foundation.Image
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DsQuestion
import com.example.data.QuizEngine
import com.example.data.SpeakXStore
import com.example.data.UserProfile
import com.example.data.WebAppContent
import com.example.ui.components.Hairline
import com.example.ui.components.NoteBox
import com.example.ui.components.SxIcons
import com.example.ui.components.liveStageColor
import com.example.ui.components.tutorExpressionRes
import com.example.ui.theme.Serif
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType
import com.example.viewmodel.SpeakXViewModel

internal class TutorSession {
    val messages = mutableStateListOf<ChatItem>()
    val input = mutableStateOf("")
    var draft by input
    var activity by mutableStateOf("")
    fun clear() { messages.clear(); draft = ""; activity = "" }
}
internal sealed class ChatItem {
    data class Msg(val mine: Boolean, val text: String) : ChatItem()
    data class QuizCard(val question: DsQuestion, var answered: String? = null) : ChatItem()
    data class ShuffleCard(val target: String, val tokens: List<String>, val picked: List<Int> = emptyList(), var done: String? = null) : ChatItem()
    data class WritingCard(val prompt: String, val keyword: String, val example: String, var done: Boolean = false) : ChatItem()
}

/**
 * Pixel-exact `chatPage()` from `SpeakX-Line-Art (1).html`:
 * - Shared `.tbar` + `.modes` segmented control (`Voice` | `Chat`)
 * - Native animated tutor orb
 * - Crisp chat bubbles + inline `.choicesV` activity chips (`Quick quiz` / `Word shuffle` / `Writing task`)
 * - Interactive QuestionBank `.cardV` cards (never repeating old questions!)
 * - `.chatTools`: `#FFE7AE` `Activities` pill + `Hint` + `हिन्दी`
 * - `.composeX` pill input bar with `#203C34` circular up-arrow send button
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
    val store = remember { SpeakXStore(context) }
    val coach by vm.selectedCoach.collectAsStateWithLifecycle()
    val pack by vm.contentPack.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()

    val items = session.messages
    var draft by remember(session) { session.input }
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf(false) }
    val playing by vm.voice.isSpeaking.collectAsStateWithLifecycle()
    LaunchedEffect(items.size, pending) {
        withFrameNanos { }
        scrollState.scrollTo(scrollState.maxValue)
    }
    DisposableEffect(Unit) { onDispose { vm.voice.stopSpeaking() } }
    var showHindiHint by remember { mutableStateOf(false) }
    var showActivities by remember { mutableStateOf(false) }
    var showEndConfirm by remember { mutableStateOf(false) }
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
            val fallback = DsQuestion(
                id = "chat-fb-$activitySeed",
                lessonId = "c3-l1",
                type = "multiple_choice",
                prompt = "She ___ English every morning.",
                options = listOf("study", "studies", "studying"),
                correctAnswer = "studies",
                explanationEn = "With “she”, use “studies” in the simple present.",
                explanationHi = "वह हर सुबह अंग्रेज़ी पढ़ती है।"
            )
            items.add(ChatItem.QuizCard(fallback))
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

    fun writingReply(input: String): String? {
        val lower = input.lowercase().trim()
        // Check active writing task first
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
        if (items.isEmpty()) items.add(ChatItem.Msg(false, "What would you like to practise today?"))
        when(session.activity) {
            "Quiz" -> launchQuiz()
            "Shuffle" -> launchShuffle()
            "Writing" -> launchWriting()
        }
        session.activity = ""
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Sx.Paper)
            .imePadding()
    ) {
        TutorSharedHeader(
            tutorName = coach.name,
            isChatActive = true,
            onBack = onBack,
            onPickTutor = onPickTutor,
            onEndSession = { showEndConfirm = true },
            onSelectVoice = onBack,
            onSelectChat = { }
        )

        // Exact `.chatLog` scrollable area
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 19.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            TutorOrb(Modifier.align(Alignment.CenterHorizontally).size(114.dp),
                coach.name, voiceId = coach.id, speaking = playing, thinking = pending)
            items.forEachIndexed { idx, item ->
                when (item) {
                    is ChatItem.Msg -> {
                        val isUser = item.mine
                        val bubbleShape = if (isUser) {
                            RoundedCornerShape(topStart = 19.dp, topEnd = 19.dp, bottomStart = 19.dp, bottomEnd = 4.dp)
                        } else {
                            RoundedCornerShape(topStart = 19.dp, topEnd = 19.dp, bottomStart = 4.dp, bottomEnd = 19.dp)
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .widthIn(max = 296.dp)
                                    .clip(bubbleShape)
                                    .background(if (isUser) Sx.GreenSoft else Sx.White)
                                    .border(1.dp, if (isUser) Sx.ProtoBubbleMineLine else Sx.Line, bubbleShape)
                                    .padding(horizontal = 16.dp, vertical = 13.dp)
                            ) {
                                Text(
                                    item.text,
                                    style = SxType.Body.copy(fontSize = 15.sp, lineHeight = 22.sp),
                                    color = Sx.Ink
                                )
                            }
                            if (!isUser) {
                                Row(
                                    modifier = Modifier
                                        .clickable { vm.voice.speak(item.text, coach.geminiVoice, p.slowSpeech, coach.id) }
                                        .padding(horizontal = 4.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(SxIcons.Volume, "Listen", tint = Sx.BlueInk, modifier = Modifier.size(16.dp))
                                    Text("Listen", style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold), color = Sx.BlueInk)
                                }
                            }
                        }
                    }

                    is ChatItem.QuizCard -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(Sx.ChatActivityLavender)
                                .padding(17.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Quick quiz · ${item.question.id}", style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold), color = Sx.ChatActivityPurpleInk)
                            Text(item.question.prompt, style = SxType.Title.copy(fontFamily = Serif, fontSize = 22.sp), color = Color(0xFF201F24))
                            if (item.answered != null) {
                                val ok = item.answered == item.question.correctAnswer
                                Text(
                                    if (ok) "Correct! ${item.question.explanationEn}" else "Answer: ${item.question.correctAnswer}. ${item.question.explanationEn}",
                                    style = SxType.Body,
                                    color = Color(0xFF283B33)
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(Color.White)
                                        .clickable { launchQuiz() }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Text("Next round →", style = SxType.ButtonSmall, color = Sx.ChatActivityPurpleInk)
                                }
                            } else {
                                item.question.options.forEachIndexed { oIdx, opt ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(Color.White)
                                            .clickable {
                                                items[idx] = item.copy(answered = opt)
                                            }
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${'A' + oIdx}", style = SxType.ButtonSmall, color = Sx.ChatActivityPurpleInk, modifier = Modifier.width(24.dp))
                                        Text(opt, style = SxType.Body.copy(fontWeight = FontWeight.SemiBold), color = Color(0xFF201F24))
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
                                .clip(RoundedCornerShape(20.dp))
                                .background(Sx.ChatActivityGreen)
                                .padding(17.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Text("Word shuffle", style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold), color = Color(0xFF21463D))
                            Text("Put the words in order.", style = SxType.Title.copy(fontFamily = Serif, fontSize = 22.sp), color = Color(0xFF201F24))
                            if (item.done != null) {
                                Text(item.done!!, style = SxType.Body, color = Color(0xFF283B33))
                            } else {
                                Text(
                                    built.ifBlank { "Tap a word to begin" },
                                    style = SxType.Body.copy(fontWeight = FontWeight.Medium),
                                    color = Color(0xFF201F24),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                )
                                Hairline(color = Color(0xFF678879))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    item.tokens.forEachIndexed { tIdx, tok ->
                                        val used = tIdx in item.picked
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(13.dp))
                                                .background(if (used) Color(0x66FFFFFF) else Color.White)
                                                .clickable(enabled = !used) {
                                                    items[idx] = item.copy(picked = item.picked + tIdx)
                                                }
                                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                        ) {
                                            Text(tok, style = SxType.ButtonSmall, color = Color(0xFF201F24).copy(alpha = if (used) 0.35f else 1f))
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(Sx.VoiceForest)
                                            .clickable {
                                                if (item.picked.isNotEmpty()) items[idx] = item.copy(picked = item.picked.dropLast(1))
                                            }
                                            .padding(horizontal = 14.dp, vertical = 9.dp)
                                    ) { Text("Undo", style = SxType.ButtonSmall, color = Sx.VoiceForestInk) }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(Sx.VoiceForest)
                                            .clickable {
                                                if (built.equals(item.target, ignoreCase = true)) {
                                                    items[idx] = item.copy(done = "Correct! ${item.target}.")
                                                } else {
                                                    vm.showToast("Try starting with “${item.target.split(" ").first()}”.")
                                                    items[idx] = item.copy(picked = emptyList())
                                                }
                                            }
                                            .padding(horizontal = 14.dp, vertical = 9.dp)
                                    ) { Text("Check", style = SxType.ButtonSmall, color = Sx.VoiceForestInk) }
                                }
                            }
                        }
                    }

                    is ChatItem.WritingCard -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(Sx.ChatActivityLavender)
                                .padding(17.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Writing task", style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold), color = Sx.ChatActivityPurpleInk)
                            Text(item.prompt, style = SxType.Title.copy(fontFamily = Serif, fontSize = 21.sp), color = Color(0xFF201F24))
                            if (item.done) {
                                Text("Task complete!", style = SxType.Body, color = Color(0xFF283B33))
                            } else {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(Color.White)
                                        .clickable { draft = item.example }
                                        .padding(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Text("Show example", style = SxType.ButtonSmall, color = Sx.ChatActivityPurpleInk)
                                }
                            }
                        }
                    }
                }
            }

            // Exact `.choicesV` colorful activity launcher chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                ChatLauncherChip("Quick quiz", Sx.ChatActivityBlue) { launchQuiz() }
                ChatLauncherChip("Word shuffle", Sx.ChatActivityGreen) { launchShuffle() }
                ChatLauncherChip("Writing task", Sx.ChatActivityButter) { launchWriting() }
            }

            if (showHindiHint) {
                NoteBox("Try saying it", labelColor = Sx.BlueInk, color = Sx.Well) {
                    Text("काम के बाद आपको क्या करना पसंद है?", style = SxType.Hindi.copy(fontSize = 15.sp), color = Sx.Ink)
                    Spacer(Modifier.height(4.dp))
                    Text("I listen to music because it helps me relax.", style = SxType.BodySmall, color = Sx.Muted)
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        // Exact `.chatBase`: hairline + `.chatTools` (`Activities` butter pill | `Hint` | `हिन्दी`) + `.composeX`
        Hairline(color = Sx.Line)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Sx.Paper)
                .padding(horizontal = 15.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Sx.VoiceActivitiesTile)
                        .clickable(role = Role.Button) { showActivities = true }
                        .padding(horizontal = 13.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(SxIcons.Tiles, null, tint = Color(0xFF21463D), modifier = Modifier.size(16.dp))
                    Text("Activities", style = SxType.ButtonSmall.copy(fontSize = 13.sp), color = Color(0xFF21463D))
                }
                Text(
                    "Hint",
                    style = SxType.ButtonSmall.copy(fontSize = 13.sp),
                    color = Sx.ProtoEndLink,
                    modifier = Modifier
                        .clickable {
                            if (draft.isBlank()) draft = "I listen to music because it helps me relax."
                            else vm.showToast("Try adding a reason with “because”.")
                        }
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                )
                Text(
                    "हिन्दी",
                    style = SxType.ButtonSmall.copy(fontSize = 13.sp),
                    color = Sx.ProtoEndLink,
                    modifier = Modifier
                        .clickable { showHindiHint = !showHindiHint }
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(Sx.White)
                    .border(1.dp, Sx.ProtoComposeLine, RoundedCornerShape(26.dp))
                    .padding(start = 17.dp, end = 7.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (draft.isEmpty()) {
                        Text(if (pending) "Thinking…" else "Type your reply…", style = SxType.Body.copy(fontSize = 16.sp), color = Sx.Control)
                    }
                    BasicTextField(
                        value = draft,
                        onValueChange = { draft = it.take(600) },
                        textStyle = SxType.Body.copy(fontSize = 16.sp, color = Sx.Ink),
                        cursorBrush = SolidColor(Sx.Ink),
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(if (draft.isNotBlank()) Sx.VoiceForest else Sx.Control)
                        .clickable(enabled = draft.isNotBlank() && !pending) {
                            val clean = draft.trim()
                            if (clean.isNotEmpty()) {
                                draft = ""
                                val outgoing = ChatItem.Msg(true, clean)
                                items.add(outgoing)
                                val local = writingReply(clean)
                                if (local != null) items.add(ChatItem.Msg(false, local))
                                else {
                                    val turns = items.filterIsInstance<ChatItem.Msg>().takeLast(12).map { it.mine to it.text }
                                    pending = true
                                    scope.launch {
                                        try {
                                            val answer = vm.tutorGateway.reply(turns)
                                            if (answer != null) items.add(ChatItem.Msg(false, answer))
                                            else {
                                                val index = items.indexOfLast { it === outgoing }
                                                if (draft.isBlank() && index >= 0) {
                                                    draft = clean
                                                    items.removeAt(index)
                                                }
                                                vm.showToast(if (vm.cloud) "Tutor unavailable. Retry your message." else "Sign in for Gemini chat.")
                                            }
                                        } finally { pending = false }
                                    }
                                }
                                showHindiHint = false
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(SxIcons.SendUp, "Send message", tint = Sx.VoiceForestInk, modifier = Modifier.size(20.dp))
                }
            }
        }
    }

    if (showActivities) {
        TutorActivitiesMenuSheet(
            onPickQuiz = { launchQuiz() },
            onPickShuffle = { launchShuffle() },
            onPickWriting = { launchWriting() },
            onPickReading = onOpenHome,
            onDismiss = { showActivities = false }
        )
    }
    if (showEndConfirm) {
        EndSessionConfirmSheet(
            onConfirmEnd = { session.clear(); onBack() },
            onDismiss = { showEndConfirm = false }
        )
    }
}

@Composable
private fun ChatLauncherChip(label: String, bg: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 11.dp)
    ) {
        Text(
            label,
            style = SxType.ButtonSmall.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
            color = Color(0xFF201F24)
        )
    }
}
