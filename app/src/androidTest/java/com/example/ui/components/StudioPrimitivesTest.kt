package com.example.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Interaction + semantics tests for the shared design-system primitives.
 *
 * These cover the a11y regressions fixed in this pass: unlabelled progress, silent error
 * banners, inputs with invisible boundaries, and buttons that look enabled while disabled.
 */
@RunWith(AndroidJUnit4::class)
class StudioPrimitivesTest {

    @get:Rule
    val compose = createComposeRule()

    // ---------------------------------------------------------------- StudioProgressBar

    @Test
    fun progressBar_exposesPlatformProgressSemantics() {
        compose.setContent {
            StudioProgressBar(progress = 0.42f, label = "Formal register mastery")
        }

        // Progress used to be two unlabelled Boxes; it must now be a real ProgressBar node.
        compose.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)
        ).assertExists()
    }

    @Test
    fun progressBar_announcesPercentageInDescription() {
        compose.setContent {
            StudioProgressBar(progress = 0.42f, label = "Formal register mastery")
        }

        // 0.42 -> "42 percent"
        compose.onNodeWithContentDescription("Formal register mastery: 42 percent")
            .assertExists()
    }

    @Test
    fun progressBar_clampsOutOfRangeValues() {
        // A repository bug that sends 1.7f must not render a bar wider than its track.
        compose.setContent {
            StudioProgressBar(progress = 1.7f, label = "Overflow")
        }

        compose.onNodeWithContentDescription("Overflow: 100 percent").assertExists()
    }

    @Test
    fun progressBar_rendersOptionalValueText() {
        compose.setContent {
            StudioProgressBar(progress = 0.65f, showValueText = true)
        }

        compose.onNodeWithText("65%").assertIsDisplayed()
    }

    // ---------------------------------------------------------------- StudioErrorBanner

    @Test
    fun errorBanner_isAnAssertiveLiveRegion() {
        compose.setContent {
            StudioErrorBanner(message = "Could not save your word.", onRetry = {})
        }

        compose.onNodeWithText("Could not save your word.")
            .assertExists()

        val hasAssertive = SemanticsMatcher.expectValue(
            SemanticsProperties.LiveRegion,
            LiveRegionMode.Assertive
        )
        compose.onNode(hasAssertive).assertExists()
    }

    @Test
    fun errorBanner_retryButtonHasRoleAndInvokesCallback() {
        var retried = 0
        compose.setContent {
            StudioErrorBanner(message = "Network timeout", onRetry = { retried++ })
        }

        compose.onNodeWithText("Retry").assert(hasRole(Role.Button)).performClick()

        assertEquals("retry must invoke the callback exactly once", 1, retried)
    }

    @Test
    fun errorBanner_iconIsDecorativeSoMessageIsReadFirst() {
        compose.setContent {
            StudioErrorBanner(message = "Session expired")
        }

        // The old banner announced a bare "Error" before the actual message.
        compose.onNodeWithContentDescription("Error").assertDoesNotExist()
    }

    // ---------------------------------------------------------------- StudioTextField

    @Test
    fun textField_acceptsInputAndReportsChanges() {
        compose.setContent {
            var value by remember { mutableStateOf("") }
            StudioTextField(
                value = value,
                onValueChange = { value = it },
                placeholder = "Type a word…",
                modifier = Modifier.testTag("field")
            )
        }

        compose.onNodeWithTag("field").performTextInput("articulate")

        compose.onNodeWithText("articulate").assertIsDisplayed()
    }

    @Test
    fun textField_showsSupportingErrorTextInline() {
        compose.setContent {
            StudioTextField(
                value = "teh",
                onValueChange = {},
                placeholder = "Word",
                isError = true,
                errorMessage = "Did you mean 'the'?",
                modifier = Modifier.testTag("field")
            )
        }

        // Supporting text is part of the field's own semantics, not a detached sentence.
        compose.onNodeWithText("Did you mean 'the'?").assertIsDisplayed()
    }

    @Test
    fun textField_imeActionFiresCallback() {
        var submitted = 0
        compose.setContent {
            StudioTextField(
                value = "draft",
                onValueChange = {},
                placeholder = "Draft",
                singleLine = true,
                onImeAction = { submitted++ },
                modifier = Modifier.testTag("field")
            )
        }

        compose.onNodeWithTag("field").performImeAction()

        assertEquals("the Done/Send IME action must reach the caller", 1, submitted)
    }

    // ---------------------------------------------------------------- StudioButton

    @Test
    fun button_disabledStateBlocksClicksAndIsSemanticallyDisabled() {
        var clicks = 0
        compose.setContent {
            StudioButton(text = "Continue", onClick = { clicks++ }, enabled = false)
        }

        compose.onNodeWithText("Continue").assertIsNotEnabled().performClick()

        assertEquals("a disabled button must not fire", 0, clicks)
    }

    @Test
    fun button_loadingStateBlocksDoubleSubmit() {
        var clicks = 0
        compose.setContent {
            StudioButton(
                text = "Submit",
                onClick = { clicks++ },
                loading = true,
                testTagName = "submit"
            )
        }

        // A spinner replaces the label while loading, so target the test tag instead.
        compose.onNodeWithTag("submit").performClick()

        assertEquals("guards against double-submit during a network call", 0, clicks)
    }

    @Test
    fun button_enabledFiresOnce() {
        var clicks = 0
        compose.setContent {
            StudioButton(text = "Continue", onClick = { clicks++ }, enabled = true)
        }

        compose.onNodeWithText("Continue").assertIsEnabled().performClick()

        assertEquals(1, clicks)
    }

    // ---------------------------------------------------------------- helpers

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)
}
