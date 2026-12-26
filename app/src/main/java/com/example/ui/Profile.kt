package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.*

import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import com.example.BuildConfig
import com.example.updates.AppUpdateCheckResult
import com.example.updates.AppUpdateChecker
import com.example.updates.AppUpdateInfo
import kotlinx.coroutines.launch

@Composable
fun Progress(p: UserProfile, open: (Page) -> Unit, back: () -> Unit) {
    val clock = ProgressEngine.clock(System.currentTimeMillis())
    val score = ProgressEngine.overallScore(p)
    val delta = ProgressEngine.weeklyDelta(p, clock)
    val bars = ProgressEngine.weekBars(p, clock)
    val top = bars.maxOfOrNull { it.minutes }?.coerceAtLeast(1) ?: 1
    Sheet({ Top(back, "Progress") }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                MonoLabel("Weekly journal")
                Text("Your growth", style = SxType.Title)
            }
            ArtImage(R.drawable.img_progress_laurel, Modifier.size(68.dp, 59.dp))
        }
        Gap(14)
        SxCard(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1.35f).padding(vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    MonoLabel("Overall score")
                    Gap(14)
                    Box(Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize().padding(5.dp)) {
                            val stroke = Stroke(8.dp.toPx(), cap = StrokeCap.Round)
                            drawCircle(Sx.Track, style = stroke)
                            drawArc(Sx.Ink, -90f, score * 3.6f, false, style = stroke)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$score%", style = SxType.BigNumber.copy(fontSize = 23.sp, lineHeight = 27.sp))
                            Text("${if (delta >= 0) "↑ +" else "↓ "}$delta%", style = SxType.ButtonSmall,
                                color = if (delta < 0) Sx.Red else Sx.Green)
                        }
                    }
                }
                VerticalHairline(Modifier.fillMaxHeight())
                Column(Modifier.weight(1f)) {
                    listOf("Minutes" to ProgressEngine.totalMinutes(p).toString(),
                        "Streak" to "${ProgressEngine.currentStreak(p, clock)}d",
                        "Sessions" to p.totalSessions.toString()).forEachIndexed { i, (label, value) ->
                        if (i > 0) Hairline()
                        Column(Modifier.padding(horizontal = 15.dp, vertical = 10.dp)) {
                            MonoLabel(label)
                            Text(value, style = SxType.Stat)
                        }
                    }
                }
            }
        }
        Gap(14)
        SxCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("This week", Modifier.weight(1f), style = SxType.Section)
                    MonoLabel("Daily min")
                }
                Gap(14)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    bars.forEach { bar ->
                        Column(Modifier.width(28.dp).semantics { contentDescription = "${bar.label}, ${bar.minutes} minutes" },
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.height(70.dp), contentAlignment = Alignment.BottomCenter) {
                                Box(Modifier.width(16.dp).height((bar.minutes*70f / top).coerceAtLeast(2f).dp)
                                    .background(if (bar.minutes == 0) Sx.Track else if (bar.isToday) Sx.Ink else Sx.BarInactive,
                                        RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)))
                            }
                            Gap(6)
                            MonoLabel(bar.label)
                        }
                    }
                }
                Gap(5)
                Hairline()
            }
        }
        Gap(14)
        SxCard(Modifier.fillMaxWidth()) {
            Column {
                Column(Modifier.padding(15.dp)) {
                    Text("Skill Breakdown", style = SxType.Section)
                    Text("Tap any skill for a targeted drill.", style = SxType.BodySmall, color = Sx.Muted)
                }
                Skill.entries.forEach { skill ->
                    Hairline()
                    val (icon, page) = when (skill) {
                        Skill.SPEAKING -> SxIcons.Mic to Page.WORD
                        Skill.GRAMMAR -> SxIcons.Pen to Page.PRACTICE
                        Skill.VOCABULARY -> SxIcons.Book to Page.STORY
                    }
                    Row(Modifier.fillMaxWidth().clickable { open(page) }.padding(16.dp, 12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon(icon, null, Modifier.size(19.dp))
                        Gutter(14)
                        Column {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(skill.title)
                                Text("${p.skill(skill)}%")
                            }
                            Gap(5)
                            SxProgressBar(p.skill(skill) / 100f, height = 6.dp)
                        }
                    }
                }
            }
        }
        Gap(16)
    }
}

@Composable
private fun Setting(icon: ImageVector, title: String, value: String = "", click: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = click).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        EditorialSvgArt(
            resId = SpeakXIllustrations.profileRowRes(title),
            contentDescription = null,
            width = 36.dp,
            containerColor = Sx.Paper,
            borderColor = Sx.Divider,
            cornerRadius = 7.dp,
            padding = 2.dp
        )
        Gutter(10)
        Text(
            title,
            style = SxType.MonoRow,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (title == "Voice Settings") { Gutter(6); Chip("New") }
        if (value.isNotEmpty()) {
            Gutter(8)
            Text(value, style = SxType.MonoBody, color = Sx.Muted, maxLines = 1, softWrap = false)
        }
        Gutter(6)
        Icon(SxIcons.ChevronRight, null, Modifier.size(14.dp), tint = Sx.Muted)
    }
}

@Composable
fun Profile(vm: SpeakXViewModel, p: UserProfile, open: (Page) -> Unit, logout: () -> Unit) {
    val clock = remember { ProgressEngine.clock(System.currentTimeMillis()) }
    val streak = ProgressEngine.currentStreak(p, clock)
    val overallScore = ProgressEngine.overallScore(p)
    val weeklyMinutes = ProgressEngine.weekBars(p, clock).sumOf { it.minutes }
    val savedCount by vm.savedWords.collectAsStateWithLifecycle()
    val blogState by vm.blogFeed.collectAsStateWithLifecycle()
    val filteredAvatars = remember(p.gender) { avatarsForGender(p.gender) }
    val currentVersion = BuildConfig.VERSION_NAME.substringBefore('-')
    val context = LocalContext.current
    var menu by rememberSaveable { mutableStateOf("") }
    var deleting by remember { mutableStateOf(false) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var manualUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    val scope = rememberCoroutineScope()
    Sheet(footer = { Actions {
        OutlineButton("Sign Out", { if (vm.cloud && p.isGuest) menu = "Sign Out" else logout() },
            borderColor = Sx.Line, icon = SxIcons.Logout, shape = RoundedCornerShape(10.dp))
    } }) {
        Gap(18)
        // #19 Header = Learner Name in Italic; #20 Removed top-right "Edit" button
        Text(
            p.firstName,
            style = SxType.DisplayXl.copy(
                fontFamily = Serif,
                fontStyle = FontStyle.Italic,
                textGeometricTransform = androidx.compose.ui.text.style.TextGeometricTransform(skewX = -0.14f)
            ),
            color = Sx.Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Gap(16)
        // #18 Clean profile hero card without inline 16-avatar grid; edit badge (>=48dp hit target) opens Edit Profile
        SxCard(Modifier.fillMaxWidth(), Sx.White, Sx.Line, shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(92.dp)) {
                        Image(
                            painterResource(avatarRes(p.avatarId)),
                            contentDescription = "Profile avatar",
                            modifier = Modifier
                                .size(82.dp)
                                .align(Alignment.Center)
                                .clip(CircleShape)
                                .border(2.dp, Sx.Ink, CircleShape)
                                .clickable { open(Page.EDIT_PROFILE) }
                        )
                        // Edit Profile pencil icon badge with >=48dp accessible hit target
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(48.dp)
                                .semantics {
                                    contentDescription = "Edit profile"
                                    role = Role.Button
                                }
                                .clickable { open(Page.EDIT_PROFILE) },
                            contentAlignment = Alignment.BottomEnd
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Sx.Ink)
                                    .border(2.dp, Sx.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    SxIcons.Pen,
                                    contentDescription = null,
                                    tint = Sx.White,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                    Gutter(16)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            buildString {
                                append("Level ${p.cefrLevel}")
                                if (p.age > 0) append(" · Age ${p.age}")
                            },
                            style = SxType.CardTitle,
                            color = Sx.Ink
                        )
                        Text(
                            "${p.anchorLanguage.title} explanations",
                            style = SxType.BodySmall,
                            color = Sx.Muted
                        )
                        Gap(4)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Chip("${streak}d streak", background = Sx.WellSoft, foreground = Sx.Ink)
                            Chip("${savedCount.size} words", background = Sx.BlueWash, foreground = Sx.BlueInk)
                        }
                    }
                }
                Gap(16)
                Hairline(color = Sx.Divider)
                Gap(12)
                // #21 Cleanly organized unified stats summary inside card
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    listOf(
                        "Streak" to "${streak}d",
                        "Score" to "${overallScore}%",
                        "This week" to "${weeklyMinutes}m"
                    ).forEachIndexed { idx, (label, value) ->
                        if (idx > 0) VerticalHairline(Modifier.height(34.dp), Sx.Divider)
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(value, style = SxType.Stat, color = Sx.Ink)
                            MonoLabel(label, color = Sx.Muted)
                        }
                    }
                }
            }
        }
        Gap(22)
        // #29 Removed Progress Journal, Accessibility, and Subscription rows
        MonoLabel("Learning", Modifier.padding(start = 4.dp), color = Sx.Muted)
        Gap(6)
        SxCard(Modifier.fillMaxWidth(), Sx.White, Sx.Line, shape = RoundedCornerShape(14.dp)) {
            Column {
                Setting(SxIcons.Book, "Saved Library", "${savedCount.size} words") { open(Page.LIBRARY) }
                Hairline(color = Sx.Divider)
                Setting(SxIcons.Sliders, "Learning Preferences", p.anchorLanguage.short) { open(Page.EDIT_PROFILE) }
                Hairline(color = Sx.Divider)
                Setting(SxIcons.Mic, "Voice & Tutor", vm.selectedCoach.collectAsStateWithLifecycle().value.name) { open(Page.TUTOR_SELECT) }
            }
        }
        Gap(18)
        MonoLabel("Account", Modifier.padding(start = 4.dp), color = Sx.Muted)
        Gap(6)
        SxCard(Modifier.fillMaxWidth(), Sx.White, Sx.Line, shape = RoundedCornerShape(14.dp)) {
            Column {
                Setting(SxIcons.Shield, "Privacy & Security") { menu = "Privacy & Security" }
                if (BuildConfig.SELF_UPDATE_ENABLED) {
                    Hairline(color = Sx.Divider)
                    Setting(
                        SxIcons.ArrowUp,
                        if (checkingUpdate) "Checking updates…" else "Check for Updates",
                        "v$currentVersion"
                    ) {
                        if (!checkingUpdate) {
                            checkingUpdate = true
                            AppUpdateChecker.clearSkippedVersion(context)
                            scope.launch {
                                when (val res = AppUpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME)) {
                                    is AppUpdateCheckResult.UpdateAvailable -> manualUpdate = res.info
                                    is AppUpdateCheckResult.UpToDate -> vm.showToast("SpeakX v${res.currentVersion} is up to date.")
                                    is AppUpdateCheckResult.Failed -> vm.showToast(res.message)
                                }
                                checkingUpdate = false
                            }
                        }
                    }
                }
                Hairline(color = Sx.Divider)
                Setting(SxIcons.Bookmark, "Drive Cloud Backup", "15 GB") { menu = "Drive Cloud Backup" }
                Hairline(color = Sx.Divider)
                Setting(SxIcons.Book, "About SpeakX", "v$currentVersion") { menu = "About SpeakX" }
            }
        }
        Gap(12)
    }
    manualUpdate?.let { update ->
        AppUpdateDialog(
            update = update,
            currentVersion = currentVersion,
            onUpdateNow = {
                AppUpdateChecker.openUpdateLink(context, update)
                manualUpdate = null
            },
            onLater = { manualUpdate = null },
            onSkipVersion = {
                AppUpdateChecker.skipVersion(context, update.tagName)
                manualUpdate = null
            }
        )
    }
    if (menu.isNotEmpty()) AlertDialog(
        onDismissRequest = { if (!deleting) menu = "" }, containerColor = Sx.White,
        title = { Text(menu, style = SxType.Title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                when (menu) {
                    "Learning Preferences" -> {
                        var nickDraft by rememberSaveable { mutableStateOf(p.nickname) }
                        var ageDraft by rememberSaveable { mutableStateOf(if (p.age > 0) p.age.toString() else "") }
                        MonoLabel("What should we call you?")
                        Gap(6)
                        OutlinedTextField(
                            value = nickDraft,
                            onValueChange = { nickDraft = it.take(40); vm.setNickname(nickDraft) },
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Gap(10)
                        MonoLabel("Age")
                        Gap(6)
                        OutlinedTextField(
                            value = ageDraft,
                            onValueChange = { raw ->
                                val d = raw.filter(Char::isDigit).take(3)
                                ageDraft = d
                                vm.setAge(d.toIntOrNull() ?: 0)
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Gap(12)
                        MonoLabel("Explain in")
                        AnchorLanguage.entries.forEach { l ->
                            Row(Modifier.fillMaxWidth().clickable { vm.setAnchorLanguage(l) }.padding(vertical = 10.dp)) {
                                RadioDot(l == p.anchorLanguage); Gutter(); Text(l.title)
                            }
                        }
                        Gap()
                        MonoLabel("Daily minutes")
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            listOf(5, 10, 15, 20, 30).forEach { time ->
                                Text(time.toString(), Modifier.clickable { vm.setDailyMinutes(time) }.padding(10.dp),
                                    color = if (time == p.dailyMinutes) Sx.BlueInk else Sx.Ink,
                                    fontWeight = if (time == p.dailyMinutes) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                        Gap()
                        MonoLabel("Goals")
                        Goal.entries.forEach { g ->
                            Row(Modifier.fillMaxWidth().clickable {
                                if (g !in p.goals) vm.setGoals(p.goals + g)
                                else if (p.goals.size > 1) vm.setGoals(p.goals - g)
                            }.padding(vertical = 10.dp)) {
                                RadioDot(g in p.goals); Gutter(); Text(g.title)
                            }
                        }
                    }
                    "Voice Settings" -> {
                        val currentCoach by vm.selectedCoach.collectAsStateWithLifecycle()
                        MonoLabel("Tutor Voice (Indian English & Hinglish)")
                        Gap(6)
                        VoiceCoaches.all.forEach { voiceOpt ->
                            val chosen = voiceOpt.id == currentCoach.id
                            Row(
                                Modifier.fillMaxWidth()
                                    .clickable { vm.selectVoiceCoach(voiceOpt) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioDot(chosen)
                                Gutter()
                                Column(Modifier.weight(1f)) {
                                    Text(voiceOpt.geminiVoice, style = SxType.Body)
                                    Text(
                                        if (voiceOpt.id == "kore" || voiceOpt.id == "aoede") "Female · Indian English" else "Male · Indian English",
                                        style = SxType.BodySmall,
                                        color = Sx.Muted
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        vm.voice.speak(
                                            "Hello, I am ${voiceOpt.geminiVoice}, your SpeakX English and Hinglish tutor.",
                                            voiceOpt.geminiVoice,
                                            p.slowSpeech
                                        )
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, Sx.Line),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("Preview", style = SxType.BodySmall, color = Sx.Ink)
                                }
                            }
                        }
                        Gap(10)
                        Text("Slow down story narration and word examples.")
                        Switch(p.slowSpeech, vm::setSlowSpeech)
                    }
                    "Drive Cloud Backup" -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val savedWords by vm.savedWords.collectAsStateWithLifecycle()
                        val chapterProgress by vm.chapterProgress.collectAsStateWithLifecycle()
                        var backupInfo by remember { mutableStateOf<com.example.data.DriveSyncPointer?>(null) }
                        Text(
                            "Full progress, saved words & settings stay in your hidden Google Drive appDataFolder (15 GB free per user). Firestore keeps only a tiny <= 1 KB sync pointer.",
                            style = SxType.BodySmall,
                            color = Sx.Muted
                        )
                        PrimaryButton("Create Backup Snapshot", onClick = {
                            val snap = com.example.data.DriveBackupSnapshot(
                                exportedAtMs = System.currentTimeMillis(),
                                revision = (backupInfo?.revision ?: 0L) + 1L,
                                userId = p.userId,
                                displayName = p.displayName,
                                anchorLanguage = p.anchorLanguage,
                                cefrLevel = p.cefrLevel,
                                dailyMinutes = p.dailyMinutes,
                                streakDays = p.streakDays,
                                totalSeconds = p.totalSeconds,
                                totalSessions = p.totalSessions,
                                completedLessons = p.completedLessons.toSet() + chapterProgress.completedLessonIds,
                                savedWords = savedWords,
                                weakTopics = chapterProgress.weakTopics
                            )
                            backupInfo = com.example.data.DriveAppDataSync.saveLocalSnapshot(context, snap)
                            vm.showToast("Backup snapshot saved (${backupInfo?.sizeBytes ?: 0} B).")
                        })
                        backupInfo?.let { ptr ->
                            NoteBox("Sync Pointer Verified", color = Sx.GreenSoft, labelColor = Sx.Green) {
                                Text("File: ${com.example.data.DriveAppDataSync.BACKUP_FILENAME}", style = SxType.BodySmall)
                                Text("Size: ${ptr.sizeBytes} bytes · Rev ${ptr.revision}", style = SxType.BodySmall)
                                Text("Pointer <= 1 KB: ${if (ptr.fitsPointerBudget()) "Yes" else "No"}", style = SxType.BodySmall)
                                Text("SHA-256: ${ptr.sha256.take(16)}…", style = SxType.MonoBody)
                            }
                        }
                    }
                    "About SpeakX" -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("SpeakX v$currentVersion — Your personal English & Hinglish speaking journal. Practice structured lessons, dictionary search, curated public-domain reading, and on-device pronunciation.")
                        Hairline(color = Sx.Divider)
                        MonoLabel("Content & Open-Source Attributions", color = Sx.Muted)
                        Text(
                            "• SpeakX Original lessons & guides: CC BY-SA 4.0\n" +
                            "• Wiktionary definitions & Hindi glosses: CC BY-SA 4.0\n" +
                            "• Tatoeba example sentences: CC BY 2.0 FR\n" +
                            "• Open English WordNet relations: CC BY 4.0\n" +
                            "• Public-domain books: Project Gutenberg (Gutendex)\n" +
                            "• Fonts (Newsreader, Plus Jakarta Sans, Noto Sans Devanagari): SIL OFL 1.1\n" +
                            "• AndroidX, Jetpack Compose & Firebase SDKs: Apache 2.0",
                            style = SxType.BodySmall,
                            color = Sx.Muted
                        )
                    }
                    "Accessibility" -> { Text("Reduce motion in the live voice waveform."); Switch(p.reducedMotion, vm::setReducedMotion) }
                    "Subscription" -> Text("Free access to all six levels, stories and practice. Live coaching requires an online account.")
                    "Sign Out" -> Text("This anonymous account has no sign-in method. You may lose access to its journal when you sign out.")
                    "Privacy & Security" -> {
                        val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
                        Text(if (vm.cloud) "Your journal syncs to Firebase. Audio and interview transcripts are sent for coaching when you use voice features."
                            else "Your guest journal stays on this device. Signing out leaves it available to the next guest on this device.")
                        Gap(8)
                        TextButton({
                            val exportJson = buildString {
                                append("{\n")
                                append("  \"name\": \"${p.firstName}\",\n")
                                append("  \"level\": \"${p.cefrLevel}\",\n")
                                append("  \"anchorLanguage\": \"${p.anchorLanguage.title}\",\n")
                                append("  \"dailyMinutes\": ${p.dailyMinutes},\n")
                                append("  \"totalSessions\": ${p.totalSessions},\n")
                                append("  \"score\": ${ProgressEngine.overallScore(p)}\n")
                                append("}")
                            }
                            clipboard.setText(androidx.compose.ui.text.AnnotatedString(exportJson))
                            vm.showToast("Journal JSON copied to clipboard.")
                        }) { Text("Export my data (Copy JSON)", color = Sx.BlueInk) }
                        TextButton({ menu = "Delete permanently?" }) { Text(if (vm.cloud) "Erase cloud journal" else "Erase guest journal", color = Sx.Red) }
                    }
                    "Delete permanently?" -> Text(if (vm.cloud) "Erase this journal and its progress? Your sign-in and any older SpeakX data will remain. This cannot be undone."
                        else "This will erase this device’s guest progress and preferences. You cannot undo this.")
                }
            }
        },
        confirmButton = {
            when (menu) {
                "Sign Out" -> TextButton(logout) { Text("Sign Out") }
                "Delete permanently?" -> TextButton({
                    deleting = true
                    scope.launch {
                        if (vm.eraseJournal()) logout()
                        else { deleting = false; vm.showToast("Could not erase the journal. Check your connection and retry.") }
                    }
                }, enabled = !deleting) { Text(if (deleting) "Deleting…" else "Delete", color = Sx.Red) }
                else -> TextButton({ menu = "" }) { Text("Done") }
            }
        },
        dismissButton = { if (menu in listOf("Delete permanently?", "Sign Out")) {
            TextButton({ menu = "" }, enabled = !deleting) { Text("Cancel") }
        } })
}
