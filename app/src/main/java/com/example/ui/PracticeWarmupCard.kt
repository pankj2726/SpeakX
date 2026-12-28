package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DailyWarmupPrompt
import com.example.data.ExtendedPublicApis
import com.example.data.PublicApisClient
import com.example.data.WordGameCheck
import com.example.ui.components.Hairline
import com.example.ui.components.MonoLabel
import com.example.ui.components.OutlineButton
import com.example.ui.components.ProtoTextField
import com.example.ui.components.SxCard
import com.example.ui.components.SxIcons
import com.example.ui.theme.Serif
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType
import com.example.viewmodel.SpeakXViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Organized Daily Practice Warmup card with balanced visual hierarchy:
 * 1. Header (`DAILY WARMUP` + attribution + `Read aloud` icon button)
 * 2. Dedicated Word of the Day strip (`New word` action)
 * 3. Equal-width segmented tab bar (`Quote` | `Fact` | `Advice`) + clean body text
 * 4. Clearly separated Word Score Check input row
 */
@Composable
fun DailyWarmupCard(vm: SpeakXViewModel) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var activeTab by remember { mutableIntStateOf(0) }
    var quoteItem by remember {
        mutableStateOf(
            DailyWarmupPrompt("Quote", "Small daily habits build lasting confidence in English.", "SpeakX")
        )
    }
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
    var wordOfDay by remember { mutableStateOf("curious") }
    var wordInput by remember { mutableStateOf("") }
    var wordCheck by remember { mutableStateOf<WordGameCheck?>(null) }
    var checkingWord by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        coroutineScope {
            val qJob = async {
                PublicApisClient.fetchQuoteOfTheDay() ?: PublicApisClient.fetchEnglishProverb()
            }
            val fJob = async { ExtendedPublicApis.fetchDailyFact() }
            val aJob = async { ExtendedPublicApis.fetchDailyAdvice() }
            val wJob = async { PublicApisClient.fetchRandomWord() }
            qJob.await()?.let { q ->
                quoteItem = DailyWarmupPrompt("Quote", "“${q.text}”\n— ${q.author}", q.source)
            }
            fJob.await()?.let { factItem = it }
            aJob.await()?.let { adviceItem = it }
            wJob.await()?.let { wordOfDay = it }
        }
    }

    val currentPrompt = when (activeTab) {
        1 -> factItem
        2 -> adviceItem
        else -> quoteItem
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
            // 1. Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                    MonoLabel("DAILY WARMUP", color = Sx.BlueInk)
                    Text(
                        "Source: ${currentPrompt.attribution}",
                        style = SxType.BodySmall,
                        color = Sx.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Sx.Well)
                        .border(1.dp, Sx.Line, CircleShape)
                        .clickable(role = Role.Button) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            vm.pronounceWord(currentPrompt.text)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(SxIcons.Volume, "Read aloud", tint = Sx.Ink, modifier = Modifier.size(20.dp))
                }
            }

            // 2. Dedicated Word of the Day strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Sx.BlueSoft)
                    .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            vm.pronounceWord(wordOfDay)
                        }
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    MonoLabel("WORD OF THE DAY", color = Sx.BlueInk)
                    Text(
                        wordOfDay.replaceFirstChar { it.uppercase() },
                        style = SxType.Title.copy(fontFamily = Serif, fontSize = 22.sp),
                        color = Sx.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Sx.White)
                        .border(1.dp, Sx.BlueInk.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch {
                                PublicApisClient.fetchRandomWord()?.let { wordOfDay = it }
                            }
                        }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("New word", style = SxType.ButtonSmall, color = Sx.BlueInk, maxLines = 1)
                }
            }

            // 3. Equal-width segmented tab bar + readable body text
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
                    val parts = currentPrompt.text.split("\n— ", limit = 2)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            parts[0],
                            style = SxType.Body.copy(
                                fontFamily = if (activeTab == 0) Serif else SxType.Body.fontFamily,
                                fontStyle = if (activeTab == 0) FontStyle.Italic else FontStyle.Normal,
                                fontSize = if (activeTab == 0) 17.sp else 15.sp,
                                lineHeight = 23.sp
                            ),
                            color = Sx.Ink
                        )
                        if (parts.size == 2) {
                            Text(
                                "— ${parts[1]}",
                                style = SxType.BodySmall.copy(fontWeight = FontWeight.Medium),
                                color = Sx.Muted
                            )
                        }
                    }
                }
            }

            Hairline(color = Sx.Line)

            // 4. Clearly labeled Word Score Check section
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
