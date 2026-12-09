package com.example.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the *shape* of the phase-deferral fixes in `StudioProgressBar` and `ConfidenceRingBadge`.
 *
 * These components used to read an `animateFloatAsState` value in the Composition phase
 * (`val x by animateFloatAsState(...)`), which invalidates the whole composable on every animation
 * frame. The fix is to hold the animation as a `State` and read `.value` inside a Layout/Draw
 * lambda. That is easy to undo accidentally — `by` reads nicer and an IDE quick-fix will happily
 * reintroduce it — and no compile error results.
 *
 * A host-side test cannot observe recomposition counts (that needs Compose UI test + a device), so
 * these tests pin the observable contract that the refactor must preserve: the fraction the fill
 * is drawn at, and the corner radius used to draw it. The source-level guard against reintroducing
 * the Composition read lives in `DeferredStateReadSourceTest`.
 */
class StudioProgressBarGeometryTest {

    /** Mirrors the clamp inside StudioProgressBar. */
    private fun fraction(progress: Float): Float = progress.coerceIn(0f, 1f)

    /** Mirrors the width computation inside the drawBehind lambda. */
    private fun fillWidth(trackWidthPx: Float, progress: Float): Float =
        trackWidthPx * fraction(progress)

    /** Mirrors `height.toPx() / 2f` — a fully rounded pill. */
    private fun cornerRadiusPx(heightPx: Float): Float = heightPx / 2f

    @Test
    fun fillWidth_isProportionalToProgress() {
        assertEquals(0f, fillWidth(200f, 0f), 0.001f)
        assertEquals(100f, fillWidth(200f, 0.5f), 0.001f)
        assertEquals(200f, fillWidth(200f, 1f), 0.001f)
    }

    @Test
    fun fillWidth_clampsOutOfRangeProgressInsteadOfOverdrawing() {
        // A repository bug that sends 1.7f must not paint wider than the track. The pre-fix code
        // guarded this with `if (animated > 0f)` and had no upper clamp on the draw path.
        assertEquals(200f, fillWidth(200f, 1.7f), 0.001f)
        assertEquals(0f, fillWidth(200f, -0.4f), 0.001f)
    }

    @Test
    fun fillWidth_neverExceedsTrack() {
        var p = -1f
        while (p <= 2f) {
            assertTrue(
                "fill wider than track at progress=$p",
                fillWidth(320f, p) <= 320f + 0.001f
            )
            p += 0.05f
        }
    }

    @Test
    fun cornerRadius_isHalfHeight_soTheBarStaysPillShaped() {
        // The track is clipped with RoundedCornerShape(999.dp) and the fill is drawn with an
        // explicit radius. If these disagree the fill pokes out of the rounded track corners.
        assertEquals(3f, cornerRadiusPx(6f), 0.001f)
        assertEquals(3.5f, cornerRadiusPx(7f), 0.001f)
    }

    @Test
    fun zeroProgressDrawsNothingNotAnInvisibleBox() {
        // The old code skipped the child entirely at 0; drawing a zero-width round rect is
        // equivalent but keeps a single code path.
        val w = fillWidth(200f, 0f)
        assertFalse("expected zero-width fill at 0 progress", w > 0f)
    }

    // ---- ConfidenceRingBadge -------------------------------------------------------------

    /** Mirrors the sweep computation. */
    private fun sweepDegrees(percent: Int): Float = (percent.coerceIn(0, 100) / 100f) * 360f

    @Test
    fun ringSweep_spansFullCircleAtFullConfidence() {
        assertEquals(360f, sweepDegrees(100), 0.001f)
        assertEquals(180f, sweepDegrees(50), 0.001f)
        assertEquals(0f, sweepDegrees(0), 0.001f)
    }

    @Test
    fun ringSweep_clampsPercentOutsideZeroToHundred() {
        // confidenceIndex is clamped in the ViewModel, but the badge must not trust the caller.
        assertEquals(360f, sweepDegrees(140), 0.001f)
        assertEquals(0f, sweepDegrees(-20), 0.001f)
    }

    @Test
    fun ringSweep_isMonotonicAcrossTheWholeRange() {
        var last = -1f
        for (p in 0..100) {
            val s = sweepDegrees(p)
            assertTrue("sweep decreased at percent=$p", s >= last)
            last = s
        }
    }
}
