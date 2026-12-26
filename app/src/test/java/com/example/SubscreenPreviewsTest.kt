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
import androidx.compose.ui.test.junit4.createAndroidComposeRule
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
        show("after_08_LIVE_ORB.png") { Live(vm, catalog, {}, {}) }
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
        show("after_14_BOOK_READER.png") { BookReaderScreen(vm, FreeBooksRepository.verifiedPublicDomainStarters.first()) {} }
        show("after_15_READY_ALL_GOALS.png") {
            Ready(sampleProfile.copy(goals = Goal.entries.toSet()), VoiceCoaches.all.first()) {}
        }
        show("after_16_WELCOME_GOOGLE.png") {
            Welcome(showGoogleButton = true, onContinueGuest = {})
        }
        // 4-Voice Calm Editorial ChatGPT Voice Mode Liquid Circles (v2.3.0)
        listOf("kore", "aoede", "charon", "puck").forEach { vid ->
            show("after_orb_${vid}.png") {
                Box(
                    Modifier.fillMaxSize().background(Sx.LiveBg),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    com.example.ui.components.SiriMotionOrb(
                        isAiSpeaking = true,
                        isUserSpeaking = false,
                        isThinking = false,
                        isMuted = false,
                        reducedMotion = false,
                        voiceId = vid
                    )
                }
            }
        }
    }
}
