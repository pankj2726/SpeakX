package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Locks the *role split* in the colour system — for **both** schemes (Master Plan v2.0 §3.1).
 *
 * ## The bug this prevents
 * The palette once had a single token doing double duty as (a) the fill of primary buttons and
 * (b) accent text on the canvas. One value cannot satisfy both roles at once.
 *
 * The roles are split by luminance band, and the band flips with the theme: on the dark scheme
 * text tones are lighter than fills; on the light scheme they are darker. These tests assert the
 * roles stay distinct and correctly ordered per scheme. If someone later "simplifies" the
 * palette by collapsing the tokens again, the ordering assertion fails and points at the
 * contrast suites that will also break.
 */
class TokenRolesTest {

    private fun relativeLuminance(color: Color): Double {
        fun ch(v: Float): Double {
            val d = v.toDouble()
            return if (d <= 0.03928) d / 12.92 else Math.pow((d + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * ch(color.red) + 0.7152 * ch(color.green) + 0.0722 * ch(color.blue)
    }

    private val light = LightSpeakXColors
    private val dark = DarkSpeakXColors

    @Test
    fun `accent text, action fill and bright fill stay three distinct tones in both schemes`() {
        listOf(light, dark).forEach { c ->
            assertNotEquals("lavender text vs fill", c.lavenderInk, c.lavenderFill)
            assertNotEquals("lavender action vs fill", c.lavenderAction, c.lavenderFill)
            assertNotEquals("lavender text vs action", c.lavenderInk, c.lavenderAction)
        }
    }

    @Test
    fun `accent text tone sits on the opposite side of its fill from the label`() {
        // The text role must clear AA on scheme surfaces; the fill role carries inkOnFill.
        // Dark: text tones lighter than fills. Light: text tones darker than fills.
        assertTrue(
            "dark: lavenderInk lighter than lavenderFill",
            relativeLuminance(dark.lavenderInk) > relativeLuminance(dark.lavenderFill)
        )
        assertTrue(
            "light: lavenderInk darker than lavenderFill",
            relativeLuminance(light.lavenderInk) < relativeLuminance(light.lavenderFill)
        )
        assertTrue(
            "dark: butterInk lighter than butterFill",
            relativeLuminance(dark.butterInk) > relativeLuminance(dark.butterFill)
        )
        assertTrue(
            "light: butterInk darker than butterFill",
            relativeLuminance(light.butterInk) < relativeLuminance(light.butterFill)
        )
    }

    @Test
    fun `interactive control boundaries are heavier than decorative hairlines`() {
        // A decorative divider may sink into the surface; an interactive boundary must lift
        // out of it (WCAG 1.4.11). "Heavier" means darker on light, lighter on dark.
        assertTrue(
            "dark: control lighter than hairline",
            relativeLuminance(dark.control) > relativeLuminance(dark.hairline)
        )
        assertTrue(
            "light: control darker than hairline",
            relativeLuminance(light.control) < relativeLuminance(light.hairline)
        )
    }

    @Test
    fun `dark text ladder runs ink brightest to pewter dimmest, all lighter than surfaces`() {
        assertTrue(relativeLuminance(dark.panel) < relativeLuminance(dark.inkSubtle))
        assertTrue(relativeLuminance(dark.inkSubtle) < relativeLuminance(dark.inkMuted))
        assertTrue(relativeLuminance(dark.inkMuted) < relativeLuminance(dark.ink))
    }

    @Test
    fun `light text ladder runs ink darkest to metadata lightest, all darker than surfaces`() {
        assertTrue(relativeLuminance(light.ink) < relativeLuminance(light.inkMuted))
        assertTrue(relativeLuminance(light.inkMuted) < relativeLuminance(light.inkSubtle))
        assertTrue(relativeLuminance(light.inkSubtle) < relativeLuminance(light.page))
    }

    @Test
    fun `surface ladder is ordered inset to page to panel in both schemes`() {
        listOf(light, dark).forEach { c ->
            assertTrue("inset below page", relativeLuminance(c.inset) < relativeLuminance(c.page))
            assertTrue("page below panel", relativeLuminance(c.page) < relativeLuminance(c.panel))
        }
    }

    @Test
    fun `every bright fill is lighter than its inkOnFill label expects`() {
        // Fill tones carry the dark label in both schemes, so every fill is lighter than the
        // label by construction (and ContrastAuditTest measures the actual ratios).
        listOf(light, dark).forEach { c ->
            listOf(c.lavenderFill, c.butterFill, c.sageFill, c.clayFill, c.roseFill, c.mistFill)
                .forEach { fill ->
                    assertTrue(
                        "fill must be lighter than its dark label",
                        relativeLuminance(fill) > relativeLuminance(c.inkOnFill)
                    )
                }
        }
    }
}
