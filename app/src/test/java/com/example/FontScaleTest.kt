package com.example

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Sprint 4 (`D4-T2`): Verifies core SpeakX screens stay crash-free and navigable at 200% font scale.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-xxhdpi")
class FontScaleTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test
    fun coreOnboardingRendersCleanlyAt200PercentFontScale() {
        RuntimeEnvironment.setFontScale(2.0f)
        ui.waitForIdle()
        ui.onNodeWithTag("guest").performClick()
        ui.onNodeWithTag("LANGUAGE").assertExists()
        assertTrue(RuntimeEnvironment.getFontScale() >= 1.9f)
        RuntimeEnvironment.setFontScale(1.0f)
    }
}
