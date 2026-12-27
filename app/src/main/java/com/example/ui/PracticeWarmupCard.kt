package com.example.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.example.data.DailyWarmupPrompt
import com.example.data.ExtendedPublicApis
import com.example.data.PublicApisClient
import com.example.data.WordGameCheck
import com.example.ui.components.Chip
import com.example.ui.components.MonoLabel
import com.example.ui.components.OutlineButton
import com.example.ui.components.ProtoPill
import com.example.ui.components.ProtoTextField
import com.example.ui.components.SxCard
import com.example.ui.components.SxIcons
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType
import com.example.viewmodel.SpeakXViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Daily Practice Warmup card combining already-built and new zero-key HTTPS APIs:
 * Quote/Proverb, Daily Fact, Speaking Advice, Word-of-the-Day, and WordSoHard word score check.
 */
@Composable
fun DailyWarmupCard(vm: SpeakXViewModel) {
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableIntStateOf(0) }
    var quoteItem by remember {
        mutableStateOf(
            DailyWarmupPrompt("Quote", "Small daily habits build lasting confidence in English.", "SpeakX Warmup")
        )
    }
    var factItem by remember {
        mutableStateOf(
            DailyWarmupPrompt("Daily Fact", "Reading aloud for five minutes improves pronunciation clarity and pacing.", "SpeakX Warmup")
        )
    }
    var adviceItem by remember {
        mutableStateOf(
            DailyWarmupPrompt("Speaking Advice", "Pause calmly instead of rushing when you search for the right word.", "SpeakX Warmup")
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
                quoteItem = DailyWarmupPrompt("Quote", "“${q.text}” — ${q.author}", q.source)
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
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MonoLabel("Daily Warmup · ${currentPrompt.attribution}", color = Sx.BlueInk)
                Chip("Word: $wordOfDay", background = Sx.BlueSoft, foreground = Sx.BlueInk)
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                listOf("Quote", "Fact", "Advice").forEachIndexed { idx, label ->
                    ProtoPill(label, selected = activeTab == idx, onClick = { activeTab = idx })
                }
            }
            Text(
                currentPrompt.text,
                style = SxType.Body.copy(fontStyle = if (activeTab == 0) FontStyle.Italic else FontStyle.Normal),
                color = Sx.Ink
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlineButton(
                    "Read aloud",
                    onClick = { vm.pronounceWord(currentPrompt.text) },
                    modifier = Modifier.weight(1f),
                    icon = SxIcons.Volume,
                    borderColor = Sx.ProtoBtnOutline,
                    height = 48.dp
                )
                OutlineButton(
                    "New word",
                    onClick = {
                        scope.launch {
                            PublicApisClient.fetchRandomWord()?.let { wordOfDay = it }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    borderColor = Sx.ProtoBtnOutline,
                    height = 48.dp
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProtoTextField(
                    value = wordInput,
                    onValueChange = { wordInput = it; wordCheck = null },
                    placeholder = "Check word score (WordSoHard)…",
                    modifier = Modifier.weight(1f)
                )
                OutlineButton(
                    if (checkingWord) "…" else "Score",
                    onClick = {
                        scope.launch {
                            checkingWord = true
                            wordCheck = PublicApisClient.checkWordGameScore(wordInput)
                            checkingWord = false
                            if (wordCheck == null) vm.showToast("Enter a single English word to score.")
                        }
                    },
                    modifier = Modifier.weight(0.42f),
                    enabled = wordInput.trim().length >= 2 && !checkingWord,
                    borderColor = Sx.ProtoBtnOutline,
                    height = 48.dp
                )
            }
            wordCheck?.let { res ->
                Text(
                    if (res.valid) "Valid English word · Scrabble score: ${res.score}"
                    else "“${res.word}” wasn't found as a standard English word.",
                    style = SxType.BodySmall,
                    color = if (res.valid) Sx.Green else Sx.Red
                )
            }
        }
    }
}
