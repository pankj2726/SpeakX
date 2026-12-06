package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

/**
 * Machine-checked WCAG 2.1 contrast audit for the SpeakX palette.
 *
 * ## What was wrong
 * Measured against the real theme tokens, the shipped palette failed AA for several
 * combinations the app uses constantly:
 *
 * | Pair                                   | Ratio  | Required |
 * |----------------------------------------|--------|----------|
 * | `SubtleInk` on `AlabasterCanvas`       | 2.92:1 | 4.5:1    |
 * | `RoyalIndigo` (ClayTerracotta) on white| 3.12:1 | 4.5:1    |
 * | White on `ClayTerracotta` buttons      | 3.12:1 | 4.5:1    |
 * | `WarmAmber` on `AmberSoft`             | 3.65:1 | 4.5:1    |
 * | `HairlineBorder` on `StudioWhite`      | 1.30:1 | 3.0:1    |
 *
 * The retuned tokens now clear every threshold, and these tests fail the build if a future
 * "small tweak to the brand colour" regresses legibility. Contrast maths is implemented here
 * rather than pulled from a dependency so the check runs on a plain JVM unit test.
 */
class ContrastAuditTest {

    private fun relativeLuminance(color: Color): Double {
        fun channel(c: Float): Double {
            val v = c.toDouble()
            return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) +
            0.7152 * channel(color.green) +
            0.0722 * channel(color.blue)
    }

    private fun contrast(foreground: Color, background: Color): Double {
        val a = relativeLuminance(foreground)
        val b = relativeLuminance(background)
        val lighter = maxOf(a, b)
        val darker = minOf(a, b)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun assertContrast(
        label: String,
        foreground: Color,
        background: Color,
        minimum: Double
    ) {
        val ratio = contrast(foreground, background)
        assertTrue(
            "$label measured ${"%.2f".format(ratio)}:1, needs at least $minimum:1",
            ratio >= minimum
        )
    }

    /** WCAG 1.4.3 — normal-size text. */
    private fun assertAaText(label: String, fg: Color, bg: Color) =
        assertContrast(label, fg, bg, 4.5)

    /** WCAG 1.4.11 / 2.4.11 — non-text UI component boundaries and large text. */
    private fun assertAaNonText(label: String, fg: Color, bg: Color) =
        assertContrast(label, fg, bg, 3.0)

    // ------------------------------------------------------------ Body & secondary text

    @Test
    fun `primary and secondary body text are AA on every light surface`() {
        listOf(AlabasterCanvas, StudioWhite, SoftStoneSurface).forEach { surface ->
            assertAaText("CharcoalInk on light surface", CharcoalInk, surface)
            assertAaText("MutedSlate on light surface", MutedSlate, surface)
        }
    }

    @Test
    fun `metadata ink is AA after the retune`() {
        // Regression guard: this exact pair used to be 2.92:1.
        assertAaText("SubtleInk on canvas", SubtleInk, AlabasterCanvas)
        assertAaText("SubtleInk on card", SubtleInk, StudioWhite)
        assertAaText("SubtleInk on oatmeal well", SubtleInk, SoftStoneSurface)
    }

    // ------------------------------------------------------------ Accent / primary action

    @Test
    fun `primary button labels are AA against their fill`() {
        // Regression guard: white on ClayTerracotta used to be 3.12:1.
        assertAaText("white on ClayAction", StudioWhite, ClayAction)
        assertAaText("white on EmeraldMastery", StudioWhite, EmeraldMastery)
        assertAaText("white on RoseSignal", StudioWhite, RoseSignal)
    }

    @Test
    fun `accent text is AA on light surfaces`() {
        // Regression guard: ClayTerracotta text used to be 2.96:1 on canvas.
        listOf(AlabasterCanvas, StudioWhite, ClaySoft).forEach { surface ->
            assertAaText("RoyalIndigo accent text", RoyalIndigo, surface)
        }
    }

    @Test
    fun `semantic badge text is AA on its tinted background`() {
        assertAaText("EmeraldMastery on EmeraldSoft", EmeraldMastery, EmeraldSoft)
        assertAaText("RoseSignal on RoseSoft", RoseSignal, RoseSoft)
        // Regression guard: WarmAmber on AmberSoft used to be 3.65:1.
        assertAaText("WarmAmberInk on AmberSoft", WarmAmberInk, AmberSoft)
    }

    // ------------------------------------------------------------ Dark live-call surface

    @Test
    fun `dark studio text is AA or better`() {
        listOf(ObsidianBg, ObsidianSurface, ObsidianCard).forEach { surface ->
            assertAaText("ObsidianInk on dark surface", ObsidianInk, surface)
            assertAaText("ObsidianMuted on dark surface", ObsidianMuted, surface)
        }
    }

    @Test
    fun `orb accent hues are AA on the dark canvas`() {
        assertAaText("AuroraEmerald sage on dark", AuroraEmerald, ObsidianSurface)
        assertAaText("AuroraCyan terracotta on dark", AuroraCyan, ObsidianSurface)
    }

    // ------------------------------------------------------------ Non-text contrast

    @Test
    fun `interactive control boundaries meet 3 to 1`() {
        // Regression guard: HairlineBorder on white used to be 1.30:1.
        assertAaNonText("ControlBorder on card", ControlBorder, StudioWhite)
        assertAaNonText("ControlBorder on canvas", ControlBorder, AlabasterCanvas)
        // Regression guard: ObsidianBorder on ObsidianSurface used to be 1.40:1.
        assertAaNonText("ObsidianControlBorder on dark surface", ObsidianControlBorder, ObsidianSurface)
        assertAaNonText("ObsidianControlBorder on dark card", ObsidianControlBorder, ObsidianCard)
    }

    // ------------------------------------------------------------ Material3 scheme pairings

    /**
     * `MaterialTheme.colorScheme` drives every stock Material3 component, so the `onX` / `X`
     * pairs must be AA. These were broken before the retune: `primary = ClayTerracotta` with
     * `onPrimary = StudioWhite` measured 3.12:1, and `outline = HairlineBorder` was 1.30:1.
     */
    @Test
    fun `light scheme on-color pairings are AA`() {
        val pairs = listOf(
            Triple("primary / onPrimary", ClayAction, StudioWhite),
            Triple("primaryContainer / onPrimaryContainer", ClaySoft, ClayInk),
            Triple("secondary / onSecondary", EmeraldMastery, StudioWhite),
            Triple("secondaryContainer / onSecondaryContainer", EmeraldSoft, CharcoalInk),
            Triple("tertiaryContainer / onTertiaryContainer", AmberSoft, WarmAmberInk),
            Triple("background / onBackground", AlabasterCanvas, CharcoalInk),
            Triple("surface / onSurface", StudioWhite, CharcoalInk),
            Triple("surfaceVariant / onSurfaceVariant", SoftStoneSurface, MutedSlate),
            Triple("error / onError", RoseSignal, StudioWhite),
            Triple("errorContainer / onErrorContainer", RoseSoft, CharcoalInk)
        )
        pairs.forEach { (label, bg, fg) -> assertAaText("light $label", fg, bg) }
    }

    @Test
    fun `dark scheme on-color pairings are AA`() {
        // Values mirror SpeakXDarkColorScheme in Theme.kt.
        val darkError = Color(0xFFE07A5F)
        val darkErrorContainer = Color(0xFF2A1917)
        val darkOnErrorContainer = Color(0xFFFAD4CF)

        val pairs = listOf(
            Triple("primary / onPrimary", AuroraCyan, ObsidianBg),
            Triple("secondary / onSecondary", AuroraEmerald, ObsidianBg),
            Triple("tertiary / onTertiary", WarmAmberInk, StudioWhite),
            Triple("primaryContainer / onPrimaryContainer", ObsidianCard, ObsidianInk),
            Triple("background / onBackground", ObsidianBg, ObsidianInk),
            Triple("surface / onSurface", ObsidianSurface, ObsidianInk),
            Triple("surfaceVariant / onSurfaceVariant", ObsidianCard, ObsidianMuted),
            Triple("error / onError", darkError, ObsidianBg),
            Triple("errorContainer / onErrorContainer", darkErrorContainer, darkOnErrorContainer)
        )
        pairs.forEach { (label, bg, fg) -> assertAaText("dark $label", fg, bg) }
    }

    @Test
    fun `scheme outline tokens meet non-text contrast`() {
        // `outline` renders focused borders and component boundaries, so 1.4.11 applies.
        assertAaNonText("light outline on surface", ControlBorder, StudioWhite)
        assertAaNonText("light outline on background", ControlBorder, AlabasterCanvas)
        assertAaNonText("dark outline on surface", ObsidianControlBorder, ObsidianSurface)
        assertAaNonText("dark outline on card", ObsidianControlBorder, ObsidianCard)
    }

    // ------------------------------------------------------------ Sanity of the harness

    @Test
    fun `contrast helper agrees with known reference values`() {
        // Black on white is definitionally 21:1; white on white is 1:1.
        assertEqualsWithin(21.0, contrast(Color.Black, Color.White))
        assertEqualsWithin(1.0, contrast(Color.White, Color.White))
        // A pair is symmetric regardless of argument order.
        assertEqualsWithin(
            contrast(RoyalIndigo, StudioWhite),
            contrast(StudioWhite, RoyalIndigo)
        )
    }

    private fun assertEqualsWithin(expected: Double, actual: Double) {
        assertTrue(
            "expected $expected but computed $actual",
            kotlin.math.abs(expected - actual) < 0.01
        )
    }
}
