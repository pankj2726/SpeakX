package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.AnchorLanguage
import com.example.data.Goal
import com.example.data.JournalReaderStore
import com.example.data.JournalStories
import com.example.data.JournalStory
import com.example.data.JournalTranslator
import com.example.data.UserProfile
import com.example.data.VoiceCoaches
import com.example.ui.components.EditorialSvgArt
import com.example.ui.components.Hairline
import com.example.ui.components.PrimaryButton
import com.example.ui.components.ProtoIconButton
import com.example.ui.components.ProtoTutorAvatar
import com.example.ui.components.SxCard
import com.example.ui.components.SxIcons
import com.example.ui.components.SxTopBar
import com.example.ui.components.markup
import com.example.ui.theme.Serif
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType
import com.example.viewmodel.SpeakXViewModel

/**
 * Exact `preferences()` & `optionsView()` screens from `SpeakX-Line-Art (1).html`.
 */
@Composable
fun LearningPreferencesScreen(
    vm: SpeakXViewModel,
    p: UserProfile,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val store = remember { JournalReaderStore(context) }
    val coach by vm.selectedCoach.collectAsStateWithLifecycle()
    var rPrefs by remember { mutableStateOf(store.preferences()) }
    var activeMenu by remember { mutableStateOf<String?>(null) }

    BackHandler {
        if (activeMenu != null) activeMenu = null else onBack()
    }

    val menuKey = activeMenu
    if (menuKey != null) {
        val title = when (menuKey) {
            "language" -> "Explanation language"
            "level" -> "English level"
            "goals" -> "Learning goals"
            "target" -> "Daily target"
            "reading" -> "Reading & display"
            "accent" -> "Pronunciation"
            else -> "Tutor guidance"
        }
        Sheet(
            header = { SxTopBar({ activeMenu = null }) { Text("", style = SxType.TopBar) } },
            footer = { Actions { PrimaryButton("Done", { activeMenu = null }) } }
        ) {
            Text(title, style = SxType.Display, color = Sx.Ink)
            Spacer(Modifier.height(14.dp))
            when (menuKey) {
                "language" -> {
                    Box(Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                        EditorialSvgArt(R.drawable.ill_lib_translate, null, 185.dp)
                    }
                    Spacer(Modifier.height(10.dp))
                    AnchorLanguage.entries.forEach { lang ->
                        PrefOptionRow(lang.title, p.anchorLanguage == lang) { vm.setAnchorLanguage(lang) }
                    }
                }
                "level" -> {
                    Box(Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                        EditorialSvgArt(R.drawable.ill_prof_level_a1, null, 185.dp)
                    }
                    Spacer(Modifier.height(10.dp))
                    listOf(
                        "A1" to "Beginner", "A2" to "Elementary", "B1" to "Intermediate",
                        "B2" to "Upper intermediate", "C1" to "Advanced", "C2" to "Proficient"
                    ).forEach { (code, desc) ->
                        PrefOptionRow("$code · $desc", p.cefrLevel == code) { vm.setLevel(code) }
                    }
                }
                "goals" -> {
                    Goal.entries.forEach { g ->
                        val checked = g in p.goals
                        PrefOptionRow(g.title, checked) {
                            if (checked && p.goals.size == 1) {
                                vm.showToast("Choose at least one goal")
                            } else {
                                vm.setGoals(if (checked) p.goals - g else p.goals + g)
                            }
                        }
                    }
                }
                "target" -> {
                    Box(Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                        EditorialSvgArt(R.drawable.ill_task_today_s_tasks, null, 185.dp)
                    }
                    Spacer(Modifier.height(10.dp))
                    listOf(5, 10, 15, 20, 30).forEach { mins ->
                        PrefOptionRow("$mins minutes", p.dailyMinutes == mins) { vm.setDailyMinutes(mins) }
                    }
                }
                "reading" -> {
                    Text("Page colour", style = SxType.Title.copy(fontSize = 20.sp), color = Sx.Ink)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Paper", "Sepia", "Night").forEach { m ->
                            PrefChipTile(m, rPrefs.themeMode == m, Modifier.weight(1f)) {
                                val next = rPrefs.copy(themeMode = m, nightOverride = m)
                                rPrefs = next; store.savePreferences(next)
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("Text size", style = SxType.Title.copy(fontSize = 20.sp), color = Sx.Ink)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(18, 21, 24, 27).forEach { sz ->
                            PrefChipTile("${sz}", rPrefs.textSizeSp == sz, Modifier.weight(1f)) {
                                val next = rPrefs.copy(textSizeSp = sz)
                                rPrefs = next; store.savePreferences(next)
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("Voice speed", style = SxType.Title.copy(fontSize = 20.sp), color = Sx.Ink)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0.75f to "0.75×", 1.0f to "1×", 1.25f to "1.25×").forEach { (spd, lbl) ->
                            PrefChipTile(lbl, kotlin.math.abs(rPrefs.voiceSpeed - spd) < 0.05f, Modifier.weight(1f)) {
                                val next = rPrefs.copy(voiceSpeed = spd)
                                rPrefs = next; store.savePreferences(next)
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Show translations", style = SxType.Option, color = Sx.Ink)
                        Switch(
                            checked = rPrefs.showTranslations,
                            onCheckedChange = {
                                val next = rPrefs.copy(showTranslations = it)
                                rPrefs = next; store.savePreferences(next)
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = Sx.ProtoSwitchOn)
                        )
                    }
                }
                "accent" -> {
                    Box(Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                        EditorialSvgArt(R.drawable.ill_lib_listening, null, 185.dp)
                    }
                    Spacer(Modifier.height(10.dp))
                    listOf("India" to "Indian English", "UK" to "British English", "US" to "American English").forEach { (key, lbl) ->
                        PrefOptionRow(lbl, rPrefs.accent == key) {
                            val next = rPrefs.copy(accent = key)
                            rPrefs = next; store.savePreferences(next)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Preview ${coach.name}'s voice",
                        style = SxType.ButtonSmall,
                        color = Sx.BlueInk,
                        modifier = Modifier.clickable {
                            vm.voice.speak(VoiceCoaches.previewLine(coach), coach.geminiVoice, false, coach.id)
                        }.padding(vertical = 8.dp)
                    )
                }
                "guidance" -> {
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Show tutor after each article", style = SxType.Option, color = Sx.Ink, modifier = Modifier.weight(1f))
                        Switch(
                            checked = rPrefs.tutorHelpAfterArticle,
                            onCheckedChange = {
                                val next = rPrefs.copy(tutorHelpAfterArticle = it)
                                rPrefs = next; store.savePreferences(next)
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = Sx.ProtoSwitchOn)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Choose your tutor", style = SxType.Title.copy(fontSize = 21.sp), color = Sx.Ink)
                    Spacer(Modifier.height(8.dp))
                    VoiceCoaches.all.forEach { opt ->
                        val selected = opt.id == coach.id
                        SxCard(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            color = if (selected) Sx.GreenSoft else Sx.White,
                            borderColor = if (selected) Color(0xFF246441) else Sx.Line,
                            shape = RoundedCornerShape(14.dp),
                            onClick = { vm.selectVoiceCoach(opt) }
                        ) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                ProtoTutorAvatar(voiceId = opt.id, size = 50.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(opt.name, style = SxType.CardTitle, color = if (selected) Color(0xFF1E3929) else Sx.Ink)
                                    Text(opt.toneDescriptor, style = SxType.BodySmall, color = if (selected) Color(0xFF2E5440) else Sx.Muted)
                                }
                                if (selected) Icon(SxIcons.Check, null, tint = Color(0xFF246441), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        return
    }

    Sheet(header = { SxTopBar(onBack) { Text("Learning preferences", style = SxType.TopBar) } }) {
        // Exact `.xprefs` sage-green hero banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(if (Sx.isDark) Color(0xFF27403B) else Color(0xFFE2EFDF))
                .padding(horizontal = 15.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                markup("Learn at\n*your pace.*"),
                style = SxType.Title.copy(fontFamily = Serif, fontSize = 24.sp, lineHeight = 27.sp),
                color = Sx.Ink,
                modifier = Modifier.weight(1f)
            )
            EditorialSvgArt(
                resId = R.drawable.ill_prof_learning_preferences,
                contentDescription = null,
                width = 126.dp,
                containerColor = Color.Transparent
            )
        }
        Spacer(Modifier.height(18.dp))
        Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
            PrefIndexRow("Explanation language", p.anchorLanguage.title, R.drawable.ill_lib_translate) { activeMenu = "language" }
            PrefIndexRow("English level", p.cefrLevel, R.drawable.ill_prof_level_a1) { activeMenu = "level" }
            PrefIndexRow("Learning goals", p.goals.joinToString(", ") { it.title }, R.drawable.ill_prof_learning) { activeMenu = "goals" }
            PrefIndexRow("Daily target", "${p.dailyMinutes}m", R.drawable.ill_task_today_s_tasks) { activeMenu = "target" }
            PrefIndexRow("Reading & display", "${rPrefs.themeMode} · ${rPrefs.textSizeSp} px", R.drawable.ill_lib_books) { activeMenu = "reading" }
            PrefIndexRow("Pronunciation", rPrefs.accent, R.drawable.ill_lib_listening) { activeMenu = "accent" }
            PrefIndexRow("Tutor guidance", coach.name, R.drawable.ill_prof_voice_tutor) { activeMenu = "guidance" }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun PrefIndexRow(title: String, value: String, artRes: Int, onClick: () -> Unit) {
    SxCard(Modifier.fillMaxWidth(), Sx.White, Sx.Line, shape = RoundedCornerShape(13.dp), onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            EditorialSvgArt(resId = artRes, contentDescription = null, width = 52.dp)
            Column(Modifier.weight(1f)) {
                Text(title, style = SxType.CardTitle, color = Sx.Ink)
                Text(value, style = SxType.BodySmall, color = Sx.Muted, maxLines = 1)
            }
            Text("›", style = SxType.Title, color = Sx.Muted)
        }
    }
}

@Composable
private fun PrefOptionRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .heightIn(min = 53.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Color(0xFFDCEEE0) else Sx.White)
            .border(1.dp, if (selected) Color(0xFF246441) else Sx.Line, RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            style = SxType.Option.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal),
            color = if (selected) Color(0xFF1E3929) else Sx.Ink
        )
        if (selected) Icon(SxIcons.Check, null, tint = Color(0xFF246441), modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun PrefChipTile(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) Color(0xFFDCEEE0) else Sx.White)
            .border(1.dp, if (selected) Color(0xFF246441) else Sx.Line, RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = SxType.Body.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal), color = if (selected) Color(0xFF1E3929) else Sx.Ink)
    }
}

/**
 * Exact `aboutSx()` screen from `SpeakX-Line-Art (1).html`.
 */
@Composable
fun AboutSpeakXScreen(
    onBack: () -> Unit,
    onWatchWelcome: (() -> Unit)? = null
) {
    val version = BuildConfig.VERSION_NAME.substringBefore('-')
    var expandedIdx by remember { mutableStateOf(-1) }
    val sections = listOf(
        "What’s new" to "Six original bilingual stories, Paper/Sepia/Night reading themes, 4-color highlights, 6,502 unique QuestionBank items with anti-repeat IDs, illustrated Day/Night horizon switch, and integrated Voice & Chat tutor studio.",
        "How your data is used" to "Your preferences, highlights, notes, and bookmarks stay on your device or sync securely to Firebase/Drive appDataFolder when signed in. Audio is sent only when you actively use voice coaching.",
        "Audio and accessibility" to "Tap Aa in any reading article to adjust font size (18–27 sp), page colour, and voice speed (0.75×–1.25×). Motion respects your device reduced-motion setting.",
        "Credits" to "SpeakX Line-Art illustration & portrait collections. Lora, DM Sans, JetBrains Mono, and Noto Sans Devanagari (SIL OFL 1.1). Open-source curriculum CC BY-SA 4.0."
    )

    Sheet(header = { SxTopBar(onBack) { Text("About SpeakX", style = SxType.TopBar) } }) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.img_speakx_proto_mark),
                contentDescription = "SpeakX emblem",
                modifier = Modifier.size(68.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text("SpeakX", style = SxType.Display, color = Sx.Ink)
            Text("Reading Studio · v$version", style = SxType.BodySmall, color = Sx.Muted)
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFFFEDBC)),
                contentAlignment = Alignment.Center
            ) {
                EditorialSvgArt(R.drawable.ill_task_read_save_2_words, null, 185.dp, containerColor = Color.Transparent)
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(markup("Language for *real life.*"), style = SxType.Title.copy(fontFamily = Serif), color = Sx.Ink)
        Spacer(Modifier.height(6.dp))
        Text(
            "Read a little, listen closely and try the words in your own voice. Switch between English, Hindi and Hinglish as you learn.",
            style = SxType.Body,
            color = Sx.Muted
        )
        Spacer(Modifier.height(14.dp))
        sections.forEachIndexed { idx, (head, body) ->
            val open = expandedIdx == idx
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expandedIdx = if (open) -1 else idx }
                    .padding(vertical = 15.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(head, style = SxType.CardTitle, color = Sx.Ink)
                    Text(if (open) "−" else "+", style = SxType.Title.copy(fontSize = 20.sp), color = Sx.Muted)
                }
                if (open) {
                    Spacer(Modifier.height(8.dp))
                    Text(body, style = SxType.Body, color = Sx.Muted)
                }
            }
            Hairline(color = Sx.Line)
        }
        if (onWatchWelcome != null) {
            Spacer(Modifier.height(14.dp))
            Text(
                "Watch the welcome animation →",
                style = SxType.ButtonSmall.copy(fontSize = 13.sp),
                color = Sx.BlueInk,
                modifier = Modifier.clickable(onClick = onWatchWelcome).padding(vertical = 8.dp)
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}

/**
 * Unified `collection()` Saved Library from `SpeakX-Line-Art (1).html`:
 * Highlights (colored left stripe), Bookmarked Articles, and Saved Words with pronunciation!
 */
@Composable
fun JournalSavedCollectionScreen(
    vm: SpeakXViewModel,
    onOpenStory: (JournalStory) -> Unit,
    onBrowseStories: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val store = remember { JournalReaderStore(context) }
    val scope = rememberCoroutineScope()
    val coach by vm.selectedCoach.collectAsStateWithLifecycle()
    val savedWords by vm.savedWords.collectAsStateWithLifecycle()
    var highlights by remember { mutableStateOf(store.highlights().values.toList().reversed()) }
    val liveTrans = remember { mutableStateMapOf<String, String>() }
    val translatingKeys = remember { mutableStateMapOf<String, Boolean>() }
    val bookmarkedStories = remember {
        val ids = store.bookmarkedStoryIds()
        ids.mapNotNull(store::resolve)
    }

    Sheet(header = { SxTopBar(onBack) { Text("Saved library", style = SxType.TopBar) } }) {
        Text("Highlights", style = SxType.Title.copy(fontFamily = Serif), color = Sx.Ink)
        Spacer(Modifier.height(8.dp))
        if (highlights.isEmpty()) {
            Text("Tap a sentence in a story or book to highlight it.", style = SxType.Body, color = Sx.Muted)
        } else {
            highlights.forEach { hl ->
                val stripe = Sx.HighlightPalette.getOrElse(hl.colorIndex) { Sx.HighlightYellow }
                val shownHi = hl.translationHi.ifBlank { liveTrans[hl.key].orEmpty() }
                val isBusy = translatingKeys[hl.key] == true
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                store.resolve(hl.storyId)?.let(onOpenStory)
                            }
                    ) {
                        Box(Modifier.width(5.dp).height(64.dp).background(stripe))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(hl.sentence, style = SxType.Quote.copy(fontFamily = Serif, fontSize = 19.sp, lineHeight = 25.sp), color = Sx.Ink)
                            if (shownHi.isNotBlank()) {
                                Text(shownHi, style = SxType.Hindi.copy(fontSize = 14.5.sp, lineHeight = 21.sp), color = Sx.BlueInk)
                            }
                            Text(hl.note.ifBlank { hl.storyTitle }, style = SxType.BodySmall, color = Sx.Muted)
                        }
                    }
                    Row(
                        modifier = Modifier.padding(start = 17.dp, top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Pronounce",
                            style = SxType.ButtonSmall,
                            color = Sx.BlueInk,
                            modifier = Modifier
                                .clickable { vm.voice.speak(hl.sentence, coach.geminiVoice, false, coach.id) }
                                .padding(vertical = 4.dp)
                        )
                        Text(
                            if (isBusy) "Translating…" else if (shownHi.isNotBlank()) "Translated ✓" else "Translate",
                            style = SxType.ButtonSmall,
                            color = Sx.BlueInk,
                            modifier = Modifier
                                .clickable(enabled = !isBusy) {
                                    if (shownHi.isBlank()) {
                                        translatingKeys[hl.key] = true
                                        scope.launch {
                                            when (val res = vm.tutorService.translate(listOf(hl.sentence))) {
                                                is com.example.data.TutorResult.Success -> {
                                                    val t = res.value.firstOrNull().orEmpty()
                                                    if (t.isNotBlank()) {
                                                        liveTrans[hl.key] = t
                                                        val updated = hl.copy(translationHi = t)
                                                        highlights = store.saveHighlight(updated).values.toList().reversed()
                                                    } else {
                                                        vm.showToast("Could not translate this highlight right now.")
                                                    }
                                                }
                                                is com.example.data.TutorResult.Failure -> {
                                                    vm.showToast(res.error.userMessage)
                                                }
                                            }
                                            translatingKeys[hl.key] = false
                                        }
                                    }
                                }
                                .padding(vertical = 4.dp)
                        )
                    }
                }
                Hairline(color = Sx.Line)
            }
        }

        Spacer(Modifier.height(22.dp))
        Text("Books and articles", style = SxType.Title.copy(fontFamily = Serif), color = Sx.Ink)
        Spacer(Modifier.height(8.dp))
        if (bookmarkedStories.isEmpty()) {
            Text(
                "Browse stories →",
                style = SxType.ButtonSmall.copy(fontSize = 13.sp),
                color = Sx.BlueInk,
                modifier = Modifier.clickable(onClick = onBrowseStories).padding(vertical = 6.dp)
            )
        } else {
            bookmarkedStories.forEach { story ->
                SxCard(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    color = Sx.White,
                    borderColor = Sx.Line,
                    shape = RoundedCornerShape(13.dp),
                    onClick = { onOpenStory(story) }
                ) {
                    Row(Modifier.fillMaxWidth().padding(11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                        EditorialSvgArt(story.artRes, null, 56.dp)
                        Text(story.title, style = SxType.CardTitle, color = Sx.Ink, modifier = Modifier.weight(1f))
                        Text("›", style = SxType.Title, color = Sx.Muted)
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        Text("Words", style = SxType.Title.copy(fontFamily = Serif), color = Sx.Ink)
        Spacer(Modifier.height(8.dp))
        if (savedWords.isEmpty()) {
            Text("Save a word from the reader to revisit it here.", style = SxType.Body, color = Sx.Muted)
        } else {
            savedWords.forEach { w ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(w.word, style = SxType.Title.copy(fontFamily = Serif, fontSize = 20.sp), color = Sx.Ink)
                        Text(w.translation.ifBlank { w.definition }, style = SxType.BodySmall, color = Sx.Muted, maxLines = 1)
                    }
                    ProtoIconButton(
                        icon = SxIcons.Volume,
                        contentDescription = "Pronounce ${w.word}",
                        onClick = { vm.voice.speak(w.word, coach.geminiVoice, false, coach.id) }
                    )
                }
                Hairline(color = Sx.Line)
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}
