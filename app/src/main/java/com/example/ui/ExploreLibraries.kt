package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.SpeakXViewModel

@Composable
fun GrammarGuideScreen(vm: SpeakXViewModel, p: UserProfile, back: () -> Unit) {
    var selectedTopic by remember { mutableStateOf<GrammarTopic?>(null) }
    val topic = selectedTopic
    if (topic == null) {
        Sheet(header = { Top(back, "Grammar Made Simple") }) {
            Gap(6)
            MonoLabel("Hindi-speaker guides", color = Sx.BlueInk)
            Gap(4)
            Text("Pick a topic to study 3 bite-sized rules and pass a 3-question check.", style = SxType.BodySmall, color = Sx.Muted)
            Gap(16)
            WebAppContent.grammarTopics.forEach { item ->
                SxCard(
                    modifier = Modifier.fillMaxWidth(),
                    color = Sx.White,
                    borderColor = Sx.Line,
                    onClick = { selectedTopic = item }
                ) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Chip(item.number, background = Sx.Ink, foreground = Sx.White)
                        Gutter(12)
                        Column(Modifier.weight(1f)) {
                            Text(item.title, style = SxType.CardTitle)
                            Text(item.subtitle, style = SxType.BodySmall, color = Sx.Muted)
                        }
                        Icon(SxIcons.ChevronRight, null, Modifier.size(16.dp), tint = Sx.Muted)
                    }
                }
                Gap(10)
            }
        }
        return
    }

    var step by remember(topic.id) { mutableIntStateOf(0) } // 0..2 slides, 3..5 MCQs, 6 done
    var chosen by remember(topic.id, step) { mutableStateOf<Int?>(null) }
    var correctCount by remember(topic.id) { mutableIntStateOf(0) }
    val totalSteps = topic.slides.size + topic.questions.size

    Sheet(
        header = { Top({ selectedTopic = null }, topic.title) },
        footer = {
            if (step < totalSteps) {
                val isQuiz = step >= topic.slides.size
                val canAdvance = !isQuiz || chosen != null
                Actions {
                    PrimaryButton(
                        if (step == totalSteps - 1) "Finish" else "Next",
                        onClick = {
                            if (isQuiz && chosen == topic.questions[step - topic.slides.size].answer) {
                                correctCount++
                            }
                            if (step == totalSteps - 1) {
                                vm.showToast("Grammar complete · +13 XP")
                            }
                            step++
                        },
                        enabled = canAdvance
                    )
                }
            }
        }
    ) {
        if (step < totalSteps) {
            Gap(8)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(totalSteps) { idx ->
                    Box(
                        Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp))
                            .background(if (idx <= step) Sx.Ink else Sx.Track)
                    )
                }
            }
            Gap(18)
            if (step < topic.slides.size) {
                val slide = topic.slides[step]
                MonoLabel("Rule ${step + 1} of ${topic.slides.size}", color = Sx.BlueInk)
                Gap(6)
                Text(slide.title, style = SxType.Title)
                Gap(12)
                SxCard(Modifier.fillMaxWidth(), Sx.CardSoft) {
                    Text(
                        slide.example,
                        style = SxType.Title.copy(fontSize = 18.sp, fontStyle = FontStyle.Italic),
                        modifier = Modifier.padding(16.dp)
                    )
                }
                Gap(12)
                Text(slide.explanation, style = SxType.Body)
                Gap(12)
                NoteBox("Hindi / Hinglish insight", labelColor = Sx.BlueInk, color = Sx.WellSoft) {
                    Text(slide.hindiHint, style = SxType.BodySmall)
                }
            } else {
                val q = topic.questions[step - topic.slides.size]
                MonoLabel("Quick check ${step - topic.slides.size + 1} of ${topic.questions.size}", color = Sx.BlueInk)
                Gap(8)
                Text(q.prompt, style = SxType.Title)
                Gap(14)
                q.options.forEachIndexed { idx, opt ->
                    val picked = chosen == idx
                    val isRight = idx == q.answer
                    val showResult = chosen != null
                    SxCard(
                        modifier = Modifier.fillMaxWidth(),
                        color = when {
                            showResult && isRight -> Sx.GreenSoft
                            showResult && picked && !isRight -> Sx.Red.copy(alpha = 0.12f)
                            picked -> Sx.White
                            else -> Sx.CardSoft
                        },
                        borderColor = when {
                            showResult && isRight -> Sx.Green
                            showResult && picked && !isRight -> Sx.Red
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
        } else {
            Gap(28)
            SxCard(Modifier.fillMaxWidth(), Sx.CardSoft) {
                Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    StatusBadge(true)
                    Gap(12)
                    Text("Well done!", style = SxType.Display)
                    Gap(6)
                    Text("You got $correctCount of ${topic.questions.size} right.", style = SxType.Body, color = Sx.Muted)
                    Gap(16)
                    PrimaryButton("Back to grammar", { selectedTopic = null })
                }
            }
        }
    }
}

@Composable
fun VocabularyBuilderScreen(vm: SpeakXViewModel, p: UserProfile, open: (Page) -> Unit, back: () -> Unit) {
    val savedWords by vm.savedWords.collectAsStateWithLifecycle()
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    var activeWord by remember { mutableStateOf<VocabWord?>(null) }

    val categories = listOf("All", "Work", "Feelings", "Growth", "Daily life")
    val filtered = remember(selectedCategory) {
        if (selectedCategory == "All") WebAppContent.vocabularyDeck
        else WebAppContent.vocabularyDeck.filter { it.category == selectedCategory }
    }

    fun isSaved(word: String): Boolean = savedWords.any { it.word.equals(word, ignoreCase = true) }

    fun toggleWord(w: VocabWord) {
        vm.toggleSaveWord(
            WordLookupResult(
                word = w.word,
                ipa = w.ipa,
                definition = w.meaningEn,
                translation = w.meaningHi,
                targetLanguage = p.anchorLanguage.short,
                example = w.example
            ),
            "Vocabulary Builder"
        )
    }

    Sheet(header = { Top(back, "Vocabulary Builder") }) {
        Gap(6)
        MonoLabel("Word of the day", color = Sx.BlueInk)
        Gap(8)
        val wod = WebAppContent.wordOfTheDay
        SxCard(Modifier.fillMaxWidth(), Sx.White, Sx.Line) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(wod.word, style = SxType.Display.copy(fontSize = 26.sp))
                        Text(wod.ipa, style = SxType.BodySmall, color = Sx.Muted)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { vm.pronounceWord(wod.word) }, shape = RoundedCornerShape(10.dp)) {
                            Text("Hear", style = SxType.ButtonSmall)
                        }
                        Button(
                            onClick = { toggleWord(wod) },
                            colors = ButtonDefaults.buttonColors(containerColor = Sx.Ink),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(if (isSaved(wod.word)) "In notebook" else "Add", style = SxType.ButtonSmall, color = Sx.White)
                        }
                    }
                }
                Text(wod.meaningEn, style = SxType.BodySmall)
                Text(wod.meaningHi, style = SxType.BodySmall, color = Sx.BlueInk)
            }
        }
        Gap(16)
        MonoLabel("01 Browse", color = Sx.Muted)
        Gap(8)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            categories.forEach { cat ->
                val chosen = selectedCategory == cat
                SxCard(
                    color = if (chosen) Sx.Ink else Sx.CardSoft,
                    borderColor = if (chosen) Sx.Ink else Sx.Line,
                    shape = RoundedCornerShape(18.dp),
                    onClick = { selectedCategory = cat }
                ) {
                    Text(
                        cat,
                        style = SxType.ButtonSmall,
                        color = if (chosen) Sx.White else Sx.Ink,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
        Gap(12)
        filtered.forEach { w ->
            SxCard(
                modifier = Modifier.fillMaxWidth(),
                color = Sx.White,
                borderColor = Sx.Line,
                onClick = { activeWord = w }
            ) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(w.word, style = SxType.CardTitle)
                        Text("${w.ipa} · ${w.category}", style = SxType.BodySmall, color = Sx.Muted)
                    }
                    Chip(if (isSaved(w.word)) "Saved" else "View", background = if (isSaved(w.word)) Sx.GreenSoft else Sx.WellSoft)
                }
            }
            Gap(8)
        }
        Gap(10)
        OutlineButton("Personal notebook (${savedWords.size} saved words)", { open(Page.LIBRARY) })
        Gap(12)
    }

    activeWord?.let { w ->
        AlertDialog(
            onDismissRequest = { activeWord = null },
            containerColor = Sx.White,
            title = {
                Column {
                    Text(w.word, style = SxType.Title)
                    Text("${w.ipa} · ${w.category}", style = SxType.BodySmall, color = Sx.Muted)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(w.meaningEn, style = SxType.BodySmall)
                    Text("Hindi: ${w.meaningHi}", style = SxType.BodySmall, color = Sx.BlueInk)
                    Text("Synonyms: ${w.synonyms.joinToString(" · ")}", style = SxType.BodySmall, color = Sx.Muted)
                    Text("Antonyms: ${w.antonyms.joinToString(" · ")}", style = SxType.BodySmall, color = Sx.Muted)
                    Text("\"${w.example}\"", style = SxType.BodySmall.copy(fontStyle = FontStyle.Italic))
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.pronounceWord(w.word) }) { Text("Hear the word") }
            },
            confirmButton = {
                TextButton(onClick = { toggleWord(w) }) {
                    Text(if (isSaved(w.word)) "Remove from Notebook" else "Add to Notebook")
                }
            }
        )
    }
}

@Composable
fun TranslateStudioScreen(vm: SpeakXViewModel, p: UserProfile, back: () -> Unit) {
    val items = WebAppContent.translateExercises
    var index by rememberSaveable { mutableIntStateOf(0) }
    var draft by rememberSaveable(index) { mutableStateOf("") }
    var feedback by remember(index) { mutableStateOf<Pair<Boolean, String>?>(null) }
    var showHint by remember(index) { mutableStateOf(false) }

    val current = items[index % items.size]

    Sheet(header = { SxTopBar(back, trailing = { MonoLabel("${index + 1} of ${items.size}") }) { Text("Translate This", style = SxType.TopBar) } }) {
        Gap(8)
        SxCard(Modifier.fillMaxWidth(), Sx.CardSoft) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MonoLabel("Translate into natural English")
                Text(current.hindi, style = SxType.Title.copy(fontSize = 22.sp))
                Text(current.romanized, style = SxType.BodySmall, color = Sx.Muted)
            }
        }
        Gap(14)
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            label = { Text("Type it in English") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().imePadding()
        )
        Gap(10)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton(
                "Check",
                onClick = {
                    val norm = draft.trim().lowercase().replace(Regex("[^a-z0-9' ]"), "").replace(Regex("\\s+"), " ")
                    val ok = norm.isNotBlank() && current.acceptedVariants.any { it == norm }
                    feedback = if (ok) true to "Well done! Natural: \"${current.primaryEnglish}\"\n${current.hinglishNote}"
                    else false to "Almost. One more try?"
                },
                enabled = draft.isNotBlank(),
                modifier = Modifier.weight(1f)
            )
            if (feedback?.first == true) {
                OutlineButton(
                    "Next →",
                    onClick = { index = (index + 1) % items.size },
                    modifier = Modifier.weight(1f)
                )
            } else if (feedback?.first == false) {
                OutlineButton(
                    "Hint",
                    onClick = { showHint = true },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        feedback?.let { (ok, msg) ->
            Gap(10)
            NoteBox(if (ok) "Natural English" else "Try again", labelColor = if (ok) Sx.Green else Sx.Red) {
                Text(msg, style = SxType.BodySmall)
            }
        }
        if (showHint) {
            Gap(8)
            NoteBox("Hint", labelColor = Sx.BlueInk, color = Sx.WellSoft) {
                Text("Try: \"${current.primaryEnglish}\" — ${current.hinglishNote}", style = SxType.BodySmall)
            }
        }
        Gap(20)
        MonoLabel("02 Phrasebook", color = Sx.Muted)
        Gap(8)
        items.take(6).forEach { phrase ->
            SxCard(Modifier.fillMaxWidth(), Sx.White, Sx.Line, onClick = { vm.pronounceWord(phrase.primaryEnglish) }) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(phrase.hindi, style = SxType.BodySmall, color = Sx.Muted)
                    Text(phrase.primaryEnglish, style = SxType.CardTitle)
                    Text(phrase.hinglishNote, style = SxType.BodySmall.copy(fontSize = 11.sp), color = Sx.BlueInk)
                }
            }
            Gap(8)
        }
    }
}

@Composable
fun ListeningStudioScreen(vm: SpeakXViewModel, p: UserProfile, back: () -> Unit) {
    var activeClip by remember { mutableStateOf<ListeningClip?>(null) }
    val clip = activeClip
    if (clip == null) {
        Sheet(header = { Top(back, "Listening Studio") }) {
            Gap(6)
            MonoLabel("Real everyday clips", color = Sx.BlueInk)
            Gap(4)
            Text("Listen at your pace, toggle captions if needed, and answer a quick 2-question check.", style = SxType.BodySmall, color = Sx.Muted)
            Gap(16)
            WebAppContent.listeningClips.forEach { item ->
                SxCard(Modifier.fillMaxWidth(), Sx.White, Sx.Line, onClick = { activeClip = item }) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(item.title, style = SxType.CardTitle)
                            Text("${item.setting} · ${item.duration}", style = SxType.BodySmall, color = Sx.Muted)
                        }
                        Icon(SxIcons.ChevronRight, null, Modifier.size(16.dp), tint = Sx.Muted)
                    }
                }
                Gap(10)
            }
        }
        return
    }

    var captions by rememberSaveable(clip.id) { mutableStateOf(true) }
    var speedLabel by rememberSaveable(clip.id) { mutableStateOf("1x") }
    var quizStep by remember(clip.id) { mutableIntStateOf(-1) }
    var chosen by remember(clip.id, quizStep) { mutableStateOf<Int?>(null) }
    var score by remember(clip.id) { mutableIntStateOf(0) }

    Sheet(header = { Top({ vm.voice.stopSpeaking(); activeClip = null }, clip.title) }) {
        if (quizStep < 0) {
            Gap(8)
            Text(clip.setting, style = SxType.BodySmall, color = Sx.Muted)
            Gap(12)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                PrimaryButton("Play", { vm.voice.speak(clip.transcript, vm.selectedCoach.value.geminiVoice, speedLabel == "0.75x") }, Modifier.weight(1f))
                listOf("0.75x", "1x", "1.25x").forEach { sp ->
                    SxCard(
                        color = if (speedLabel == sp) Sx.Ink else Sx.CardSoft,
                        borderColor = Sx.Line,
                        shape = RoundedCornerShape(10.dp),
                        onClick = { speedLabel = sp }
                    ) {
                        Text(sp, style = SxType.ButtonSmall, color = if (speedLabel == sp) Sx.White else Sx.Ink, modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp))
                    }
                }
            }
            Gap(12)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Captions", style = SxType.CardTitle)
                Switch(captions, { captions = it })
            }
            if (captions) {
                Gap(8)
                SxCard(Modifier.fillMaxWidth(), Sx.CardSoft) {
                    Text(clip.transcript, style = SxType.BodySmall, modifier = Modifier.padding(14.dp))
                }
            }
            Gap(16)
            PrimaryButton("I'm ready — ask me questions", { vm.voice.stopSpeaking(); quizStep = 0 })
        } else if (quizStep < clip.questions.size) {
            val q = clip.questions[quizStep]
            Gap(8)
            MonoLabel("${quizStep + 1} of ${clip.questions.size}", color = Sx.BlueInk)
            Gap(8)
            Text(q.prompt, style = SxType.Title)
            Gap(14)
            q.options.forEachIndexed { idx, opt ->
                val picked = chosen == idx
                val isRight = idx == q.answer
                val showResult = chosen != null
                SxCard(
                    modifier = Modifier.fillMaxWidth(),
                    color = when {
                        showResult && isRight -> Sx.GreenSoft
                        showResult && picked && !isRight -> Sx.Red.copy(alpha = 0.12f)
                        else -> Sx.CardSoft
                    },
                    borderColor = if (showResult && isRight) Sx.Green else Sx.Line,
                    onClick = if (chosen == null) { { chosen = idx } } else null
                ) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioDot(picked)
                        Gutter(10)
                        Text(opt, style = SxType.Option)
                    }
                }
                Gap(8)
            }
            if (chosen != null) {
                Gap(6)
                NoteBox("Explanation") { Text(q.explanation, style = SxType.BodySmall) }
                Gap(12)
                PrimaryButton(
                    if (quizStep == clip.questions.size - 1) "Finish" else "Next question",
                    onClick = {
                        if (chosen == q.answer) score++
                        if (quizStep == clip.questions.size - 1) vm.showToast("Listening complete · +20 XP")
                        quizStep++
                    }
                )
            }
        } else {
            Gap(24)
            SxCard(Modifier.fillMaxWidth(), Sx.CardSoft) {
                Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    StatusBadge(true)
                    Gap(10)
                    Text("Listening complete!", style = SxType.Display)
                    Text("You answered $score of ${clip.questions.size} correctly.", color = Sx.Muted)
                    Gap(14)
                    PrimaryButton("Done", { activeClip = null })
                }
            }
        }
    }
}

@Composable
fun AiChatScreen(vm: SpeakXViewModel, p: UserProfile, back: () -> Unit) {
    val coach by vm.selectedCoach.collectAsStateWithLifecycle()
    val messages = remember {
        mutableStateListOf(
            "Tutor" to "Namaste ${p.firstName}! I am ${coach.geminiVoice}. Write in English, Hindi, or Hinglish—or ask \"meaning of <word>\" anytime."
        )
    }
    var draft by rememberSaveable { mutableStateOf("") }

    fun replyTo(input: String): String {
        val lower = input.lowercase().trim()
        val meaningPrefix = listOf("meaning of ", "define ").firstOrNull { lower.startsWith(it) }
        if (meaningPrefix != null) {
            val target = lower.removePrefix(meaningPrefix).trim()
            val match = WebAppContent.vocabularyDeck.firstOrNull { it.word.equals(target, ignoreCase = true) }
            if (match != null) {
                return "${match.word} (${match.ipa}): ${match.meaningEn} Hindi: ${match.meaningHi}. Example: \"${match.example}\""
            }
            return "Good word to explore! Try using \"$target\" in a short sentence, and I will help refine it."
        }
        return when {
            lower.contains("hindi") || lower.contains("hinglish") ->
                "Bilkul! You can think in Hindi first—try writing one sentence about your day in English."
            lower.endsWith("?") ->
                "Great question! A natural way to phrase that in English is clear and direct. Want to try answering it in 2 sentences?"
            else ->
                "Nice! That sounds natural. Try expanding it with one reason (\"because...\") to build fluency."
        }
    }

    Sheet(
        header = { Top(back, "${coach.geminiVoice} · AI Chat") },
        footer = {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp).imePadding(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Write in English, Hindi or Hinglish") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val clean = draft.trim()
                        if (clean.isNotEmpty()) {
                            messages.add("You" to clean)
                            val reply = replyTo(clean)
                            messages.add("Tutor" to reply)
                            draft = ""
                            if (!p.slowSpeech) vm.voice.speak(reply, coach.geminiVoice, false)
                        }
                    },
                    enabled = draft.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = Sx.Ink),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Send", color = Sx.White)
                }
            }
        }
    ) {
        Gap(8)
        MonoLabel("${coach.geminiVoice} · On-device conversation partner", color = Sx.Muted)
        Gap(12)
        messages.forEach { (sender, text) ->
            val isUser = sender == "You"
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
            ) {
                SxCard(
                    modifier = Modifier.widthIn(max = 280.dp),
                    color = if (isUser) Sx.Ink else Sx.White,
                    borderColor = if (isUser) Sx.Ink else Sx.Line,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text,
                        style = SxType.BodySmall,
                        color = if (isUser) Sx.White else Sx.Ink,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            Gap(8)
        }
    }
}
