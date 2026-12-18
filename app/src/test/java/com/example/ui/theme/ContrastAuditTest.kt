package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

/**
 * Machine-checked WCAG 2.1 contrast audit for the SpeakX palette.
 *
 * ## What it guards
 * The Night Studio palette splits text tones (light, for dark night surfaces) from fill tones
 * (midtone, carrying the dark `NightCard` label). One value cannot serve both roles, so every
 * pair the UI actually renders is asserted here — body text on every surface tier, accent text
 * on night surfaces, labels on bright fills, control boundaries, and the Material3 `on*` / `*`
 * scheme pairings. Contrast maths is implemented here rather than pulled from a dependency so
 * the check runs on a plain JVM unit test.
 *
 * Measured values (see `Color.kt` for the authoritative numbers):
 *   IvoryInk on NightCanvas   15.46:1   NightCard on LavenderAction  5.44:1
 *   IvoryMuted on NightCard    7.41:1   NightCard on EmeraldFill     6.62:1
 *   IvorySubtle on NightCard   5.39:1   NightCard on RoseFill        5.26:1
 *   LavenderInk on NightCard   9.02:1   PlumInk on IvoryPaper       14.23:1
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
        listOf(NightCanvas, NightCard, NightInset).forEach { surface ->
            assertAaText("IvoryInk on light surface", IvoryInk, surface)
            assertAaText("IvoryMuted on light surface", IvoryMuted, surface)
        }
    }

    @Test
    fun `metadata ink is AA after the retune`() {
        // Regression guard: this exact pair used to be 2.92:1.
        assertAaText("IvorySubtle on canvas", IvorySubtle, NightCanvas)
        assertAaText("IvorySubtle on card", IvorySubtle, NightCard)
        assertAaText("IvorySubtle on oatmeal well", IvorySubtle, NightInset)
    }

    // ------------------------------------------------------------ Accent / primary action

    @Test
    fun `primary button labels are AA against their fill`() {
        // Regression guard: white on LavenderFill used to be 3.12:1.
        assertAaText("white on LavenderAction", NightCard, LavenderAction)
        assertAaText("white on EmeraldFill", NightCard, EmeraldFill)
        assertAaText("white on RoseFill", NightCard, RoseFill)
    }

    @Test
    fun `accent text is AA on light surfaces`() {
        // Regression guard: LavenderFill text used to be 2.96:1 on canvas.
        listOf(NightCanvas, NightCard, LavenderSoft).forEach { surface ->
            assertAaText("LavenderInk accent text", LavenderInk, surface)
        }
    }

    @Test
    fun `semantic badge text is AA on its tinted background`() {
        assertAaText("EmeraldFill on EmeraldSoft", EmeraldFill, EmeraldSoft)
        assertAaText("RoseFill on RoseSoft", RoseFill, RoseSoft)
        // Regression guard: GoldFill on GoldSoft used to be 3.65:1.
        assertAaText("GoldInk on GoldSoft", GoldInk, GoldSoft)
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
        // Regression guard: NightHairline on white used to be 1.30:1.
        assertAaNonText("NightControl on card", NightControl, NightCard)
        assertAaNonText("NightControl on canvas", NightControl, NightCanvas)
        // Regression guard: ObsidianBorder on ObsidianSurface used to be 1.40:1.
        assertAaNonText("ObsidianControlBorder on dark surface", ObsidianControlBorder, ObsidianSurface)
        assertAaNonText("ObsidianControlBorder on dark card", ObsidianControlBorder, ObsidianCard)
    }

    // ------------------------------------------------------------ Material3 scheme pairings

    /**
     * `MaterialTheme.colorScheme` drives every stock Material3 component, so the `onX` / `X`
     * pairs must be AA. These were broken before the retune: `primary = LavenderFill` with
     * `onPrimary = NightCard` measured 3.12:1, and `outline = NightHairline` was 1.30:1.
     */
    @Test
    fun `light scheme on-color pairings are AA`() {
        val pairs = listOf(
            Triple("primary / onPrimary", LavenderAction, NightCard),
            Triple("primaryContainer / onPrimaryContainer", LavenderSoft, LavenderInk),
            Triple("secondary / onSecondary", EmeraldFill, NightCard),
            Triple("secondaryContainer / onSecondaryContainer", EmeraldSoft, IvoryInk),
            Triple("tertiaryContainer / onTertiaryContainer", GoldSoft, GoldInk),
            Triple("background / onBackground", NightCanvas, IvoryInk),
            Triple("surface / onSurface", NightCard, IvoryInk),
            Triple("surfaceVariant / onSurfaceVariant", NightInset, IvoryMuted),
            Triple("error / onError", RoseFill, NightCard),
            Triple("errorContainer / onErrorContainer", RoseSoft, IvoryInk)
        )
        pairs.forEach { (label, bg, fg) -> assertAaText("light $label", fg, bg) }
    }

    @Test
    fun `dark scheme on-color pairings are AA`() {
        // Values mirror SpeakXLiveColorScheme in Theme.kt.
        val darkError = Color(0xFFE07A5F)
        val darkErrorContainer = Color(0xFF2A1917)
        val darkOnErrorContainer = Color(0xFFFAD4CF)

        val pairs = listOf(
            Triple("primary / onPrimary", AuroraCyan, ObsidianBg),
            Triple("secondary / onSecondary", AuroraEmerald, ObsidianBg),
            Triple("tertiary / onTertiary", GoldInk, NightCard),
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
        assertAaNonText("light outline on surface", NightControl, NightCard)
        assertAaNonText("light outline on background", NightControl, NightCanvas)
        assertAaNonText("dark outline on surface", ObsidianControlBorder, ObsidianSurface)
        assertAaNonText("dark outline on card", ObsidianControlBorder, ObsidianCard)
    }

    // ------------------------------------------------------------ Warm Parchment light palette

    @Test
    fun `warm parchment body and metadata ink are AA on every light surface`() {
        listOf(ParchmentCanvas, ParchmentCard, ParchmentInset).forEach { surface ->
            assertAaText("InkPrimary on parchment surface", InkPrimary, surface)
            assertAaText("InkMuted on parchment surface", InkMuted, surface)
            assertAaText("InkSubtle on parchment surface", InkSubtle, surface)
        }
    }

    @Test
    fun `warm parchment board fills carry InkPrimary at AA contrast`() {
        listOf(
            "LavenderBoardFill" to LavenderBoardFill,
            "OchreBoardFill" to OchreBoardFill,
            "SageBoardFill" to SageBoardFill,
            "ClayBoardFill" to ClayBoardFill,
            "SkyBoardFill" to SkyBoardFill
        ).forEach { (name, fill) ->
            assertAaText("InkPrimary on $name", InkPrimary, fill)
        }
    }

    @Test
    fun `warm parchment accent inks are AA on soft containers and cards`() {
        assertAaText("LavenderTextLight on LavenderSoftLight", LavenderTextLight, LavenderSoftLight)
        assertAaText("LavenderTextLight on ParchmentCard", LavenderTextLight, ParchmentCard)
        assertAaText("OchreTextLight on OchreSoftLight", OchreTextLight, OchreSoftLight)
        assertAaText("SageTextLight on SageSoftLight", SageTextLight, SageSoftLight)
        assertAaText("ClayTextLight on ClaySoftLight", ClayTextLight, ClaySoftLight)
        assertAaText("PlumTextLight on PlumSoftLight", PlumTextLight, PlumSoftLight)
        assertAaText("SkyTextLight on SkySoftLight", SkyTextLight, SkySoftLight)
    }

    @Test
    fun `warm parchment control boundaries meet non-text 3 to 1`() {
        assertAaNonText("ParchmentControl on ParchmentCanvas", ParchmentControl, ParchmentCanvas)
        assertAaNonText("ParchmentControl on ParchmentCard", ParchmentControl, ParchmentCard)
    }

    // ------------------------------------------------------------ Sanity of the harness

    @Test
    fun `contrast helper agrees with known reference values`() {
        // Black on white is definitionally 21:1; white on white is 1:1.
        assertEqualsWithin(21.0, contrast(Color.Black, Color.White))
        assertEqualsWithin(1.0, contrast(Color.White, Color.White))
        // A pair is symmetric regardless of argument order.
        assertEqualsWithin(
            contrast(LavenderInk, NightCard),
            contrast(NightCard, LavenderInk)
        )
    }

    private fun assertEqualsWithin(expected: Double, actual: Double) {
        assertTrue(
            "expected $expected but computed $actual",
            kotlin.math.abs(expected - actual) < 0.01
        )
    }
}
