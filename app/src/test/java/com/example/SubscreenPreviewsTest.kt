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
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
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

    private fun saveBitmap(view: View, fileName: String) {
        if (view.width <= 0 || view.height <= 0) return
        val out = File("build/previews").apply { mkdirs() }
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        File(out, fileName).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
    }

    private fun capture(name: String) {
        if (System.getenv("SPEAKX_PREVIEWS") != "1") return
        ui.waitForIdle()
        ui.runOnIdle {
            saveBitmap(ui.activity.window.decorView, name)
        }
    }

    private fun captureDialog(name: String) {
        if (System.getenv("SPEAKX_PREVIEWS") != "1") return
        ui.waitForIdle()
        ui.runOnIdle {
            runCatching {
                val latest = org.robolectric.shadows.ShadowDialog.getLatestDialog()
                if (latest?.window?.decorView != null) {
                    saveBitmap(latest.window!!.decorView, name)
                } else {
                    saveBitmap(ui.activity.window.decorView, name)
                }
            }.onFailure {
                saveBitmap(ui.activity.window.decorView, name)
            }
        }
    }

    private fun tap(text: String) {
        val node = ui.onNodeWithText(text)
        runCatching { node.performScrollTo() }
        node.performClick()
    }

    @Test
    fun captureAllSubscreensAndOptions() {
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
        val tasks = FreshContentEngine.taskTemplates.take(3)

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

        // 1. Pronunciation word screen
        show("sub_01_WORD.png") { Pronounce(vm, sampleProfile) {} }

        // 2. Stories & Books online library feed
        show("sub_02_STORIES_FEED.png") { StoriesFeed(vm, {}, {}, {}) }

        // 3. Story reader (collapsed & expanded)
        show("sub_03_STORY.png") { Listening(vm, catalog.story) {} }
        tap("Read full story →")
        capture("sub_04_STORY_EXPANDED.png")

        // 4. Saved Library (empty & populated)
        show("sub_05_LIBRARY_EMPTY.png") { SavedLibrary(vm, {}, {}) }
        ui.runOnIdle {
            vm.toggleSaveWord(
                WordLookupResult(
                    word = "horizon",
                    ipa = "/həˈraɪzən/",
                    partOfSpeech = "noun",
                    definition = "The line where the earth's surface and the sky appear to meet.",
                    translation = "क्षितिज",
                    targetLanguage = "Hinglish",
                    example = "The sun dipped slowly below the horizon."
                ),
                "A New Beginning"
            )
            vm.toggleSaveWord(
                WordLookupResult(
                    word = "resilient",
                    ipa = "/rɪˈzɪljənt/",
                    partOfSpeech = "adjective",
                    definition = "Able to recover quickly from difficult conditions.",
                    translation = "लचीला / हिम्मती",
                    targetLanguage = "Hinglish",
                    example = "Learners who practice daily become resilient speakers."
                ),
                "Vocabulary Builder"
            )
        }
        show("sub_06_LIBRARY_SAVED.png") { SavedLibrary(vm, {}, {}) }

        // 5. Job Interview Simulator
        show("sub_07_INTERVIEW.png") { Interview(vm, catalog.roleplay, {}, {}) }

        // 6. Grammar Made Simple (list, rule slide, quiz check)
        show("sub_08_GRAMMAR_LIST.png") { GrammarGuideScreen(vm, sampleProfile) {} }
        tap("Present Perfect")
        capture("sub_09_GRAMMAR_RULE.png")
        repeat(3) { tap("Next") }
        capture("sub_10_GRAMMAR_QUIZ.png")

        // 7. Vocabulary Builder + Detail dialog
        show("sub_11_VOCABULARY.png") { VocabularyBuilderScreen(vm, sampleProfile, {}, {}) }
        runCatching {
            val firstWord = WebAppContent.vocabularyDeck.first().word
            tap(firstWord)
            captureDialog("sub_33_DIALOG_VOCAB_DETAIL.png")
            ui.activity.onBackPressedDispatcher.onBackPressed()
        }

        // 8. Translate Studio + Phrasebook
        show("sub_12_TRANSLATE_STUDIO.png") { TranslateStudioScreen(vm, sampleProfile) {} }

        // 9. Listening Studio (list & player)
        show("sub_13_LISTENING_LIST.png") { ListeningStudioScreen(vm, sampleProfile) {} }
        tap(WebAppContent.listeningClips.first().title)
        capture("sub_14_LISTENING_CLIP.png")

        // 10. AI Chat screen
        show("sub_15_AI_CHAT.png") { AiChatScreen(vm, sampleProfile) {} }

        // 11. Practice Games
        show("sub_16_GAME_TENSE.png") { McqGameRunner("Tense Machine", "Shift sentences between tenses.", WebAppContent.tenseMachineQuestions, vm) {} }
        show("sub_17_GAME_IDIOM.png") { McqGameRunner("Idiom practice", "Everyday idioms, decoded.", WebAppContent.idiomQuestions, vm) {} }
        show("sub_18_GAME_WORD_MATCH.png") { McqGameRunner("Word match", "Match words to their meanings.", WebAppContent.wordMatchQuestions, vm) {} }
        show("sub_19_GAME_WEEKLY.png") { McqGameRunner("Weekly test", "Eight questions across grammar and vocabulary.", WebAppContent.weeklyTestQuestions, vm) {} }
        show("sub_20_GAME_SPEAKING.png") { SpeakingChallengeScreen(vm) {} }
        show("sub_21_GAME_MISTAKES.png") { MistakeNotebookScreen(vm, {}, {}) }

        // 12. Chapter Lesson Session (LEARN & FILL_BLANK) + Learn bottom libraries
        show("sub_22_LEARN_BOTTOM_LIBRARIES.png") { ChapterCourses(vm, sampleProfile, catalog, {}, {}) }
        runCatching { ui.onNodeWithText("Notebook").performScrollTo() }
        capture("sub_22_LEARN_BOTTOM_LIBRARIES.png")

        show("sub_23_CHAPTER_LESSON_LEARN.png") { ChapterCourses(vm, sampleProfile, catalog, {}, {}) }
        runCatching {
            val firstLesson = ChapterCurriculum.chaptersForGoals(sampleProfile.goals).first().lessons.first()
            ui.onNodeWithText(firstLesson.title).performScrollTo().performClick()
            capture("sub_23_CHAPTER_LESSON_LEARN.png")
            tap("Start Fill-in-the-Blank Test")
            capture("sub_24_CHAPTER_LESSON_FILL.png")
        }

        // 13. Profile scrolled bottom + remaining dialogs (Learning Preferences, Voice Settings, Accessibility, Privacy)
        show("sub_25_PROFILE_BOTTOM.png") { Profile(vm, sampleProfile, {}, {}) }
        runCatching { ui.onNodeWithText("About SpeakX").performScrollTo() }
        capture("sub_25_PROFILE_BOTTOM.png")

        listOf(
            "Learning Preferences" to "sub_26_DIALOG_PREFS.png",
            "Voice Settings" to "sub_27_DIALOG_VOICE_TUTORS.png",
            "Accessibility" to "sub_28_DIALOG_ACCESSIBILITY.png",
            "Privacy & Security" to "sub_29_DIALOG_PRIVACY.png"
        ).forEach { (rowTitle, file) ->
            runCatching {
                tap(rowTitle)
                captureDialog(file)
                ui.onNodeWithText("Done").performClick()
            }
        }

        // 14. Practice screen scrolled to bottom games grid
        show("sub_30_PRACTICE_GAMES_GRID.png") { Challenge(vm, sampleProfile) {} }
        runCatching { ui.onNodeWithText("Weekly test").performScrollTo() }
        capture("sub_30_PRACTICE_GAMES_GRID.png")

        // 15. Unused legacy Home & Courses screens in Learn.kt (for full reference)
        show("sub_31_UNUSED_LEGACY_HOME.png") { Home(sampleProfile, catalog, tasks, {}, {}, {}) }
        show("sub_32_UNUSED_LEGACY_COURSES.png") { Courses(sampleProfile, catalog, {}, {}, {}) }

        // Clean up test words
        ui.runOnIdle { vm.removeSavedWord("horizon"); vm.removeSavedWord("resilient") }
    }
}
