package com.example.ui

import android.content.Intent
import android.net.Uri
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
import androidx.compose.ui.platform.LocalContext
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

@Composable
fun Home(
    p: UserProfile,
    c: Catalog,
    tasks: List<DailyTask>,
    onRefreshTasks: () -> Unit,
    open: (Page) -> Unit,
    start: (Lesson) -> Unit
) {
    val level = c.level(p.cefrLevel)
    val lesson = ProgressEngine.nextLesson(p, level)
    val clock = ProgressEngine.clock(System.currentTimeMillis())
    val streak = ProgressEngine.currentStreak(p, clock)
    val done = level.lessons.count { it.id in p.completedLessons }
    val percent = ProgressEngine.levelProgressPercent(p, level)
    val left = ProgressEngine.remainingMinutes(p, clock)
    val target = p.dailyMinutes
    val delta = ProgressEngine.weeklyDelta(p, clock)
    var showToday by remember { mutableStateOf(false) }
    Sheet {
        Gap(8)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(markup("Hello, *${p.firstName}*"), style = SxType.Display, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("Keep writing your daily streak.", style = SxType.BodySmall, color = Sx.Muted)
            }
            SxCard(Modifier.size(40.dp), Sx.CardSoft, onClick = { showToday = true }) {
                Icon(SxIcons.Bell, "Daily update", Modifier.size(19.dp).align(Alignment.Center))
                if (left > 0) Box(Modifier.padding(10.dp).align(Alignment.TopEnd).size(5.dp).background(Sx.Blue, CircleShape))
            }
        }
        Gap(18)
        SxCard(Modifier.fillMaxWidth(), onClick = { open(Page.PROGRESS) }) {
            Column {
                Row(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Sx.HeroTop, Sx.HeroBottom)))
                    .padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Chip("Daily target")
                        Gap(8)
                        Text("$target min", style = SxType.BigNumber)
                        Text(if (left == 0) "Goal reached today" else "$left min remaining today", style = SxType.BodySmall, color = Sx.Muted)
                    }
                    ArtImage(R.drawable.img_home_hero, Modifier.size(119.dp, 103.dp))
                }
                Hairline(color = Sx.Divider)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    listOf("Streak" to if (streak == 1) "1 day" else "$streak days", "Level" to "${level.code} ${level.name}").forEachIndexed { i, (label, value) ->
                        if (i > 0) VerticalHairline(Modifier.height(52.dp), Sx.Divider)
                        Column(Modifier.weight(1f).padding(horizontal = 16.dp, vertical = 10.dp)) {
                            MonoLabel(label)
                            Gap(3)
                            Text(value, style = SxType.CardTitle)
                        }
                    }
                }
            }
        }
        Gap(14)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Continue Learning", Modifier.weight(1f), style = SxType.Section)
            MonoLabel("${done.two()} / ${level.lessons.size.two()}")
        }
        Gap(7)
        SxCard(Modifier.fillMaxWidth(), Sx.CardSoft, onClick = { start(lesson) }) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(34.dp).background(Sx.BlueWash, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    Icon(SxIcons.Chat, null, Modifier.size(16.dp), tint = Sx.BlueInk)
                }
                Gutter(9)
                Column(Modifier.weight(1f)) {
                    Text(level.unitTitle, style = SxType.CardTitle.copy(fontSize = 13.sp))
                    Text("Lesson ${level.lessons.indexOf(lesson)+1} · ${lesson.title}", style = SxType.BodySmall.copy(fontSize = 11.sp),
                        color = Sx.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Gutter(4)
                Text("Continue", Modifier.background(Sx.Ink, RoundedCornerShape(8.dp)).padding(9.dp, 6.dp),
                    style = SxType.ButtonSmall, color = Sx.White)
            }
        }
        Gap(6)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Your Progress", Modifier.weight(1f), style = SxType.Section)
            DetailLink("Details →") { open(Page.PROGRESS) }
        }
        SxCard(Modifier.fillMaxWidth(), Sx.CardSoft, onClick = { open(Page.PROGRESS) }) {
            Column(Modifier.padding(15.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${level.code} ${level.name} Course", Modifier.weight(1f), style = SxType.BodySmall, color = Sx.Muted)
                    Text("$percent%", style = SxType.Section.copy(fontSize = 19.sp))
                }
                Gap(10)
                SxProgressBar(percent / 100f, color = Sx.Blue, height = 6.dp)
                Gap(9)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("$streak-day journal streak", style = SxType.Label, color = Sx.Muted)
                    Text("${if (delta >= 0) "+" else ""}$delta% this week", style = SxType.Label, color = Sx.BlueInk)
                }
            }
        }
        Gap(10)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Fresh Tasks", Modifier.weight(1f), style = SxType.Section)
            Text(
                "Shuffle tasks",
                style = SxType.ButtonSmall,
                color = Sx.BlueInk,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Sx.BlueWash)
                    .clickable(onClick = onRefreshTasks)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Gap(7)
        tasks.forEach { task ->
            val targetPage = runCatching { Page.valueOf(task.route) }.getOrDefault(Page.PRACTICE)
            SxCard(Modifier.fillMaxWidth(), Sx.CardSoft, onClick = { open(targetPage) }) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Chip(task.category, background = Sx.WellSoft, foreground = Sx.BlueInk)
                    Gutter(8)
                    Column(Modifier.weight(1f)) {
                        Text(task.title, style = SxType.CardTitle.copy(fontSize = 13.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(task.subtitle, style = SxType.BodySmall.copy(fontSize = 11.sp), color = Sx.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    MonoLabel("${task.minutes}m")
                }
            }
            Gap(6)
        }
        Spring()
        Gap(12)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(Triple("Stories & Books", "Online library", Page.STORIES_FEED), Triple("Roleplay", "Job Interview", Page.INTERVIEW))
                .forEach { (name, title, targetPage) ->
                    SxCard(Modifier.weight(1f), Sx.CardSoft, onClick = { open(targetPage) }) {
                        Column(Modifier.padding(horizontal = 13.dp, vertical = 11.dp)) {
                            MonoLabel(name, color = Sx.BlueInk)
                            Gap(2)
                            Text(title, style = SxType.CardTitle.copy(fontSize = 13.sp))
                            Text(
                                if (targetPage == Page.STORIES_FEED) "Long-press lookup"
                                else "AI simulator",
                                style = SxType.BodySmall,
                                color = Sx.Muted
                            )
                        }
                    }
                }
        }
        Gap(14)
    }
    if (showToday) AlertDialog(onDismissRequest = { showToday = false },
        title = { Text("Today’s journal", style = SxType.Title) },
        text = { Text(if (left == 0) "You've reached your daily goal. Come back tomorrow to keep your streak."
            else "$left minutes to go. Try today's grammar challenge or listen to the story.") },
        confirmButton = { TextButton({ showToday = false; open(Page.PRACTICE) }) { Text("Practice") } },
        dismissButton = { TextButton({ showToday = false }) { Text("Close") } })
}

fun Int.two() = toString().padStart(2, '0')

@Composable
fun Courses(p: UserProfile, c: Catalog, setLevel: (String) -> Unit, start: (Lesson) -> Unit, back: () -> Unit) {
    val level = c.level(p.cefrLevel)
    var expanded by rememberSaveable(level.code) { mutableStateOf(false) }
    Sheet({ SxTopBar(back, trailing = { MonoLabel("CEFR") }) { Text("Courses", style = SxType.TopBar) } }) {
        Gap(6)
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            c.levels.forEach { entry ->
                val checked = entry.code == level.code
                SxCard(Modifier.weight(1f).height(38.dp).semantics { selected = checked },
                    if (checked) Sx.Ink else Sx.CardSoft, if (checked) Sx.Ink else Sx.Line,
                    shape = RoundedCornerShape(7.dp), onClick = { setLevel(entry.code) }) {
                    Text(entry.code, Modifier.align(Alignment.Center), style = SxType.Button,
                        color = if (checked) Sx.White else Sx.Ink)
                }
            }
        }
        Gap(14)
        SxCard(Modifier.fillMaxWidth(), onClick = { expanded = !expanded }) {
            Row(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Sx.HeroTop, Sx.HeroBottom)))
                .padding(start = 16.dp, end = 10.dp, top = 16.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Chip("Level ${level.index.two()} · ${level.units} units")
                    Gap(8)
                    Text(markup("${level.code} *${level.name}*"), style = SxType.Title)
                    Text(level.tagline, color = Sx.Muted, style = SxType.BodySmall)
                    Gap(4)
                    DetailLink(if (expanded) "Show popular ↑" else "Open module →") { expanded = !expanded }
                }
                ArtImage(R.drawable.img_course_folder, Modifier.width(102.dp).height(100.dp))
            }
        }
        Gap(17)
        val shown = if (expanded) level.lessons else level.lessons.take(3)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (expanded) level.unitTitle else "Popular Lessons", Modifier.weight(1f), style = SxType.Section)
            MonoLabel("${shown.size} of ${level.lessons.size}")
        }
        Gap(12)
        shown.forEachIndexed { i, lesson ->
            SxCard(Modifier.fillMaxWidth(), Sx.CardSoft, onClick = { start(lesson) }) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    val res = when (lesson.icon) {
                        "coffee" -> R.drawable.img_lesson_coffee
                        "grammar" -> R.drawable.img_lesson_grammar
                        else -> R.drawable.img_lesson_handshake
                    }
                    ArtImage(res, Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)), false)
                    Gutter(12)
                    Column(Modifier.weight(1f)) {
                        Text(lesson.title, style = SxType.CardTitle)
                        Text("Lesson ${(i+1).two()} · ${lesson.minutes} min", style = SxType.MonoBody, color = Sx.Muted)
                    }
                    if (lesson.id in p.completedLessons) StatusBadge(true)
                    else Icon(SxIcons.ChevronRight, null, Modifier.size(16.dp), tint = Sx.Muted)
                }
            }
            Gap(10)
        }
        val context = LocalContext.current
        val resources = remember(level.code) { RealCourseResources.forLevel(level.code) }
        Gap(12)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Real Free Courses", Modifier.weight(1f), style = SxType.Section)
            Chip("${level.code} open access", background = Sx.BlueWash, foreground = Sx.BlueInk)
        }
        Gap(4)
        Text(
            "Curated lessons from trusted English educators worldwide. Opens in your browser.",
            style = SxType.BodySmall,
            color = Sx.Muted
        )
        Gap(10)
        resources.forEach { resource ->
            SxCard(
                modifier = Modifier.fillMaxWidth(),
                color = Sx.White,
                onClick = {
                    if (resource.url.startsWith("https://", ignoreCase = true)) {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(resource.url)))
                        }
                    }
                }
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Chip(resource.provider, background = Sx.WellSoft, foreground = Sx.Ink)
                        Chip(resource.durationLabel, background = Sx.BlueWash, foreground = Sx.BlueInk)
                    }
                    Gap(7)
                    Text(resource.title, style = SxType.CardTitle.copy(fontSize = 15.sp))
                    Gap(3)
                    Text(resource.description, style = SxType.BodySmall, color = Sx.Muted)
                    Gap(7)
                    Text(
                        "Open free course →",
                        style = SxType.BodySmall.copy(fontFamily = Serif, fontStyle = FontStyle.Italic),
                        color = Sx.BlueInk
                    )
                }
            }
            Gap(10)
        }
        Gap(10)
    }
}
