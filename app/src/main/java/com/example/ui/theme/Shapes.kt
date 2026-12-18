package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Editorial Neo-Brutalist shape, crisp hairline stroke, and restrained shadow geometry tokens.
 */
object NeoStroke {
    /** Standard editorial card, button, and tab-bar stroke. */
    val standard: Dp = 1.2.dp

    /** Badges, meters, and compact filter chips. */
    val thin: Dp = 1.dp

    /** Featured Hero panel and elevated center Live Mode button. */
    val hero: Dp = 1.4.dp
}

object NeoShadowOffset {
    val none: Dp = 0.dp
    val tabLive: Dp = 0.dp
    val standard: Dp = 1.dp
    val hero: Dp = 1.5.dp
}

object Radius {
    /** Badges and inline tags. */
    val xs: Dp = 8.dp

    /** Chips, small buttons, segmented controls. */
    val sm: Dp = 12.dp

    /** Inputs and inner wells. */
    val md: Dp = 13.dp

    /** Default Neo-Brutalist content card. */
    val lg: Dp = 18.dp

    /** Feature panels and hero blocks. */
    val xl: Dp = 21.dp

    /** Dialogs, sheets, overlay surfaces. */
    val overlay: Dp = 24.dp

    /** Fully rounded pills and circular controls. */
    val pill: Dp = 999.dp
}

val SpeakXShapeScale = androidx.compose.material3.Shapes(
    extraSmall = RoundedCornerShape(Radius.xs),
    small = RoundedCornerShape(Radius.sm),
    medium = RoundedCornerShape(Radius.md),
    large = RoundedCornerShape(Radius.lg),
    extraLarge = RoundedCornerShape(Radius.xl)
)

object SpeakXShape {
    /** Content blocks: cards, list groups. */
    val card = RoundedCornerShape(Radius.lg)

    /** Larger editorial / hero panels. */
    val panel = RoundedCornerShape(Radius.xl)

    /** Dialogs, sheets, floating docks. */
    val overlay = RoundedCornerShape(Radius.overlay)

    /** Chips, small buttons, segmented control segments. */
    val chip = RoundedCornerShape(Radius.sm)

    /** Text fields, buttons, and inner wells. */
    val field = RoundedCornerShape(Radius.md)

    /** Badges and inline tags. */
    val badge = RoundedCornerShape(Radius.xs)

    /** Fully rounded affordances only. */
    val pill = RoundedCornerShape(Radius.pill)
}

/**
 * Concentric inner radius.
 */
fun innerRadiusFor(outer: Dp, padding: Dp): Dp =
    (outer - padding).coerceAtLeast(0.dp)
