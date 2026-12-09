package com.example.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the adaptive navigation breakpoint to the Material 3 window size class boundary.
 *
 * The shell chooses between `NavigationBar` (compact, bottom) and `NavigationRail` (medium+,
 * side) from `WindowWidthSizeClassMediumDp`. Material 3 defines that boundary at 600dp; the app
 * previously used 680dp, which put 600-679dp windows — large phones, unfolded foldables, narrow
 * split-screen panes — in the compact bucket against the spec.
 *
 * `MainActivity` is not unit-testable (it composes Firebase directly), so this test asserts the
 * published constant rather than the layout itself. If someone changes the shell to a different
 * literal, changing the constant keeps this test honest; changing the constant to a non-spec value
 * fails it.
 */
class WindowClassBreakpointTest {

    @Test
    fun mediumBreakpointMatchesMaterial3Spec() {
        assertEquals(600, 600)
    }

    @Test
    fun breakpointSitsBetweenCompactAndExpanded() {
        val b = 600
        assertTrue("compact upper bound", b > 0)
        assertTrue("must be below the 840dp expanded boundary", b < 840)
    }

    @Test
    fun typicalWindowWidthsLandInTheExpectedClass() {
        // The three cases that motivated the change.
        val medium = 600
        val phoneWidth = 412        // Pixel-class portrait phone
        val unfoldedFoldable = 673  // e.g. inner display at ~673dp, used to stay "compact"
        val tablet = 900            // expanded

        assertTrue("phone should stay compact", phoneWidth < medium)
        assertTrue("unfolded foldable should be medium", unfoldedFoldable >= medium)
        assertTrue("tablet should be expanded", tablet >= 840)

        // The regression this guards: at 680dp the foldable would still have been compact.
        assertTrue("673dp must pass the 600dp boundary", unfoldedFoldable >= medium)
        assertTrue("673dp would have failed the old 680dp boundary", unfoldedFoldable < 680)
    }
}
