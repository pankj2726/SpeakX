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
    private val routes = listOf("WELCOME", "LANGUAGE", "GENDER", "GOALS", "TUTOR_SELECT", "READY", "HOME", "LEARN", "LIVE",
        "WORD", "PRACTICE", "STORIES_FEED", "STORY", "LIBRARY", "INTERVIEW", "PROGRESS", "PROFILE", "EDIT_PROFILE", "AVATAR_SELECT")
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
        tag("guest")
        page("LANGUAGE")
        tap("Hinglish")
        tap("Continue")
        page("GENDER")
        ui.onNodeWithText("Continue").assertIsNotEnabled()
        ui.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag("setup_name"))).performTextInput("Adi")
        ui.onNodeWithText("Continue").assertIsNotEnabled()
        tap("Male")
        ui.onNodeWithText("Continue").assertIsEnabled()
        tap("Continue")
        page("GOALS")
        ui.onNodeWithText("Continue").assertIsNotEnabled()
        tap("Job & Career")
        tap("Confidence")
        page("GOALS")
        tap("Continue")
        page("TUTOR_SELECT")
        ui.onNodeWithText("Continue with Koda").performClick()
        page("READY")
        tap("Start Learning")
        page("HOME")
        // Zero-dummy Home guarantee (v2.1.0): offline shows honest empty/retry state or real articles, never SpeakX guides.
        ui.onNodeWithText("How to Stop Translating in Your Head and Think Directly in English").assertDoesNotExist()
        tag("nav_speak")
        page("LIVE")
        ui.onNodeWithContentDescription("End").performClick()
        tag("nav_learn")
        page("LEARN")
        ui.onNodeWithText("Chapters").assertExists()
        tag("nav_practice")
        page("PRACTICE")
        ui.onNodeWithText("9-Type Quiz Lab").assertExists()
        ui.onNodeWithText("Word-Match Timer").assertExists()
        ui.onNodeWithText("Dictionary & Library").assertExists()
        tag("nav_profile")
        page("PROFILE")
        ui.onNodeWithContentDescription("Edit profile").performClick()
        page("EDIT_PROFILE")
        ui.onNodeWithText("Change avatar").performClick()
        page("AVATAR_SELECT")
        ui.onNodeWithContentDescription(avatarOption(2).label).performClick()
        tap("Save avatar")
        page("EDIT_PROFILE")
        tap("Save changes")
        page("PROFILE")
        val stored = UserRepository(ui.activity).localProfile()
        assertEquals(2, stored.avatarId)
        assertEquals("Adi", stored.nickname)
        assertEquals(UserGender.MALE, stored.gender)
        assertEquals(AnchorLanguage.HINGLISH, stored.anchorLanguage)
        assertEquals(setOf(Goal.JOB_CAREER, Goal.CONFIDENCE), stored.goals)
        ui.onNodeWithText("Sign out").performScrollTo().performClick()
        tag("guest")
        page("HOME")
    }
}
