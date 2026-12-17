package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the design-system decisions introduced by the redesign.
 *
 * These are host-side and therefore cannot observe rendering. What they *can* do is catch the
 * regressions that matter most in practice: a hierarchy that collapses back to one radius, an
 * elevation scale where adjacent levels become indistinguishable, and motion tokens that no
 * longer respond to reduced-motion.
 */
class DesignSystemTest {

    // ---------------------------------------------------------------- elevation

    @Test
    fun elevationScaleIsStrictlyIncreasing() {
        // Every level must be visibly stronger than the one below it, or the scale conveys
        // nothing and screens drift back to "one shadow for everything".
        val ordered = listOf(
            ElevationLevel.FLAT,
            ElevationLevel.RAISED,
            ElevationLevel.FLOATING,
            ElevationLevel.OVERLAY
        )
        for (i in 1 until ordered.size) {
            val lower = ordered[i - 1]
            val higher = ordered[i]
            assertTrue(
                "${higher.key} blur must exceed ${lower.key}",
                higher.blur.value > lower.blur.value
            )
            assertTrue(
                "${higher.key} alpha must exceed ${lower.key}",
                higher.alpha > lower.alpha
            )
        }
    }

    @Test
    fun flatElevationDrawsNothing() {
        assertEquals(0f, ElevationLevel.FLAT.blur.value, 0f)
        assertEquals(0f, ElevationLevel.FLAT.alpha, 0f)
    }

    @Test
    fun everyNonFlatLevelNeedsABorderForHighContrastMode() {
        // A shadow is invisible in high-contrast mode and under some accessibility reducers, so
        // any level that must be perceivable has to carry a hairline as well.
        ElevationLevel.entries
            .filter { it != ElevationLevel.FLAT }
            .forEach {
                assertTrue("${it.key} must declare needsBorder", it.needsBorder)
            }
    }

    @Test
    fun shadowAlphaStaysSubtle() {
        // Elevation should be felt, not seen. Anything over ~0.2 reads as a drop shadow from a
        // different design language entirely.
        ElevationLevel.entries.forEach {
            assertTrue("${it.key} alpha too strong: ${it.alpha}", it.alpha <= 0.2f)
        }
    }

    // ---------------------------------------------------------------- surfaces

    @Test
    fun surfaceRolesHaveVisiblyDifferentFills() {
        // CARD and INSET must not resolve to the same colour in either theme, or nesting is
        // invisible. This is the exact bug the old flat palette had.
        listOf(false, true).forEach { dark ->
            val card = SurfaceRole.CARD.fill(dark)
            val inset = SurfaceRole.INSET.fill(dark)
            val canvas = SurfaceRole.CANVAS.fill(dark)
            assertNotEquals("card and inset collide in dark=$dark", card, inset)
            assertNotEquals("card and canvas collide in dark=$dark", card, canvas)
            assertNotEquals("inset and canvas collide in dark=$dark", inset, canvas)
        }
    }

    @Test
    fun overlayIsTheHighestElevation() {
        assertEquals(ElevationLevel.OVERLAY, SurfaceRole.OVERLAY.elevation)
        SurfaceRole.entries
            .filter { it != SurfaceRole.OVERLAY }
            .forEach {
                assertTrue(
                    "${it.key} must not exceed overlay elevation",
                    it.elevation.blur.value <= ElevationLevel.OVERLAY.blur.value
                )
            }
    }

    @Test
    fun controlBorderIsDistinctFromDecorativeHairline() {
        // The whole point of separating them: a decorative divider may be near-invisible, a
        // tappable boundary may not. If they ever resolve to the same colour, WCAG 1.4.11 has
        // silently regressed across every chip and field in the app.
        listOf(false, true).forEach { dark ->
            val hairline = SurfaceRole.CARD.hairline(dark)
            val control = SurfaceRole.CARD.controlBorder(dark)
            assertNotEquals("hairline == control border in dark=$dark", hairline, control)
        }
    }

    // ---------------------------------------------------------------- shapes

    @Test
    fun radiusScaleIsMonotonicAndOrdered() {
        val scale = listOf(Radius.xs, Radius.sm, Radius.md, Radius.lg, Radius.xl, Radius.overlay)
        for (i in 1 until scale.size) {
            assertTrue(
                "${scale[i - 1].value} must be smaller than ${scale[i].value}",
                scale[i].value > scale[i - 1].value
            )
        }
    }

    @Test
    fun shapesAreNotAllTheSameRadius() {
        // The named failure mode from Anthropic's guidance: "one border-radius on everything
        // regardless of hierarchy". This asserts the app does not do that.
        val distinct = setOf(
            SpeakXShape.badge,
            SpeakXShape.chip,
            SpeakXShape.field,
            SpeakXShape.card,
            SpeakXShape.panel,
            SpeakXShape.overlay
        )
        assertEquals("shape roles must not collapse to one radius", 6, distinct.size)
    }

    @Test
    fun badgeIsTheSmallestAndOverlayTheLargest() {
        assertTrue(Radius.xs.value < Radius.sm.value)
        assertTrue(Radius.overlay.value > Radius.xl.value)
    }

    @Test
    fun innerRadiusStaysConcentric() {
        // A 14dp card with 8dp padding should nest a 6dp inner corner, not 14dp.
        assertEquals(6f, innerRadiusFor(Radius.lg, 8.dpValue()).value, 0.001f)
    }

    @Test
    fun innerRadiusNeverGoesNegative() {
        // Padding larger than the parent radius would produce a negative radius, which Compose
        // rejects at runtime. The helper must clamp.
        assertEquals(0f, innerRadiusFor(Radius.sm, 40.dpValue()).value, 0.001f)
    }

    private fun Int.dpValue() = androidx.compose.ui.unit.Dp(this.toFloat())

    // ---------------------------------------------------------------- motion

    @Test
    fun durationScaleIsOrderedByFunction() {
        assertTrue("press must be the fastest", Duration.PRESS < Duration.SURFACE)
        assertTrue("surface before standard", Duration.SURFACE < Duration.STANDARD)
        assertTrue("standard before enter", Duration.STANDARD <= Duration.ENTER)
        assertTrue("exit must be faster than enter", Duration.EXIT < Duration.ENTER)
        assertTrue("ambience is the slowest", Duration.AMBIENCE > Duration.ORCHESTRATED)
    }

    @Test
    fun pressFeedbackStaysInstant() {
        // Above ~120ms a press stops reading as immediate and starts reading as lag.
        assertTrue("press too slow: ${Duration.PRESS}", Duration.PRESS <= 120)
    }

    @Test
    fun zeroDurationSpecIsRecognisedAsInstant() {
        assertTrue(MotionSpec(0, Ease.linear).isInstant)
        assertFalse(MotionSpec(Duration.STANDARD, Ease.standard).isInstant)
    }

    @Test
    fun ambientDurationsAreLongerThanAnyTransition() {
        // Ambience exists to signal liveness, not to transition state. If it ever drops near
        // transition timing it becomes a flicker.
        listOf(Duration.AMBIENCE, Duration.ORB_BREATH).forEach {
            assertTrue("$it must exceed every transition duration", it > Duration.ORCHESTRATED)
        }
    }


    // ---------------------------------------------------------------- theme detection

    @Test
    fun luminanceSeparatesTheTwoSurfacePolesCleanly() {
        // isDarkTheme() thresholds background luminance at 0.5. The Night Studio canvases are
        // deep plum-charcoal and must stay far below the threshold so role logic never flips;
        // the ivory paper blocks are content surfaces and must stay far above it. Assert both
        // poles keep their distance from the midpoint.
        val nightLum = NightCanvas.luminance()
        val liveLum = ObsidianBg.luminance()
        val paperLum = IvoryPaper.luminance()
        assertTrue("night canvas too light: $nightLum", nightLum < 0.1f)
        assertTrue("live canvas too light: $liveLum", liveLum < 0.1f)
        assertTrue("ivory paper too dark: $paperLum", paperLum > 0.8f)
        assertTrue(nightLum < 0.5f && liveLum < 0.5f && paperLum > 0.5f)
        assertTrue("night canvas drifted toward the threshold", 0.5f - nightLum > 0.35f)
        assertTrue("ivory paper drifted toward the threshold", paperLum - 0.5f > 0.35f)
    }

    @Test
    fun luminanceMatchesKnownWcagAnchors() {
        assertEquals(0f, Color(0xFF000000).luminance(), 0.001f)
        assertEquals(1f, Color(0xFFFFFFFF).luminance(), 0.001f)
    }

    @Test
    fun luminanceIsMonotonicInChannelValue() {
        var prev = -1f
        for (v in 0..255 step 15) {
            val lum = Color((0xFF000000L or (v.toLong() shl 16) or (v.toLong() shl 8) or v.toLong())).luminance()
            assertTrue("luminance not monotonic at $v", lum > prev)
            prev = lum
        }
    }

    // ---------------------------------------------------------------- feedback tokens

    @Test
    fun errorTokensDifferPerTheme() {
        // A single error colour cannot serve both a parchment and an obsidian surface; the old
        // code hardcoded the dark pair inline, which is why it was easy to get wrong.
        assertNotEquals(
            FeedbackTokens.errorFill(darkTheme = false),
            FeedbackTokens.errorFill(darkTheme = true)
        )
        assertNotEquals(
            FeedbackTokens.errorText(darkTheme = false),
            FeedbackTokens.errorText(darkTheme = true)
        )
    }

    @Test
    fun orbStatesAreAllDistinct() {
        // Each visual mode must be distinguishable, or the orb stops communicating call state.
        val states = listOf(
            OrbTokens.muted,
            OrbTokens.idle,
            OrbTokens.userSpeaking,
            OrbTokens.assistantSpeaking,
            OrbTokens.thinking
        )
        assertEquals("orb states must be unique", states.size, states.toSet().size)
    }
}
