package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shape scale.
 *
 * ## The problem this fixes
 *
 * Before this file, the app used effectively **one radius for everything** — cards, chips,
 * buttons, fields, badges and sheets all resolved to ~12–14dp, and `SpeakXShapes` was defined but
 * barely referenced. That produces the exact failure Anthropic's own guidance names:
 *
 * > *"the SaaS-card kit: content chopped into identical rounded cards, **one border-radius on
 * > everything regardless of hierarchy**, the same soft grey shadow under each"*
 *
 * A radius is a hierarchy signal. When everything shares one, every element claims equal weight,
 * and the eye has nothing to rank.
 *
 * ## The rule
 *
 * Radius should track **surface size and lifetime**:
 *
 * - **Small controls** get a small radius — a chip with a 16dp radius looks like a lozenge.
 * - **Content blocks** get medium.
 * - **Overlays** get the largest, because they are temporary and separate from the page.
 * - **Pills** are a deliberate special case, only for fully-rounded affordances.
 *
 * Nesting rule: an inner corner radius should be the outer radius minus the padding between them,
 * otherwise concentric corners look wrong. [innerRadiusFor] computes that.
 *
 * All values are INFERRED — they are a defensible scale, not an Anthropic specification.
 */
object Radius {
    /** Badges and inline tags. */
    val xs: Dp = 4.dp

    /** Chips, small buttons, segmented controls. */
    val sm: Dp = 8.dp

    /** Inputs and inner wells. */
    val md: Dp = 10.dp

    /** The default content card. */
    val lg: Dp = 14.dp

    /** Feature panels and inset hero blocks. */
    val xl: Dp = 18.dp

    /** Dialogs, sheets, overlay surfaces. */
    val overlay: Dp = 24.dp

    /** Fully rounded. Reserve for pills and the orb. */
    val pill: Dp = 999.dp
}

/**
 * Named shapes, wired into `MaterialTheme.shapes` so Material components inherit the scale
 * rather than falling back to the M3 defaults (which would reintroduce a second, competing scale).
 */
val SpeakXShapeScale = androidx.compose.material3.Shapes(
    extraSmall = RoundedCornerShape(Radius.xs),
    small = RoundedCornerShape(Radius.sm),
    medium = RoundedCornerShape(Radius.md),
    large = RoundedCornerShape(Radius.lg),
    extraLarge = RoundedCornerShape(Radius.xl)
)

/**
 * Named composable-facing shapes, so call sites read as intent rather than as dp literals.
 *
 * `RoundedCornerShape(Radius.lg)` at 40 call sites tells a reader nothing about *why*; `SpeakXShape.card`
 * does.
 */
object SpeakXShape {
    /** Content blocks: cards, list groups. */
    val card = RoundedCornerShape(Radius.lg)

    /** Larger editorial panels. */
    val panel = RoundedCornerShape(Radius.xl)

    /** Dialogs, sheets, floating docks. */
    val overlay = RoundedCornerShape(Radius.overlay)

    /** Chips, small buttons, segmented control segments. */
    val chip = RoundedCornerShape(Radius.sm)

    /** Text fields and inner wells. */
    val field = RoundedCornerShape(Radius.md)

    /** Badges and inline tags. */
    val badge = RoundedCornerShape(Radius.xs)

    /** Fully rounded affordances only. */
    val pill = RoundedCornerShape(Radius.pill)
}

/**
 * Concentric inner radius.
 *
 * When a rounded container has padding and a rounded child, the child's radius must be reduced by
 * that padding or the corner gaps look uneven. Returns 0 rather than a negative radius when the
 * padding exceeds the parent radius.
 */
fun innerRadiusFor(outer: Dp, padding: Dp): Dp {
    val r = (outer - padding).coerceAtLeast(0.dp)
    return r
}
