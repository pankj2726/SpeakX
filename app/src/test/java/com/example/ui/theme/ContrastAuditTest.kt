package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

/**
 * Machine-checked WCAG 2.1 contrast audit for the SpeakX palette — **both schemes**
 * (Master Plan v2.0 §3.1: "Check text and control contrast in both themes").
 *
 * ## What it guards
 * The palette splits text tones from fill-label tones. One value cannot serve both roles, so
 * every pair the UI actually renders is asserted per scheme — body text on every surface tier,
 * accent text on its surfaces, labels on bright fills, control boundaries, and the Material3
 * `on*` / `*` pairings. Contrast maths is implemented here rather than pulled from a dependency
 * so the check runs on a plain JVM unit test.
 *
 * Light scheme highlights (see `Color.kt` for the authoritative numbers):
 *   Ink on Page 15.17:1 · InkMuted on Page 5.12:1 · inkOnFill on LavenderAction 7.16:1
 * Dark scheme highlights:
 *   Ink on Page 15.46:1 · InkMuted on Panel 7.41:1 · inkOnFill on LavenderAction 5.44:1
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

    /** Every text/surface pair one scheme renders. */
    private fun auditScheme(c: SpeakXColors, tag: String) {
        // Body & secondary text on every surface tier
        listOf(c.page, c.panel, c.inset).forEach { surface ->
            assertAaText("$tag ink on surface", c.ink, surface)
            assertAaText("$tag inkMuted on surface", c.inkMuted, surface)
        }
        // Metadata ink
        assertAaText("$tag inkSubtle on page", c.inkSubtle, c.page)
        assertAaText("$tag inkSubtle on panel", c.inkSubtle, c.panel)
        // Labels on bright accent fills
        listOf(
            Triple("lavenderFill", c.lavenderFill, c.inkOnFill),
            Triple("lavenderAction", c.lavenderAction, c.inkOnFill),
            Triple("butterFill", c.butterFill, c.inkOnFill),
            Triple("sageFill", c.sageFill, c.inkOnFill),
            Triple("clayFill", c.clayFill, c.inkOnFill),
            Triple("roseFill", c.roseFill, c.inkOnFill),
            Triple("mistFill", c.mistFill, c.inkOnFill)
        ).forEach { (name, fill, label) ->
            assertAaText("$tag inkOnFill on $name", label, fill)
        }
        // Accent text on its surfaces and soft wells
        listOf(
            Triple("lavenderInk", c.lavenderInk, Triple(c.page, c.panel, c.lavenderSoft)),
            Triple("butterInk", c.butterInk, Triple(c.page, c.panel, c.butterSoft)),
            Triple("sageInk", c.sageInk, Triple(c.page, c.panel, c.sageSoft)),
            Triple("clayInk", c.clayInk, Triple(c.page, c.panel, c.claySoft)),
            Triple("roseInk", c.roseInk, Triple(c.page, c.panel, c.roseSoft)),
            Triple("mistInk", c.mistInk, Triple(c.page, c.panel, c.mistSoft))
        ).forEach { (name, fg, bgs) ->
            assertAaText("$tag $name on page", fg, bgs.first)
            assertAaText("$tag $name on panel", fg, bgs.second)
            assertAaText("$tag $name on its soft well", fg, bgs.third)
        }
        // Paper block
        assertAaText("$tag paperInk on paper", c.paperInk, c.paper)
        assertAaText("$tag paperInk on paperSoft", c.paperInk, c.paperSoft)
        // Interactive boundaries (WCAG 1.4.11)
        assertAaNonText("$tag control on page", c.control, c.page)
        assertAaNonText("$tag control on panel", c.control, c.panel)
        // Error feedback pair
        assertAaText("$tag errorText on errorFill", c.errorText, c.errorFill)
    }

    @Test
    fun `light scheme pairs are AA`() {
        auditScheme(LightSpeakXColors, "light")
    }

    @Test
    fun `dark scheme pairs are AA`() {
        auditScheme(DarkSpeakXColors, "dark")
    }

    /** `MaterialTheme.colorScheme` drives stock Material3 components; the pairs must be AA. */
    @Test
    fun `material3 on-color pairings are AA in both schemes`() {
        listOf(LightSpeakXColors, DarkSpeakXColors).forEach { c ->
            val tag = if (c.isDark) "dark" else "light"
            val pairs = listOf(
                Triple("primary / onPrimary", c.lavenderAction, c.inkOnFill),
                Triple("primaryContainer / onPrimaryContainer", c.lavenderSoft, c.lavenderInk),
                Triple("secondary / onSecondary", c.sageFill, c.inkOnFill),
                Triple("tertiary / onTertiary", c.butterFill, c.inkOnFill),
                Triple("tertiaryContainer / onTertiaryContainer", c.butterSoft, c.butterInk),
                Triple("background / onBackground", c.page, c.ink),
                Triple("surface / onSurface", c.panel, c.ink),
                Triple("surfaceVariant / onSurfaceVariant", c.inset, c.inkMuted),
                Triple("error / onError", c.roseFill, c.inkOnFill),
                Triple("errorContainer / onErrorContainer", c.errorFill, c.errorText)
            )
            pairs.forEach { (label, bg, fg) -> assertAaText("$tag $label", fg, bg) }
            // `outline` renders focused borders — 1.4.11
            assertAaNonText("$tag outline on surface", c.control, c.panel)
            assertAaNonText("$tag outline on background", c.control, c.page)
        }
    }

    /** Orb/status hues are decorative gradients on the live surface; they must read on dark panels. */
    @Test
    fun `orb accent hues are AA on the dark panel`() {
        val c = DarkSpeakXColors
        assertAaText("AuroraEmerald on panel", AuroraEmerald, c.panel)
        assertAaText("AuroraCyan on panel", AuroraCyan, c.panel)
        assertAaText("AuroraRose on panel", AuroraRose, c.panel)
    }

    // ------------------------------------------------------------ Sanity of the harness

    @Test
    fun `contrast helper agrees with known reference values`() {
        // Black on white is definitionally 21:1; white on white is 1:1.
        assertEqualsWithin(21.0, contrast(Color.Black, Color.White))
        assertEqualsWithin(1.0, contrast(Color.White, Color.White))
        // A pair is symmetric regardless of argument order.
        assertEqualsWithin(
            contrast(LightSpeakXColors.ink, LightSpeakXColors.page),
            contrast(LightSpeakXColors.page, LightSpeakXColors.ink)
        )
    }

    private fun assertEqualsWithin(expected: Double, actual: Double) {
        assertTrue(
            "expected $expected but computed $actual",
            kotlin.math.abs(expected - actual) < 0.01
        )
    }
}
