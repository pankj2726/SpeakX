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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AnchorLanguage
import com.example.ui.components.Chip
import com.example.ui.components.MonoLabel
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
        0 -> Sx.NeoLavender
        1 -> Sx.NeoButter
        else -> Sx.NeoSky
    }
    val label = when (activeTense) {
        0 -> "PAST TENSE"
        1 -> "PRESENT TENSE"
        else -> "FUTURE TENSE"
    }

    Sheet(header = {
        SxTopBar(onDone, trailing = { Chip("${index + 1}/${tenseBank.size}", background = tint, foreground = Sx.NeoInk, border = Sx.NeoInk) }) {
            Text("Tense Machine", style = SxType.TopBar)
        }
    }) {
        Gap(10)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NeoSvgBadge("clock", size = 54.dp)
            Column(Modifier.weight(1f)) {
                MonoLabel("INTERACTIVE TIMELINE", color = Sx.BlueInk)
                Text(row.baseVerb, style = SxType.Title.copy(fontFamily = Serif, fontStyle = FontStyle.Italic), color = Sx.NeoInk)
            }
        }
        Gap(16)
        // Neo-Brutalist 3-way Past / Present / Future selector
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Past", "Present", "Future").forEachIndexed { idx, name ->
                val chosen = activeTense == idx
                NeoOutlineBox(
                    color = if (chosen) Sx.NeoInk else Sx.White,
                    shadowDp = if (chosen) 3 else 0,
                    radiusDp = 12,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).clickable { activeTense = idx }
                ) {
                    Text(
                        name,
                        style = SxType.Button,
                        color = if (chosen) Sx.White else Sx.NeoInk,
                        modifier = Modifier.align(Alignment.Center).padding(vertical = 12.dp)
                    )
                }
            }
        }
        Gap(16)
        NeoOutlineBox(color = tint, shadowDp = 4, radiusDp = 18, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(label, style = SxType.LabelMedium.copy(fontFamily = Mono, letterSpacing = 1.4.sp), color = Sx.NeoInk)
                Text(
                    sentence,
                    style = SxType.Display.copy(fontSize = 23.sp, lineHeight = 29.sp, fontFamily = Serif),
                    color = Sx.NeoInk
                )
                Text(hindi, style = SxType.Hindi.copy(fontSize = 15.sp), color = Sx.BlueInk)
                Gap(4)
                NeoOutlineBox(
                    color = Sx.White,
                    shadowDp = 2,
                    radiusDp = 10,
                    modifier = Modifier.heightIn(min = 44.dp).clickable { vm.pronounceWord(sentence) }
                ) {
                    Row(
                        Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(SxIcons.Volume, null, Modifier.size(16.dp), tint = Sx.NeoInk)
                        Text("Hear sentence", style = SxType.ButtonSmall, color = Sx.NeoInk)
                    }
                }
            }
        }
        Gap(14)
        NoteBox("Grammar Rule Tip", labelColor = Sx.NeoInk, color = Sx.WellSoft) {
            Text(row.tip, style = SxType.BodySmall, color = Sx.InkSoft)
        }
        Gap(18)
        PrimaryButton(
            text = if (index < tenseBank.lastIndex) "Next Verb Pattern →" else "Restart Cycle",
            onClick = { index = (index + 1) % tenseBank.size }
        )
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
 * Dedicated Neo-Brutalist **Grammar Challenge** sub-screen replacing the removed inline Practice card.
 */
@Composable
fun GrammarChallengeScreen(vm: SpeakXViewModel, anchor: AnchorLanguage, onDone: () -> Unit) {
    var index by remember { mutableIntStateOf(0) }
    var chosen by remember(index) { mutableStateOf<Int?>(null) }
    var streak by remember { mutableIntStateOf(0) }
    val item = grammarFixBank[index % grammarFixBank.size]

    Sheet(header = {
        SxTopBar(onDone, trailing = { Chip("Streak $streak", background = Sx.NeoMint, foreground = Sx.NeoInk, border = Sx.NeoInk) }) {
            Text("Grammar Fixes", style = SxType.TopBar)
        }
    }) {
        Gap(10)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NeoSvgBadge("layers", size = 54.dp)
            Column(Modifier.weight(1f)) {
                MonoLabel("INDIANISM → GLOBAL ENGLISH", color = Sx.BlueInk)
                Text("Spot the natural sentence", style = SxType.Title.copy(fontFamily = Serif, fontStyle = FontStyle.Italic), color = Sx.NeoInk)
            }
        }
        Gap(16)
        item.options.forEachIndexed { idx, opt ->
            val picked = chosen == idx
            val isRight = chosen != null && idx == item.answer
            val isWrong = chosen != null && picked && idx != item.answer
            NeoOutlineBox(
                color = when {
                    isRight -> Sx.NeoMint
                    isWrong -> Sx.NeoRose
                    else -> Sx.White
                },
                shadowDp = if (isRight || picked) 3 else 0,
                radiusDp = 14,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(enabled = chosen == null) {
                        chosen = idx
                        if (idx == item.answer) streak++ else streak = 0
                    }
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isRight || isWrong) StatusBadge(isRight) else RadioDot(false)
                    Gutter(12)
                    Text(opt, style = SxType.Option.copy(fontWeight = FontWeight.Medium), color = Sx.NeoInk, modifier = Modifier.weight(1f))
                }
            }
            Gap(10)
        }
        if (chosen != null) {
            Gap(4)
            NoteBox("Why?") { Hint(item.whyEn, item.whyHi, anchor) }
            Gap(14)
            PrimaryButton(
                text = if (index < grammarFixBank.lastIndex) "Next Fix →" else "Play Again",
                onClick = { index = (index + 1) % grammarFixBank.size }
            )
        }
        Gap(16)
    }
}
