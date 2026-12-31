package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DailyWarmupPrompt
import com.example.data.DailyWarmupStore
import com.example.data.ExtendedPublicApis
import com.example.data.PublicApisClient
import com.example.data.WordGameCheck
import com.example.ui.components.Hairline
import com.example.ui.components.MonoLabel
import com.example.ui.components.OutlineButton
import com.example.ui.components.ProtoTextField
import com.example.ui.components.SxCard
import com.example.ui.components.SxIcons
import com.example.ui.theme.Devanagari
import com.example.ui.theme.Serif
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType
import com.example.viewmodel.SpeakXViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Daily Practice Warmup card with calendar-day local persistence:
 * 1. DAILY WARMUP heading
 * 2. Word of the Day (locked per local calendar date — no "New word" button)
 * 3. Pronunciation (IPA + audio playback) and Part of Speech
 * 4. Simple Meaning and contextual Hindi Meaning
 * 5. Definition
 * 6. Synonyms and Antonyms
 * 7. Example Sentences (with Hindi translations)
 * 8. Quote | Fact | Advice segmented tabs
 * 9. Selected content, author attribution, Hindi translation & meaning explanation
 * 10. Scrabble & Spelling Check
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyWarmupCard(vm: SpeakXViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    val dailyWord = remember(context) { DailyWarmupStore.getOrCreateDailyWord(context) }
    val dailyQuote = remember(context) { DailyWarmupStore.getOrCreateDailyQuote(context) }

    var activeTab by remember { mutableIntStateOf(0) }
    var factItem by remember {
        mutableStateOf(
            DailyWarmupPrompt("Daily Fact", "Reading aloud for five minutes improves pronunciation clarity and pacing.", "SpeakX")
        )
    }
    var adviceItem by remember {
        mutableStateOf(
            DailyWarmupPrompt("Speaking Advice", "Pause calmly instead of rushing when you search for the right word.", "SpeakX")
        )
    }
    var wordInput by remember { mutableStateOf("") }
    var wordCheck by remember { mutableStateOf<WordGameCheck?>(null) }
    var checkingWord by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        coroutineScope {
            val fJob = async { ExtendedPublicApis.fetchDailyFact() }
            val aJob = async { ExtendedPublicApis.fetchDailyAdvice() }
            fJob.await()?.let { factItem = it }
            aJob.await()?.let { adviceItem = it }
        }
    }

    val readAloudText = when (activeTab) {
        1 -> factItem.text
        2 -> adviceItem.text
        else -> "${dailyQuote.text} by ${dailyQuote.author}"
    }
    val sourceLabel = when (activeTab) {
        1 -> factItem.attribution
        2 -> adviceItem.attribution
        else -> dailyQuote.author
    }

    SxCard(
        modifier = Modifier.fillMaxWidth(),
        color = Sx.White,
        borderColor = Sx.Line,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Daily Warmup heading
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                    MonoLabel("DAILY WARMUP", color = Sx.BlueInk)
                    Text(
                        "Source: $sourceLabel",
                        style = SxType.BodySmall,
                        color = Sx.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Sx.Well)
                        .border(1.dp, Sx.Line, CircleShape)
                        .clickable(role = Role.Button) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            vm.pronounceWord(readAloudText)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(SxIcons.Volume, "Read aloud", tint = Sx.Ink, modifier = Modifier.size(20.dp))
                }
            }

            // 2–7. Complete persisted Word of the Day card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Sx.BlueSoft)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 2 & 3. Word + Pronunciation + Part of Speech
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        MonoLabel("WORD OF THE DAY", color = Sx.BlueInk)
                        Text(
                            dailyWord.word,
                            style = SxType.Title.copy(fontFamily = Serif, fontSize = 26.sp),
                            color = Sx.Ink
                        )
                        Text(
                            "${dailyWord.partOfSpeech} · ${dailyWord.ipa}",
                            style = SxType.BodySmall.copy(fontStyle = FontStyle.Italic),
                            color = Sx.InkSoft
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Sx.White)
                            .border(1.dp, Sx.BlueInk.copy(alpha = 0.25f), CircleShape)
                            .clickable(role = Role.Button) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                vm.pronounceWord(dailyWord.word)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(SxIcons.Volume, "Pronounce ${dailyWord.word}", tint = Sx.BlueInk, modifier = Modifier.size(20.dp))
                    }
                }

                Hairline(color = Sx.BlueInk.copy(alpha = 0.16f))

                // 4. Meaning & Hindi Meaning
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    MonoLabel("MEANING", color = Sx.BlueInk)
                    Text(dailyWord.meaningEn, style = SxType.Body.copy(fontWeight = FontWeight.Medium), color = Sx.Ink)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    MonoLabel("HINDI MEANING", color = Sx.BlueInk)
                    Text(dailyWord.meaningHi, style = SxType.Hindi, color = Sx.InkSoft)
                }

                // 5. Definition
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    MonoLabel("DEFINITION", color = Sx.BlueInk)
                    Text(dailyWord.definition, style = SxType.BodySmall.copy(fontSize = 13.5.sp, lineHeight = 19.sp), color = Sx.Ink)
                }

                // 6. Synonyms & Antonyms
                if (dailyWord.synonyms.isNotEmpty() || dailyWord.antonyms.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (dailyWord.synonyms.isNotEmpty()) {
                            MonoLabel("SYNONYMS", color = Sx.BlueInk)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                dailyWord.synonyms.forEach { s ->
                                    Box(
                                        Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Sx.White)
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                    ) {
                                        Text(s, style = SxType.BodySmall, color = Sx.Ink)
                                    }
                                }
                            }
                        }
                        if (dailyWord.antonyms.isNotEmpty()) {
                            MonoLabel("ANTONYMS", color = Sx.BlueInk)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                dailyWord.antonyms.forEach { a ->
                                    Box(
                                        Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Sx.White.copy(alpha = 0.72f))
                                            .border(1.dp, Sx.Line, RoundedCornerShape(8.dp))
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                    ) {
                                        Text(a, style = SxType.BodySmall, color = Sx.InkSoft)
                                    }
                                }
                            }
                        }
                    }
                }

                // 7. Example Sentences & Hindi Translations
                if (dailyWord.examples.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MonoLabel("EXAMPLE SENTENCES", color = Sx.BlueInk)
                        dailyWord.examples.forEach { ex ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Sx.White.copy(alpha = 0.78f))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text("• ${ex.en}", style = SxType.BodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp), color = Sx.Ink)
                                if (ex.hi.isNotBlank()) {
                                    Text(ex.hi, style = SxType.Hindi.copy(fontFamily = Devanagari, fontSize = 12.5.sp, lineHeight = 18.sp), color = Sx.Muted)
                                }
                            }
                        }
                    }
                }
            }

            // 8 & 9. Quote / Fact / Advice tabs + content & explanation
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Sx.Well)
                        .border(1.dp, Sx.Line, RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("Quote", "Fact", "Advice").forEachIndexed { idx, label ->
                        val selected = activeTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) Sx.Ink else Color.Transparent)
                                .clickable(role = Role.Tab) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    activeTab = idx
                                }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                style = SxType.ButtonSmall.copy(
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (selected) Sx.White else Sx.Muted,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Sx.Paper)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    if (activeTab == 0) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "“${dailyQuote.text}”",
                                style = SxType.Body.copy(
                                    fontFamily = Serif,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 18.sp,
                                    lineHeight = 25.sp
                                ),
                                color = Sx.Ink
                            )
                            Text(
                                "— ${dailyQuote.author}",
                                style = SxType.BodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Sx.Muted
                            )
                            Hairline(color = Sx.Line)
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                MonoLabel("HINDI TRANSLATION", color = Sx.BlueInk)
                                Text(dailyQuote.translationHi, style = SxType.Hindi.copy(fontSize = 13.5.sp, lineHeight = 20.sp), color = Sx.InkSoft)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                MonoLabel("MEANING", color = Sx.BlueInk)
                                Text(dailyQuote.meaningEn, style = SxType.BodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp), color = Sx.Ink)
                            }
                        }
                    } else {
                        val promptText = if (activeTab == 1) factItem.text else adviceItem.text
                        Text(
                            promptText,
                            style = SxType.Body.copy(fontSize = 15.sp, lineHeight = 22.sp),
                            color = Sx.Ink
                        )
                    }
                }
            }

            Hairline(color = Sx.Line)

            // 10. Scrabble & Spelling Check (preserved unchanged)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MonoLabel("SCRABBLE & SPELLING CHECK", color = Sx.Muted)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProtoTextField(
                        value = wordInput,
                        onValueChange = { wordInput = it; wordCheck = null },
                        placeholder = "Try a word (e.g. curious)",
                        modifier = Modifier.weight(1f)
                    )
                    OutlineButton(
                        if (checkingWord) "…" else "Check",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch {
                                checkingWord = true
                                wordCheck = PublicApisClient.checkWordGameScore(wordInput)
                                checkingWord = false
                                if (wordCheck == null) vm.showToast("Enter a single English word to score.")
                            }
                        },
                        modifier = Modifier.weight(0.38f),
                        enabled = wordInput.trim().length >= 2 && !checkingWord,
                        borderColor = Sx.ProtoBtnOutline,
                        height = 48.dp
                    )
                }
                wordCheck?.let { res ->
                    Text(
                        if (res.valid) "Valid English word · Score: ${res.score}"
                        else "“${res.word}” wasn't found as a standard English word.",
                        style = SxType.BodySmall.copy(fontWeight = FontWeight.Medium),
                        color = if (res.valid) Sx.Green else Sx.Red
                    )
                }
            }
        }
    }
}
