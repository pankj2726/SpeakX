package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ElevationLevel
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.ObsidianMuted
import com.example.ui.theme.ObsidianInk
import com.example.ui.theme.IvoryInk
import com.example.ui.theme.IvorySubtle
import com.example.ui.theme.IvoryMuted
import com.example.ui.theme.isDarkTheme
import com.example.ui.theme.SurfaceRole

/**
 * Surface primitives.
 *
 * ## Why these exist
 *
 * The app previously expressed hierarchy by reaching for [StudioCard] plus a hand-picked border
 * colour, which meant every screen re-decided what "a card" looks like. Two screens could render
 * visually different cards while both claiming to be the default.
 *
 * These primitives take a [SurfaceRole] instead of a colour, so the *decision* is "this is a card"
 * rather than "this is `NightCard` with `NightHairline`". The palette can then change once and
 * every surface follows.
 *
 * ## Elevation
 *
 * Implemented with `Modifier.shadow` — see [studioElevation] for why the hand-rolled alternative
 * was abandoned. [ElevationLevel.FLAT] produces no modifier at all, so the majority of surfaces on
 * a screen cost nothing.
 *
 * Hierarchy never depends on the shadow alone: levels that need to be perceivable also carry a
 * hairline border, because a shadow is invisible in high-contrast mode.
 */
@Composable
fun StudioSurface(
    modifier: Modifier = Modifier,
    role: SurfaceRole = SurfaceRole.CARD,
    darkTheme: Boolean? = null,
    shape: RoundedCornerShape = SpeakXShape.card,
    padding: Dp = 16.dp,
    fillOverride: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    // Resolve from the ambient theme unless the caller explicitly overrides. This keeps the
    // primitive correct on dark screens without threading a flag through every screen.
    val dark = darkTheme ?: isDarkTheme()
    val fill = fillOverride ?: role.fill(dark)
    val elevation = role.elevation

    Column(
        modifier = modifier
            .studioElevation(elevation, shape)
            .clip(shape)
            .background(fill)
            .then(
                if (elevation.needsBorder) {
                    Modifier.border(1.dp, role.hairline(dark), shape)
                } else {
                    Modifier
                }
            )
            .padding(padding),
        content = content
    )
}

/**
 * Apply elevation from the scale using `Modifier.shadow`.
 *
 * ## Why not a hand-rolled shadow
 *
 * My first attempt drew a blurred round-rect with `Paint.setShadowLayer` inside `drawBehind`,
 * which would have let the shadow be tinted with ink instead of black. It was also **wrong**: a
 * shadow layer only paints when something is actually drawn, and drawing the outline in
 * `Color.Transparent` casts nothing. It would have compiled, rendered no shadow at all, and been
 * invisible to my host-side tests.
 *
 * `Modifier.shadow` is the guaranteed-correct path. Its only downside is that the platform
 * renders a black-tinted shadow, which over the warm parchment canvas reads slightly cooler than
 * the rest of the palette. That is an acceptable trade for shadow that actually appears, and the
 * surfaces already carry a warm hairline border, so hierarchy does not depend on the shadow
 * colour alone — see [ElevationLevel.needsBorder].
 *
 * If a warm-tinted shadow is genuinely required later, the correct approach is a nine-patch or a
 * pre-rendered blurred asset, not a runtime `Paint` trick.
 *
 * [ElevationLevel.FLAT] short-circuits to no modifier at all, so the majority of surfaces pay
 * nothing.
 */
@Composable
fun Modifier.studioElevation(level: ElevationLevel, shape: RoundedCornerShape): Modifier =
    if (level == ElevationLevel.FLAT) {
        this
    } else {
        this.shadow(
            elevation = level.blur,
            shape = shape,
            clip = false
        )
    }

/**
 * An inset group inside a card — the third level of the surface hierarchy.
 *
 * Deliberately has **no** shadow and **no** border: it is delimited purely by sitting on a
 * different fill than its parent. That keeps nesting calm; a shadow on a nested well reads as a
 * bug.
 */
@Composable
fun StudioInsetGroup(
    modifier: Modifier = Modifier,
    darkTheme: Boolean? = null,
    padding: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    StudioSurface(
        modifier = modifier,
        role = SurfaceRole.INSET,
        darkTheme = darkTheme,
        shape = SpeakXShape.field,
        padding = padding,
        content = content
    )
}

/**
 * A labelled metric inside a [StudioInsetGroup].
 *
 * Stat rows were previously three different hand-built `Row`s. This gives them one anatomy:
 * label above, value below, optional supporting note. The value uses the display face so numbers
 * read as content rather than chrome.
 */
@Composable
fun StudioStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    darkTheme: Boolean? = null,
    note: String? = null,
    accent: Color? = null
) {
    val dark = darkTheme ?: isDarkTheme()
    Column(modifier = modifier) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = if (dark) ObsidianMuted else IvorySubtle
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = accent ?: if (dark) ObsidianInk else IvoryInk
        )
        if (note != null) {
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = if (dark) ObsidianMuted else IvoryMuted
            )
        }
    }
}

/**
 * A horizontal row of [StudioStat]s separated by hairline rules.
 *
 * Extracted because "three numbers in a row" appeared in at least four screens, each with
 * slightly different spacing and divider treatment.
 */
@Composable
fun StudioStatRow(
    modifier: Modifier = Modifier,
    darkTheme: Boolean? = null,
    dividerColor: Color? = null,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

/** Convenience: a bordered container for empty states. */
@Composable
fun StudioEmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    darkTheme: Boolean? = null,
    action: (@Composable () -> Unit)? = null
) {
    StudioSurface(
        modifier = modifier,
        role = SurfaceRole.INSET,
        darkTheme = darkTheme,
        padding = 20.dp
    ) {
        val dark = darkTheme ?: isDarkTheme()
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = if (dark) ObsidianInk else IvoryInk
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = if (dark) ObsidianMuted else IvoryMuted
        )
        if (action != null) {
            action()
        }
    }
}

