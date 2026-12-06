package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.AuroraIndigo
import com.example.ui.theme.AuroraRose
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.ClaySoft
import com.example.ui.theme.ClayTerracotta
import com.example.ui.theme.EmeraldMastery
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianInk
import com.example.ui.theme.ObsidianMuted
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RoseSignal
import com.example.ui.theme.RoseSoft
import com.example.ui.theme.SoftStoneSurface
import com.example.ui.theme.StudioWhite
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class OrbVisualMode {
    IDLE,
    CONNECTING,
    LISTENING,
    AI_SPEAKING,
    USER_SPEAKING,
    MUTED
}

/**
 * Calm archival-paper surface card with crisp 1dp warm hairline border and restrained elevation.
 */
@Composable
fun StudioCard(
    modifier: Modifier = Modifier,
    containerColor: Color = StudioWhite,
    borderColor: Color = HairlineBorder,
    borderWidth: Dp = 1.dp,
    cornerRadius: Dp = 16.dp,
    elevation: Dp = 0.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .pressScale(interactionSource, pressedScale = 0.986f)
                        .clip(shape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = androidx.compose.material3.ripple(),
                            onClick = onClick
                        )
                } else Modifier
            ),
        shape = shape,
        color = containerColor,
        shadowElevation = elevation,
        border = BorderStroke(borderWidth, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * Quiet, tactile Anthropic-inspired button with flat surface precision and 48dp minimum touch target.
 */
@Composable
fun StudioButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = ClayTerracotta,
    contentColor: Color = StudioWhite,
    borderColor: Color? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    cornerRadius: Dp = 12.dp,
    testTagName: String? = null
) {
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        targetValue = if (enabled) containerColor else containerColor.copy(alpha = 0.42f),
        label = "studioBtnBg"
    )

    Surface(
        modifier = modifier
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .pressScale(interactionSource, pressedScale = 0.982f)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                enabled = enabled && !loading,
                onClick = onClick
            ),
        shape = shape,
        color = bg,
        shadowElevation = 0.dp,
        border = borderColor?.let { BorderStroke(1.dp, it) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(17.dp),
                    color = contentColor,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(10.dp))
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Understated pill filter chip with warm hairline outline and 48dp accessibility touch target.
 */
@Composable
fun StudioChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedContainerColor: Color = CharcoalInk,
    selectedContentColor: Color = StudioWhite,
    unselectedContainerColor: Color = StudioWhite,
    unselectedContentColor: Color = CharcoalInk,
    borderColor: Color = HairlineBorder,
    testTagName: String? = null
) {
    val shape = RoundedCornerShape(10.dp)
    val bg by animateColorAsState(
        targetValue = if (selected) selectedContainerColor else unselectedContainerColor,
        label = "chipBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) selectedContentColor else unselectedContentColor,
        label = "chipFg"
    )

    Surface(
        modifier = modifier
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .minimumInteractiveComponentSize()
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = bg,
        border = if (selected) null else BorderStroke(1.dp, borderColor)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Minimal monospace editorial metadata pill.
 */
@Composable
fun StudioBadge(
    text: String,
    backgroundColor: Color = ClaySoft,
    contentColor: Color = ClayTerracotta,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = backgroundColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Architectural segmented bar built on warm oatmeal wells and crisp paper active tabs.
 */
@Composable
fun StudioSegmentedBar(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    darkTheme: Boolean = false,
    testTagPrefix: String? = null
) {
    val containerBg = if (darkTheme) ObsidianSurface else SoftStoneSurface
    val activeBg = if (darkTheme) ObsidianCard else StudioWhite
    val activeText = if (darkTheme) ObsidianInk else CharcoalInk
    val inactiveText = if (darkTheme) ObsidianMuted else MutedSlate
    val border = if (darkTheme) ObsidianBorder else HairlineBorder

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = containerBg,
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            options.forEachIndexed { idx, label ->
                val active = idx == selectedIndex
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp)
                        .then(if (testTagPrefix != null) Modifier.testTag("${testTagPrefix}_$idx") else Modifier)
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onSelect(idx) },
                    shape = RoundedCornerShape(9.dp),
                    color = if (active) activeBg else Color.Transparent,
                    border = if (active) BorderStroke(1.dp, if (darkTheme) ObsidianBorder else HairlineBorder) else null
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) activeText else inactiveText,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Hairline progress indicator with calm organic animation.
 */
@Composable
fun StudioProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    fillColor: Color = ClayTerracotta,
    trackColor: Color = SoftStoneSurface,
    height: Dp = 6.dp
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 260f),
        label = "studioProgress"
    )
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(trackColor)
    ) {
        if (animated > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated)
                    .height(height)
                    .clip(shape)
                    .background(fillColor)
            )
        }
    }
}

@Composable
fun StudioSectionHeader(
    title: String,
    subtitle: String? = null,
    titleColor: Color = CharcoalInk,
    subtitleColor: Color = MutedSlate,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = titleColor
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subtitleColor
                )
            }
        }
        if (trailing != null) {
            Row(verticalAlignment = Alignment.CenterVertically, content = trailing)
        }
    }
}

@Composable
fun StudioErrorBanner(
    message: String,
    onRetry: (() -> Unit)? = null,
    darkSurface: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bg = if (darkSurface) Color(0xFF2A1917) else RoseSoft
    val border = if (darkSurface) RoseSignal.copy(alpha = 0.45f) else RoseSignal.copy(alpha = 0.25f)
    val textColor = if (darkSurface) Color(0xFFFAD4CF) else CharcoalInk

    StudioCard(
        modifier = modifier,
        containerColor = bg,
        borderColor = border,
        cornerRadius = 12.dp,
        elevation = 0.dp,
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = "Error",
                tint = RoseSignal,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = textColor,
                modifier = Modifier.weight(1f)
            )
            if (onRetry != null) {
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onRetry),
                    shape = RoundedCornerShape(8.dp),
                    color = if (darkSurface) ObsidianSurface else StudioWhite,
                    border = BorderStroke(1.dp, border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Retry",
                            tint = textColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Retry", style = MaterialTheme.typography.labelSmall, color = textColor)
                    }
                }
            }
        }
    }
}

@Composable
fun StudioTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    singleLine: Boolean = false,
    minLines: Int = 1,
    darkTheme: Boolean = false
) {
    val container = if (darkTheme) ObsidianSurface else SoftStoneSurface.copy(alpha = 0.55f)
    val textColor = if (darkTheme) ObsidianInk else CharcoalInk
    val hintColor = if (darkTheme) ObsidianMuted else MutedSlate
    val border = if (darkTheme) ObsidianBorder else HairlineBorder

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = label?.let { { Text(it, style = MaterialTheme.typography.labelMedium) } },
        placeholder = { Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = hintColor) },
        modifier = modifier.fillMaxWidth(),
        singleLine = singleLine,
        minLines = minLines,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = if (darkTheme) ObsidianCard else StudioWhite,
            unfocusedContainerColor = container,
            focusedBorderColor = ClayTerracotta,
            unfocusedBorderColor = border,
            focusedTextColor = textColor,
            unfocusedTextColor = textColor,
            cursorColor = ClayTerracotta
        )
    )
}

/**
 * Anthropic-Inspired Warm Organic Clay & Starburst Voice Orb drawn in native Compose Canvas.
 * Replaces neon cyberpunk glow with warm terracotta diffusion and a calm breathing radial spark.
 */
@Composable
fun GeminiLiveOrb(
    mode: OrbVisualMode,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 188.dp
) {
    val infinite = rememberInfiniteTransition(label = "warmOrganicOrb")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mode) {
                    OrbVisualMode.AI_SPEAKING -> 1050
                    OrbVisualMode.USER_SPEAKING -> 820
                    OrbVisualMode.CONNECTING -> 1300
                    OrbVisualMode.LISTENING -> 2300
                    else -> 3200
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbPulse"
    )
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (mode == OrbVisualMode.AI_SPEAKING || mode == OrbVisualMode.CONNECTING) 12000 else 28000,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbSpin"
    )

    val coreColor1 by animateColorAsState(
        targetValue = when (mode) {
            OrbVisualMode.AI_SPEAKING -> AuroraCyan
            OrbVisualMode.USER_SPEAKING -> AuroraRose
            OrbVisualMode.LISTENING -> AuroraIndigo
            OrbVisualMode.CONNECTING -> AuroraViolet
            OrbVisualMode.MUTED -> Color(0xFF57534E)
            OrbVisualMode.IDLE -> Color(0xFF44403C)
        },
        label = "orbColor1"
    )
    val coreColor2 by animateColorAsState(
        targetValue = when (mode) {
            OrbVisualMode.AI_SPEAKING -> AuroraIndigo
            OrbVisualMode.USER_SPEAKING -> Color(0xFFE9C46A)
            OrbVisualMode.LISTENING -> AuroraEmerald
            OrbVisualMode.CONNECTING -> AuroraIndigo
            OrbVisualMode.MUTED -> Color(0xFF383631)
            OrbVisualMode.IDLE -> AuroraCyan
        },
        label = "orbColor2"
    )

    Box(
        modifier = modifier.size(sizeDp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(sizeDp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension * 0.28f
            val expansion = when (mode) {
                OrbVisualMode.AI_SPEAKING -> 0.13f * pulse
                OrbVisualMode.USER_SPEAKING -> 0.15f * pulse
                OrbVisualMode.LISTENING -> 0.05f * pulse
                OrbVisualMode.CONNECTING -> 0.08f * pulse
                else -> 0.025f * pulse
            }
            val activeRadius = baseRadius * (1f + expansion)

            // Soft warm ambient diffusion halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        coreColor1.copy(alpha = if (mode == OrbVisualMode.IDLE || mode == OrbVisualMode.MUTED) 0.16f else 0.34f),
                        coreColor2.copy(alpha = 0.09f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * 0.49f
                ),
                radius = size.minDimension * 0.49f,
                center = center
            )

            // Calm concentric editorial hairline ring
            drawCircle(
                color = coreColor1.copy(alpha = if (mode == OrbVisualMode.AI_SPEAKING || mode == OrbVisualMode.USER_SPEAKING) 0.44f else 0.22f),
                radius = activeRadius * (1.28f + 0.11f * pulse),
                center = center,
                style = Stroke(width = 1.4.dp.toPx())
            )

            // Outer subtle resonance hairline
            drawCircle(
                color = coreColor2.copy(alpha = if (mode == OrbVisualMode.AI_SPEAKING || mode == OrbVisualMode.USER_SPEAKING) 0.24f else 0.10f),
                radius = activeRadius * (1.50f + 0.14f * (1f - pulse)),
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            // Warm matte-luminous sphere
            val focalCenter = Offset(
                center.x + cos(spin) * activeRadius * 0.20f,
                center.y + sin(spin) * activeRadius * 0.20f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFAF6F0).copy(alpha = 0.92f),
                        coreColor1,
                        coreColor2.copy(alpha = 0.9f),
                        ObsidianBg.copy(alpha = 0.72f)
                    ),
                    center = focalCenter,
                    radius = activeRadius * 1.18f
                ),
                radius = activeRadius,
                center = center
            )

            // Subtle Anthropic-inspired 10-ray organic editorial starburst inside core
            val rayCount = 10
            val innerStart = activeRadius * 0.16f
            val outerEnd = activeRadius * (0.56f + 0.06f * pulse)
            for (i in 0 until rayCount) {
                val angle = spin + (i * (2.0 * PI / rayCount)).toFloat()
                val start = Offset(
                    center.x + cos(angle) * innerStart,
                    center.y + sin(angle) * innerStart
                )
                val end = Offset(
                    center.x + cos(angle) * outerEnd,
                    center.y + sin(angle) * outerEnd
                )
                drawLine(
                    color = ObsidianBg.copy(alpha = 0.42f),
                    start = start,
                    end = end,
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
fun StudioIconBadge(
    icon: ImageVector,
    backgroundColor: Color,
    iconTint: Color,
    size: Dp = 44.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(size * 0.48f)
        )
    }
}
