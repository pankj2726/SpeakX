package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AnchorLanguage
import com.example.data.QuizEngine
import com.example.data.SpeakXStore
import com.example.ui.components.Chip
import com.example.ui.components.Hairline
import com.example.ui.components.MonoLabel
import com.example.ui.components.EditorialSvgArt
import com.example.ui.components.NeoSvgBadge
import com.example.ui.components.NoteBox
import com.example.ui.components.PrimaryButton
import com.example.ui.components.RadioDot
import com.example.ui.components.StatusBadge
import com.example.ui.components.SxCard
import com.example.ui.components.SxIcons
import com.example.ui.components.SxTopBar
import com.example.ui.theme.Mono
import com.example.ui.theme.Serif
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType
import com.example.viewmodel.SpeakXViewModel

private data class TenseRow(
    val id: String,
    val baseVerb: String,
    val past: String,
    val pastHi: String,
    val present: String,
    val presentHi: String,
    val future: String,
    val futureHi: String,
    val tip: String
)

private val tenseBank = listOf(
    TenseRow(
        "t1", "Work",
        "I worked on the presentation yesterday.", "मैंने कल प्रेजेंटेशन पर काम किया।",
        "I work on presentations every morning.", "मैं हर सुबह प्रेजेंटेशन पर काम करता/करती हूँ।",
        "I will work on the presentation tomorrow.", "मैं कल प्रेजेंटेशन पर काम करूँगा/करूँगी।",
        "Past uses V2 (-ed); Present Simple adds -s for he/she/it; Future uses will + V1."
    ),
    TenseRow(
        "t2", "Speak (Continuous)",
        "I was speaking with my manager at 4 PM.", "मैं शाम 4 बजे मैनेजर से बात कर रहा/रही था/थी।",
        "I am speaking with my manager right now.", "मैं अभी मैनेजर से बात कर रहा/रही हूँ।",
        "I will be speaking with my manager at 4 PM.", "मैं शाम 4 बजे मैनेजर से बात कर रहा/रही होऊँगा।",
        "Continuous ALWAYS pairs a 'be' verb (was / am / will be) with Verb + -ing."
    ),
    TenseRow(
        "t3", "Finish (Perfect)",
        "I had finished the report before the call.", "कॉल से पहले मैंने रिपोर्ट पूरी कर ली थी।",
        "I have finished the report already.", "मैंने रिपोर्ट पहले ही पूरी कर ली है।",
        "I will have finished the report by Friday.", "मैं शुक्रवार तक रिपोर्ट पूरी कर चुका/चुकी होऊँगा।",
        "Perfect pairs had / have / will have + V3 (past participle)."
    ),
    TenseRow(
        "t4", "Practice (Perfect Cont.)",
        "I had been practicing for two hours.", "मैं दो घंटे से अभ्यास कर रहा/रही था/थी।",
        "I have been practicing since Monday.", "मैं सोमवार से अभ्यास कर रहा/रही हूँ।",
        "I will have been practicing for a year soon.", "मुझे जल्द ही अभ्यास करते हुए एक साल हो जाएगा।",
        "Use 'since' for a starting point (Monday, 2024) and 'for' for a duration (two hours)."
    )
)

/**
 * Dedicated Neo-Brutalist **Tense Machine** sub-screen (Past ↔ Present ↔ Future interactive timeline!).
 */
@Composable
fun TenseMachineScreen(vm: SpeakXViewModel, onDone: () -> Unit) {
    var index by remember { mutableIntStateOf(0) }
    var activeTense by remember { mutableIntStateOf(1) } // 0 = Past, 1 = Present, 2 = Future
    val row = tenseBank[index % tenseBank.size]
    val sentence = when (activeTense) {
        0 -> row.past
        1 -> row.present
        else -> row.future
    }
    val hindi = when (activeTense) {
        0 -> row.pastHi
        1 -> row.presentHi
        else -> row.futureHi
    }
    val tint = when (activeTense) {
        0 -> Sx.ProtoLav
        1 -> Sx.ProtoYellow
        else -> Sx.BlueSoft
    }
    val label = when (activeTense) {
        0 -> "PAST TENSE"
        1 -> "PRESENT TENSE"
        else -> "FUTURE TENSE"
    }

    Sheet(
        header = {
            SxTopBar(onDone, trailing = { Chip("${index + 1}/${tenseBank.size}", background = Sx.WellSoft, foreground = Sx.Ink) }) {
                Text("Tense Machine", style = SxType.TopBar)
            }
        },
        footer = {
            Column {
                Hairline()
                Actions {
                    PrimaryButton(
                        text = if (index < tenseBank.lastIndex) "Next Verb Pattern →" else "Restart Cycle",
                        onClick = { index = (index + 1) % tenseBank.size }
                    )
                }
            }
        }
    ) {
        Gap(6)
        // Exact SpeakX_Colour_Prototype.html `tint-blue short` hero card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Sx.BlueSoft),
            contentAlignment = Alignment.Center
        ) {
            EditorialSvgArt(
                resId = com.example.R.drawable.ill_game_tense_machine,
                contentDescription = "Tense Machine",
                width = 185.dp
            )
        }
        Gap(14)
        Text(
            row.baseVerb,
            style = SxType.DisplayXl.copy(fontSize = 31.sp, lineHeight = 34.sp, fontFamily = Serif, fontStyle = FontStyle.Italic),
            color = Sx.Ink
        )
        Gap(4)
        Text("Explore how a verb changes through time.", style = SxType.Body, color = Sx.Muted)
        Gap(15)
        // Exact 3-column prototype pills (`Past` | `Present` | `Future`)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Past", "Present", "Future").forEachIndexed { idx, name ->
                com.example.ui.components.ProtoPill(
                    text = name,
                    selected = activeTense == idx,
                    onClick = { activeTense = idx },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Gap(16)
        // Exact prototype neo-brutalist yellow sentence card (`border-color: ink; box-shadow: 0 3px 0 ink`)
        com.example.ui.components.ProtoTile(
            color = tint,
            borderColor = Sx.Ink,
            shadowColor = Sx.Ink,
            shadowDp = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(label.lowercase().replaceFirstChar { it.uppercase() }, style = SxType.BodySmall, color = Sx.Muted)
                Text(
                    sentence,
                    style = SxType.Title.copy(fontSize = 23.sp, lineHeight = 29.sp, fontFamily = Serif),
                    color = Sx.Ink
                )
                Text(hindi, style = SxType.Hindi.copy(fontSize = 15.sp), color = Sx.BlueInk)
                Gap(2)
                com.example.ui.components.OutlineButton(
                    text = "Hear sentence",
                    onClick = { vm.pronounceWord(sentence) },
                    icon = SxIcons.Volume,
                    borderColor = Sx.ProtoBtnOutline,
                    height = 46.dp,
                    shape = CircleShape
                )
            }
        }
        Gap(15)
        NoteBox("Grammar rule", labelColor = Sx.BlueInk, color = Sx.Well) {
            Text(row.tip, style = SxType.BodySmall, color = Sx.InkSoft)
        }
        Gap(16)
    }
}

private data class GrammarFixItem(
    val wrong: String,
    val right: String,
    val options: List<String>,
    val answer: Int,
    val whyEn: String,
    val whyHi: String
)

private val grammarFixBank = listOf(
    GrammarFixItem(
        "I am having two brothers.",
        "I have two brothers.",
        listOf("I have two brothers.", "I am having two brothers.", "I having two brothers."),
        0,
        "Possession uses simple 'have', not continuous 'am having'.",
        "रिश्ते या मालिकाना हक के लिए 'have' इस्तेमाल करें — 'am having' नहीं।"
    ),
    GrammarFixItem(
        "She didn't went to office yesterday.",
        "She didn't go to office yesterday.",
        listOf("She didn't went to office.", "She didn't go to office.", "She doesn't went to office."),
        1,
        "After 'did / didn't', ALWAYS use base verb V1 ('go').",
        "'did / didn't' के बाद हमेशा verb का पहला रूप (V1 = go) आता है।"
    ),
    GrammarFixItem(
        "Please revert back at the earliest.",
        "Please reply as soon as possible.",
        listOf("Please revert back soon.", "Please return back soon.", "Please reply as soon as possible."),
        2,
        "'Revert' already means return; 'reply' is natural global English.",
        "'revert back' दोहराव है — ग्लोबल इंग्लिश में 'Please reply' सबसे साफ़ है।"
    ),
    GrammarFixItem(
        "He is working here since 2022.",
        "He has been working here since 2022.",
        listOf("He has been working here since 2022.", "He is working here since 2022.", "He works here since 2022."),
        0,
        "Actions started in the past and still continuing use Present Perfect Continuous.",
        "जो काम पहले शुरू होकर अभी भी चल रहा है, उसके लिए 'has been + V-ing' लगाएँ।"
    ),
    GrammarFixItem(
        "We discussed about the budget.",
        "We discussed the budget.",
        listOf("We discussed about the budget.", "We discussed the budget.", "We discussed on the budget."),
        1,
        "'Discuss' never takes 'about' directly after it.",
        "'discuss' के साथ 'about' नहीं लगता — सीधे 'discussed the budget' बोलें।"
    )
)

/**
 * Re-architected editorial **Grammar Fixes** drill (v2.3.0):
 *  - Clean Question X / N header + progress bar + streak chip
 *  - Prominent Sentence-to-Fix card showing the actual common mistake (`item.wrong`)
 *  - Crisp A / B / C editorial choice cards (no cramped duplicate stacking)
 *  - Post-check side-by-side Avoid -> Use Instead diff box + Hindi explanation
 *  - Sticky bottom Check / Next action bar
 */
@Composable
fun GrammarChallengeScreen(vm: SpeakXViewModel, anchor: AnchorLanguage, onDone: () -> Unit) {
    val context = LocalContext.current
    val store = remember { SpeakXStore(context) }
    val pack by vm.contentPack.collectAsStateWithLifecycle()
    val quizId = "quiz-grammar-challenge"
    var roundNo by remember { mutableIntStateOf(0) }
    val pickResult = remember(pack.questions, roundNo) {
        QuizEngine.pickForQuiz(
            pool = pack.questions,
            quizId = quizId,
            size = 8,
            missedIds = store.missedQuestionIds(),
            seenIds = store.seenQuestionIds(quizId),
            seed = System.nanoTime() + roundNo,
            typesFilter = setOf("error_correction", "fill_in_the_blank")
        )
    }
    val bankItems = pickResult.questions
    val useBank = bankItems.isNotEmpty()
    val total = if (useBank) bankItems.size else grammarFixBank.size

    var index by remember(roundNo) { mutableIntStateOf(0) }
    var selectedIdx by remember(roundNo, index) { mutableStateOf<Int?>(null) }
    var submitted by remember(roundNo, index) { mutableStateOf(false) }
    var streak by remember { mutableIntStateOf(0) }
    var correctCount by remember(roundNo) { mutableIntStateOf(0) }

    val q = if (useBank) bankItems[index % bankItems.size] else null
    val fallbackItem = if (!useBank) grammarFixBank[index % grammarFixBank.size] else null

    val options = q?.options ?: fallbackItem?.options.orEmpty()
    val answerIndex = if (q != null) q.options.indexOf(q.correctAnswer).coerceAtLeast(0) else fallbackItem?.answer ?: 0
    val headingText = if (q != null) q.prompt else "Spot the natural sentence"
    val subPrompt = if (q != null) "QID: ${q.id} · ${q.difficulty}" else "Replace “${fallbackItem?.wrong.orEmpty()}”"
    val whyEn = q?.explanationEn ?: fallbackItem?.whyEn.orEmpty()
    val whyHi = q?.explanationHi ?: fallbackItem?.whyHi.orEmpty()
    val speakRight = q?.correctAnswer ?: fallbackItem?.right.orEmpty()
    val isCorrect = submitted && selectedIdx == answerIndex

    Sheet(
        header = {
            SxTopBar(onDone, trailing = {
                Text("${index + 1} / $total", style = SxType.BodySmall, color = Sx.ProtoStepBlue, modifier = Modifier.padding(end = 4.dp))
            }) {
                Text("Grammar Fixes", style = SxType.TopBar)
            }
        },
        footer = {
            Column {
                Hairline()
                Actions {
                    if (!submitted) {
                        PrimaryButton(
                            text = "Check answer",
                            onClick = {
                                submitted = true
                                val ok = selectedIdx == answerIndex
                                if (ok) { streak++; correctCount++ } else streak = 0
                                if (q != null) {
                                    store.markQuestionsSeen(quizId, listOf(q.id))
                                    if (ok) store.clearMissedQuestion(q.id) else store.markQuestionMissed(q.id)
                                }
                            },
                            enabled = selectedIdx != null
                        )
                    } else {
                        PrimaryButton(
                            text = if (index < total - 1) "Next question" else "Next fresh set",
                            onClick = {
                                if (index < total - 1) {
                                    index++
                                } else {
                                    if (useBank) {
                                        store.recordQuizSession(
                                            quizId = quizId,
                                            sessionId = pickResult.sessionId,
                                            score = correctCount,
                                            total = total,
                                            questionIds = bankItems.map { it.id }
                                        )
                                    }
                                    roundNo++
                                }
                            }
                        )
                    }
                }
            }
        }
    ) {
        Gap(4)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (useBank) "${pickResult.sessionId} · ${pickResult.unseenAvailable} fresh" else "Indianism → natural English",
                style = SxType.BodySmall,
                color = Sx.Muted,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Chip("Streak $streak", background = Sx.WellSoft, foreground = Sx.Ink)
        }
        Gap(9)
        com.example.ui.components.SxProgressBar(
            fraction = (index + 1).toFloat() / total.coerceAtLeast(1),
            color = Sx.ProtoProgressInk,
            track = Sx.Track,
            height = 5.dp,
            modifier = Modifier.fillMaxWidth()
        )
        Gap(13)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Sx.ProtoYellow),
            contentAlignment = Alignment.Center
        ) {
            EditorialSvgArt(
                resId = com.example.R.drawable.ill_game_grammar_challenge,
                contentDescription = "Grammar Fixes",
                width = 185.dp
            )
        }
        Gap(15)
        Text(
            headingText,
            style = SxType.Title.copy(fontSize = 21.sp, lineHeight = 26.sp, fontFamily = Serif),
            color = Sx.Ink
        )
        Gap(4)
        Text(
            subPrompt,
            style = SxType.BodySmall.copy(fontStyle = FontStyle.Italic),
            color = Sx.Muted
        )
        Gap(13)
        options.forEachIndexed { idx, opt ->
            val picked = selectedIdx == idx
            val showRight = submitted && idx == answerIndex
            val showWrong = submitted && picked && idx != answerIndex
            com.example.ui.components.ProtoChoiceCard(
                selected = picked && !submitted,
                correct = showRight,
                wrong = showWrong,
                onClick = if (!submitted) { { selectedIdx = idx } } else { {} }
            ) {
                RadioDot(if (submitted) showRight else picked)
                Text(opt, style = SxType.Body.copy(fontWeight = FontWeight.Medium), color = Sx.Ink, modifier = Modifier.weight(1f))
                if (showRight || showWrong) StatusBadge(showRight)
            }
            Gap(10)
        }

        if (submitted) {
            Gap(4)
            NoteBox(
                if (isCorrect) "Correct!" else "Try again",
                labelColor = if (isCorrect) Sx.Green else Sx.Red,
                color = if (isCorrect) Sx.GreenSoft else Sx.ProtoPink
            ) {
                Hint(whyEn, whyHi, anchor)
                if (speakRight.isNotBlank()) {
                    Gap(6)
                    Text(
                        "Hear natural →",
                        style = SxType.ButtonSmall,
                        color = Sx.BlueInk,
                        modifier = Modifier.clickable { vm.pronounceWord(speakRight) }
                    )
                }
            }
        }
        Gap(16)
    }
}
