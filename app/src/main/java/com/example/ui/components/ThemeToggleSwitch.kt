package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalReducedMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val ToggleTrackLight = Color(0xFFFFFFFF)
private val ToggleTrackDark = Color(0xFF232220)
private val ToggleInkLight = Color(0xFF1F1E1B)
private val ToggleBorderDark = Color(0xFF4A4640)
private val ToggleThumbLightFill = Color(0xFFFFFFFF)
private val ToggleThumbDarkFill = Color(0xFFF4F1EA)

/**
 * Minimalist animated Day/Night toggle matching the attached line-stroke sun/moon reference:
 * - Light mode: white pill with charcoal border, solid sun + 8 line rays on the left, hollow outlined knob on the right.
 * - Dark mode: charcoal pill, solid ivory knob on the left, crescent moon + 3 twinkle stars on the right.
 */
@Composable
fun ThemeToggleSwitch(
    isDark: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current

    val progress by animateFloatAsState(
        targetValue = if (isDark) 1f else 0f,
        animationSpec = if (reducedMotion) snap() else spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "theme_toggle_progress"
    )
    val trackColor by animateColorAsState(
        targetValue = if (isDark) ToggleTrackDark else ToggleTrackLight,
        animationSpec = if (reducedMotion) snap() else tween(260),
        label = "theme_toggle_track"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isDark) ToggleBorderDark else ToggleInkLight,
        animationSpec = if (reducedMotion) snap() else tween(260),
        label = "theme_toggle_border"
    )
    val thumbFill by animateColorAsState(
        targetValue = if (isDark) ToggleThumbDarkFill else ToggleThumbLightFill,
        animationSpec = if (reducedMotion) snap() else tween(220),
        label = "theme_toggle_thumb_fill"
    )

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Switch,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggle()
                }
            )
            .semantics {
                contentDescription = if (isDark) "Switch to light theme" else "Switch to dark theme"
                stateDescription = if (isDark) "Dark theme" else "Light theme"
            }
            .testTag("theme_toggle")
            .padding(horizontal = 2.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(width = 74.dp, height = 38.dp)) {
            val w = size.width
            val h = size.height
            val strokePx = 2.dp.toPx()
            val inset = strokePx / 2f
            val corner = h / 2f

            // Outer pill background
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(inset, inset),
                size = Size(w - strokePx, h - strokePx),
                cornerRadius = CornerRadius(corner, corner)
            )

            // Outer pill border (subtle rim in dark mode so the pill separates from obsidian background)
            drawRoundRect(
                color = borderColor,
                topLeft = Offset(inset, inset),
                size = Size(w - strokePx, h - strokePx),
                cornerRadius = CornerRadius(corner, corner),
                style = Stroke(width = if (isDark) 1.5.dp.toPx() else strokePx)
            )

            val pad = h * 0.14f
            val thumbRadius = (h - pad * 2f) / 2f
            val leftCenter = Offset(pad + thumbRadius, h / 2f)
            val rightCenter = Offset(w - pad - thumbRadius, h / 2f)

            // Sun icon on the left side (fades & rotates out as toggle slides to dark mode)
            val sunAlpha = (1f - progress * 1.55f).coerceIn(0f, 1f)
            if (sunAlpha > 0.01f) {
                val sunScale = 0.65f + 0.35f * (1f - progress)
                drawSunIcon(
                    center = leftCenter,
                    radius = thumbRadius * 0.80f * sunScale,
                    color = ToggleInkLight.copy(alpha = sunAlpha),
                    rotationDeg = -progress * 75f
                )
            }

            // Crescent moon + 3 twinkle stars on the right side (fades & rotates in for dark mode)
            val moonAlpha = ((progress - 0.25f) / 0.75f).coerceIn(0f, 1f)
            if (moonAlpha > 0.01f) {
                val moonScale = 0.65f + 0.35f * progress
                drawMoonAndStars(
                    center = rightCenter,
                    radius = thumbRadius * 0.78f * moonScale,
                    color = ToggleThumbDarkFill.copy(alpha = moonAlpha),
                    rotationDeg = (1f - progress) * -50f
                )
            }

            // Sliding circular thumb: right (light) -> left (dark), with subtle mid-flight squash/stretch
            val clampedProgress = progress.coerceIn(0f, 1f)
            val thumbCx = rightCenter.x + (leftCenter.x - rightCenter.x) * clampedProgress
            val thumbCy = h / 2f
            val stretch = sin(clampedProgress * PI.toFloat()) * thumbRadius * 0.14f

            if (stretch > 0.2f) {
                drawRoundRect(
                    color = thumbFill,
                    topLeft = Offset(thumbCx - thumbRadius - stretch, thumbCy - thumbRadius),
                    size = Size((thumbRadius + stretch) * 2f, thumbRadius * 2f),
                    cornerRadius = CornerRadius(thumbRadius, thumbRadius)
                )
            } else {
                drawCircle(
                    color = thumbFill,
                    radius = thumbRadius,
                    center = Offset(thumbCx, thumbCy)
                )
            }

            // Crisp outline on thumb in light mode, fading out smoothly to solid white thumb in dark mode
            val thumbStrokeAlpha = (1f - progress * 1.4f).coerceIn(0f, 1f)
            if (thumbStrokeAlpha > 0.01f) {
                if (stretch > 0.2f) {
                    drawRoundRect(
                        color = ToggleInkLight.copy(alpha = thumbStrokeAlpha),
                        topLeft = Offset(thumbCx - thumbRadius - stretch, thumbCy - thumbRadius),
                        size = Size((thumbRadius + stretch) * 2f, thumbRadius * 2f),
                        cornerRadius = CornerRadius(thumbRadius, thumbRadius),
                        style = Stroke(width = 1.9.dp.toPx())
                    )
                } else {
                    drawCircle(
                        color = ToggleInkLight.copy(alpha = thumbStrokeAlpha),
                        radius = thumbRadius,
                        center = Offset(thumbCx, thumbCy),
                        style = Stroke(width = 1.9.dp.toPx())
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawSunIcon(
    center: Offset,
    radius: Float,
    color: Color,
    rotationDeg: Float
) {
    rotate(degrees = rotationDeg, pivot = center) {
        val coreRadius = radius * 0.40f
        drawCircle(color = color, radius = coreRadius, center = center)

        val rayInner = radius * 0.62f
        val rayOuter = radius * 0.98f
        val rayStroke = (radius * 0.16f).coerceAtLeast(1.4.dp.toPx())

        for (i in 0 until 8) {
            val angle = i * (PI / 4.0)
            val cosA = cos(angle).toFloat()
            val sinA = sin(angle).toFloat()
            drawLine(
                color = color,
                start = Offset(center.x + cosA * rayInner, center.y + sinA * rayInner),
                end = Offset(center.x + cosA * rayOuter, center.y + sinA * rayOuter),
                strokeWidth = rayStroke,
                cap = StrokeCap.Butt
            )
        }
    }
}

private fun DrawScope.drawMoonAndStars(
    center: Offset,
    radius: Float,
    color: Color,
    rotationDeg: Float
) {
    rotate(degrees = rotationDeg, pivot = center) {
        val moonCenter = Offset(center.x - radius * 0.12f, center.y + radius * 0.04f)
        val outerR = radius * 0.78f
        val cutCenter = Offset(moonCenter.x + outerR * 0.46f, moonCenter.y - outerR * 0.28f)
        val cutR = outerR * 0.80f

        val outerPath = Path().apply {
            addOval(Rect(center = moonCenter, radius = outerR))
        }
        val innerPath = Path().apply {
            addOval(Rect(center = cutCenter, radius = cutR))
        }
        val crescent = Path.combine(PathOperation.Difference, outerPath, innerPath)
        drawPath(path = crescent, color = color)

        // 3 four-point twinkle stars tucked into the crescent pocket (matching reference)
        drawFourPointStar(
            center = Offset(center.x + radius * 0.46f, center.y - radius * 0.12f),
            armLength = radius * 0.26f,
            color = color
        )
        drawFourPointStar(
            center = Offset(center.x + radius * 0.14f, center.y - radius * 0.42f),
            armLength = radius * 0.18f,
            color = color
        )
        drawFourPointStar(
            center = Offset(center.x + radius * 0.66f, center.y - radius * 0.50f),
            armLength = radius * 0.15f,
            color = color
        )
    }
}

private fun DrawScope.drawFourPointStar(
    center: Offset,
    armLength: Float,
    color: Color
) {
    val waist = armLength * 0.26f
    val path = Path().apply {
        moveTo(center.x, center.y - armLength)
        quadraticTo(center.x + waist * 0.35f, center.y - waist * 0.35f, center.x + armLength, center.y)
        quadraticTo(center.x + waist * 0.35f, center.y + waist * 0.35f, center.x, center.y + armLength)
        quadraticTo(center.x - waist * 0.35f, center.y + waist * 0.35f, center.x - armLength, center.y)
        quadraticTo(center.x - waist * 0.35f, center.y - waist * 0.35f, center.x, center.y - armLength)
        close()
    }
    drawPath(path = path, color = color)
}
