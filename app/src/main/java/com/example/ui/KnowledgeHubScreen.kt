package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.EnglishKnowledgeHub
import com.example.data.UserProfile
import com.example.ui.components.Chip
import com.example.ui.components.Hairline
import com.example.ui.components.MonoLabel
import com.example.ui.components.ProtoTextField
import com.example.ui.components.SxCard
import com.example.ui.components.SxIcons
import com.example.ui.components.SxTopBar
import com.example.ui.theme.Serif
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType
import com.example.viewmodel.SpeakXViewModel

/**
 * Curated Spoken English Knowledge Hub combining:
 * - CC0-1.0 methods, writing tips, AI playbooks & open-access links from `yvoronoy/awesome-english`.
 * - Original SpeakX bilingual (EN + HI + Hinglish) daily sentences, verb forms, vocab builders,
 *   interview/email upgrades, and pronunciation stress tips.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KnowledgeHubScreen(
    vm: SpeakXViewModel,
    p: UserProfile,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val coach by vm.selectedCoach.collectAsStateWithLifecycle()
    var activeTab by rememberSaveable { mutableStateOf(EnglishKnowledgeHub.Tab.PHRASES) }
    var search by rememberSaveable { mutableStateOf("") }
    var situationFilter by rememberSaveable { mutableStateOf("All") }
    var resourceCategory by rememberSaveable { mutableStateOf("All") }

    val openUrl: (String) -> Unit = { raw ->
        if (raw.startsWith("https://", ignoreCase = true)) {
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(raw))) }
        }
    }
    val speakText: (String) -> Unit = { line ->
        vm.voice.speak(line, coach.geminiVoice, p.slowSpeech, coach.id)
    }

    Sheet(header = {
        SxTopBar(onBack) {
            Text("Knowledge Hub", style = SxType.TopBar)
        }
    }) {
        Gap(4)
        Text(
            "Daily phrases, verb forms, vocab builders, career templates, and free open-access English guides.",
            style = SxType.BodySmall,
            color = Sx.Muted
        )
        Gap(12)

        // Search input
        ProtoTextField(
            value = search,
            onValueChange = { search = it.take(80) },
            placeholder = when (activeTab) {
                EnglishKnowledgeHub.Tab.PHRASES -> "Search phrases, Hindi, or situation…"
                EnglishKnowledgeHub.Tab.VERBS -> "Search V1, V2, V3, or Hindi…"
                EnglishKnowledgeHub.Tab.VOCAB -> "Search root words or terms…"
                EnglishKnowledgeHub.Tab.CAREER -> "Search interview or email tips…"
                EnglishKnowledgeHub.Tab.METHODS -> "Search study methods or traps…"
                EnglishKnowledgeHub.Tab.RESOURCES -> "Search free podcasts, tools, tests…"
            }
        )
        Gap(10)

        // Horizontal tab strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EnglishKnowledgeHub.Tab.entries.forEach { tab ->
                val selected = tab == activeTab
                Box(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(CircleShape)
                        .background(if (selected) Sx.Ink else Sx.White)
                        .border(1.dp, if (selected) Sx.Ink else Sx.Line, CircleShape)
                        .clickable(role = Role.Tab) { activeTab = tab }
                        .padding(horizontal = 15.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        tab.label,
                        style = SxType.ButtonSmall.copy(fontSize = 13.sp),
                        color = if (selected) Sx.Paper else Sx.Ink
                    )
                }
            }
        }
        Gap(14)

        when (activeTab) {
            EnglishKnowledgeHub.Tab.PHRASES -> {
                val situations = remember { listOf("All") + EnglishKnowledgeHub.dailyPhrases.map { it.situation }.distinct() }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    situations.forEach { s ->
                        val active = s == situationFilter
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) Sx.BlueSoft else Sx.Well)
                                .border(1.dp, if (active) Sx.BlueInk else Sx.Line, CircleShape)
                                .clickable { situationFilter = s }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(s, style = SxType.BodySmall, color = if (active) Sx.BlueInk else Sx.InkSoft)
                        }
                    }
                }
                Gap(10)
                val rows = remember(search, situationFilter) {
                    EnglishKnowledgeHub.filterPhrases(search, situationFilter)
                }
                if (rows.isEmpty()) {
                    EmptyHubCard("No matching phrases found.")
                } else {
                    rows.forEach { item ->
                        SxCard(modifier = Modifier.fillMaxWidth(), color = Sx.White, borderColor = Sx.Line) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Chip(item.situation, background = Sx.BlueSoft, foreground = Sx.BlueInk)
                                        Chip(item.tone, background = Sx.Well, foreground = Sx.InkSoft)
                                    }
                                    Text(
                                        item.english,
                                        style = SxType.CardTitle.copy(fontFamily = Serif, fontSize = 18.sp, lineHeight = 24.sp),
                                        color = Sx.Ink
                                    )
                                    Text(item.hindi, style = SxType.Hindi.copy(fontSize = 14.sp), color = Sx.InkSoft)
                                    Text(item.hinglish, style = SxType.BodySmall, color = Sx.Muted)
                                }
                                SpeakMiniButton(item.english) { speakText(item.english) }
                            }
                        }
                        Gap(9)
                    }
                }
            }

            EnglishKnowledgeHub.Tab.VERBS -> {
                val rows = remember(search) { EnglishKnowledgeHub.filterVerbs(search) }
                if (rows.isEmpty()) {
                    EmptyHubCard("No matching verbs found.")
                } else {
                    rows.forEach { v ->
                        SxCard(modifier = Modifier.fillMaxWidth(), color = Sx.White, borderColor = Sx.Line) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text("V1 ${v.v1}", style = SxType.CardTitle.copy(color = Sx.BlueInk))
                                            Text("·", color = Sx.Muted)
                                            Text("V2 ${v.v2}", style = SxType.CardTitle)
                                            Text("·", color = Sx.Muted)
                                            Text("V3 ${v.v3}", style = SxType.CardTitle)
                                        }
                                        Text(v.hindi, style = SxType.Hindi.copy(fontSize = 13.sp), color = Sx.Muted)
                                    }
                                    SpeakMiniButton("${v.v1}, ${v.v2}, ${v.v3}. ${v.example}") {
                                        speakText("${v.v1}, ${v.v2}, ${v.v3}. ${v.example}")
                                    }
                                }
                                Hairline(color = Sx.Divider)
                                Text(v.example, style = SxType.BodySmall.copy(fontStyle = FontStyle.Italic), color = Sx.InkSoft)
                            }
                        }
                        Gap(8)
                    }
                }
            }

            EnglishKnowledgeHub.Tab.VOCAB -> {
                val q = search.trim().lowercase()
                val subs = remember(q) {
                    EnglishKnowledgeHub.oneWordSubstitutions.filter {
                        q.isEmpty() || it.word.lowercase().contains(q) || it.definition.lowercase().contains(q) || it.hindi.contains(q)
                    }
                }
                val roots = remember(q) {
                    EnglishKnowledgeHub.rootWords.filter {
                        q.isEmpty() || it.root.lowercase().contains(q) || it.meaning.lowercase().contains(q) ||
                            it.hindi.contains(q) || it.examples.any { e -> e.lowercase().contains(q) }
                    }
                }
                Text("One-Word Substitutions", style = SxType.Section, color = Sx.Ink)
                Gap(8)
                subs.forEach { ow ->
                    SxCard(modifier = Modifier.fillMaxWidth(), color = Sx.White, borderColor = Sx.Line) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(ow.word, style = SxType.Title.copy(fontFamily = Serif, fontSize = 20.sp), color = Sx.Ink)
                                Text(ow.definition, style = SxType.BodySmall, color = Sx.InkSoft)
                                Text(ow.hindi, style = SxType.Hindi.copy(fontSize = 13.sp), color = Sx.BlueInk)
                                Text("“${ow.example}”", style = SxType.BodySmall.copy(fontStyle = FontStyle.Italic), color = Sx.Muted)
                            }
                            SpeakMiniButton("${ow.word}. ${ow.example}") { speakText("${ow.word}. ${ow.example}") }
                        }
                    }
                    Gap(8)
                }
                Gap(10)
                Text("Greek & Latin Root Words", style = SxType.Section, color = Sx.Ink)
                Gap(8)
                roots.forEach { rt ->
                    SxCard(modifier = Modifier.fillMaxWidth(), color = Sx.ProtoLav, borderColor = Sx.Line) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(rt.root, style = SxType.Title.copy(fontFamily = Serif, fontSize = 20.sp), color = Sx.Ink)
                                Chip(rt.meaning, background = Sx.White, foreground = Sx.BlueInk)
                            }
                            Text(rt.hindi, style = SxType.Hindi.copy(fontSize = 13.sp), color = Sx.InkSoft)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                rt.examples.forEach { ex ->
                                    Chip(ex, background = Sx.White, foreground = Sx.Ink)
                                }
                            }
                        }
                    }
                    Gap(8)
                }
                if (subs.isEmpty() && roots.isEmpty()) EmptyHubCard("No matching vocabulary entries found.")
            }

            EnglishKnowledgeHub.Tab.CAREER -> {
                val q = search.trim().lowercase()
                val items = remember(q) {
                    EnglishKnowledgeHub.careerTemplates.filter {
                        q.isEmpty() || it.label.lowercase().contains(q) || it.group.lowercase().contains(q) ||
                            it.naturalEnglish.lowercase().contains(q) || it.avoidOrPrompt.lowercase().contains(q) || it.hindiTip.contains(q)
                    }
                }
                if (items.isEmpty()) {
                    EmptyHubCard("No matching career templates found.")
                } else {
                    items.forEach { ct ->
                        val isEmail = ct.group.contains("Email", ignoreCase = true)
                        SxCard(
                            modifier = Modifier.fillMaxWidth(),
                            color = if (isEmail) Sx.GreenSoft else Sx.ProtoYellow,
                            borderColor = Sx.Line
                        ) {
                            Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Chip(ct.group, background = Sx.White, foreground = Sx.Ink)
                                    SpeakMiniButton(ct.naturalEnglish) { speakText(ct.naturalEnglish) }
                                }
                                Text(ct.label, style = SxType.CardTitle.copy(fontSize = 16.sp), color = Sx.Ink)
                                Text(ct.avoidOrPrompt, style = SxType.BodySmall, color = Sx.Red)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Sx.White)
                                        .padding(11.dp)
                                ) {
                                    Text(ct.naturalEnglish, style = SxType.Body.copy(fontSize = 14.sp), color = Sx.Ink)
                                }
                                Text(ct.hindiTip, style = SxType.Hindi.copy(fontSize = 13.sp), color = Sx.InkSoft)
                            }
                        }
                        Gap(10)
                    }
                }
            }

            EnglishKnowledgeHub.Tab.METHODS -> {
                val q = search.trim().lowercase()
                val methods = remember(q) {
                    EnglishKnowledgeHub.learningMethods.filter {
                        q.isEmpty() || it.title.lowercase().contains(q) || it.summary.lowercase().contains(q) || it.category.lowercase().contains(q)
                    }
                }
                val traps = remember(q) {
                    EnglishKnowledgeHub.pronunciationTips.filter {
                        q.isEmpty() || it.word.lowercase().contains(q) || it.tip.lowercase().contains(q) || it.hindiTip.contains(q)
                    }
                }
                Text("Learning Methods & Habits", style = SxType.Section, color = Sx.Ink)
                Gap(8)
                methods.forEach { m ->
                    val methodUrl = m.url
                    SxCard(
                        modifier = Modifier.fillMaxWidth(),
                        color = Sx.White,
                        borderColor = Sx.Line,
                        onClick = if (methodUrl != null) { { openUrl(methodUrl) } } else null
                    ) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            MonoLabel(m.category, color = Sx.BlueInk)
                            Text(m.title, style = SxType.Title.copy(fontFamily = Serif, fontSize = 19.sp), color = Sx.Ink)
                            Text(m.summary, style = SxType.BodySmall, color = Sx.InkSoft)
                            Text("In SpeakX: ${m.howToUseInSpeakX}", style = SxType.BodySmall.copy(fontWeight = FontWeight.Medium), color = Sx.Ink)
                            if (methodUrl != null) {
                                Text("Read full guide →", style = SxType.BodySmall.copy(fontStyle = FontStyle.Italic), color = Sx.BlueInk)
                            }
                        }
                    }
                    Gap(9)
                }
                Gap(10)
                Text("Pronunciation & Stress Traps", style = SxType.Section, color = Sx.Ink)
                Gap(8)
                traps.forEach { pt ->
                    SxCard(modifier = Modifier.fillMaxWidth(), color = Sx.White, borderColor = Sx.Line) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(pt.word, style = SxType.Title.copy(fontFamily = Serif, fontSize = 19.sp), color = Sx.Ink)
                                    Chip(pt.stressedGuide, background = Sx.ProtoPink, foreground = Sx.Ink)
                                }
                                Text(pt.tip, style = SxType.BodySmall, color = Sx.InkSoft)
                                Text(pt.hindiTip, style = SxType.Hindi.copy(fontSize = 13.sp), color = Sx.Muted)
                            }
                            SpeakMiniButton(pt.word) { speakText(pt.word) }
                        }
                    }
                    Gap(8)
                }
            }

            EnglishKnowledgeHub.Tab.RESOURCES -> {
                val categories = remember { listOf("All") + EnglishKnowledgeHub.curatedResources.map { it.category }.distinct() }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        val active = cat == resourceCategory
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) Sx.BlueSoft else Sx.Well)
                                .border(1.dp, if (active) Sx.BlueInk else Sx.Line, CircleShape)
                                .clickable { resourceCategory = cat }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(cat, style = SxType.BodySmall, color = if (active) Sx.BlueInk else Sx.InkSoft)
                        }
                    }
                }
                Gap(10)
                val rows = remember(search, resourceCategory) {
                    EnglishKnowledgeHub.filterResources(search, resourceCategory)
                }
                if (rows.isEmpty()) {
                    EmptyHubCard("No matching resources found.")
                } else {
                    rows.forEach { res ->
                        SxCard(
                            modifier = Modifier.fillMaxWidth(),
                            color = Sx.White,
                            borderColor = Sx.Line,
                            onClick = { openUrl(res.url) }
                        ) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Chip(res.category, background = Sx.Well, foreground = Sx.Ink)
                                    Chip(res.level, background = Sx.BlueSoft, foreground = Sx.BlueInk)
                                }
                                Text(res.title, style = SxType.CardTitle.copy(fontSize = 15.sp), color = Sx.Ink)
                                Text(res.description, style = SxType.BodySmall, color = Sx.Muted)
                                Text("Open resource →", style = SxType.BodySmall.copy(fontStyle = FontStyle.Italic), color = Sx.BlueInk)
                            }
                        }
                        Gap(9)
                    }
                }
            }
        }

        Gap(14)
        Hairline(color = Sx.Divider)
        Gap(10)
        Text(
            "${EnglishKnowledgeHub.AWESOME_ENGLISH_ATTRIBUTION} ${EnglishKnowledgeHub.ORIGINAL_PACKS_ATTRIBUTION}",
            style = SxType.BodySmall.copy(fontSize = 11.sp, lineHeight = 16.sp),
            color = Sx.Muted
        )
        Gap(20)
    }
}

@Composable
private fun SpeakMiniButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Sx.Well)
            .border(1.dp, Sx.Line, CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(SxIcons.Volume, "Listen to $label", tint = Sx.BlueInk, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun EmptyHubCard(text: String) {
    SxCard(modifier = Modifier.fillMaxWidth(), color = Sx.Well, borderColor = Sx.Line) {
        Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
            Text(text, style = SxType.BodySmall, color = Sx.Muted)
        }
    }
}
