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
import com.example.ui.theme.SurfaceRole
import com.example.ui.theme.isDarkTheme
import com.example.ui.theme.speakX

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

@Composable
fun StudioStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    darkTheme: Boolean? = null,
    note: String? = null,
    accent: Color? = null
) {
    val c = MaterialTheme.speakX
    val useDark = darkTheme ?: c.isDark
    val mutedColor = if (useDark) com.example.ui.theme.IvorySubtle else com.example.ui.theme.InkSubtle
    val inkColor = if (useDark) com.example.ui.theme.IvoryInk else com.example.ui.theme.InkPrimary
    val noteColor = if (useDark) com.example.ui.theme.IvoryMuted else com.example.ui.theme.InkMuted
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = mutedColor
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = accent ?: inkColor
        )
        if (note != null) {
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = noteColor
            )
        }
    }
}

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

@Composable
fun StudioEmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    darkTheme: Boolean? = null,
    action: (@Composable () -> Unit)? = null
) {
    val c = MaterialTheme.speakX
    StudioSurface(
        modifier = modifier,
        role = SurfaceRole.INSET,
        darkTheme = darkTheme,
        padding = 20.dp
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = c.ink
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = c.inkMuted
        )
        if (action != null) {
            action()
        }
    }
}
