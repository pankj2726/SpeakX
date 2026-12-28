package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import kotlinx.coroutines.launch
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
            Text(markup("Grammar, made *clear.*"), style = SxType.Display.copy(fontSize = 31.sp, lineHeight = 34.sp), color = Sx.Ink)
            Gap(5)
            Text("Formulas, common mistakes and interactive drills.", style = SxType.Body, color = Sx.Muted)
            Gap(13)
            Box(
                modifier = Modifier.fillMaxWidth().height(128.dp).clip(RoundedCornerShape(16.dp)).background(Sx.ProtoYellow),
                contentAlignment = Alignment.Center
            ) {
                EditorialSvgArt(
                    resId = com.example.R.drawable.ill_lib_grammar,
                    contentDescription = "Grammar guides",
                    width = 180.dp
                )
            }
            Gap(16)
            val guideArts = listOf(
                com.example.R.drawable.ill_lib_grammar,
                com.example.R.drawable.ill_c02_l1,
                com.example.R.drawable.ill_c03_l1,
                com.example.R.drawable.ill_c04_l1,
                com.example.R.drawable.ill_c05_l1,
                com.example.R.drawable.ill_c06_l1,
                com.example.R.drawable.ill_c07_l1,
                com.example.R.drawable.ill_c08_l1
            )
            topics.forEachIndexed { tIdx, item ->
                SxCard(
                    modifier = Modifier.fillMaxWidth(),
                    color = Sx.White,
                    borderColor = Sx.Line,
                    borderWidth = 1.dp,
                    shape = RoundedCornerShape(13.dp),
                    onClick = { selectedTopic = item }
                ) {
                    Row(Modifier.fillMaxWidth().padding(11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                        EditorialSvgArt(
                            resId = guideArts[tIdx % guideArts.size],
                            contentDescription = null,
                            width = 53.dp
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    item.title,
                                    style = SxType.CardTitle.copy(fontSize = 14.5.sp),
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Chip(item.level, background = Sx.WellSoft, foreground = Sx.Muted)
                            }
                            Text(item.subtitle, style = SxType.BodySmall, color = Sx.Muted, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                        Text("›", style = SxType.Title.copy(fontSize = 20.sp), color = Sx.Muted)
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
                        NoteBox("Formula", labelColor = Sx.InkSoft, color = Sx.ProtoYellow) {
                            Text(rule.formula, style = SxType.MonoRow, color = Sx.Ink)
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
                    Gap(14)
                    val gScope = rememberCoroutineScope()
                    var gQuestion by remember(topic.id, step) { mutableStateOf("") }
                    var gAnswer by remember(topic.id, step) { mutableStateOf<String?>(null) }
                    var gError by remember(topic.id, step) { mutableStateOf<String?>(null) }
                    var gLoading by remember(topic.id, step) { mutableStateOf(false) }
                    SxCard(Modifier.fillMaxWidth(), Sx.White, Sx.Line, shape = RoundedCornerShape(14.dp)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            MonoLabel("Ask Gemini about this rule", color = Sx.BlueInk)
                            ProtoTextField(
                                value = gQuestion,
                                onValueChange = { gQuestion = it; gError = null },
                                placeholder = "e.g. Give me 2 office examples in Hinglish…",
                                singleLine = false,
                                minHeight = 52.dp
                            )
                            PrimaryButton(
                                text = if (gLoading) "Thinking…" else "Ask Gemini",
                                enabled = gQuestion.isNotBlank() && !gLoading,
                                onClick = {
                                    val q = gQuestion.trim()
                                    gLoading = true
                                    gError = null
                                    gScope.launch {
                                        val prompt = "Grammar topic: ${topic.title} — Rule: ${rule.title} (${rule.example}). Learner question: $q"
                                        when (val res = vm.tutorService.replyWithActivity(
                                            turns = listOf(true to prompt),
                                            level = p.cefrLevel,
                                            lessonTopic = topic.title,
                                            anchor = p.anchorLanguage
                                        )) {
                                            is TutorResult.Success -> gAnswer = res.value.text
                                            is TutorResult.Failure -> gError = res.error.userMessage
                                        }
                                        gLoading = false
                                    }
                                }
                            )
                            gError?.let { Text(it, style = SxType.BodySmall, color = Sx.Red) }
                            gAnswer?.let {
                                NoteBox("Gemini coach", labelColor = Sx.Green, color = Sx.GreenSoft) {
                                    Text(it, style = SxType.BodySmall, color = Sx.Ink)
                                }
                            }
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
                        ProtoChoiceCard(
                            selected = picked && !showResult,
                            correct = showResult && isRight,
                            wrong = showResult && picked && !isRight,
                            onClick = { if (chosen == null) chosen = idx }
                        ) {
                            RadioDot(if (showResult) isRight else picked)
                            Text(opt, style = SxType.Option, modifier = Modifier.weight(1f))
                        }
                        Gap(9)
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
 * Seamless, unbounded, 5-category Expression Library (Words, Idioms, Slangs, Unique Terms, Phrases).
 * Combines bundled/synced `content/v1` + `content/v2` shards with live `speakx-library` backend search,
 * 300ms debounced queries, CEFR/Register filters, age-tier safety gating, CC attribution chips,
 * Report Item action, TTS playback, and one-tap SM-2 Notebook save.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VocabularyBuilderScreen(vm: SpeakXViewModel, p: UserProfile, open: (Page) -> Unit, back: () -> Unit, initialCategory: LibraryCategory = LibraryCategory.ALL) {
    val contentPack by vm.contentPack.collectAsStateWithLifecycle()
    val savedWords by vm.savedWords.collectAsStateWithLifecycle()
    val lookupResult by vm.lookupResult.collectAsStateWithLifecycle()
    val lookupLoading by vm.lookupLoading.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    val store = remember { SpeakXStore(context) }
    var hiddenIds by remember { mutableStateOf(store.hiddenLibraryIds()) }
    var query by rememberSaveable { mutableStateOf("") }
    var debouncedQuery by remember { mutableStateOf("") }
    var activeCategory by rememberSaveable { mutableStateOf(initialCategory) }
    var selectedCefr by rememberSaveable { mutableStateOf("All") }
    var selectedRegister by rememberSaveable { mutableStateOf("All") }
    var prefix by rememberSaveable { mutableStateOf("") }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var displayLimit by rememberSaveable { mutableIntStateOf(40) }
    var remoteEntries by remember { mutableStateOf<List<LibraryEntry>>(emptyList()) }
    var endlessWords by remember { mutableStateOf<List<LibraryEntry>>(emptyList()) }
    var loadedLetters by remember { mutableStateOf<Set<Char>>(emptySet()) }
    var endlessLoading by remember { mutableStateOf(false) }
    val dictionary = activeCategory == LibraryCategory.ALL || activeCategory == LibraryCategory.WORDS
    val sectionName = when (activeCategory) {
        LibraryCategory.ALL, LibraryCategory.WORDS -> "Dictionary"
        LibraryCategory.SLANGS -> "Slang"
        else -> activeCategory.label
    }
    var remoteLoading by remember { mutableStateOf(false) }
    var activeEntry by remember { mutableStateOf<LibraryEntry?>(null) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val offlineCatalog = remember(contentPack, p.age, hiddenIds) {
        SeamlessLibraryRepository.loadOfflineCatalog(context, contentPack, p.age)
            .filterNot { it.id in hiddenIds }
    }

    LaunchedEffect(query) {
        kotlinx.coroutines.delay(300L)
        debouncedQuery = query.trim()
        displayLimit = 40
    }

    LaunchedEffect(debouncedQuery, activeCategory, selectedRegister, selectedCefr, prefix) {
        displayLimit = 40
        listState.scrollToItem(0)
    }
    LaunchedEffect(debouncedQuery, activeCategory, p.age) {
        remoteEntries = emptyList()
        if (debouncedQuery.length >= 2 && activeCategory != LibraryCategory.SLANGS) {
            remoteLoading = true
            remoteEntries = SeamlessLibraryRepository.searchRemote(debouncedQuery, activeCategory, p.age)
            remoteLoading = false
        } else {
            remoteEntries = emptyList()
            remoteLoading = false
        }
    }

    fun loadNextEndlessLetter(target: Char? = null) {
        if (endlessLoading || !dictionary || debouncedQuery.isNotBlank()) return
        val nextChar = target ?: ('a'..'z').firstOrNull { it !in loadedLetters } ?: return
        if (nextChar in loadedLetters) return
        coroutineScope.launch {
            endlessLoading = true
            val batch = SeamlessLibraryRepository.fetchEndlessLetterBatch(nextChar, max = 45)
            loadedLetters = loadedLetters + nextChar
            if (batch.isNotEmpty()) {
                endlessWords = (endlessWords + batch).distinctBy { it.term.lowercase() }
            }
            endlessLoading = false
        }
    }

    val mergedResults = remember(offlineCatalog, remoteEntries, endlessWords, hiddenIds, prefix, debouncedQuery, activeCategory, selectedCefr, selectedRegister) {
        val combined = (offlineCatalog + remoteEntries + endlessWords).distinctBy { "${it.category.wire}:${it.term.lowercase()}" }
        combined.filter { e ->
            e.id !in hiddenIds && e.term.startsWith(prefix, true) && (activeCategory == LibraryCategory.ALL || e.category == activeCategory) &&
                (selectedCefr == "All" || e.cefr.equals(selectedCefr, ignoreCase = true)) &&
                (selectedRegister == "All" || e.register.equals(selectedRegister, ignoreCase = true)) &&
                (debouncedQuery.isBlank() ||
                    e.term.contains(debouncedQuery, true) ||
                    e.meaningEn.contains(debouncedQuery, true) ||
                    e.hindiMeaning.contains(debouncedQuery, true) ||
                    e.hinglishExplanation.contains(debouncedQuery, true) ||
                    e.tags.any { it.contains(debouncedQuery, true) } ||
                    e.synonyms.any { it.contains(debouncedQuery, true) })
        }.sortedWith(compareBy<LibraryEntry> {
            when {
                it.term.equals(debouncedQuery, true) -> 0
                it.term.startsWith(debouncedQuery, true) -> 1
                else -> 2
            }
        }.thenBy { it.term.lowercase() })
    }

    val visibleItems = remember(mergedResults, displayLimit) { mergedResults.take(displayLimit) }

    // True endless scroll trigger: grow window & stream next A-Z batch from Datamuse!
    val nearBottom by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && last >= total - 5
        }
    }
    LaunchedEffect(nearBottom, mergedResults.size, debouncedQuery, activeCategory, displayLimit) {
        if (nearBottom) {
            if (displayLimit < mergedResults.size) {
                displayLimit += 40
            } else if (debouncedQuery.isBlank() && prefix.isBlank()) {
                loadNextEndlessLetter()
            }
        }
    }

    fun isSaved(term: String): Boolean = savedWords.any { it.word.equals(term, ignoreCase = true) }

    fun toggleSaveEntry(e: LibraryEntry) {
        vm.toggleSaveWord(
            WordLookupResult(
                word = e.term,
                ipa = e.ipa,
                partOfSpeech = e.pos.ifBlank { e.category.label },
                definition = e.meaningEn,
                translation = e.hindiMeaning.ifBlank { e.hinglishExplanation },
                targetLanguage = p.anchorLanguage.short,
                example = e.example
            ),
            "SpeakX ${e.category.label}"
        )
    }

    Column(Modifier.fillMaxSize()) {
        SxTopBar(back, trailing = {
            Chip("${savedWords.size} saved", background = Sx.WellSoft, foreground = Sx.Ink)
        }) { Text(sectionName, style = SxType.TopBar) }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "dict_header") {
                    Column {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ProtoTextField(
                                value = query,
                                onValueChange = { query = it },
                                placeholder = "Search ${sectionName.lowercase()}…",
                                modifier = Modifier.weight(1f)
                            )
                            if (dictionary && query.isNotBlank()) ProtoIconButton(
                                icon = SxIcons.Search, contentDescription = "Look up online", onClick = { vm.lookupWord(query) }
                            )
                            if (query.isNotEmpty()) ProtoIconButton(
                                icon = SxIcons.Close, contentDescription = "Clear search", onClick = { query = "" }
                            )
                        }
                        if (remoteLoading || endlessLoading) {
                            Gap(6)
                            LinearProgressIndicator(Modifier.fillMaxWidth())
                        }
                        Gap(10)
                        // Exact SpeakX_Colour_Prototype.html horizontal scrollable `.pillrow`
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            LibraryCategory.entries.forEach { cat ->
                                ProtoPill(
                                    text = if (cat == LibraryCategory.SLANGS) "Slang" else cat.label,
                                    selected = activeCategory == cat,
                                    onClick = {
                                        prefix = ""
                                        activeCategory = cat
                                        activeEntry = null
                                        selectedRegister = "All"
                                        selectedCefr = "All"
                                        remoteEntries = emptyList()
                                        displayLimit = 40
                                    }
                                )
                            }
                        }
                        Gap(4)
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${mergedResults.size} entries", style = SxType.BodySmall, color = Sx.Muted)
                            TextButton(onClick = { showFilters = !showFilters }) {
                                Text(if (showFilters) "Hide ↑" else if (prefix.isNotEmpty()) "Filters · $prefix" else "Filters ↓", style = SxType.ButtonSmall, color = Sx.Ink)
                            }
                        }
                        Gap(6)
                        if (query.isBlank() && !showFilters) {
                            val art = when (activeCategory) {
                                LibraryCategory.IDIOMS -> com.example.R.drawable.ill_game_idiom_clues
                                LibraryCategory.SLANGS -> com.example.R.drawable.ill_ch_idioms_slangs_expressions
                                else -> com.example.R.drawable.ill_lib_dictionary
                            }
                            val tip = when (activeCategory) {
                                LibraryCategory.IDIOMS -> "What does it really mean?"
                                LibraryCategory.SLANGS -> "How friends say it"
                                LibraryCategory.PHRASES -> "Everyday phrases"
                                else -> "Find the right word"
                            }
                            SxCard(Modifier.fillMaxWidth(), if (dictionary) Sx.BlueWash else Sx.ProtoLav) {
                                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    EditorialSvgArt(art, null, 90.dp)
                                    Text(tip, style = SxType.Title, color = Sx.Ink, modifier = Modifier.weight(1f).padding(start = 12.dp))
                                }
                            }
                        }
                        if (showFilters) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ProtoPill("A–Z", prefix.isEmpty(), { prefix = "" })
                                    ('A'..'Z').forEach { letter ->
                                        ProtoPill(letter.toString(), prefix == letter.toString(), {
                                            prefix = if (prefix == letter.toString()) "" else letter.toString()
                                            if (prefix.isNotEmpty()) loadNextEndlessLetter(letter.lowercaseChar())
                                        })
                                    }
                                }
                                MonoLabel("CEFR Level", color = Sx.Muted)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    (listOf("All") + CefrLevels).forEach { lvl ->
                                        ProtoPill(
                                            text = lvl,
                                            selected = selectedCefr == lvl,
                                            onClick = { selectedCefr = lvl }
                                        )
                                    }
                                }
                                MonoLabel("Register", color = Sx.Muted)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf("All", "formal", "neutral", "casual", "slang", "literary", "indian_english").forEach { reg ->
                                        ProtoPill(
                                            text = reg.replace('_', ' '),
                                            selected = selectedRegister == reg,
                                            onClick = { selectedRegister = reg }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (visibleItems.isEmpty()) {
                    item(key = "dict_empty") {
                        SxCard(Modifier.fillMaxWidth(), Sx.WellSoft) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    if (activeCategory == LibraryCategory.SLANGS) "No matching approved slang"
                                    else "No local match found",
                                    style = SxType.CardTitle
                                )
                                Text(
                                    if (activeCategory == LibraryCategory.SLANGS) "Try another expression or clear your filters."
                                    else "Try another spelling or clear your filters.",
                                    style = SxType.BodySmall,
                                    color = Sx.Muted
                                )
                                OutlineButton("Reset filters", {
                                    prefix = ""
                                    query = ""
                                    selectedCefr = "All"
                                    selectedRegister = "All"
                                })
                                if (dictionary && query.isNotBlank()) {
                                    PrimaryButton("Search “$query” live", { vm.lookupWord(query) })
                                }
                            }
                        }
                    }
                } else {
                    items(visibleItems, key = { "${it.category.wire}:${it.term.lowercase()}" }) { entry ->
                        SxCard(
                            modifier = Modifier.fillMaxWidth(),
                            color = Sx.White,
                            borderColor = Sx.Line,
                            shape = RoundedCornerShape(14.dp),
                            onClick = { activeEntry = entry }
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            entry.term,
                                            style = SxType.CardTitle.copy(fontSize = 15.5.sp, lineHeight = 20.sp),
                                            color = Sx.Ink,
                                            maxLines = 2,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f).padding(end = 6.dp)
                                        )
                                        if (activeCategory == LibraryCategory.ALL) Chip(entry.category.label, background = Sx.WellSoft, foreground = Sx.Ink)
                                    }
                                    if (entry.hindiMeaning.isNotBlank()) {
                                        Text(entry.hindiMeaning, style = SxType.Hindi.copy(fontSize = 13.5.sp), color = Sx.BlueInk)
                                    }
                                    Text(
                                        entry.meaningEn,
                                        style = SxType.BodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                                        color = Sx.Muted,
                                        maxLines = 2,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                }
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    ProtoIconButton(
                                        icon = SxIcons.Volume,
                                        contentDescription = "Hear ${entry.term}",
                                        onClick = { vm.pronounceWord(entry.term) }
                                    )
                                    val savedEntry = isSaved(entry.term)
                                    ProtoIconButton(
                                        icon = if (savedEntry) SxIcons.BookmarkFilled else SxIcons.Bookmark,
                                        contentDescription = if (savedEntry) "Remove ${entry.term}" else "Save ${entry.term}",
                                        onClick = { toggleSaveEntry(entry) }
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "dict_footer") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (dictionary && prefix.isBlank() && debouncedQuery.isBlank() && loadedLetters.size < 26) {
                            OutlineButton(
                                text = if (endlessLoading) "Loading more words…" else "Load next A–Z words (${loadedLetters.size}/26 online)",
                                onClick = { loadNextEndlessLetter() }
                            )
                        }
                        OutlineButton("Personal notebook (${savedWords.size} saved)", { open(Page.LIBRARY) })
                    }
                }
            }

        }
    }

    activeEntry?.let { e ->
        val attr = e.attributions.firstOrNull()
        val uriCtx = androidx.compose.ui.platform.LocalContext.current
        AlertDialog(
            onDismissRequest = { activeEntry = null },
            containerColor = Sx.Paper,
            shape = RoundedCornerShape(24.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    WordArtBadge(artKey = e.artKey, wordFallback = e.term, size = 48.dp)
                    Column {
                        Text(e.term, style = SxType.Title)
                        Text("${e.category.label} · ${e.cefr} · ${e.register.replace('_', ' ')}", style = SxType.BodySmall, color = Sx.Muted)
                    }
                }
            },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (e.ipa.isNotBlank()) MonoLabel(e.ipa, color = Sx.Muted)
                    Text(e.meaningEn, style = SxType.Body)
                    if (e.hindiMeaning.isNotBlank()) Text("Hindi: ${e.hindiMeaning}", style = SxType.Hindi, color = Sx.BlueInk)
                    if (e.hinglishExplanation.isNotBlank()) Text("Hinglish: ${e.hinglishExplanation}", style = SxType.BodySmall, color = Sx.InkSoft)
                    if (e.synonyms.isNotEmpty()) Text("Synonyms: ${e.synonyms.joinToString(" · ")}", style = SxType.BodySmall, color = Sx.Muted)
                    if (e.example.isNotBlank()) {
                        NoteBox("Example", color = Sx.WellSoft) {
                            Text("“${e.example}”", style = SxType.BodySmall.copy(fontStyle = FontStyle.Italic))
                            if (e.exampleHi.isNotBlank()) { Gap(4); Text(e.exampleHi, style = SxType.Hindi.copy(fontSize = 12.sp), color = Sx.Muted) }
                        }
                    }
                    if (attr != null) {
                        Text(
                            "Source: ${attr.provider} · ${attr.licenseSpdx}",
                            style = SxType.Label,
                            color = Sx.BlueInk,
                            modifier = Modifier.clickable {
                                if (attr.licenseUrl.startsWith("https://")) {
                                    runCatching {
                                        uriCtx.startActivity(
                                            android.content.Intent(
                                                android.content.Intent.ACTION_VIEW,
                                                android.net.Uri.parse(attr.licenseUrl)
                                            )
                                        )
                                    }
                                }
                            }
                        )
                    }
                    TextButton(onClick = {
                        hiddenIds = store.hideLibraryId(e.id)
                        activeEntry = null
                        vm.showToast("Entry hidden and flagged for review.")
                    }) {
                        Text("Report / Hide entry", color = Sx.Red, style = SxType.ButtonSmall)
                    }
                }
            },
            dismissButton = { TextButton(onClick = { vm.pronounceWord(e.term) }) { Text("Hear") } },
            confirmButton = {
                TextButton(onClick = { toggleSaveEntry(e) }) {
                    Text(if (isSaved(e.term)) "Remove" else "Save")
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
            onPronounce = { vm.pronounceWordWithAudio(result.word, result.audioUrl) },
            onToggleSave = { vm.toggleSaveWord(result, "Dictionary Search") },
            onDismiss = vm::clearLookup
        )
    }
}

@Composable
fun TranslateStudioScreen(vm: SpeakXViewModel, p: UserProfile, back: () -> Unit) {
    var items by remember { mutableStateOf(WebAppContent.translateExercises) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    var draft by rememberSaveable(index) { mutableStateOf("") }
    var feedback by remember(index) { mutableStateOf<Pair<Boolean, String>?>(null) }
    var showHint by remember(index) { mutableStateOf(false) }
    var genLoading by remember { mutableStateOf(false) }
    var genError by remember { mutableStateOf<String?>(null) }

    val current = items[index % items.size]
    val liveLookup by vm.lookupResult.collectAsStateWithLifecycle()
    val liveLoading by vm.lookupLoading.collectAsStateWithLifecycle()
    var instantInput by rememberSaveable { mutableStateOf("") }

    val scope = rememberCoroutineScope()
    var grammarIssues by remember { mutableStateOf<List<GrammarIssue>>(emptyList()) }
    var grammarChecking by remember { mutableStateOf(false) }
    var reverseMatches by remember { mutableStateOf<List<String>>(emptyList()) }
    var tatoebaPairs by remember { mutableStateOf<List<BilingualSentencePair>>(emptyList()) }
    var tatoebaLoading by remember { mutableStateOf(true) }
    var tatoebaAttempt by remember { mutableIntStateOf(0) }
    LaunchedEffect(tatoebaAttempt) {
        tatoebaLoading = true
        tatoebaPairs = ExtendedPublicApis.fetchTatoebaPairs(query = "English", limit = 6)
        tatoebaLoading = false
    }

    Sheet(header = { SxTopBar(back, trailing = { MonoLabel("${index + 1} of ${items.size}") }) { Text("Translate This", style = SxType.TopBar) } }) {
        Gap(8)
        // Exact SpeakX_Colour_Prototype.html `card tint-blue` hero translator
        SxCard(Modifier.fillMaxWidth(), Sx.BlueSoft, Sx.BlueSoft, borderWidth = 0.dp, shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.fillMaxWidth().height(110.dp), contentAlignment = Alignment.Center) {
                    EditorialSvgArt(resId = com.example.R.drawable.ill_lib_translate, contentDescription = "Translate", width = 165.dp)
                }
                Text(markup("Find the *natural* phrase."), style = SxType.Title.copy(fontSize = 24.sp), color = Sx.Ink)
                ProtoTextField(
                    value = instantInput,
                    onValueChange = { instantInput = it; grammarIssues = emptyList() },
                    placeholder = "Type English, Hindi or Hinglish…",
                    singleLine = false,
                    minHeight = 68.dp
                )
                Text("English ↔ Hindi works offline after the first download. Hinglish uses Gemini.", style = SxType.BodySmall, color = Sx.Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    PrimaryButton(
                        if (liveLoading) "Translating…" else "Translate",
                        onClick = { vm.lookupWord(instantInput, translatePhrase = true) },
                        enabled = instantInput.isNotBlank() && !liveLoading,
                        modifier = Modifier.weight(1f)
                    )
                    OutlineButton(
                        if (grammarChecking) "Checking…" else "Grammar",
                        onClick = {
                            scope.launch {
                                grammarChecking = true
                                grammarIssues = PublicApisClient.checkGrammar(instantInput)
                                grammarChecking = false
                                if (grammarIssues.isEmpty()) vm.showToast("Looks clean! No grammar issues found.")
                            }
                        },
                        modifier = Modifier.weight(0.75f),
                        enabled = instantInput.trim().length >= 3 && !grammarChecking,
                        borderColor = Sx.ProtoBtnOutline,
                        height = 48.dp
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlineButton(
                        "Find word by meaning",
                        onClick = {
                            scope.launch {
                                reverseMatches = ExtendedPublicApis.reverseDictionaryLookup(instantInput, maxResults = 5)
                                if (reverseMatches.isEmpty()) vm.showToast("Try describing the meaning in English.")
                            }
                        },
                        enabled = instantInput.trim().length >= 3,
                        modifier = Modifier.weight(1f),
                        borderColor = Sx.ProtoBtnOutline,
                        height = 48.dp
                    )
                    if (instantInput.isNotBlank()) {
                        OutlineButton("Clear", onClick = {
                            instantInput = ""
                            grammarIssues = emptyList()
                            reverseMatches = emptyList()
                            vm.clearLookup()
                        }, modifier = Modifier.weight(0.45f), borderColor = Sx.ProtoBtnOutline, height = 48.dp)
                    }
                }
                if (grammarIssues.isNotEmpty()) {
                    SxCard(Modifier.fillMaxWidth(), Sx.White, Sx.Line) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MonoLabel("Grammar Check · LanguageTool", color = Sx.Red)
                            grammarIssues.take(3).forEach { issue ->
                                Text(issue.message, style = SxType.BodySmall, color = Sx.Ink)
                                if (issue.replacements.isNotEmpty()) {
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        issue.replacements.forEach { fix ->
                                            Chip(
                                                "Use: $fix",
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clickable {
                                                        val start = issue.offset.coerceIn(0, instantInput.length)
                                                        val end = (issue.offset + issue.length).coerceIn(start, instantInput.length)
                                                        instantInput = instantInput.replaceRange(start, end, fix)
                                                        grammarIssues = emptyList()
                                                    },
                                                background = Sx.GreenSoft,
                                                foreground = Sx.Green
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (reverseMatches.isNotEmpty()) {
                    SxCard(Modifier.fillMaxWidth(), Sx.White, Sx.Line) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MonoLabel("Reverse Dictionary · Datamuse", color = Sx.BlueInk)
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                reverseMatches.forEach { w ->
                                    Chip(
                                        w,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable { vm.lookupWord(w) },
                                        background = Sx.WellSoft,
                                        foreground = Sx.Ink
                                    )
                                }
                            }
                        }
                    }
                }
                liveLookup?.let { res ->
                    if (res.word.isNotBlank()) {
                        SxCard(Modifier.fillMaxWidth(), Sx.White, Sx.Line) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Chip(res.detectedScript.label, background = Sx.WellSoft, foreground = Sx.Ink)
                                    if (res.sourceLabel.isNotBlank()) {
                                        Chip(res.sourceLabel, background = Sx.GreenSoft, foreground = Sx.Green)
                                    }
                                }
                                Text(
                                    res.translation.ifBlank { res.error.orEmpty() },
                                    style = SxType.CardTitle.copy(fontSize = 16.sp),
                                    color = if (res.translation.isNotBlank()) Sx.Ink else Sx.Red
                                )
                                if (res.literalNote.isNotBlank()) {
                                    Text(res.literalNote, style = SxType.BodySmall, color = Sx.Muted)
                                }
                            }
                        }
                    }
                }
            }
        }
        Gap(16)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            MonoLabel("01 PRACTICE EXERCISES", color = Sx.Muted)
            if (current.id.startsWith("ai-tr-")) Chip("Gemini AI", background = Sx.GreenSoft, foreground = Sx.Green)
        }
        Gap(6)
        SxCard(Modifier.fillMaxWidth(), Sx.CardSoft) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MonoLabel("Translate into natural English")
                Text(current.hindi, style = SxType.Title.copy(fontSize = 22.sp))
                Text(current.romanized, style = SxType.BodySmall, color = Sx.Muted)
            }
        }
        Gap(10)
        OutlineButton(
            text = if (genLoading) "Creating prompt…" else "New prompt with Gemini",
            enabled = !genLoading,
            onClick = {
                genLoading = true
                genError = null
                scope.launch {
                    when (val res = vm.tutorService.generateTranslateExercise(
                        level = p.cefrLevel,
                        avoidHindi = items.take(6).map { it.hindi }
                    )) {
                        is TutorResult.Success -> {
                            items = listOf(res.value) + items
                            index = 0
                            draft = ""
                            feedback = null
                            showHint = false
                        }
                        is TutorResult.Failure -> genError = res.error.userMessage
                    }
                    genLoading = false
                }
            },
            borderColor = Sx.ProtoBtnOutline
        )
        genError?.let {
            Gap(6)
            Text(it, style = SxType.BodySmall, color = Sx.Red)
        }
        Gap(14)
        ProtoTextField(
            value = draft,
            onValueChange = { draft = it },
            placeholder = "Type it in English",
            modifier = Modifier.fillMaxWidth().imePadding()
        )
        Gap(10)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton(
                "Check",
                onClick = {
                    val norm = com.example.data.WordLookupHelper.normalizeForComparison(draft)
                    val ok = norm.isNotBlank() && current.acceptedVariants.any {
                        com.example.data.WordLookupHelper.normalizeForComparison(it) == norm
                    }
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
        MonoLabel("02 Hindi ↔ English Sentences · Tatoeba", color = Sx.Muted)
        Gap(8)
        when {
            tatoebaLoading -> Text("Loading live sentence pairs from Tatoeba…", style = SxType.BodySmall, color = Sx.Muted)
            tatoebaPairs.isEmpty() -> {
                Text("Couldn't reach Tatoeba right now.", style = SxType.BodySmall, color = Sx.Muted)
                Gap(6)
                OutlineButton("Retry Tatoeba", onClick = { tatoebaAttempt++ }, borderColor = Sx.ProtoBtnOutline)
            }
            else -> tatoebaPairs.forEach { pair ->
                SxCard(Modifier.fillMaxWidth(), Sx.White, Sx.Line, onClick = { vm.pronounceWord(pair.english) }) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(pair.hindi, style = SxType.BodySmall, color = Sx.Muted)
                        Text(pair.english, style = SxType.CardTitle)
                        Text(pair.source, style = SxType.BodySmall.copy(fontSize = 11.sp), color = Sx.BlueInk)
                    }
                }
                Gap(8)
            }
        }
        Gap(16)
        MonoLabel("03 Starter Phrasebook", color = Sx.Muted)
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
    val coach by vm.selectedCoach.collectAsStateWithLifecycle()
    val voiceError by vm.voice.voiceError.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var aiClips by remember { mutableStateOf<List<ListeningClip>>(emptyList()) }
    var clipTopic by rememberSaveable { mutableStateOf("") }
    var generatingClip by remember { mutableStateOf(false) }
    var clipError by remember { mutableStateOf<String?>(null) }
    var activeClip by remember { mutableStateOf<ListeningClip?>(null) }
    val clip = activeClip
    if (clip == null) {
        Sheet(header = { SxTopBar(back) { Text("Listening", style = SxType.TopBar) } }) {
            Gap(6)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Sx.ProtoPink),
                contentAlignment = Alignment.Center
            ) {
                EditorialSvgArt(resId = com.example.R.drawable.ill_lib_listening, contentDescription = "Listening", width = 230.dp)
            }
            Gap(14)
            Text(markup("Listen.\n*Then speak.*"), style = SxType.Display.copy(fontSize = 31.sp, lineHeight = 34.sp), color = Sx.Ink)
            Gap(4)
            Text("Practice with Gemini-voiced conversations using ${coach.name}.", style = SxType.Body, color = Sx.Muted)
            Gap(16)
            SxCard(Modifier.fillMaxWidth(), Sx.BlueSoft, Sx.Line, shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MonoLabel("Create a clip with Gemini", color = Sx.BlueInk)
                    ProtoTextField(
                        value = clipTopic,
                        onValueChange = { clipTopic = it; clipError = null },
                        placeholder = "Topic, e.g. Ordering chai, Stand-up meeting…"
                    )
                    PrimaryButton(
                        text = if (generatingClip) "Writing clip…" else "Generate listening clip",
                        enabled = !generatingClip,
                        onClick = {
                            generatingClip = true
                            clipError = null
                            scope.launch {
                                when (val res = vm.tutorService.generateListeningClip(clipTopic, p.cefrLevel)) {
                                    is TutorResult.Success -> {
                                        aiClips = listOf(res.value) + aiClips
                                        clipTopic = ""
                                        activeClip = res.value
                                    }
                                    is TutorResult.Failure -> clipError = res.error.userMessage
                                }
                                generatingClip = false
                            }
                        }
                    )
                    clipError?.let { Text(it, style = SxType.BodySmall, color = Sx.Red) }
                }
            }
            if (aiClips.isNotEmpty()) {
                Gap(18)
                Text("Generated for you", style = SxType.Title.copy(fontSize = 20.sp), color = Sx.Ink)
                Gap(10)
                aiClips.forEach { item ->
                    SxCard(Modifier.fillMaxWidth(), Sx.White, Sx.Line, shape = RoundedCornerShape(13.dp), onClick = { activeClip = item }) {
                        Row(Modifier.fillMaxWidth().padding(11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                            EditorialSvgArt(resId = com.example.R.drawable.ill_lib_listening, contentDescription = null, width = 53.dp)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(item.title, style = SxType.CardTitle.copy(fontSize = 14.5.sp), color = Sx.Ink, modifier = Modifier.weight(1f, fill = false))
                                    Chip("AI", background = Sx.GreenSoft, foreground = Sx.Green)
                                }
                                Text("${item.setting} · ${item.duration}", style = SxType.BodySmall, color = Sx.Muted)
                            }
                            ProtoIconButton(icon = SxIcons.Play, contentDescription = "Play ${item.title}", onClick = { activeClip = item })
                        }
                    }
                    Gap(10)
                }
            }
            Gap(18)
            Text("Starter clips", style = SxType.Title.copy(fontSize = 20.sp), color = Sx.Ink)
            Gap(11)
            WebAppContent.listeningClips.forEach { item ->
                SxCard(Modifier.fillMaxWidth(), Sx.White, Sx.Line, shape = RoundedCornerShape(13.dp), onClick = { activeClip = item }) {
                    Row(Modifier.fillMaxWidth().padding(11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                        EditorialSvgArt(resId = com.example.R.drawable.ill_lib_listening, contentDescription = null, width = 53.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(item.title, style = SxType.CardTitle.copy(fontSize = 14.5.sp), color = Sx.Ink)
                            Text("${item.setting} · ${item.duration}", style = SxType.BodySmall, color = Sx.Muted)
                        }
                        ProtoIconButton(icon = SxIcons.Play, contentDescription = "Play ${item.title}", onClick = { activeClip = item })
                    }
                }
                Gap(10)
            }
            Gap(12)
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
            Text("${clip.setting} · Voice: ${coach.name}", style = SxType.BodySmall, color = Sx.Muted)
            Gap(12)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                PrimaryButton(
                    "Play",
                    { vm.voice.speak(clip.transcript, coach.geminiVoice, speedLabel == "0.75x", coachId = coach.id) },
                    Modifier.weight(1f)
                )
                listOf("0.75x", "1x", "1.25x").forEach { sp ->
                    ProtoPill(
                        text = sp,
                        selected = speedLabel == sp,
                        onClick = { speedLabel = sp }
                    )
                }
            }
            if (!voiceError.isNullOrBlank()) {
                Gap(8)
                NoteBox("Gemini TTS unavailable", labelColor = Sx.Red, color = Sx.ProtoPink) {
                    Text(voiceError.orEmpty(), style = SxType.BodySmall, color = Sx.Ink)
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
                ProtoChoiceCard(
                    selected = picked && !showResult,
                    correct = showResult && isRight,
                    wrong = showResult && picked && !isRight,
                    onClick = { if (chosen == null) chosen = idx }
                ) {
                    RadioDot(if (showResult) isRight else picked)
                    Text(opt, style = SxType.Option, modifier = Modifier.weight(1f))
                }
                Gap(9)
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
    val scope = rememberCoroutineScope()
    val messages = remember {
        mutableStateListOf(
            "Tutor" to "नमस्ते ${p.firstName}! मैं ${coach.geminiVoice} हूँ। हिंदी, Hinglish या English में लिखें—या किसी भी शब्द का मतलब पूछें।"
        )
    }
    var draft by rememberSaveable { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var chatError by remember { mutableStateOf<String?>(null) }
    var hindiHintText by remember { mutableStateOf<String?>(null) }
    var showHindiHint by remember { mutableStateOf(false) }
    var loadingHint by remember { mutableStateOf(false) }

    fun sendToGemini(clean: String) {
        if (sending || clean.isBlank()) return
        chatError = null
        sending = true
        val turns = messages.takeLast(14).map { (sender, text) -> (sender == "You") to text }
        scope.launch {
            try {
                when (val res = vm.tutorService.replyWithActivity(
                    turns = turns,
                    level = com.example.data.UserRepository.cefrToProfileLevel(p.cefrLevel),
                    lessonTopic = "Bilingual everyday English practice with ${coach.geminiVoice}",
                    anchor = p.anchorLanguage
                )) {
                    is com.example.data.TutorResult.Success -> {
                        val reply = res.value.text
                        messages.add("Tutor" to reply)
                        hindiHintText = null
                        if (!p.slowSpeech) vm.voice.speak(reply, coach.geminiVoice, false, coach.id)
                    }
                    is com.example.data.TutorResult.Failure -> {
                        chatError = res.error.userMessage
                    }
                }
            } finally {
                sending = false
            }
        }
    }

    fun toggleHindiTranslation() {
        if (showHindiHint && !hindiHintText.isNullOrBlank()) {
            showHindiHint = false
            return
        }
        val latestTutor = messages.lastOrNull { it.first != "You" }?.second.orEmpty()
        if (latestTutor.isBlank() || loadingHint) return
        loadingHint = true
        showHindiHint = true
        scope.launch {
            when (val res = vm.tutorService.translate(listOf(latestTutor))) {
                is com.example.data.TutorResult.Success -> {
                    hindiHintText = res.value.firstOrNull()
                }
                is com.example.data.TutorResult.Failure -> {
                    hindiHintText = res.error.userMessage
                }
            }
            loadingHint = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Sx.Paper)
            .imePadding()
    ) {
        // Prototype `.chatTop`: back `.iconbtn`, tutor title + subtitle, right blue `Voice` pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ProtoIconButton(
                icon = SxIcons.ChevronLeft,
                contentDescription = "Back to voice",
                onClick = back
            )
            Column(Modifier.weight(1f)) {
                Text(
                    coach.name,
                    style = SxType.Title.copy(fontSize = 21.sp, lineHeight = 24.sp),
                    color = Sx.Ink,
                    maxLines = 1
                )
                Text("Guided tutor chat", style = SxType.BodySmall, color = Sx.Muted)
            }
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(Sx.ProtoReturnBg)
                    .clickable(onClick = back)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(SxIcons.MicWave, contentDescription = null, tint = Sx.ProtoReturnInk, modifier = Modifier.size(18.dp))
                Text("Voice", style = SxType.Button.copy(fontSize = 13.5.sp), color = Sx.ProtoReturnInk)
            }
        }
        Hairline(color = Sx.Line)

        // Prototype `.chatLog`: arch portrait + message turns
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 19.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(width = 184.dp, height = 146.dp)
                    .clip(RoundedCornerShape(topStart = 92.dp, topEnd = 92.dp, bottomStart = 15.dp, bottomEnd = 15.dp))
                    .background(liveStageColor(coach.id)),
                contentAlignment = Alignment.BottomCenter
            ) {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(
                        tutorExpressionRes(coach.id, if (messages.size > 1) "encouraging" else "ready")
                    ),
                    contentDescription = coach.name,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(Modifier.height(4.dp))

            messages.forEach { (sender, text) ->
                val isUser = sender == "You"
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val bubbleShape = if (isUser) {
                        RoundedCornerShape(topStart = 19.dp, topEnd = 19.dp, bottomStart = 19.dp, bottomEnd = 4.dp)
                    } else {
                        RoundedCornerShape(topStart = 19.dp, topEnd = 19.dp, bottomStart = 4.dp, bottomEnd = 19.dp)
                    }
                    Box(
                        modifier = Modifier
                            .widthIn(max = 290.dp)
                            .clip(bubbleShape)
                            .background(if (isUser) Sx.GreenSoft else Sx.White)
                            .border(1.dp, if (isUser) Sx.ProtoBubbleMineLine else Sx.Line, bubbleShape)
                            .padding(horizontal = 16.dp, vertical = 13.dp)
                    ) {
                        Text(
                            text = text,
                            style = SxType.Body.copy(fontSize = 15.sp, lineHeight = 22.sp),
                            color = Sx.Ink
                        )
                    }
                    if (!isUser) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clickable { vm.voice.speak(text, coach.geminiVoice, p.slowSpeech, coach.id) }
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(SxIcons.Volume, contentDescription = "Listen to tutor reply", tint = Sx.BlueInk, modifier = Modifier.size(16.dp))
                            Text("Listen", style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold), color = Sx.BlueInk)
                        }
                    }
                }
            }
            if (sending) {
                Text("${coach.name} is thinking…", style = SxType.BodySmall, color = Sx.Muted)
            }
            chatError?.let { err ->
                NoteBox("Could not reach ${coach.name}", labelColor = Sx.Red, color = Sx.Well) {
                    Text(err, style = SxType.BodySmall, color = Sx.Muted)
                }
            }
            if (showHindiHint) {
                NoteBox("Hindi translation", labelColor = Sx.BlueInk, color = Sx.Well) {
                    Text(
                        when {
                            loadingHint -> "Translating with Gemini…"
                            !hindiHintText.isNullOrBlank() -> hindiHintText!!
                            else -> "Tap हिन्दी to translate ${coach.name}'s reply."
                        },
                        style = SxType.Hindi.copy(fontSize = 15.sp),
                        color = Sx.Ink
                    )
                }
            }
        }

        // Prototype `.chatBase`: `.chatTools` row + `.composeX` pill input bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Sx.Paper)
                .padding(horizontal = 15.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Give me a hint",
                    style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Sx.BlueInk,
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clickable {
                            if (draft.isBlank()) draft = "Today I practised English because "
                            else vm.showToast("Try joining two ideas with “because”.")
                        }
                        .padding(vertical = 10.dp)
                )
                Text(
                    "हिन्दी",
                    style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Sx.BlueInk,
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clickable { toggleHindiTranslation() }
                        .padding(vertical = 10.dp, horizontal = 8.dp)
                )
                Text(
                    "End chat",
                    style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Sx.ProtoEndLink,
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clickable(onClick = back)
                        .padding(vertical = 10.dp)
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
                        Text(
                            "Type your reply…",
                            style = SxType.Body.copy(fontSize = 15.sp),
                            color = Sx.Control
                        )
                    }
                    androidx.compose.foundation.text.BasicTextField(
                        value = draft,
                        onValueChange = { draft = it.take(600) },
                        textStyle = SxType.Body.copy(fontSize = 15.sp, color = Sx.Ink),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(Sx.Ink),
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable(enabled = draft.isNotBlank() && !sending) {
                            val clean = draft.trim()
                            if (clean.isNotEmpty()) {
                                messages.add("You" to clean)
                                draft = ""
                                showHindiHint = false
                                sendToGemini(clean)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(if (draft.isNotBlank()) Sx.Ink else Sx.Control),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            SxIcons.ChevronRight,
                            contentDescription = "Send message",
                            tint = Sx.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
