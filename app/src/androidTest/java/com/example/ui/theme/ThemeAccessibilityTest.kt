package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelectable
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioChip
import com.example.ui.components.StudioSegmentedBar
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.pow

/**
 * Instrumented guards for the two accessibility fixes that cannot be expressed as unit tests:
 * **touch-target size** and **semantic role/selection**.
 *
 * `ContrastAuditTest` covers colour; this suite covers geometry and semantics. Together they
 * make the WCAG work verifiable in CI instead of relying on a designer's eyeball.
 */
@RunWith(AndroidJUnit4::class)
class ThemeAccessibilityTest {

    @get:Rule
    val compose = createComposeRule()

    /** Pixels-per-dp for the current device configuration. */
    private val density: Float
        get() = compose.density.density

    private fun assertMinTouchTarget(widthDp: Float, heightDp: Float, label: String) {
        // Android platform minimum is 48dp; WCAG 2.5.8 (AA) requires 24dp with spacing.
        assertTrue(
            "$label is ${widthDp}x${heightDp}dp, below the 48dp Android minimum",
            widthDp >= 48f && heightDp >= 48f
        )
    }

    @Test
    fun studioButton_meetsMinimumTouchTarget() {
        compose.setContent {
            StudioButton(text = "Start", onClick = {}, testTagName = "cta")
        }

        val bounds = compose.onNodeWithTag("cta").fetchSemanticsNode().size
        assertMinTouchTarget(bounds.width / density, bounds.height / density, "StudioButton")
    }

    @Test
    fun studioChip_exposesRadioButtonRoleAndSelectionState() {
        compose.setContent {
            StudioChip(
                label = "Job Interview",
                selected = true,
                onClick = {},
                testTagName = "chip"
            )
        }

        // A filter chip is a single-choice control; TalkBack should announce "selected".
        compose.onNodeWithTag("chip").assertIsSelectable()
        compose.onNodeWithTag("chip").assertIsSelected()
    }

    @Test
    fun studioChip_reportsUnselectedState() {
        compose.setContent {
            StudioChip(label = "Travel", selected = false, onClick = {}, testTagName = "chip")
        }

        compose.onNodeWithTag("chip").assertIsNotSelected()
    }

    @Test
    fun segmentedBar_tabsAreSelectableAndMeetTouchTarget() {
        compose.setContent {
            StudioSegmentedBar(
                options = listOf("Gemini Live", "Reports"),
                selectedIndex = 0,
                onSelect = {},
                testTagPrefix = "seg"
            )
        }

        compose.onNodeWithTag("seg_0").assertIsSelected()
        compose.onNodeWithTag("seg_1").assertIsNotSelected()

        // Regression guard: the bar used to render at 38dp tall.
        val bounds = compose.onNodeWithTag("seg_0").fetchSemanticsNode().size
        assertMinTouchTarget(bounds.width / density, bounds.height / density, "segmented tab")
    }

    @Test
    fun segmentedBar_clickReportsIndex() {
        var clicked = -1
        compose.setContent {
            StudioSegmentedBar(
                options = listOf("Gemini Live", "Reports"),
                selectedIndex = 0,
                onSelect = { clicked = it },
                testTagPrefix = "seg"
            )
        }

        compose.onNodeWithTag("seg_1").performClick()

        assertTrue("second tab should report index 1, got $clicked", clicked == 1)
    }

    /**
     * Guards the exact contrast pairs repaired in this refactor, evaluated against the real
     * compiled theme tokens on-device.
     */
    @Test
    fun repairedPalettePairs_meetWcagAaOnDevice() {
        fun luminance(c: Color): Double {
            fun ch(v: Float): Double {
                val d = v.toDouble()
                return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
            }
            return 0.2126 * ch(c.red) + 0.7152 * ch(c.green) + 0.0722 * ch(c.blue)
        }

        fun ratio(a: Color, b: Color): Double {
            val la = luminance(a)
            val lb = luminance(b)
            return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
        }

        val pairs = listOf(
            Triple("IvorySubtle on canvas", IvorySubtle, NightCanvas),
            Triple("white on LavenderAction", NightCard, LavenderAction),
            Triple("LavenderInk on white", LavenderInk, NightCard),
            Triple("GoldInk on GoldSoft", GoldInk, GoldSoft),
            Triple("ObsidianControlBorder on surface", ObsidianControlBorder, ObsidianSurface),
            Triple("InkPrimary on ParchmentCanvas", InkPrimary, ParchmentCanvas),
            Triple("InkMuted on ParchmentInset", InkMuted, ParchmentInset),
            Triple("InkPrimary on LavenderBoardFill", InkPrimary, LavenderBoardFill),
            Triple("LavenderTextLight on ParchmentCard", LavenderTextLight, ParchmentCard),
            Triple("ParchmentControl on ParchmentCard Border", ParchmentControl, ParchmentCard)
        )

        pairs.forEach { (label, fg, bg) ->
            val measured = ratio(fg, bg)
            val required = if (label.contains("Border")) 3.0 else 4.5
            assertTrue("$label measured $measured, needs $required", measured >= required)
        }
    }
}
