package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DecisionResult
import com.example.data.DocumentAnalysisResult
import com.example.data.DocumentTextExtractor
import com.example.data.SemanticMatch
import com.example.data.SemanticSearchItem
import com.example.data.TutorResult
import com.example.data.UserProfile
import com.example.data.UserRepository
import com.example.ui.components.Hairline
import com.example.ui.components.MonoLabel
import com.example.ui.components.NoteBox
import com.example.ui.components.OutlineButton
import com.example.ui.components.PrimaryButton
import com.example.ui.components.ProtoTextField
import com.example.ui.components.SxCard
import com.example.ui.components.SxIcons
import com.example.ui.components.SxProgressBar
import com.example.ui.theme.Serif
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType
import com.example.viewmodel.SpeakXViewModel
import com.example.voice.LiveAudio
import com.example.data.DeviceTranslator
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withTimeoutOrNull
import com.google.firebase.ai.type.PublicPreviewAPI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Dedicated AI Tools Studio routing every cloud call exclusively through `SpeakXTutorService`:
 * 1. Docs & Files (`gemini-helium` PDF inlineData + DOCX/XLSX/PPTX text extraction)
 * 2. Score & Decide (structured rubric scoring & verdict via Firebase AI Logic)
 * 3. Smart Search & Match (semantic ranking across saved words, phrases, and grammar topics)
 * 4. Live Translate (real-time bidirectional `gemini-4-live` interpreter session)
 */
@Composable
fun AiToolsStudioScreen(
    vm: SpeakXViewModel,
    p: UserProfile,
    back: () -> Unit
) {
    BackHandler(onBack = back)
    val haptic = LocalHapticFeedback.current
    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Docs", "Audio", "Score", "Search", "Live")

    Sheet({ Top(back, "AI Studio", true) }) {
        Gap(8)
        Text("AI Studio", style = SxType.Display.copy(fontSize = 30.sp, lineHeight = 34.sp))
        Gap(4)
        Text(
            "Analyze files, score writing, search by meaning, or interpret speech.",
            style = SxType.Body,
            color = Sx.Muted
        )
        Gap(14)

        if (!vm.cloud) {
            NoteBox("Sign in required for AI features", labelColor = Sx.BlueInk, color = Sx.BlueSoft) {
                Text(
                    "Sign in with Google to run Gemini analysis, scoring, and live translation. Smart Search still uses offline matching when signed out.",
                    style = SxType.BodySmall,
                    color = Sx.Ink
                )
            }
            Gap(12)
        }

        // Equal-width segmented selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Sx.Well)
                .border(1.dp, Sx.Line, RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                val selected = activeTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) Sx.Ink else Color.Transparent)
                        .clickable(role = Role.Tab) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeTab = idx
                        }
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label,
                        style = SxType.ButtonSmall.copy(fontSize = 12.sp),
                        color = if (selected) Sx.White else Sx.Muted,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        Gap(16)
        when (activeTab) {
            0 -> DocumentAnalyzerTab(vm, p)
            1 -> AudioTranscribeTab(vm)
            2 -> ScoreAndDecideTab(vm, p)
            3 -> SmartSearchTab(vm, p)
            else -> LiveTranslateTab(vm)
        }
        Gap(24)
    }
}

@Composable
private fun AudioTranscribeTab(vm: SpeakXViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val coach by vm.selectedCoach.collectAsStateWithLifecycle()
    var fileName by remember { mutableStateOf("") }
    var mimeType by remember { mutableStateOf("") }
    var audioBytes by remember { mutableStateOf<ByteArray?>(null) }
    var loading by remember { mutableStateOf(false) }
    var transcript by remember { mutableStateOf("") }
    var hindiTranslation by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            errorMsg = null
            transcript = ""
            hindiTranslation = ""
            val bytes = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                }.getOrNull()
            }
            if (bytes == null || bytes.isEmpty()) {
                errorMsg = "Could not read that audio file."
                return@launch
            }
            if (bytes.size > 8 * 1024 * 1024) {
                errorMsg = "Audio file must be under 8 MB for inline transcription."
                return@launch
            }
            val resolvedName = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
            }.getOrNull().orEmpty().ifBlank { "audio_clip" }
            val resolvedMime = context.contentResolver.getType(uri).orEmpty().ifBlank { "audio/mpeg" }
            fileName = resolvedName
            mimeType = resolvedMime
            audioBytes = bytes
        }
    }

    SxCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MonoLabel("TRANSCRIBE AUDIO · GEMINI", color = Sx.BlueInk)
            Text(
                "Pick a voice memo or audio file (.mp3, .m4a, .wav, .ogg, up to 8 MB) or speak a quick phrase to transcribe.",
                style = SxType.BodySmall,
                color = Sx.Muted
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlineButton(
                    text = if (fileName.isBlank()) "Pick audio" else "Change file",
                    onClick = { picker.launch(arrayOf("audio/*")) },
                    modifier = Modifier.weight(1f)
                )
                OutlineButton(
                    text = if (loading) "Listening…" else "Quick mic",
                    onClick = {
                        if (loading) return@OutlineButton
                        errorMsg = null
                        hindiTranslation = ""
                        loading = true
                        scope.launch {
                            try {
                                val spoken = vm.voice.recognizeOnce()
                                if (spoken.isNullOrBlank()) {
                                    errorMsg = "Could not hear speech. Grant mic permission and try again."
                                } else {
                                    fileName = "Mic capture"
                                    transcript = spoken
                                }
                            } finally {
                                loading = false
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            if (fileName.isNotBlank()) {
                MonoLabel(fileName, color = Sx.InkSoft)
            }
            PrimaryButton(
                text = if (loading) "Transcribing…" else "Transcribe file",
                enabled = !loading && vm.cloud && audioBytes != null,
                onClick = {
                    val data = audioBytes ?: return@PrimaryButton
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    loading = true
                    errorMsg = null
                    hindiTranslation = ""
                    scope.launch {
                        try {
                            when (val res = vm.tutorService.transcribeAudio(data, mimeType)) {
                                is TutorResult.Success -> transcript = res.value.trim()
                                is TutorResult.Failure -> errorMsg = res.message
                            }
                        } finally {
                            loading = false
                        }
                    }
                }
            )
            errorMsg?.let { Text(it, style = SxType.BodySmall, color = Sx.Red) }
        }
    }

    if (transcript.isNotBlank()) {
        Gap(12)
        SxCard(Modifier.fillMaxWidth(), color = Sx.WellSoft, borderColor = Sx.Line) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MonoLabel("TRANSCRIPT", color = Sx.BlueInk)
                Text(transcript, style = SxType.Body.copy(lineHeight = 22.sp), color = Sx.Ink)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlineButton(
                        text = "Listen",
                        onClick = { vm.voice.speak(transcript, coach.geminiVoice, false, coach.id) },
                        modifier = Modifier.weight(1f)
                    )
                    OutlineButton(
                        text = "To Hindi",
                        onClick = {
                            scope.launch {
                                val hi = DeviceTranslator.translate(transcript, "en", "hi")
                                hindiTranslation = hi ?: "On-device Hindi pack downloading — try again shortly."
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (hindiTranslation.isNotBlank()) {
                    Text(hindiTranslation, style = SxType.BodySmall, color = Sx.InkSoft)
                }
            }
        }
    }
}

@Composable
private fun DocumentAnalyzerTab(vm: SpeakXViewModel, p: UserProfile) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var fileName by remember { mutableStateOf("") }
    var mimeType by remember { mutableStateOf("") }
    var fileBytes by remember { mutableStateOf<ByteArray?>(null) }
    var question by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<DocumentAnalysisResult?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        errorMsg = null
        result = null
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val mime = context.contentResolver.getType(uri).orEmpty()
                    var name = "document"
                    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                        if (c.moveToFirst()) name = c.getString(0).orEmpty().ifBlank { name }
                    }
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                    Triple(name, mime, bytes)
                }.getOrNull()
            }
            if (loaded == null || loaded.third.isEmpty()) {
                errorMsg = "Could not read that file."
                return@launch
            }
            if (loaded.third.size > DocumentTextExtractor.MAX_FILE_BYTES) {
                errorMsg = "File is too large. Please choose a file under 18 MB."
                return@launch
            }
            if (DocumentTextExtractor.classify(loaded.first, loaded.second) == DocumentTextExtractor.DocKind.UNSUPPORTED) {
                errorMsg = "Supported formats: PDF, DOCX, XLSX, PPTX, TXT, CSV, or MD."
                return@launch
            }
            fileName = loaded.first
            mimeType = loaded.second
            fileBytes = loaded.third
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SxCard(Modifier.fillMaxWidth(), color = Sx.White, borderColor = Sx.Line, shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MonoLabel("ANALYZE DOCS & FILES · GEMINI-HELIUM", color = Sx.BlueInk)
                Text(
                    "Pick a PDF, Word (.docx), Excel (.xlsx), PowerPoint (.pptx), or text file to summarize and ask questions.",
                    style = SxType.BodySmall,
                    color = Sx.Muted
                )
                OutlineButton(
                    text = if (fileName.isBlank()) "Choose document" else "Change: $fileName",
                    onClick = {
                        picker.launch(
                            arrayOf(
                                "application/pdf",
                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                                "text/*"
                            )
                        )
                    },
                    borderColor = Sx.ProtoBtnOutline,
                    height = 48.dp
                )
                ProtoTextField(
                    value = question,
                    onValueChange = { question = it.take(500) },
                    placeholder = "Ask about this file (optional)…"
                )
                PrimaryButton(
                    text = if (loading) "Analyzing…" else "Analyze document",
                    enabled = fileBytes != null && !loading,
                    onClick = {
                        val bytes = fileBytes ?: return@PrimaryButton
                        loading = true
                        errorMsg = null
                        scope.launch {
                            when (val res = vm.tutorService.analyzeDocument(
                                fileName = fileName,
                                mimeType = mimeType,
                                bytes = bytes,
                                question = question,
                                level = UserRepository.cefrToProfileLevel(p.cefrLevel)
                            )) {
                                is TutorResult.Success -> result = res.value
                                is TutorResult.Failure -> errorMsg = res.error.userMessage
                            }
                            loading = false
                        }
                    }
                )
            }
        }

        errorMsg?.let { Text(it, style = SxType.BodySmall, color = Sx.Red) }

        result?.let { doc ->
            SxCard(Modifier.fillMaxWidth(), color = Sx.Well, borderColor = Sx.Line, shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MonoLabel("${doc.fileName} · ${doc.modelUsed}", color = Sx.BlueInk)
                    Text("Summary", style = SxType.CardTitle, color = Sx.Ink)
                    Text(doc.summary, style = SxType.Body, color = Sx.Ink)
                    if (doc.keyPoints.isNotEmpty()) {
                        Hairline(color = Sx.Line)
                        Text("Key points", style = SxType.CardTitle, color = Sx.Ink)
                        doc.keyPoints.forEach { pt ->
                            Text("• $pt", style = SxType.BodySmall, color = Sx.Ink)
                        }
                    }
                    if (doc.answer.isNotBlank() && doc.answer != doc.summary) {
                        Hairline(color = Sx.Line)
                        Text("Answer", style = SxType.CardTitle, color = Sx.Ink)
                        Text(doc.answer, style = SxType.Body, color = Sx.Ink)
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreAndDecideTab(vm: SpeakXViewModel, p: UserProfile) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val rubrics = listOf(
        "Clarity" to "Evaluate English clarity, grammar accuracy, and natural phrasing.",
        "Work Email" to "Decide whether this email is polite, concise, and ready to send at work.",
        "Interview" to "Score how strong, clear, and confident this job interview answer sounds."
    )
    var rubricIdx by remember { mutableIntStateOf(0) }
    var input by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var decision by remember { mutableStateOf<DecisionResult?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SxCard(Modifier.fillMaxWidth(), color = Sx.White, borderColor = Sx.Line, shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MonoLabel("SORT, SCORE & DECIDE", color = Sx.BlueInk)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rubrics.forEachIndexed { idx, (label, _) ->
                        val active = rubricIdx == idx
                        Box(
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (active) Sx.VoiceModeActive else Sx.Well)
                                .clickable(role = Role.RadioButton) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    rubricIdx = idx
                                }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                style = SxType.ButtonSmall,
                                color = if (active) Sx.VoiceModeActiveInk else Sx.Ink
                            )
                        }
                    }
                }
                ProtoTextField(
                    value = input,
                    onValueChange = { input = it.take(1800) },
                    placeholder = "Paste a message, email draft, or answer…"
                )
                PrimaryButton(
                    text = if (loading) "Scoring…" else "Score & decide",
                    enabled = input.trim().length >= 5 && !loading,
                    onClick = {
                        loading = true
                        errorMsg = null
                        scope.launch {
                            when (val res = vm.tutorService.scoreAndDecide(
                                inputText = input,
                                rubric = rubrics[rubricIdx].second,
                                level = UserRepository.cefrToProfileLevel(p.cefrLevel)
                            )) {
                                is TutorResult.Success -> decision = res.value
                                is TutorResult.Failure -> errorMsg = res.error.userMessage
                            }
                            loading = false
                        }
                    }
                )
                Text(
                    "Powered by Firebase AI Logic structured scoring (dedicated gemini-decision-2 requires a separate server backend).",
                    style = SxType.BodySmall.copy(fontSize = 11.sp),
                    color = Sx.Muted
                )
            }
        }

        errorMsg?.let { Text(it, style = SxType.BodySmall, color = Sx.Red) }

        decision?.let { d ->
            SxCard(Modifier.fillMaxWidth(), color = Sx.Well, borderColor = Sx.Line, shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            MonoLabel(d.category.uppercase(), color = Sx.BlueInk)
                            Text(d.verdict, style = SxType.Title.copy(fontFamily = Serif), color = Sx.Ink)
                        }
                        Text("${d.score}/100", style = SxType.Title, color = if (d.score >= 75) Sx.Green else Sx.BlueInk)
                    }
                    SxProgressBar(d.score / 100f)
                    Text(d.rationale, style = SxType.Body, color = Sx.Ink)
                    if (d.nextSteps.isNotEmpty()) {
                        Hairline(color = Sx.Line)
                        MonoLabel("NEXT STEPS", color = Sx.Muted)
                        d.nextSteps.forEach { step ->
                            Text("• $step", style = SxType.BodySmall, color = Sx.Ink)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartSearchTab(vm: SpeakXViewModel, p: UserProfile) {
    val savedWords by vm.savedWords.collectAsStateWithLifecycle()
    val contentPack by vm.contentPack.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var query by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var matches by remember { mutableStateOf<List<SemanticMatch>>(emptyList()) }
    var modeNote by remember { mutableStateOf("") }

    val candidates = remember(savedWords, contentPack.grammarTopics) {
        buildList {
            savedWords.take(25).forEach { w ->
                add(SemanticSearchItem("w-${w.id}", w.word, w.definition.ifBlank { w.translation }, "Saved word"))
            }
            contentPack.grammarTopics.take(20).forEach { g ->
                add(SemanticSearchItem("g-${g.id}", g.title, g.summary, "Grammar"))
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SxCard(Modifier.fillMaxWidth(), color = Sx.White, borderColor = Sx.Line, shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MonoLabel("SMART SEARCH & MATCH", color = Sx.BlueInk)
                Text(
                    "Search your saved vocabulary and grammar guides by meaning or situation (e.g. “asking politely for time”).",
                    style = SxType.BodySmall,
                    color = Sx.Muted
                )
                ProtoTextField(
                    value = query,
                    onValueChange = { query = it.take(200) },
                    placeholder = "Describe what you want to find…"
                )
                PrimaryButton(
                    text = if (loading) "Searching…" else "Search by meaning",
                    enabled = query.trim().length >= 2 && candidates.isNotEmpty() && !loading,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        loading = true
                        modeNote = ""
                        scope.launch {
                            val aiRes = if (vm.cloud) {
                                vm.tutorService.semanticSearch(
                                    query = query,
                                    candidates = candidates,
                                    level = UserRepository.cefrToProfileLevel(p.cefrLevel)
                                )
                            } else null
                            if (aiRes is TutorResult.Success && aiRes.value.isNotEmpty()) {
                                matches = aiRes.value
                                modeNote = "Ranked by meaning via Firebase AI Logic"
                            } else {
                                val tokens = query.lowercase().split(Regex("\\s+")).filter { it.length >= 2 }
                                matches = candidates.mapNotNull { item ->
                                    val hay = "${item.title} ${item.body} ${item.tag}".lowercase()
                                    val hits = tokens.count { it in hay }
                                    if (hits > 0) SemanticMatch(item, (hits * 30).coerceAtMost(95), "Matched keywords offline") else null
                                }.sortedByDescending { it.relevanceScore }.take(8)
                                modeNote = if (vm.cloud) "Offline keyword match" else "Signed out — offline keyword match"
                            }
                            loading = false
                        }
                    }
                )
                Text(
                    "Dedicated gemini-embedding-2 vectors require a separate server backend.",
                    style = SxType.BodySmall.copy(fontSize = 11.sp),
                    color = Sx.Muted
                )
            }
        }

        if (modeNote.isNotBlank()) MonoLabel(modeNote, color = Sx.Muted)

        matches.forEach { m ->
            SxCard(
                modifier = Modifier.fillMaxWidth(),
                color = Sx.Well,
                borderColor = Sx.Line,
                shape = RoundedCornerShape(14.dp),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    vm.pronounceWord(m.item.title)
                }
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        MonoLabel(m.item.tag.uppercase(), color = Sx.BlueInk)
                        MonoLabel("${m.relevanceScore}% MATCH", color = Sx.Green)
                    }
                    Text(m.item.title, style = SxType.CardTitle, color = Sx.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(m.item.body, style = SxType.BodySmall, color = Sx.Ink)
                    if (m.reason.isNotBlank()) Text(m.reason, style = SxType.BodySmall, color = Sx.Muted)
                }
            }
        }
    }
}

@OptIn(PublicPreviewAPI::class)
@Composable
private fun LiveTranslateTab(vm: SpeakXViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val activeCoach by vm.selectedCoach.collectAsStateWithLifecycle()
    val binding = remember(activeCoach) { activeCoach.toVoiceBinding() }
    val baseLangs = DeviceTranslator.languages.keys.toList()
    val langs = remember(baseLangs) { listOf("Hindi", "Hinglish") + baseLangs.filterNot { it == "Hindi" } }
    var targetIdx by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("Idle") }
    var connected by remember { mutableStateOf(false) }
    var connecting by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var caption by remember { mutableStateOf("") }
    var inputCaption by remember { mutableStateOf("") }
    var resumeHandle by remember { mutableStateOf("") }
    var connectJob by remember { mutableStateOf<Job?>(null) }
    var translatorGeneration by remember { mutableIntStateOf(0) }
    var boundTutorId by remember { mutableStateOf("") }
    var textToTranslate by remember { mutableStateOf("") }
    var textTranslation by remember { mutableStateOf("") }
    var textBusy by remember { mutableStateOf(false) }

    fun closeCurrentSession() {
        translatorGeneration++
        connectJob?.cancel()
        connectJob = null
        caption = ""
        inputCaption = ""
        connected = false
        connecting = false
        boundTutorId = ""
    }

    fun startTranslatorSession(targetLang: String) {
        val previous = connectJob
        closeCurrentSession()
        val gen = translatorGeneration
        val currentBinding = binding
        failed = false
        connecting = true
        boundTutorId = currentBinding.tutorId
        status = "Connecting to ${currentBinding.displayName}…"
        connectJob = scope.launch {
            try {
                previous?.join()
                // Tier 1: Ephemeral v1beta BidiGenerateContentConstrained token via createLiveTokenFn
                val token = vm.coachBackend.createLiveToken(
                    voiceName = currentBinding.modelVoiceName,
                    coachId = currentBinding.coachId,
                    nickname = (vm.profileState.value as? com.example.viewmodel.ProfileState.Ready)?.profile?.firstName.orEmpty(),
                    mode = com.example.data.LiveSessionMode.TRANSLATOR,
                    sourceLang = "English",
                    targetLang = targetLang,
                    resumeHandle = resumeHandle
                )
                if (token != null && translatorGeneration == gen) {
                    com.example.voice.LiveTranslatorWsClient.run(
                        token = token,
                        onReady = {
                            scope.launch {
                                if (translatorGeneration == gen) {
                                    connecting = false
                                    connected = true
                                    status = "Live v1beta · English ↔ $targetLang"
                                }
                            }
                        },
                        onInputTranscript = { chunk ->
                            scope.launch {
                                if (translatorGeneration == gen) {
                                    inputCaption = (inputCaption + chunk).takeLast(240)
                                }
                            }
                        },
                        onOutputTranscript = { chunk ->
                            scope.launch {
                                if (translatorGeneration == gen) {
                                    caption = (caption + chunk).takeLast(600)
                                }
                            }
                        },
                        onInterrupted = {
                            scope.launch {
                                if (translatorGeneration == gen) {
                                    caption = ""
                                }
                            }
                        },
                        onResumeHandle = { next ->
                            scope.launch { resumeHandle = next }
                        }
                    )
                    if (translatorGeneration == gen) status = "Session ended"
                    return@launch
                }
                // Tier 2: Firebase AI Logic live translator fallback
                val live = vm.tutorService.connectLiveTranslatorSession("English", targetLang, currentBinding)
                try {
                    if (translatorGeneration != gen) return@launch
                    LiveAudio.run(
                        session = live,
                        muted = { false },
                        onReady = {
                            scope.launch {
                                if (translatorGeneration == gen) {
                                    connecting = false
                                    connected = true
                                    status = "Listening · English ↔ $targetLang"
                                }
                            }
                        },
                        onLevel = {},
                        onContent = { content ->
                            if (translatorGeneration == gen) {
                                if (content.interrupted || content.inputTranscription?.text?.isNotBlank() == true) {
                                    inputCaption = content.inputTranscription?.text.orEmpty().takeLast(240)
                                    caption = ""
                                }
                                caption = (caption + content.outputTranscription?.text.orEmpty()).takeLast(600)
                            }
                        },
                        onPlayback = {}
                    )
                    if (translatorGeneration == gen) status = "Session ended"
                } finally {
                    withContext(NonCancellable) { runCatching { withTimeoutOrNull(3000L) { live.close() } } }
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException && e !is kotlinx.coroutines.TimeoutCancellationException) throw e
                if (translatorGeneration != gen) return@launch
                failed = true
                status = when {
                    e is SecurityException || e.message?.contains("microphone", ignoreCase = true) == true ->
                        "Microphone unavailable. Check permissions and close other recording apps."
                    else -> com.example.data.SpeakXTutorService.mapExceptionToTutorError(e).userMessage
                }
            } finally {
                if (translatorGeneration == gen) {
                    connecting = false
                    connected = false
                    boundTutorId = ""
                }
            }
        }
    }

    // If the learner switches tutors while translating or connecting, tear down and reconnect immediately.
    LaunchedEffect(binding.tutorId) {
        if ((connected || connecting) && boundTutorId.isNotBlank() && boundTutorId != binding.tutorId) {
            startTranslatorSession(langs[targetIdx])
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            startTranslatorSession(langs[targetIdx])
        } else {
            failed = true
            status = "Microphone permission is needed for live speech translation with ${binding.displayName}."
        }
    }

    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) {
                closeCurrentSession()
                status = "Idle"
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            closeCurrentSession()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SxCard(Modifier.fillMaxWidth(), color = Sx.White, borderColor = Sx.Line, shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MonoLabel("LIVE TRANSLATE · ENGLISH ↔ ${langs[targetIdx].uppercase()}", color = Sx.BlueInk)
                MonoLabel("LOCKED VOICE: ${binding.displayName.uppercase()} · ${binding.tutorId}", color = Sx.Muted)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    langs.forEachIndexed { idx, lang ->
                        val active = targetIdx == idx
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (active) Sx.VoiceModeActive else Sx.Well)
                                .clickable(enabled = !connected && !connecting && !textBusy, role = Role.RadioButton) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    targetIdx = idx
                                    textTranslation = ""
                                }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(lang, style = SxType.ButtonSmall, color = if (active) Sx.VoiceModeActiveInk else Sx.Ink)
                        }
                    }
                }
                Text(
                    "Status: $status",
                    style = SxType.BodySmall,
                    color = when {
                        connected -> Sx.Green
                        failed -> Sx.Red
                        else -> Sx.Muted
                    }
                )
                if (inputCaption.isNotBlank()) Text("Heard: $inputCaption", style = SxType.BodySmall, color = Sx.Muted)
                if (caption.isNotBlank()) Text(caption, style = SxType.Body, color = Sx.Ink)
                PrimaryButton(
                    text = when {
                        connected -> "Stop live translator"
                        connecting -> "Cancel connection"
                        failed -> "Retry live translator"
                        else -> "Start live translator"
                    },
                    enabled = vm.cloud || connected || connecting,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (connected || connecting) {
                            closeCurrentSession()
                            failed = false
                            status = "Idle"
                        } else {
                            val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                                PackageManager.PERMISSION_GRANTED
                            if (hasMic) {
                                startTranslatorSession(langs[targetIdx])
                            } else {
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    }
                )
                Hairline(color = Sx.Line)
                val target = langs[targetIdx]
                var reverse by remember { mutableStateOf(false) }
                val direction = if (reverse) "$target → English" else "English → $target"
                Text("$direction · Tap to reverse", modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(enabled = !textBusy) {
                        reverse = !reverse
                        textTranslation = ""
                    }
                    .padding(vertical = 12.dp), style = SxType.BodySmall, color = Sx.BlueInk)
                ProtoTextField(
                    value = textToTranslate,
                    onValueChange = { textToTranslate = it.take(400); textTranslation = "" },
                    placeholder = "Type a phrase to translate…"
                )
                Text("Free offline Hindi/regional packs + Hinglish interpreter.", style = SxType.BodySmall, color = Sx.Muted)
                PrimaryButton(
                    text = if (textBusy) "Translating…" else "Translate phrase",
                    enabled = textToTranslate.isNotBlank() && !textBusy,
                    onClick = {
                        val input = textToTranslate
                        textBusy = true
                        scope.launch {
                            try {
                                val result = if (target == "Hinglish") {
                                    when (val r = vm.tutorService.lookupAndTranslate(input, com.example.data.AnchorLanguage.HINGLISH, UserRepository.DEFAULT_LEVEL)) {
                                        is com.example.data.TutorResult.Success -> r.value.translation.ifBlank { r.value.definition }
                                        is com.example.data.TutorResult.Failure -> DeviceTranslator.translate(input, if (reverse) "hi" else "en", if (reverse) "en" else "hi")
                                    }
                                } else {
                                    val code = DeviceTranslator.languages[target] ?: "hi"
                                    DeviceTranslator.translate(input, if (reverse) code else "en", if (reverse) "en" else code)
                                }
                                if (input == textToTranslate) {
                                    textTranslation = result ?: "Check your connection and storage for the language download, then retry."
                                }
                            } finally {
                                textBusy = false
                            }
                        }
                    }
                )
                if (textTranslation.isNotBlank()) {
                    Text(textTranslation, style = SxType.Body.copy(fontWeight = FontWeight.Medium), color = Sx.Ink)
                }
                Text(
                    "Live speech uses Gemini Live (₹0 ephemeral token). Offline text uses ML Kit on device.",
                    style = SxType.BodySmall.copy(fontSize = 11.sp),
                    color = Sx.Muted
                )
            }
        }
    }
}
