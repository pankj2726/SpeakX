package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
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
    val contentPack by vm.contentPack.collectAsStateWithLifecycle()
    val topics = remember(contentPack.grammarTopics) {
        if (contentPack.grammarTopics.isNotEmpty()) contentPack.grammarTopics
        else WebAppContent.grammarTopics.map { g ->
            DsGrammarTopic(
                id = g.id, number = g.number, level = "A2", title = g.title, subtitle = g.subtitle,
                summary = g.subtitle,
                rules = g.slides.map { DsGrammarRule(it.title, "", it.example, it.explanation, it.hindiHint) },
                mistakes = emptyList(),
                practice = g.questions.map { DsGrammarPractice(it.prompt, it.options, it.answer, it.explanation, "") }
            )
        }
    }
    var selectedTopic by remember { mutableStateOf<DsGrammarTopic?>(null) }
    val topic = selectedTopic
    if (topic == null) {
        Sheet(header = {
            SxTopBar(back, trailing = { Chip("${topics.size} guides", background = Sx.BlueWash, foreground = Sx.BlueInk) }) {
                Text("Grammar", style = SxType.TopBar)
            }
        }) {
            Gap(6)
            MonoLabel("Structured study guides · Hindi & Hinglish", color = Sx.BlueInk)
            Gap(4)
            Text("Study clear formulas, common mistakes, and complete interactive drills.", style = SxType.BodySmall, color = Sx.Muted)
            Gap(16)
            topics.forEach { item ->
                SxCard(
                    modifier = Modifier.fillMaxWidth(),
                    color = Sx.White,
                    borderColor = Color(0xFF141413),
                    borderWidth = 1.5.dp,
                    shape = RoundedCornerShape(14.dp),
                    onClick = { selectedTopic = item }
                ) {
                    Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                        Chip(item.number, background = Sx.Ink, foreground = Sx.White)
                        Gutter(12)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    item.title,
                                    style = SxType.CardTitle,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Chip(item.level, background = Sx.WellSoft, foreground = Sx.Muted)
                            }
                            Text(item.subtitle, style = SxType.BodySmall, color = Sx.Muted)
                            MonoLabel("${item.rules.size} rules · ${item.mistakes.size} fixes · ${item.practice.size} Qs", color = Sx.BlueInk)
                        }
                        Icon(SxIcons.ChevronRight, null, Modifier.size(16.dp), tint = Sx.Ink)
                    }
                }
                Gap(10)
            }
            Gap(10)
        }
        return
    }

    val totalRules = topic.rules.size + if (topic.mistakes.isNotEmpty()) 1 else 0
    val totalSteps = totalRules + topic.practice.size
    var step by remember(topic.id) { mutableIntStateOf(0) }
    var chosen by remember(topic.id, step) { mutableStateOf<Int?>(null) }
    var correctCount by remember(topic.id) { mutableIntStateOf(0) }

    Sheet(
        header = { Top({ selectedTopic = null }, topic.title) },
        footer = {
            if (step < totalSteps) {
                val isQuiz = step >= totalRules
                Actions {
                    PrimaryButton(
                        if (step == totalSteps - 1) "Finish" else "Next",
                        onClick = {
                            if (isQuiz && chosen == topic.practice[step - totalRules].answerIndex) correctCount++
                            if (step == totalSteps - 1) vm.showToast("Grammar lesson complete!")
                            step++
                        },
                        enabled = !isQuiz || chosen != null
                    )
                }
            }
        }
    ) {
        if (step < totalSteps) {
            Gap(8)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(totalSteps) { idx ->
                    Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(if (idx <= step) Sx.Ink else Sx.Track))
                }
            }
            Gap(18)
            when {
                step < topic.rules.size -> {
                    val rule = topic.rules[step]
                    MonoLabel("Rule ${step + 1} of ${topic.rules.size} · ${topic.level}", color = Sx.BlueInk)
                    Gap(6)
                    Text(rule.title, style = SxType.Title)
                    if (rule.formula.isNotBlank()) {
                        Gap(10)
                        NoteBox("Formula", labelColor = Sx.Ink, color = Color(0xFFFFF3B0)) {
                            Text(rule.formula, style = SxType.MonoRow, color = Color(0xFF141413))
                        }
                    }
                    Gap(12)
                    SxCard(Modifier.fillMaxWidth(), Sx.CardSoft) {
                        Text(rule.example, style = SxType.Title.copy(fontSize = 18.sp, fontStyle = FontStyle.Italic), modifier = Modifier.padding(16.dp))
                    }
                    Gap(12)
                    Text(rule.explanationEn, style = SxType.Body)
                    if (p.anchorLanguage != AnchorLanguage.ENGLISH && rule.hindiHint.isNotBlank()) {
                        Gap(12)
                        NoteBox("Hindi / Hinglish insight", labelColor = Sx.BlueInk, color = Sx.WellSoft) {
                            Text(rule.hindiHint, style = SxType.BodySmall)
                        }
                    }
                }
                step < totalRules -> {
                    MonoLabel("Common mistakes to avoid", color = Sx.Red)
                    Gap(6)
                    Text("Wrong → Right Fixes", style = SxType.Title)
                    Gap(14)
                    topic.mistakes.forEach { m ->
                        SxCard(Modifier.fillMaxWidth(), Sx.White, Sx.Line, shape = RoundedCornerShape(14.dp)) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("✕  ${m.wrong}", style = SxType.Body, color = Sx.Red)
                                Text("✓  ${m.right}", style = SxType.CardTitle, color = Sx.Green)
                                Text(m.why, style = SxType.BodySmall, color = Sx.Muted)
                            }
                        }
                        Gap(10)
                    }
                }
                else -> {
                    val q = topic.practice[step - totalRules]
                    MonoLabel("Practice ${step - totalRules + 1} of ${topic.practice.size}", color = Sx.BlueInk)
                    Gap(8)
                    Text(q.prompt, style = SxType.Title)
                    Gap(14)
                    q.options.forEachIndexed { idx, opt ->
                        val picked = chosen == idx
                        val isRight = idx == q.answerIndex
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
                                RadioDot(picked); Gutter(10); Text(opt, style = SxType.Option, modifier = Modifier.weight(1f))
                            }
                        }
                        Gap(8)
                    }
                    if (chosen != null) {
                        Gap(6)
                        NoteBox("Why?") { Hint(q.explanationEn, q.explanationHi, p.anchorLanguage) }
                    }
                }
            }
        } else {
            Gap(28)
            SxCard(Modifier.fillMaxWidth(), Sx.CardSoft) {
                Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    StatusBadge(true); Gap(12)
                    Text("Lesson mastered!", style = SxType.Display); Gap(6)
                    Text("You scored $correctCount of ${topic.practice.size} right.", style = SxType.Body, color = Sx.Muted); Gap(16)
                    PrimaryButton("Back to Grammar", { selectedTopic = null })
                }
            }
        }
    }
}

/**
 * Full offline-first Dictionary + Idioms library (#28 in UI_FEEDBACK_LOCK.md).
 * Searches bundled/GitHub `content/v1/dictionary.json` (English, Hindi, Hinglish, synonyms)
 * AND triggers live `dictionaryapi.dev` + MyMemory EN→HI lookup for any word online.
 */
@Composable
fun VocabularyBuilderScreen(vm: SpeakXViewModel, p: UserProfile, open: (Page) -> Unit, back: () -> Unit) {
    val contentPack by vm.contentPack.collectAsStateWithLifecycle()
    val savedWords by vm.savedWords.collectAsStateWithLifecycle()
    val lookupResult by vm.lookupResult.collectAsStateWithLifecycle()
    val lookupLoading by vm.lookupLoading.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var tab by rememberSaveable { mutableStateOf("Words") }
    var activeWord by remember { mutableStateOf<DsDictionaryEntry?>(null) }

    val filteredWords = remember(contentPack.dictionary, query) {
        ContentDatastore.searchDictionary(contentPack.dictionary, query)
    }
    val filteredIdioms = remember(contentPack.idioms, query) {
        val q = query.trim()
        if (q.isEmpty()) contentPack.idioms
        else contentPack.idioms.filter {
            it.english.contains(q, true) || it.hindiMeaning.contains(q, true) ||
                it.hinglishExplanation.contains(q, true) || it.meaningEn.contains(q, true)
        }
    }

    fun isSaved(word: String): Boolean = savedWords.any { it.word.equals(word, ignoreCase = true) }

    fun toggleDictEntry(w: DsDictionaryEntry) {
        vm.toggleSaveWord(
            WordLookupResult(
                word = w.english, ipa = w.ipa, partOfSpeech = w.partOfSpeech,
                definition = w.meaningEn, translation = w.hindiMeaning,
                targetLanguage = p.anchorLanguage.short, example = w.example
            ),
            "SpeakX Dictionary"
        )
    }

    Sheet(header = {
        SxTopBar(back, trailing = {
            Chip("${savedWords.size} saved", background = Sx.WellSoft, foreground = Sx.Ink)
        }) { Text("Dictionary", style = SxType.TopBar) }
    }) {
        Gap(8)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search English, Hindi, or Hinglish…", style = SxType.BodySmall) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
            SxCard(
                color = Sx.Ink,
                borderColor = Sx.Ink,
                shape = RoundedCornerShape(12.dp),
                onClick = { if (query.isNotBlank()) vm.lookupWord(query) }
            ) {
                Text("Look up", style = SxType.ButtonSmall, color = Sx.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp))
            }
        }
        Gap(12)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Words (${filteredWords.size})", "Idioms (${filteredIdioms.size})").forEachIndexed { idx, label ->
                val key = if (idx == 0) "Words" else "Idioms"
                val chosen = tab == key
                SxCard(
                    modifier = Modifier.weight(1f),
                    color = if (chosen) Sx.Ink else Sx.CardSoft,
                    borderColor = if (chosen) Sx.Ink else Sx.Line,
                    shape = RoundedCornerShape(12.dp),
                    onClick = { tab = key }
                ) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                        Text(label, style = SxType.ButtonSmall, color = if (chosen) Sx.White else Sx.Ink)
                    }
                }
            }
        }
        Gap(12)
        if (tab == "Words") {
            if (filteredWords.isEmpty()) {
                SxCard(Modifier.fillMaxWidth(), Sx.WellSoft) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Not in offline dictionary", style = SxType.CardTitle)
                        Text("Tap “Look up” to search the live online dictionary & Hindi translation for “$query”.", style = SxType.BodySmall, color = Sx.Muted)
                        PrimaryButton("Look up “$query” online", { vm.lookupWord(query) })
                    }
                }
            } else {
                filteredWords.forEach { w ->
                    SxCard(
                        modifier = Modifier.fillMaxWidth(),
                        color = Sx.White,
                        borderColor = Sx.Line,
                        shape = RoundedCornerShape(14.dp),
                        onClick = { activeWord = w }
                    ) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            WordArtBadge(artKey = w.artKey, wordFallback = w.english, size = 46.dp)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(w.english, style = SxType.CardTitle.copy(fontSize = 15.sp))
                                    Text(w.partOfSpeech, style = SxType.BodySmall.copy(fontSize = 11.sp), color = Sx.Muted)
                                }
                                Text(w.hindiMeaning, style = SxType.Hindi.copy(fontSize = 13.sp), color = Sx.BlueInk)
                                Text(w.meaningEn, style = SxType.BodySmall.copy(fontSize = 11.5.sp), color = Sx.Muted, maxLines = 1)
                            }
                            SxCard(Modifier.size(34.dp), Sx.Well, Sx.Line, shape = CircleShape, onClick = { vm.pronounceWord(w.english) }) {
                                Icon(SxIcons.Volume, "Hear ${w.english}", Modifier.align(Alignment.Center).size(15.dp))
                            }
                        }
                    }
                    Gap(8)
                }
            }
        } else {
            filteredIdioms.forEach { idm ->
                SxCard(
                    modifier = Modifier.fillMaxWidth(),
                    color = Sx.White,
                    borderColor = Sx.Line,
                    shape = RoundedCornerShape(14.dp),
                    onClick = { vm.pronounceWord(idm.english) }
                ) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        WordArtBadge(artKey = idm.artKey, wordFallback = idm.english, size = 44.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(idm.english, style = SxType.CardTitle)
                                Chip(idm.register, background = Sx.WellSoft, foreground = Sx.Muted)
                            }
                            Text(idm.hindiMeaning, style = SxType.Hindi.copy(fontSize = 13.sp), color = Sx.BlueInk)
                            Text(idm.hinglishExplanation, style = SxType.BodySmall.copy(fontSize = 11.5.sp), color = Sx.Muted)
                            Text("“${idm.example}”", style = SxType.BodySmall.copy(fontSize = 11.sp, fontStyle = FontStyle.Italic), color = Sx.InkSoft)
                        }
                    }
                }
                Gap(8)
            }
        }
        Gap(10)
        OutlineButton("Personal notebook (${savedWords.size} saved words)", { open(Page.LIBRARY) })
        Gap(14)
    }

    activeWord?.let { w ->
        AlertDialog(
            onDismissRequest = { activeWord = null },
            containerColor = Sx.White,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    WordArtBadge(artKey = w.artKey, wordFallback = w.english, size = 50.dp)
                    Column {
                        Text(w.english, style = SxType.Title)
                        Text("${w.ipa} · ${w.partOfSpeech} · ${w.level}", style = SxType.BodySmall, color = Sx.Muted)
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(w.meaningEn, style = SxType.Body)
                    Text("Hindi: ${w.hindiMeaning}", style = SxType.Hindi, color = Sx.BlueInk)
                    Text("Hinglish: ${w.hinglishExplanation}", style = SxType.BodySmall, color = Sx.InkSoft)
                    if (w.synonyms.isNotEmpty()) Text("Synonyms: ${w.synonyms.joinToString(" · ")}", style = SxType.BodySmall, color = Sx.Muted)
                    if (w.antonyms.isNotEmpty()) Text("Antonyms: ${w.antonyms.joinToString(" · ")}", style = SxType.BodySmall, color = Sx.Muted)
                    NoteBox("Example", color = Sx.WellSoft) {
                        Text("“${w.example}”", style = SxType.BodySmall.copy(fontStyle = FontStyle.Italic))
                        if (w.exampleHi.isNotBlank()) { Gap(4); Text(w.exampleHi, style = SxType.Hindi.copy(fontSize = 12.sp), color = Sx.Muted) }
                    }
                }
            },
            dismissButton = { TextButton(onClick = { vm.pronounceWord(w.english) }) { Text("Hear") } },
            confirmButton = {
                TextButton(onClick = { toggleDictEntry(w) }) {
                    Text(if (isSaved(w.english)) "Remove" else "Save")
                }
            }
        )
    }

    lookupResult?.let { result ->
        val cleanId = WordLookupHelper.cleanWord(result.word).ifBlank { result.word.lowercase() }
        val saved = savedWords.any { it.id.equals(cleanId, ignoreCase = true) }
        WordActionSheet(
            result = result,
            loading = lookupLoading,
            isSaved = saved,
            onPronounce = { vm.pronounceWord(result.word) },
            onToggleSave = { vm.toggleSaveWord(result, "Dictionary Search") },
            onDismiss = vm::clearLookup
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
