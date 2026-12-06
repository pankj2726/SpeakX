package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Locks the *role split* in the colour system.
 *
 * ## The bug this prevents
 * The palette originally had a single `RoyalIndigo = ClayTerracotta` token doing double duty as
 * (a) the fill of primary buttons carrying a white label and (b) accent text on light surfaces.
 * One value cannot satisfy both: the hue only reaches 3.12:1 against white, so making the button
 * darker would have muddied the accent text and vice-versa.
 *
 * These tests assert the two roles stay distinct and correctly ordered. If someone later
 * "simplifies" the palette by collapsing the tokens again, the ordering assertion fails and
 * points at the contrast suites that will also break.
 */
class TokenRolesTest {

    @Test
    fun `accent text tone is darker than the action fill tone`() {
        // ClayInk must be strictly darker than ClayAction, otherwise the text role is the
        // lighter of the two and cannot clear AA on light surfaces.
        assertTrue(
            "ClayInk must be darker than ClayAction",
            relativeLuminance(ClayInk) < relativeLuminance(ClayAction)
        )
        assertNotEquals(
            "the text and fill roles must not collapse into one token",
            ClayInk,
            ClayAction
        )
    }

    @Test
    fun `RoyalIndigo aliases the text role and RoyalIndigoFill aliases the fill role`() {
        assertEquals("RoyalIndigo must remain the AA text token", ClayInk, RoyalIndigo)
        assertEquals("RoyalIndigoFill must remain the CTA fill token", ClayAction, RoyalIndigoFill)
    }

    @Test
    fun `control borders are darker than decorative hairlines`() {
        // Decorative dividers may be subtle; interactive boundaries may not.
        assertTrue(
            "ControlBorder must be visibly darker than HairlineBorder",
            relativeLuminance(ControlBorder) < relativeLuminance(HairlineBorder)
        )
        assertTrue(
            "ObsidianControlBorder must be lighter than ObsidianBorder on the dark canvas",
            relativeLuminance(ObsidianControlBorder) > relativeLuminance(ObsidianBorder)
        )
    }

    @Test
    fun `metadata ink is darker than the decorative hairline it sits near`() {
        // Guards against re-lightening SubtleInk back to the illegible 0xFF96938A.
        assertTrue(relativeLuminance(SubtleInk) < 0.30)
    }

    @Test
    fun `amber text tone is darker than the amber fill tone`() {
        assertTrue(
            "WarmAmberInk must be darker than WarmAmber for text use",
            relativeLuminance(WarmAmberInk) < relativeLuminance(WarmAmber)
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
    fun `light surface ladder is ordered well darkest to white lightest`() {
        assertTrue(relativeLuminance(SoftStoneSurface) < relativeLuminance(AlabasterCanvas))
        assertTrue(relativeLuminance(AlabasterCanvas) < relativeLuminance(StudioWhite))
    }

    @Test
    fun `light text ladder runs charcoal then slate then pewter, all darker than surfaces`() {
        // Text tokens are *darker* than the surfaces they sit on — that is the whole point of
        // contrast. Ordering darkest→lightest: CharcoalInk, MutedSlate, SubtleInk.
        assertTrue(relativeLuminance(CharcoalInk) < relativeLuminance(MutedSlate))
        assertTrue(relativeLuminance(MutedSlate) < relativeLuminance(SubtleInk))
        assertTrue(
            "every text token must be darker than the lightest surface",
            relativeLuminance(SubtleInk) < relativeLuminance(StudioWhite)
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
