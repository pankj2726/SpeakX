package com.example.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Source-level guard against reintroducing Composition-phase animation reads.
 *
 * This is deliberately an AST-free textual check. The failure mode it prevents is a one-token
 * edit — `val x = animateFloatAsState(...)` back to `val x by animateFloatAsState(...)` — which
 * compiles cleanly, looks tidier, and silently costs a full recomposition of the component on
 * every animation frame. No unit test can catch that without a Compose UI test on a device, which
 * this project cannot run in CI yet.
 *
 * It reads the real source files from the repository, so it fails if the pattern is reintroduced.
 */
class DeferredStateReadSourceTest {

    private val uiDir = File("src/main/java/com/example/ui")

    private fun source(relative: String): String {
        // unit tests run with app/ as the working directory
        val f = File(uiDir, relative)
        assertTrue("source file not found: ${f.absolutePath}", f.exists())
        return f.readText()
    }

    // ---- StudioProgressBar ---------------------------------------------------------------

    @Test
    fun progressBar_doesNotDelegateAnimateFloatAsState() {
        val src = source("components/NeoComponents.kt")
        // Slice out just the StudioProgressBar function body.
        val start = src.indexOf("fun StudioProgressBar(")
        assertTrue("StudioProgressBar not found", start >= 0)
        val end = src.indexOf("\nfun ", start + 1).let { if (it < 0) src.length else it }
        val body = src.substring(start, end)

        assertTrue(
            "StudioProgressBar should hold the animation as a State",
            body.contains("val animated = animateFloatAsState(")
        )
        assertTrue(
            "StudioProgressBar must not use `by animateFloatAsState` (Composition-phase read)",
            !body.contains("by animateFloatAsState(")
        )
    }

    @Test
    fun progressBar_readsAnimationInsideDrawBehind() {
        val src = source("components/NeoComponents.kt")
        val start = src.indexOf("fun StudioProgressBar(")
        val end = src.indexOf("\nfun ", start + 1).let { if (it < 0) src.length else it }
        val body = src.substring(start, end)

        assertTrue("fill should be drawn, not laid out", body.contains(".drawBehind {"))
        assertTrue(
            "the animation must be read from the State inside the draw lambda",
            body.contains("animated.value")
        )
        assertTrue(
            "must not pass the animation to fillMaxWidth(fraction) — that re-enters Composition",
            !body.contains("fillMaxWidth(animated")
        )
    }

    // ---- ConfidenceRingBadge -------------------------------------------------------------

    @Test
    fun confidenceRing_readsSweepInsideCanvas() {
        val src = source("components/StudioEditorialComponents.kt")
        val start = src.indexOf("fun ConfidenceRingBadge(")
        assertTrue("ConfidenceRingBadge not found", start >= 0)
        val end = src.indexOf("\n@Composable", start + 1).let { if (it < 0) src.length else it }
        val body = src.substring(start, end)

        assertTrue(
            "must not delegate the sweep animation",
            !body.contains("by animateFloatAsState(")
        )
        assertTrue(
            "sweep must be read from the State inside the draw scope",
            body.contains("animatedSweep.value")
        )
    }

    // ---- SRS flip card -------------------------------------------------------------------

    @Test
    fun srsFlip_keepsHalfTurnThresholdSemantics() {
        val src = source("screens/SrsReviewStudio.kt")
        val start = src.indexOf("val flipRotation = animateFloatAsState(")
        assertTrue(
            "flipRotation should be a State, read in graphicsLayer",
            start >= 0
        )
        // The 90-degree threshold is load-bearing: the back face is counter-rotated 180 degrees,
        // so revealing it before halfway shows mirrored text.
        assertTrue(
            "the 90f face-swap threshold must be preserved",
            src.contains("derivedStateOf { flipRotation.value > 90f }")
        )
        assertTrue(
            "rotation must be read from the State in graphicsLayer",
            src.contains("rotationY = flipRotation.value")
        )
    }

    @Test
    fun srsFlip_faceSwapIsBoundToTheThresholdNotToRevealed() {
        val src = source("screens/SrsReviewStudio.kt")
        // `showingBack = revealed` would show the back face for the whole reveal animation,
        // i.e. mirrored for the first 90 degrees. Guard against that simplification.
        assertTrue(
            "showingBack must derive from the animation crossing 90deg",
            !src.contains("val showingBack = revealed")
        )
    }
}
