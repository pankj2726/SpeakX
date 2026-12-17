package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Locks the *role split* in the colour system.
 *
 * ## The bug this prevents
 * The palette once had a single token doing double duty as (a) the fill of primary buttons and
 * (b) accent text on the canvas. One value cannot satisfy both roles at once.
 *
 * In the Night Studio system the roles are split by luminance band: **fills are midtone**
 * (they carry the dark `NightCard` label), **text tones are light** (they read on dark night
 * surfaces). These tests assert the roles stay distinct and correctly ordered. If someone later
 * "simplifies" the palette by collapsing the tokens again, the ordering assertion fails and
 * points at the contrast suites that will also break.
 */
class TokenRolesTest {

    @Test
    fun `accent text tone is lighter than the action fill tone`() {
        // LavenderInk must be strictly lighter than LavenderAction: it is the tone that has to
        // clear AA as text on dark night surfaces, while the action fill carries a dark label.
        assertTrue(
            "LavenderInk must be lighter than LavenderAction",
            relativeLuminance(LavenderInk) > relativeLuminance(LavenderAction)
        )
        assertNotEquals(
            "the text and fill roles must not collapse into one token",
            LavenderInk,
            LavenderAction
        )
    }

    @Test
    fun `accent text, action fill and bright fill stay three distinct tones`() {
        assertNotEquals(LavenderInk, LavenderFill)
        assertNotEquals(LavenderAction, LavenderFill)
        // The bright fill (icons, selected chips) is the lightest of the three; the action fill
        // is the midtone that carries labels.
        assertTrue(relativeLuminance(LavenderFill) > relativeLuminance(LavenderAction))
    }

    @Test
    fun `control borders are lighter than decorative hairlines`() {
        // On a night canvas the direction inverts: a decorative divider may sink into the
        // surface, but an interactive boundary must lift out of it (WCAG 1.4.11).
        assertTrue(
            "NightControl must be visibly lighter than NightHairline",
            relativeLuminance(NightControl) > relativeLuminance(NightHairline)
        )
        assertTrue(
            "ObsidianControlBorder must be lighter than ObsidianBorder on the dark canvas",
            relativeLuminance(ObsidianControlBorder) > relativeLuminance(ObsidianBorder)
        )
    }

    @Test
    fun `metadata ink stays in the subordinate but legible band`() {
        // IvorySubtle must remain dimmer than the muted tier (it is metadata) but bright enough
        // to clear AA on every night surface. This guards against drifting it either direction.
        assertTrue(relativeLuminance(IvorySubtle) > 0.25)
        assertTrue(relativeLuminance(IvorySubtle) < 0.45)
        assertTrue(relativeLuminance(IvorySubtle) > relativeLuminance(NightCard))
    }

    @Test
    fun `gold ink tone is lighter than the gold fill tone`() {
        assertTrue(
            "GoldInk must be lighter than GoldFill for text use on night surfaces",
            relativeLuminance(GoldInk) > relativeLuminance(GoldFill)
        )
    }

    @Test
    fun `dark surface ladder is ordered background darkest to card lightest`() {
        // The dark UI relies on this ordering for depth; swapping two stops would flatten it.
        assertTrue(relativeLuminance(ObsidianBg) < relativeLuminance(ObsidianSurface))
        assertTrue(relativeLuminance(ObsidianSurface) < relativeLuminance(ObsidianCard))
        assertTrue(relativeLuminance(ObsidianCard) < relativeLuminance(ObsidianControlBorder))
        assertTrue(relativeLuminance(ObsidianControlBorder) < relativeLuminance(ObsidianMuted))
        assertTrue(relativeLuminance(ObsidianMuted) < relativeLuminance(ObsidianInk))
    }

    @Test
    fun `night surface ladder is ordered inset darkest to card lightest`() {
        assertTrue(relativeLuminance(NightInset) < relativeLuminance(NightCanvas))
        assertTrue(relativeLuminance(NightCanvas) < relativeLuminance(NightCard))
    }

    @Test
    fun `night text ladder runs ink brightest to pewter dimmest, all lighter than surfaces`() {
        // Text tokens are *lighter* than the night surfaces they sit on — that is the whole
        // point of contrast on a dark canvas. Ordering dimmest→brightest:
        // IvorySubtle, IvoryMuted, IvoryInk.
        assertTrue(relativeLuminance(IvorySubtle) < relativeLuminance(IvoryMuted))
        assertTrue(relativeLuminance(IvoryMuted) < relativeLuminance(IvoryInk))
        assertTrue(
            "every text token must be lighter than the darkest card surface",
            relativeLuminance(IvorySubtle) > relativeLuminance(NightCard)
        )
    }

    private fun relativeLuminance(color: Color): Double {
        fun ch(v: Float): Double {
            val d = v.toDouble()
            return if (d <= 0.03928) d / 12.92 else Math.pow((d + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * ch(color.red) + 0.7152 * ch(color.green) + 0.0722 * ch(color.blue)
    }
}
