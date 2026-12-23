package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.SpeakXViewModel

@Composable
fun McqGameRunner(
    title: String,
    subtitle: String,
    questions: List<GameMcq>,
    vm: SpeakXViewModel,
    onDone: () -> Unit
) {
    var index by remember(title) { mutableIntStateOf(0) }
    var chosen by remember(title, index) { mutableStateOf<Int?>(null) }
    var correct by remember(title) { mutableIntStateOf(0) }
    var finished by remember(title) { mutableStateOf(false) }

    if (finished) {
        val pct = if (questions.isEmpty()) 0 else (correct * 100) / questions.size
        Sheet(header = { Top(onDone, title) }) {
            Gap(24)
            SxCard(Modifier.fillMaxWidth(), Sx.CardSoft) {
                Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    StatusBadge(pct >= 60)
                    Gap(12)
                    Text("$pct%", style = SxType.DisplayXl)
                    Gap(4)
                    Text("$correct of ${questions.size} correct · +${correct * 5} XP", color = Sx.Muted)
                    Gap(18)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlineButton("Try again", {
                            index = 0; correct = 0; chosen = null; finished = false
                        }, Modifier.weight(1f))
                        PrimaryButton("Done", onDone, Modifier.weight(1f))
                    }
                }
            }
        }
        return
    }

    val q = questions[index]
    Sheet(
        header = { Top(onDone, title) },
        footer = {
            Actions {
                PrimaryButton(
                    if (index == questions.lastIndex) "See result" else "Next",
                    onClick = {
                        if (chosen == q.answer) correct++
                        if (index == questions.lastIndex) {
                            vm.showToast("$title complete · +${(correct + if (chosen == q.answer) 1 else 0) * 5} XP")
                            finished = true
                        } else {
                            index++
                        }
                    },
                    enabled = chosen != null
                )
            }
        }
    ) {
        Gap(6)
        Text(subtitle, style = SxType.BodySmall, color = Sx.Muted)
        Gap(10)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(questions.size) { idx ->
                Box(
                    Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp))
                        .background(if (idx <= index) Sx.Ink else Sx.Track)
                )
            }
        }
        Gap(16)
        Text(q.prompt, style = SxType.Title)
        Gap(14)
        q.options.forEachIndexed { idx, opt ->
            val picked = chosen == idx
            val isRight = idx == q.answer
            val reveal = chosen != null
            SxCard(
                modifier = Modifier.fillMaxWidth(),
                color = when {
                    reveal && isRight -> Sx.GreenSoft
                    reveal && picked && !isRight -> Sx.Red.copy(alpha = 0.12f)
                    picked -> Sx.White
                    else -> Sx.CardSoft
                },
                borderColor = when {
                    reveal && isRight -> Sx.Green
                    reveal && picked && !isRight -> Sx.Red
                    else -> Sx.Line
                },
                onClick = if (chosen == null) { { chosen = idx } } else null
            ) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioDot(picked)
                    Gutter(10)
                    Text(opt, style = SxType.Option, modifier = Modifier.weight(1f))
                }
            }
            Gap(8)
        }
        if (chosen != null) {
            Gap(6)
            NoteBox("Why?") { Text(q.explanation, style = SxType.BodySmall) }
        }
    }
}

@Composable
fun SpeakingChallengeScreen(vm: SpeakXViewModel, onDone: () -> Unit) {
    val prompts = WebAppContent.speakingPrompts
    var idx by remember { mutableIntStateOf(0) }
    var listening by remember { mutableStateOf(false) }
    val mic = microphone(vm) {
        listening = !listening
        if (!listening) vm.showToast("Speaking turn saved · +10 XP")
    }

    Sheet(header = { Top(onDone, "Speaking Challenge") }) {
        Gap(8)
        MonoLabel("Today's prompt", color = Sx.BlueInk)
        Gap(8)
        SxCard(Modifier.fillMaxWidth(), Sx.CardSoft) {
            Text(prompts[idx], style = SxType.Title, modifier = Modifier.padding(18.dp))
        }
        Gap(16)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlineButton("Another prompt", {
                listening = false
                idx = (idx + 1) % prompts.size
            }, Modifier.weight(1f))
            PrimaryButton(
                if (listening) "Listening — tap to stop" else "Start speaking",
                mic,
                Modifier.weight(1f)
            )
        }
        Gap(14)
        NoteBox("Tip", labelColor = Sx.BlueInk, color = Sx.WellSoft) {
            Text("Aim for 3 calm sentences. Pause between ideas rather than rushing.", style = SxType.BodySmall)
        }
    }
}

@Composable
fun MistakeNotebookScreen(vm: SpeakXViewModel, onBrowseWords: () -> Unit, onDone: () -> Unit) {
    val savedWords by vm.savedWords.collectAsStateWithLifecycle()
    Sheet(header = { Top(onDone, "Mistake Notebook") }) {
        Gap(10)
        if (savedWords.isEmpty()) {
            SxCard(Modifier.fillMaxWidth(), Sx.CardSoft) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("No mistakes saved", style = SxType.Title)
                    Text(
                        "When a conversation or exercise surfaces a correction, or you save tricky words, it lands here with a Hinglish explanation.",
                        style = SxType.BodySmall,
                        color = Sx.Muted
                    )
                    Gap(4)
                    PrimaryButton("Browse words", onBrowseWords)
                }
            }
        } else {
            savedWords.forEach { w ->
                SxCard(Modifier.fillMaxWidth(), Sx.White, Sx.Line, onClick = { vm.pronounceWord(w.word) }) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(w.word, style = SxType.CardTitle)
                        Text(w.definition, style = SxType.BodySmall, color = Sx.Muted)
                        if (w.translation.isNotBlank()) {
                            Text("Hinglish: ${w.translation}", style = SxType.BodySmall, color = Sx.BlueInk)
                        }
                    }
                }
                Gap(8)
            }
        }
    }
}
