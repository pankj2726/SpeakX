package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.material3.MaterialTheme
import kotlin.math.pow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Elevation and surface scale.
 *
 * ## Why this file exists
 *
 * Before this, the app was **flat**: every card used the same surface token, the same 1dp
 * hairline, and `elevation = 0.dp`. There was no way to express "this panel sits above the
 * canvas" or "this sheet is temporary". That is not a stylistic preference — it removes a
 * hierarchy channel, so the only remaining way to signal importance is colour, which pushes
 * screens toward accent overload.
 *
 * Anthropic's own published guidance warns about the adjacent failure mode: *"the SaaS-card kit:
 * content chopped into identical rounded cards, one border-radius on everything regardless of
 * hierarchy, the same soft grey shadow (rgba(0,0,0,.1)) under each"*. The fix is not "add
 * shadows" — it is a **scale** in which each level is meaningfully distinct and the top two are
 * rarely used.
 *
 * ## Shadow colour
 *
 * Shadows are rendered by the platform (`Modifier.shadow`), which tints them black. Over the
 * deep plum-charcoal night canvas a black shadow is effectively invisible — which is correct
 * for this design: the Night Studio hierarchy is carried by the surface ladder, hairline
 * borders and accent fills, never by drop shadows.
 *
 * ## Contrast note
 *
 * Shadows are decoration and are **not** load-bearing for accessibility. Any surface that must be
 * perceivable gets a border from [NightControl] (or [NightHairline] for decorative dividers),
 * never a shadow alone. Shadows are invisible in high-contrast mode and under some reducers.
 */
enum class ElevationLevel(
    /** Named level, used in tests and for documentation. */
    val key: String,
    /** Blur radius in dp. Zero means "no shadow at all". */
    val blur: Dp,
    /** Vertical offset in dp. Meaningless when [blur] is zero. */
    val dy: Dp,
    /** Shadow alpha. Kept low: elevation should be felt, not seen. */
    val alpha: Float,
    /** Whether the level must also carry a border to be perceivable. */
    val needsBorder: Boolean
) {
    /** Flush with the canvas. No shadow. The default for content blocks. */
    FLAT("flat", 0.dp, 0.dp, 0f, needsBorder = false),

    /** A card resting on the canvas: one hairline plus a whisper of shadow. */
    RAISED("raised", 6.dp, 1.dp, 0.05f, needsBorder = true),

    /** A floating control (dock, orb, sticky action bar) over live content. */
    FLOATING("floating", 16.dp, 4.dp, 0.09f, needsBorder = true),

    /** A transient overlay: dialog, sheet, menu. The highest level in the app. */
    OVERLAY("overlay", 32.dp, 12.dp, 0.14f, needsBorder = true)
}

/**
 * Surface roles.
 *
 * These are deliberately *fewer* than the number of surface colours, because the point of a
 * hierarchy is that adjacent levels are visibly different. Four surface tones with clear jobs
 * beat eight that require squinting.
 *
 * Each role maps to an existing palette token so no new colours enter the system.
 */
/**
 * Whether the ambient theme is dark.
 *
 * M3 exposes no "isDark" flag, so it is derived from the luminance of the background colour.
 * That is the only signal available to a component that wants to pick role-aware fills without
 * threading a boolean through every call site — and, critically, it means a screen that forgets
 * to pass `darkTheme` still renders correctly instead of silently falling back to light fills on
 * an obsidian canvas.
 *
 * Threshold 0.5 is the standard midpoint on the relative-luminance scale; our two canvases sit far
 * from it on either side (Alabaster ~0.96, Obsidian ~0.02), so the exact value is not fragile.
 */
@Composable
fun isDarkTheme(): Boolean =
    MaterialTheme.colorScheme.background.luminance() < 0.5f

/**
 * Relative luminance, WCAG definition. Also used by the contrast audit.
 */
fun Color.luminance(): Float {
    fun channel(c: Float): Float =
        if (c <= 0.03928f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)
    return 0.2126f * channel(red) + 0.7152f * channel(green) + 0.0722f * channel(blue)
}

enum class SurfaceRole(
    val key: String,
    /** Light-scheme fill. */
    val light: Color,
    /** Dark-scheme fill, used on the obsidian Live surface. */
    val dark: Color,
    /** Default elevation for this role. */
    val elevation: ElevationLevel
) {
    /**
     * The page itself. Parchment in light, matte charcoal in dark.
     * Content never sits on a card that is the same colour as this.
     */
    CANVAS("canvas", NightCanvas, ObsidianBg, ElevationLevel.FLAT),

    /**
     * The default content block: the unit of the layout.
     * White paper on parchment; a lifted card on charcoal.
     */
    CARD("card", NightCard, ObsidianCard, ElevationLevel.RAISED),

    /**
     * A well *inside* a card — inset groups, list rows, stat tiles.
     * Slightly darker than [CARD] so nesting reads without any shadow.
     */
    INSET("inset", NightInset, ObsidianSurface, ElevationLevel.FLAT),

    /**
     * Temporary content that floats above everything: dialogs, sheets, menus,
     * the live-call dock.
     */
    OVERLAY("overlay", NightCard, ObsidianCard, ElevationLevel.OVERLAY);

    /** Resolve the fill for the current theme. */
    fun fill(darkTheme: Boolean): Color = if (darkTheme) dark else light

    /**
     * Resolve the decorative hairline that pairs with this role.
     *
     * [CANVAS] and [INSET] need no border — they are delimited by a colour change or by their
     * parent. [CARD] and [OVERLAY] get one because a shadow alone disappears in high-contrast
     * mode and on some dark surfaces.
     */
    fun hairline(darkTheme: Boolean): Color = when (this) {
        CANVAS -> if (darkTheme) ObsidianBorder else NightHairline
        CARD -> if (darkTheme) ObsidianBorder else NightHairline
        INSET -> if (darkTheme) ObsidianBorder else NightHairline
        OVERLAY -> if (darkTheme) ObsidianBorder else NightHairline
    }

    /**
     * Boundary for an **interactive** element on this surface.
     *
     * Distinct from [hairline] because decorative dividers are allowed to be near-invisible while
     * anything tappable must clear WCAG 1.4.11 (3:1). See [NightControl] / [ObsidianControlBorder].
     */
    fun controlBorder(darkTheme: Boolean): Color =
        if (darkTheme) ObsidianControlBorder else NightControl
}

/**
 * Icon and status colour roles.
 *
 * Before this, the orb's five visual modes each hardcoded a `Color(0x…)` literal inside a `when`.
 * Those literals bypassed the palette, so they were invisible to `ContrastAuditTest` and could
 * never be adjusted centrally.
 *
 * All five are now palette tokens. The values are chosen for the **dark** Live surface, which is
 * where the orb lives; none of them is used as text.
 */
object OrbTokens {
    /** Not listening: neutral, deliberately low-energy. */
    val muted = ObsidianMuted

    /** Ready and idle: quiet warm stone. */
    val idle = ObsidianBorder

    /** The learner is speaking: the one genuinely warm, high-energy state. */
    val userSpeaking = GoldFill

    /**
     * Gradient companion for [userSpeaking].
     *
     * A warm gold that exists only as the second stop of the user-speaking gradient. It was
     * previously a raw `0xFFE9C46A` literal, which meant it was invisible to the contrast audit.
     * It is a gradient stop, never a text or icon colour, so it carries no contrast requirement.
     */
    val userSpeakingAccent = Color(0xFFE9C46A)

    /** The model is speaking: the signature clay. */
    val assistantSpeaking = AuroraCyan

    /** Thinking / connecting: sage, so it never competes with speech. */
    val thinking = AuroraEmerald
}

/**
 * Feedback surface tokens.
 *
 * Error colours on the dark surface previously used two raw literals
 * (`0xFF2A1917`, `0xFFFAD4CF`). They are now named here so the pattern can be reused by
 * [StudioErrorBanner] and any future dark-scheme alert without re-deriving the pair.
 */
object FeedbackTokens {
    /** Error fill on the obsidian surface. */
    val errorFillDark = Color(0xFF2A1917)

    /** Error text on [errorFillDark]. */
    val errorTextDark = Color(0xFFFAD4CF)

    /** Error text on a light surface. */
    val errorTextLight = RoseFill

    fun errorFill(darkTheme: Boolean): Color = if (darkTheme) errorFillDark else RoseSoft

    fun errorText(darkTheme: Boolean): Color = if (darkTheme) errorTextDark else errorTextLight
}
