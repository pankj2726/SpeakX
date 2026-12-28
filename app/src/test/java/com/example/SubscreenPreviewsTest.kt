package com.example

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.test.core.app.ApplicationProvider
import com.example.data.*
import com.example.ui.*
import com.example.ui.theme.SpeakXTheme
import com.example.ui.theme.Sx
import com.example.viewmodel.SpeakXViewModel
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SubscreenPreviewsTest {

    @get:Rule
    val ui = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    private fun capture(name: String) {
        if (System.getenv("SPEAKX_PREVIEWS") != "1") return
        ui.waitForIdle()
        ui.runOnIdle {
            val view: View = ui.activity.window.decorView
            if (view.width <= 0 || view.height <= 0) return@runOnIdle
            val out = File("build/previews").apply { mkdirs() }
            val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bmp))
            File(out, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bmp.recycle()
        }
    }

    @Test
    fun editProfilePreservesFullNameAndAllowsTintOnlySave() {
        val profile = UserProfile(userId = UserRepository.LOCAL, displayName = "Asha Sharma", nickname = "Asha")
        val draft = EditProfileDraft.fromProfile(profile)
        org.junit.Assert.assertEquals("Asha Sharma", draft.name)
        val changed = mutableStateOf(false)
        ui.setContent {
            SpeakXTheme {
                EditProfileScreen(profile, draft, onDraftChange = {}, onOpenAvatarSelect = {},
                    onSave = {}, onCancel = {}, tintChanged = changed.value)
            }
        }
        ui.onNodeWithTag("save_profile_button").assertIsNotEnabled()
        ui.runOnIdle { changed.value = true }
        ui.onNodeWithTag("save_profile_button").assertIsEnabled()
    }

    @Test
    fun bundledLanguageSectionsLoadWithoutNetwork() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val entries = SeamlessLibraryRepository.loadOfflineCatalog(app, ContentDatastore.loadLocal(app), 24)
        for (category in listOf(LibraryCategory.WORDS, LibraryCategory.IDIOMS, LibraryCategory.SLANGS)) {
            org.junit.Assert.assertTrue(category.label, entries.any {
                it.category == category && it.meaningEn.isNotBlank() && it.reviewStatus == "approved"
            })
        }
    }

    @Test
    fun captureUpdatedScreens() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SpeakXViewModel(app)
        val catalog = CatalogParser.loadBundled(app)
        val sampleProfile = UserProfile(
            userId = UserRepository.LOCAL,
            displayName = "Pankaj",
            nickname = "Pankaj",
            age = 24,
            isGuest = true,
            avatarId = 9,
            anchorLanguage = AnchorLanguage.HINGLISH,
            goals = setOf(Goal.JOB_CAREER, Goal.CONFIDENCE),
            dailyMinutes = 15,
            cefrLevel = "B1",
            onboardingCompleted = true,
            streakDays = 5,
            totalSeconds = 1800,
            totalSessions = 6,
            speaking = 72,
            grammar = 80,
            vocabulary = 68,
            completedLessons = listOf("a1-01", "a1-02")
        )

        val screen = mutableStateOf<@Composable () -> Unit>({})
        ui.setContent {
            SpeakXTheme {
                Box(Modifier.fillMaxSize().background(Sx.Paper)) {
                    screen.value()
                }
            }
        }

        fun show(fileName: String, content: @Composable () -> Unit) {
            ui.runOnIdle { screen.value = content }
            capture(fileName)
        }

        show("after_01_TUTOR_SELECT.png") { TutorSelectionScreen(vm, sampleProfile, {}, {}) }
        show("after_02_AVATAR_SELECT.png") { AvatarSelectionScreen(vm, sampleProfile, onBack = {}) }
        show("after_03_PRONUNCIATION.png") { Pronounce(vm, sampleProfile) {} }
        show("after_04_GRAMMAR_12_TOPICS.png") { GrammarGuideScreen(vm, sampleProfile) {} }
        show("after_05_DICTIONARY.png") { VocabularyBuilderScreen(vm, sampleProfile, {}, {}) }
        show("after_06_PROFILE_CLEAN.png") { Profile(vm, sampleProfile, {}, {}) }
        show("after_07_LEARN_NEOBRUTAL.png") { ChapterCourses(vm, sampleProfile, catalog, {}, {}) }
        show("after_08_LIVE_ORB.png") { Live(vm, catalog, open = {}, back = {}) }
        show("after_09_EDIT_PROFILE.png") {
            EditProfileScreen(
                profile = sampleProfile,
                draft = EditProfileDraft.fromProfile(sampleProfile),
                onDraftChange = {},
                onOpenAvatarSelect = {},
                onSave = {},
                onCancel = {}
            )
        }
        show("after_10_PRACTICE_TILES.png") { Challenge(vm, sampleProfile) {} }
        show("after_11_TENSE_MACHINE.png") { TenseMachineScreen(vm) {} }
        show("after_12_GRAMMAR_FIXES.png") { GrammarChallengeScreen(vm, sampleProfile.anchorLanguage) {} }
        show("after_13_FREE_BOOKS.png") { StoriesFeed(vm, {}, {}, {}) }
        show("after_14_BOOK_READER.png") { BookReaderScreen(vm, FreeBooksRepository.verifiedPublicDomainStarters.first(), sampleProfile, {}, {}) }
        val chat = TutorSession()
        show("after_14_TUTOR_CHAT.png") { LineArtTutorChatScreen(chat, vm, sampleProfile, {}) }
        show("after_15_READY_ALL_GOALS.png") {
            Ready(sampleProfile.copy(goals = Goal.entries.toSet()), VoiceCoaches.all.first()) {}
        }
        show("after_16_WELCOME_GOOGLE.png") {
            Welcome(showGoogleButton = true, onContinueGuest = {})
        }
        show("setup_tutor.png") {
            TutorSelectionScreen(vm, sampleProfile.copy(onboardingCompleted = false), {}, {})
        }
        show("after_17_HOME.png") {
            HomeBlogFeed(vm, sampleProfile, openProfile = {}, openLearn = {})
        }
        show("after_18_LANGUAGE.png") {
            Language(sampleProfile.anchorLanguage, {}, {}, {})
        }
        show("after_19_BASIC_INFO.png") {
            AboutYouSetup("Pankaj", 24, UserGender.MALE, 1, "kore", {}, {}, {}, {}, {}, {}, {}, {})
        }
        show("after_20_GOALS.png") {
            Goals(sampleProfile.goals, {}, {}, {})
        }
        // Full SpeakX_Colour_Prototype.html subscreens (v3.1.0 parity audit)
        show("after_sub_WORD_MATCH.png") { WordMatchTimerScreen(vm) {} }
        show("after_sub_IDIOM_CLUES.png") { IdiomGuessGameScreen(vm) {} }
        show("after_sub_SPEAKING.png") { SpeakingChallengeScreen(vm) {} }
        show("after_sub_MISTAKES.png") { MistakeNotebookScreen(vm, {}, {}) }
        show("after_sub_TRANSLATE.png") { TranslateStudioScreen(vm, sampleProfile) {} }
        show("after_sub_LISTENING.png") { ListeningStudioScreen(vm, sampleProfile) {} }
        show("after_sub_SAVED.png") { SavedLibrary(vm, {}, {}) }

        show("dict_idioms.png") { VocabularyBuilderScreen(vm, sampleProfile, {}, {}, LibraryCategory.IDIOMS) }
        show("dict_slang.png") { VocabularyBuilderScreen(vm, sampleProfile, {}, {}, LibraryCategory.SLANGS) }
        val priorTheme = Sx.isDark
        try {
            ui.runOnIdle { Sx.setDarkMode(app, true) }
            show("night_welcome.png") { Welcome(onContinueGuest = {}) }
            show("night_language.png") { Language(AnchorLanguage.HINDI, {}, {}, {}) }
            show("night_about.png") { AboutYouSetup("", 0, UserGender.PREFER_NOT_TO_SAY, 1, "kore", {}, {}, {}, {}, {}, {}, {}, {}) }
            show("night_goals.png") { Goals(setOf(Goal.CONFIDENCE), {}, {}, {}) }
            show("night_tutor.png") { TutorSelectionScreen(vm, sampleProfile.copy(onboardingCompleted = false), {}, {}) }
            show("night_ready.png") { Ready(sampleProfile) {} }
            show("dark_live.png") { Live(vm, catalog, open = {}, back = {}) }
            show("dark_chat.png") { LineArtTutorChatScreen(chat, vm, sampleProfile, {}) }
            show("dark_speaking.png") { SpeakingChallengeScreen(vm) {} }
            show("dark_idioms.png") { IdiomGuessGameScreen(vm) {} }
            show("dark_books.png") { StoriesFeed(vm, {}, {}, {}) }
            show("dark_practice.png") { Challenge(vm, sampleProfile) {} }
            show("dark_profile.png") { EditProfileScreen(sampleProfile, EditProfileDraft.fromProfile(sampleProfile),
                onDraftChange = {}, onOpenAvatarSelect = {}, onSave = {}, onCancel = {}) }
            show("dark_dictionary.png") { VocabularyBuilderScreen(vm, sampleProfile, {}, {}) }
        } finally {
            ui.runOnIdle { Sx.setDarkMode(app, priorTheme) }
        }
        listOf(
            Triple("kore", "ready", false),
            Triple("aoede", "speaking", true),
            Triple("charon", "thinking", false),
            Triple("puck", "delighted", false),
            Triple("zephyr", "ready", false),
            Triple("leda", "speaking", true),
            Triple("fenrir", "thinking", false),
            Triple("orus", "encouraging", false)
        ).forEach { (vid, expr, speaking) ->
            show("after_live_${vid}.png") {
                Box(
                    Modifier.fillMaxSize().background(Sx.Paper),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    TutorOrb(Modifier.size(240.dp), vid, speaking = speaking,
                        thinking = expr == "thinking", reduced = true)
                }
            }
        }
    }
}
