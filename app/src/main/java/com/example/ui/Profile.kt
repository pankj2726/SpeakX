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
import kotlinx.coroutines.tasks.await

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
            width = 38.dp,
            containerColor = Color.Transparent,
            borderColor = Color.Transparent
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
private fun ProfileListRow(title: String, desc: String, click: () -> Unit) {
    SxCard(
        modifier = Modifier.fillMaxWidth(),
        color = Sx.White,
        borderColor = Sx.Line,
        shape = RoundedCornerShape(13.dp),
        onClick = click
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            EditorialSvgArt(
                resId = SpeakXIllustrations.profileRowRes(title),
                contentDescription = null,
                width = 53.dp
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    title,
                    style = SxType.CardTitle.copy(fontWeight = FontWeight.SemiBold),
                    color = Sx.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (desc.isNotBlank()) {
                    Text(desc, style = SxType.BodySmall, color = Sx.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Text("›", style = SxType.Title.copy(fontSize = 20.sp), color = Sx.Muted)
        }
    }
}

@Composable
fun Profile(vm: SpeakXViewModel, p: UserProfile, open: (Page) -> Unit, logout: () -> Unit) {
    val clock = remember { ProgressEngine.clock(System.currentTimeMillis()) }
    val streak = ProgressEngine.currentStreak(p, clock)
    val overallScore = ProgressEngine.overallScore(p)
    val savedCount by vm.savedWords.collectAsStateWithLifecycle()
    val avatarTint by vm.avatarTintIndex.collectAsStateWithLifecycle()
    val activeCoach by vm.selectedCoach.collectAsStateWithLifecycle()
    val currentVersion = BuildConfig.VERSION_NAME
    val context = LocalContext.current
    var menu by rememberSaveable { mutableStateOf("") }
    var deleting by remember { mutableStateOf(false) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var manualUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var backupInfo by remember { mutableStateOf<com.example.data.DriveSyncPointer?>(null) }
    var firebaseProjectId by remember { mutableStateOf("") }
    var firebaseAppCheckOk by remember { mutableStateOf<Boolean?>(null) }
    var firebaseAppCheckCode by remember { mutableStateOf("") }
    var checkingFirebase by remember { mutableStateOf(false) }
    var pingingAi by remember { mutableStateOf(false) }
    var aiPingResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    val firestoreDbId = remember(context) { context.getString(R.string.firestore_database_id).trim() }
    val savedWordsState by vm.savedWords.collectAsStateWithLifecycle()
    val chapterProgressState by vm.chapterProgress.collectAsStateWithLifecycle()
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    if (menu == "Check for Updates") {
        Sheet(header = { SxTopBar({ menu = "" }) { Text("Check for Updates", style = SxType.TopBar) } }) {
            Gap(6)
            Box(
                modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(16.dp)).background(Sx.BlueSoft),
                contentAlignment = Alignment.Center
            ) {
                EditorialSvgArt(resId = R.drawable.ill_prof_check_for_updates, contentDescription = "Check for updates", width = 230.dp)
            }
            Gap(16)
            Text("Keep learning, smoothly.", style = SxType.Display.copy(fontSize = 30.sp, lineHeight = 33.sp), color = Sx.Ink)
            Gap(6)
            Text("Check GitHub Releases for the latest signed SpeakX update without losing your progress.", style = SxType.Body, color = Sx.Muted)
            Gap(16)
            SxCard(Modifier.fillMaxWidth(), Sx.White, Sx.Line, shape = RoundedCornerShape(16.dp)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Version", style = SxType.CardTitle, color = Sx.Ink)
                    Text("v$currentVersion", style = SxType.Body, color = Sx.Muted)
                }
            }
            Gap(16)
            PrimaryButton(if (checkingUpdate) "Checking updates…" else "Check for updates", onClick = {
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
            }, enabled = !checkingUpdate)
            Gap(16)
        }
        manualUpdate?.let { update ->
            AppUpdateDialog(
                update = update,
                currentVersion = currentVersion,
                onUpdateNow = { AppUpdateChecker.openUpdateLink(context, update); manualUpdate = null },
                onLater = { manualUpdate = null },
                onSkipVersion = { AppUpdateChecker.skipVersion(context, update.tagName); manualUpdate = null }
            )
        }
        return
    }

    if (menu == "Drive Cloud Backup") {
        Sheet(header = { SxTopBar({ menu = "" }) { Text("Drive Cloud Backup", style = SxType.TopBar) } }) {
            Gap(6)
            Box(
                modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(16.dp)).background(Sx.BlueSoft),
                contentAlignment = Alignment.Center
            ) {
                EditorialSvgArt(resId = R.drawable.ill_prof_drive_cloud_backup, contentDescription = "Drive Cloud Backup", width = 230.dp)
            }
            Gap(16)
            Text("Your progress, protected.", style = SxType.Display.copy(fontSize = 30.sp, lineHeight = 33.sp), color = Sx.Ink)
            Gap(6)
            Text("Full progress, saved words & settings stay in your hidden Google Drive appDataFolder (15 GB free). Firestore keeps only a tiny <= 1 KB sync pointer.", style = SxType.Body, color = Sx.Muted)
            Gap(16)
            SxCard(Modifier.fillMaxWidth(), Sx.White, Sx.Line, shape = RoundedCornerShape(16.dp)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Connection", style = SxType.CardTitle, color = Sx.Ink)
                    Text(if (backupInfo != null) "Snapshot rev ${backupInfo!!.revision}" else if (vm.cloud) "Ready" else "Local only", style = SxType.Body, color = Sx.Muted)
                }
            }
            backupInfo?.let { ptr ->
                Gap(12)
                NoteBox("Sync Pointer Verified", color = Sx.GreenSoft, labelColor = Sx.Green) {
                    Text("File: ${com.example.data.DriveAppDataSync.BACKUP_FILENAME}", style = SxType.BodySmall)
                    Text("Size: ${ptr.sizeBytes} bytes · Rev ${ptr.revision}", style = SxType.BodySmall)
                    Text("Pointer <= 1 KB: ${if (ptr.fitsPointerBudget()) "Yes" else "No"}", style = SxType.BodySmall)
                    Text("SHA-256: ${ptr.sha256.take(16)}…", style = SxType.MonoBody)
                }
            }
            Gap(16)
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
                    completedLessons = p.completedLessons.toSet() + chapterProgressState.completedLessonIds,
                    savedWords = savedWordsState,
                    weakTopics = chapterProgressState.weakTopics
                )
                backupInfo = com.example.data.DriveAppDataSync.saveLocalSnapshot(context, snap)
                vm.showToast("Backup snapshot saved (${backupInfo?.sizeBytes ?: 0} B).")
            })
            Gap(16)
        }
        return
    }

    if (menu == "Firebase Cloud") {
        BackHandler { menu = "" }
        suspend fun runFirebaseCheck(): Boolean {
            firebaseProjectId = runCatching {
                com.google.firebase.FirebaseApp.getInstance().options.projectId.orEmpty()
            }.getOrDefault("")
            var checkCode = ""
            val appCheckOk = try {
                var ok = false
                kotlinx.coroutines.withTimeout(20_000L) {
                    val token = com.google.firebase.appcheck.FirebaseAppCheck.getInstance()
                        .getAppCheckToken(false)
                        .await()
                    ok = token.token.isNotBlank()
                }
                if (!ok) checkCode = CheckFailure.UNKNOWN.code
                ok
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                checkCode = e.aiCauseText().checkFailure().code
                false
            }
            firebaseAppCheckOk = appCheckOk
            firebaseAppCheckCode = checkCode
            return firebaseProjectId.isNotBlank() && appCheckOk
        }
        LaunchedEffect(menu) {
            if (firebaseAppCheckOk == null && !checkingFirebase) {
                checkingFirebase = true
                runFirebaseCheck()
                checkingFirebase = false
            }
        }
        Sheet(header = { SxTopBar({ menu = "" }) { Text("Firebase Cloud", style = SxType.TopBar) } }) {
            Gap(6)
            Box(
                modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(16.dp)).background(Sx.BlueSoft),
                contentAlignment = Alignment.Center
            ) {
                EditorialSvgArt(resId = R.drawable.ill_prof_drive_cloud_backup, contentDescription = "Firebase Cloud", width = 185.dp)
            }
            Gap(14)
            Text("Firebase Cloud", style = SxType.Display.copy(fontSize = 30.sp, lineHeight = 33.sp), color = Sx.Ink)
            Gap(6)
            Text(
                "Firebase powers Google Sign-In, Cloud Firestore profile sync, App Check security, and Gemini AI Logic.",
                style = SxType.Body,
                color = Sx.Muted
            )
            Gap(16)
            SxCard(Modifier.fillMaxWidth(), Sx.White, Sx.Line, shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Project", style = SxType.CardTitle, color = Sx.Ink)
                        Text(
                            firebaseProjectId.ifBlank { if (checkingFirebase) "Checking…" else "Not configured" },
                            style = SxType.MonoBody,
                            color = Sx.Muted
                        )
                    }
                    Hairline(color = Sx.Line)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Firestore DB", style = SxType.Body, color = Sx.Ink)
                        Text(
                            if (firestoreDbId.isNotBlank()) "Connected" else "Missing",
                            style = SxType.MonoBody,
                            color = if (firestoreDbId.isNotBlank()) Sx.Green else Sx.Muted
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Google Sign-In", style = SxType.Body, color = Sx.Ink)
                        Text(
                            if (vm.cloud) "Signed in" else "Guest (local only)",
                            style = SxType.MonoBody,
                            color = if (vm.cloud) Sx.Green else Sx.Muted
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("App Check", style = SxType.Body, color = Sx.Ink)
                        Text(
                            when {
                                checkingFirebase -> "Checking…"
                                firebaseAppCheckOk == true -> "Verified"
                                firebaseAppCheckOk == false ->
                                    if (firebaseAppCheckCode.isNotBlank()) "Unavailable · $firebaseAppCheckCode"
                                    else "Unavailable"
                                else -> "Pending"
                            },
                            style = SxType.MonoBody,
                            color = if (firebaseAppCheckOk == true) Sx.Green else Sx.Muted
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Gemini AI Logic", style = SxType.Body, color = Sx.Ink)
                        Text(
                            if (vm.cloud) "Active · ${BuildConfig.TUTOR_TEXT_MODEL}" else "Sign in required",
                            style = SxType.MonoBody,
                            color = if (vm.cloud) Sx.Green else Sx.Muted
                        )
                    }
                    aiPingResult?.let { (ok, detail) ->
                        Hairline(color = Sx.Line)
                        Text(
                            "AI ping: $detail",
                            style = SxType.MonoBody.copy(fontSize = 11.sp),
                            color = if (ok) Sx.Green else Sx.Red,
                            modifier = Modifier.testTag("firebase_ai_ping_result")
                        )
                    }
                }
            }
            Gap(12)
            NoteBox("Google Cloud SQL", color = Sx.BlueSoft, labelColor = Sx.BlueInk) {
                Text(
                    "Android apps should not connect directly to Cloud SQL. To use Cloud SQL, deploy a server-side API (e.g., Cloud Run or Cloud Functions) in Google Cloud and connect it to this Firebase project.",
                    style = SxType.BodySmall,
                    color = Sx.Ink
                )
            }
            Gap(16)
            PrimaryButton(
                text = if (checkingFirebase) "Checking Firebase…" else "Check Firebase Status",
                onClick = {
                    if (!checkingFirebase) {
                        checkingFirebase = true
                        scope.launch {
                            val ok = runFirebaseCheck()
                            vm.showToast(
                                if (ok) "Firebase online · $firebaseProjectId"
                                else "Firebase check incomplete — verify sign-in & App Check."
                            )
                            checkingFirebase = false
                        }
                    }
                },
                enabled = !checkingFirebase,
                modifier = Modifier.testTag("firebase_check_button")
            )
            Gap(10)
            OutlineButton(
                text = if (pingingAi) "Testing Gemini AI…" else "Test Gemini AI",
                onClick = {
                    if (!pingingAi) {
                        pingingAi = true
                        scope.launch {
                            val result = vm.tutorService.pingAi()
                            aiPingResult = result
                            vm.showToast(
                                if (result.first) "Gemini AI OK · ${result.second}"
                                else "Gemini AI failed · ${result.second}"
                            )
                            pingingAi = false
                        }
                    }
                },
                borderColor = Sx.ProtoBtnOutline,
                height = 48.dp,
                shape = CircleShape,
                modifier = Modifier.testTag("firebase_ai_ping_button")
            )
            Gap(10)
            OutlineButton(
                text = "Done",
                onClick = { menu = "" },
                borderColor = Sx.ProtoBtnOutline,
                height = 48.dp,
                shape = CircleShape
            )
            Gap(16)
        }
        return
    }

    if (menu == "Privacy & Security") {
        Sheet(header = { SxTopBar({ menu = "" }) { Text("Privacy & Security", style = SxType.TopBar) } }) {
            Gap(6)
            Box(Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                EditorialSvgArt(resId = R.drawable.ill_prof_privacy_security, contentDescription = "Privacy and Security", width = 185.dp)
            }
            Gap(10)
            Text("Privacy & Security", style = SxType.Display.copy(fontSize = 30.sp, lineHeight = 33.sp), color = Sx.Ink)
            Gap(6)
            Text(
                if (vm.cloud) "Your journal syncs to Firebase. Audio and interview transcripts are sent for coaching only when you use voice features."
                else "Your guest journal stays on this device. No account data is sent to a server.",
                style = SxType.Body,
                color = Sx.Muted
            )
            Gap(18)
            OutlineButton("Export my data (Copy JSON)", {
                val exportJson = org.json.JSONObject()
                    .put("name", p.firstName)
                    .put("level", p.cefrLevel)
                    .put("anchorLanguage", p.anchorLanguage.title)
                    .put("dailyMinutes", p.dailyMinutes)
                    .put("totalSessions", p.totalSessions)
                    .put("score", ProgressEngine.overallScore(p))
                    .toString(2)
                clipboard.setText(androidx.compose.ui.text.AnnotatedString(exportJson))
                vm.showToast("Journal JSON copied to clipboard.")
            }, borderColor = Sx.ProtoBtnOutline, height = 48.dp, shape = CircleShape)
            Gap(10)
            OutlineButton(if (vm.cloud) "Erase cloud journal" else "Erase local journal", {
                menu = "Delete permanently?"
            }, borderColor = Sx.ProtoWrongLine, height = 48.dp, shape = CircleShape)
            Gap(16)
            PrimaryButton("Done", { menu = "" })
            Gap(16)
        }
        return
    }
    Sheet {
        Gap(12)
        // Exact SpeakX_Profile (2).html header: italic learner name + subtitle + right `.iconbtn` edit pencil
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    p.firstName,
                    style = SxType.Display.copy(
                        fontFamily = Serif,
                        fontStyle = FontStyle.Italic,
                        fontSize = 31.sp,
                        lineHeight = 34.sp
                    ),
                    color = Sx.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Gap(3)
                Text("Your learning journal", style = SxType.Body, color = Sx.Muted)
            }
            ProtoIconButton(
                icon = SxIcons.Pen,
                contentDescription = "Edit profile",
                onClick = { open(Page.EDIT_PROFILE) }
            )
        }
        Gap(16)
        // White profile hero card with 66.dp avatar (opens Avatar Studio directly!) + 3-col `.stats`
        SxCard(Modifier.fillMaxWidth(), Sx.White, Sx.Line, shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(15.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clickable(role = Role.Button) { open(Page.AVATAR_SELECT) }
                            .semantics { contentDescription = "Change avatar" }
                    ) {
                        ProtoAvatar(
                            avatarId = p.avatarId,
                            tintIndex = avatarTint,
                            size = 66.dp,
                            borderColor = Sx.ProtoAvatarBorder,
                            borderWidth = 1.dp,
                            contentDescription = null
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            buildString {
                                append("Level ${p.cefrLevel}")
                                if (p.age > 0) append(" · Age ${p.age}")
                            },
                            style = SxType.Title.copy(fontSize = 20.sp, lineHeight = 24.sp),
                            color = Sx.Ink
                        )
                        Text("${p.anchorLanguage.title} explanations", style = SxType.Body, color = Sx.Muted)
                        Text("${p.dailyMinutes}m daily target", style = SxType.BodySmall, color = Sx.Muted)
                    }
                }
                Gap(16)
                Hairline(color = Sx.Line)
                Gap(12)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    listOf(
                        "Streak" to "${streak}d",
                        "Score" to "${overallScore}%",
                        "Saved words" to savedCount.size.toString()
                    ).forEachIndexed { idx, (label, value) ->
                        if (idx > 0) VerticalHairline(Modifier.height(38.dp), Sx.Line)
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(value, style = SxType.Title.copy(fontSize = 26.sp, lineHeight = 28.sp), color = Sx.Ink)
                            Gap(2)
                            Text(label, style = SxType.Label.copy(fontSize = 11.sp, letterSpacing = 0.sp), color = Sx.Muted)
                        }
                    }
                }
            }
        }
        Gap(22)
        Text("Learning", style = SxType.Title.copy(fontSize = 23.sp), color = Sx.Ink)
        Gap(11)
        Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
            ProfileListRow("Saved Library", "${savedCount.size} words") { open(Page.SAVED_COLLECTION) }
            ProfileListRow("Learning Preferences", p.anchorLanguage.short) { open(Page.LEARNING_PREFS) }
            ProfileListRow("Voice & Tutor", activeCoach.name) { open(Page.TUTOR_SELECT) }
        }
        Gap(22)
        Text("Account", style = SxType.Title.copy(fontSize = 23.sp), color = Sx.Ink)
        Gap(11)
        Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
            ProfileListRow("Privacy & Security", "") { menu = "Privacy & Security" }
            if (BuildConfig.SELF_UPDATE_ENABLED) {
                ProfileListRow(
                    if (checkingUpdate) "Checking updates…" else "Check for Updates",
                    "v$currentVersion"
                ) { menu = "Check for Updates" }
            }
            ProfileListRow("Firebase Cloud", if (vm.cloud) "Connected" else "Local only") { menu = "Firebase Cloud" }
            ProfileListRow("Drive Cloud Backup", "App data · 15 GB") { menu = "Drive Cloud Backup" }
            ProfileListRow("About SpeakX", "v$currentVersion") { open(Page.ABOUT_SPEAKX) }
        }
        Gap(15)
        OutlineButton(
            text = "Sign out",
            onClick = { logout() },
            borderColor = Sx.ProtoBtnOutline,
            height = 48.dp,
            shape = CircleShape
        )
        Gap(20)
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
                        ProtoTextField(
                            value = nickDraft,
                            onValueChange = { nickDraft = it.take(40); vm.setNickname(nickDraft) },
                            placeholder = "Your name",
                            modifier = Modifier.fillMaxWidth()
                        )
                        Gap(10)
                        MonoLabel("Age")
                        Gap(6)
                        ProtoTextField(
                            value = ageDraft,
                            onValueChange = { raw ->
                                val d = raw.filter(Char::isDigit).take(3)
                                ageDraft = d
                                vm.setAge(d.toIntOrNull() ?: 0)
                            },
                            placeholder = "Age",
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                            ),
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
                        MonoLabel("Tutor Voice (Hindi & Indian English)")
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
                                    Text(voiceOpt.name, style = SxType.Body)
                                    Text(
                                        "${voiceOpt.genderLabel} · ${voiceOpt.toneDescriptor} · ${voiceOpt.tutorId}",
                                        style = SxType.BodySmall,
                                        color = Sx.Muted
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        vm.voice.speak(
                                            VoiceCoaches.previewLine(voiceOpt),
                                            voiceOpt.geminiVoice,
                                            p.slowSpeech,
                                            voiceOpt.id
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
                            "• Fonts (Lora, DM Sans, JetBrains Mono, Noto Sans Devanagari): SIL OFL 1.1\n" +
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
                            val exportJson = org.json.JSONObject().apply {
                                put("name", p.firstName)
                                put("level", p.cefrLevel)
                                put("anchorLanguage", p.anchorLanguage.title)
                                put("dailyMinutes", p.dailyMinutes)
                                put("totalSessions", p.totalSessions)
                                put("score", ProgressEngine.overallScore(p))
                            }.toString(2)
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
