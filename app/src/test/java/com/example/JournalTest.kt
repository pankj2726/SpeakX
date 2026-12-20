package com.example

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.data.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.junit.Assert.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class JournalTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private fun tap(text: String) { ui.onNodeWithText(text).performClick() }
    private fun tag(tag: String) { ui.onNodeWithTag(tag).performClick() }
    private val routes = listOf("WELCOME", "LANGUAGE", "GENDER", "GOALS", "READY", "HOME", "LEARN", "LIVE",
        "WORD", "PRACTICE", "STORIES_FEED", "STORY", "LIBRARY", "INTERVIEW", "PROGRESS", "PROFILE")
    private fun page(page: String) {
        if (page != "WELCOME") ui.onNodeWithTag(page).assertIsDisplayed()
        if (System.getenv("SPEAKX_PREVIEWS") != "1") return
        ui.waitForIdle()
        ui.runOnIdle {
            val view = ui.activity.window.decorView
            val out = java.io.File("build/previews").apply { mkdirs() }
            val screen = android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(screen))
            val name = (routes.indexOf(page)+1).toString().padStart(2,'0') + "_" + page + ".png"
            java.io.File(out, name).outputStream().use { screen.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            screen.recycle()
        }
    }
    private fun back() { ui.onNodeWithContentDescription("Back").performClick() }

    @Test fun allScreensAndGuestPersistence() {
        page("WELCOME")
        tag("start")
        tag("guest")
        page("LANGUAGE")
        tap("Hinglish")
        tap("Continue")
        page("GENDER")
        tap("Female")
        ui.onNodeWithText("Meera").assertIsDisplayed().performClick()
        tap("Continue")
        page("GOALS")
        ui.onNodeWithText("Continue").assertIsNotEnabled()
        tap("Job & Career")
        tap("Confidence")
        page("GOALS")
        tap("Continue")
        page("READY")
        tap("Start Learning")
        page("HOME")
        ui.onNodeWithText("STORIES & BOOKS").performScrollTo().performClick()
        page("STORIES_FEED")
        ui.onNodeWithText("A New Beginning").performScrollTo().performClick()
        page("STORY")
        tap("Read full story →")
        back()
        back()
        ui.onNodeWithText("Job Interview").performScrollTo().performClick()
        page("INTERVIEW")
        tap("Start Practice")
        page("LIVE")
        ui.onNodeWithContentDescription("End").performClick()
        back()
        tag("nav_speak")
        page("LIVE")
        ui.onNodeWithContentDescription("End").performClick()
        tag("nav_learn")
        page("LEARN")
        tap("B1")
        tap("A1")
        tap("Open module →")
        ui.onNodeWithText("Sounds of English").performScrollTo().performClick()
        page("WORD")
        tap("Next →")
        back()
        tag("nav_practice")
        page("PRACTICE")
        val cat = CatalogParser.loadBundled(ui.activity)
        val qs = ProgressEngine.seededChallenge(cat.challenges.getValue("A1"), "A1",
            ProgressEngine.clock(System.currentTimeMillis()).today)
        assertEquals(5, qs.size)
        qs.forEachIndexed { i, q ->
            tap(q.options[q.answer])
            if (i == 2) page("PRACTICE")
            tap(if (i == 4) "Finish" else "Next")
        }
        ui.onNodeWithText("5 of 5 correct").assertExists()
        tap("See progress")
        page("PROGRESS")
        back()
        tag("nav_profile")
        page("PROFILE")
        ui.onNodeWithContentDescription("Avatar 8 Diya").performScrollTo().performClick()
        assertEquals(8, UserRepository(ui.activity).localProfile().avatarId)
        assertEquals(UserGender.FEMALE, UserRepository(ui.activity).localProfile().gender)
        ui.onNodeWithContentDescription("Avatar 2 Meera").performScrollTo().performClick()
        val stored = UserRepository(ui.activity).localProfile()
        assertEquals(2, stored.avatarId)
        assertEquals(100, stored.grammar)
        assertEquals(1, stored.totalSessions)
        assertEquals(AnchorLanguage.HINGLISH, stored.anchorLanguage)
        assertEquals(setOf(Goal.JOB_CAREER, Goal.CONFIDENCE), stored.goals)
        tap("Sign Out")
        tag("start")
        tag("guest")
        page("HOME")
    }
}
