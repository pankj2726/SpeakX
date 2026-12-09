package com.example.ui.components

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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.TenseAspect
import com.example.model.TenseTimeFrame
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.ClayDeep
import com.example.ui.theme.ClaySoft
import com.example.ui.theme.ClayTerracotta
import com.example.ui.theme.EmeraldMastery
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SoftStoneSurface
import com.example.ui.theme.StudioWhite
import com.example.ui.theme.WarmAmber
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Crisp Anthropic-inspired minimalist 10-ray terracotta spark emblem drawn in native Canvas.
 * Set [animate] = true during AI streaming/inference for a calm, living breathing rotation.
 */
@Composable
fun AnthropicSparkMark(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 26.dp,
    tint: Color = ClayTerracotta,
    animate: Boolean = false
) {
    val spinRad = if (animate) {
        val infinite = rememberInfiniteTransition(label = "sparkSpin")
        val deg by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "sparkDeg"
        )
        (deg * PI / 180.0).toFloat()
    } else 0f

    Canvas(modifier = modifier.size(sizeDp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val innerR = size.minDimension * 0.14f
        val outerR = size.minDimension * 0.44f
        val strokeW = (size.minDimension * 0.085f).coerceAtLeast(1.8.dp.toPx())
        val rays = 10
        for (i in 0 until rays) {
            val angle = (i * (2.0 * PI / rays) - PI / 2.0).toFloat() + spinRad
            val endR = if (i % 2 == 0) outerR else outerR * 0.78f
            drawLine(
                color = tint,
                start = Offset(center.x + cos(angle) * innerR, center.y + sin(angle) * innerR),
                end = Offset(center.x + cos(angle) * endR, center.y + sin(angle) * endR),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Compact 48dp-safe Gemini HD audio pill button styled in warm clay/stone tones.
 */
@Composable
fun AudioPlayPill(
    label: String,
    isLoading: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = ClaySoft,
    contentColor: Color = ClayTerracotta,
    testTagName: String? = null
) {
    val shape = SpeakXShape.chip
    Surface(
        modifier = modifier
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .minimumInteractiveComponentSize()
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = if (isPlaying) contentColor else containerColor,
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            when {
                isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        color = if (isPlaying) StudioWhite else contentColor,
                        strokeWidth = 2.dp
                    )
                }
                isPlaying -> {
                    AnimatedAudioWaveBars(
                        barColor = StudioWhite,
                        widthDp = 16.dp,
                        heightDp = 15.dp
                    )
                }
                else -> {
                    Icon(
                        imageVector = Icons.Default.VolumeUp,
                        contentDescription = "Play Gemini HD audio",
                        tint = contentColor,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            if (label.isNotBlank()) {
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isLoading) "Loading" else if (isPlaying) "Stop" else label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isPlaying) StudioWhite else contentColor
                )
            }
        }
    }
}

/**
 * 48dp-safe bookmark button to save or unsave vocabulary items to the Firestore Wordbook.
 */
@Composable
fun BookmarkIconButton(
    saved: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTagName: String? = null
) {
    Surface(
        modifier = modifier
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .minimumInteractiveComponentSize()
            .size(38.dp)
            .clip(SpeakXShape.chip)
            .clickable(onClick = onClick),
        shape = SpeakXShape.chip,
        color = if (saved) AmberSoft else SoftStoneSurface,
        border = BorderStroke(1.dp, if (saved) WarmAmber.copy(alpha = 0.4f) else HairlineBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                contentDescription = if (saved) "Saved in Wordbook" else "Save to Wordbook",
                tint = if (saved) WarmAmber else MutedSlate,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Architectural circular Confidence Index ring displayed in the editorial Learn header.
 */
@Composable
fun ConfidenceRingBadge(
    percent: Int,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 66.dp,
    ringColor: Color = ClayTerracotta,
    trackColor: Color = HairlineBorder,
    textColor: Color = CharcoalInk
) {
    // Hold the animation as a State and read it *inside* the Canvas draw scope. Reading it via
    // `by` here would put a frame-rate read in the Composition phase, invalidating this whole
    // composable (and its two Text children) on every animation frame. Inside `drawArc` the read
    // happens in Draw and costs one arc redraw per frame.
    val animatedSweep = animateFloatAsState(
        targetValue = (percent.coerceIn(0, 100) / 100f) * 360f,
        animationSpec = spring(stiffness = 220f),
        label = "confidenceRing"
    )
    // "CONF" inside the ring was an unlabelled abbreviation, and the ring itself had no
    // contentDescription at all — so TalkBack announced "62%, C O N F" and a user had no idea
    // what was being measured. The visible abbreviation is gone (the ring is always accompanied
    // by context on screen) and the whole thing is now one spoken phrase.
    Box(
        modifier = modifier
            .size(sizeDp)
            .semantics {
                contentDescription = "Confidence $percent percent"
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(sizeDp)) {
            val strokePx = 4.5.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = animatedSweep.value,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = textColor
            )
            // No caption under the number: at 66dp the only label that fits is ~9sp, which is
            // unreadable on a coloured fill. The number and the ring carry it visually; the full
            // phrase is available to assistive tech via the semantics above.
        }
    }
}

/**
 * Interactive visual timeline drawn in native Compose Canvas showing Past -> Now -> Future
 * styled in calm terracotta, botanical sage, and charcoal hairlines.
 */
@Composable
fun TenseTimelineVisual(
    timeFrame: TenseTimeFrame,
    aspect: TenseAspect,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            val midY = size.height * 0.52f
            val padX = 24.dp.toPx()
            val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
            val pastX = padX + usableW * 0.22f
            val nowX = padX + usableW * 0.50f
            val futureX = padX + usableW * 0.78f

            drawLine(
                color = HairlineBorder,
                start = Offset(padX, midY),
                end = Offset(size.width - padX, midY),
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round
            )

            drawLine(
                color = CharcoalInk.copy(alpha = 0.35f),
                start = Offset(nowX, midY - 11.dp.toPx()),
                end = Offset(nowX, midY + 11.dp.toPx()),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )

            val anchorX = when (timeFrame) {
                TenseTimeFrame.PAST -> pastX
                TenseTimeFrame.PRESENT -> nowX
                TenseTimeFrame.FUTURE -> futureX
            }

            when (aspect) {
                TenseAspect.SIMPLE -> {
                    if (timeFrame == TenseTimeFrame.PRESENT) {
                        listOf(0.32f, 0.44f, 0.56f, 0.68f).forEach { frac ->
                            drawCircle(
                                color = ClayTerracotta,
                                radius = 5.dp.toPx(),
                                center = Offset(padX + usableW * frac, midY)
                            )
                        }
                    } else {
                        drawCircle(
                            color = ClayTerracotta,
                            radius = 7.5.dp.toPx(),
                            center = Offset(anchorX, midY)
                        )
                        drawCircle(
                            color = StudioWhite,
                            radius = 2.8.dp.toPx(),
                            center = Offset(anchorX, midY)
                        )
                    }
                }
                TenseAspect.CONTINUOUS -> {
                    val startX = (anchorX - usableW * 0.13f).coerceAtLeast(padX)
                    val endX = (anchorX + usableW * 0.13f).coerceAtMost(size.width - padX)
                    drawLine(
                        color = EmeraldMastery,
                        start = Offset(startX, midY),
                        end = Offset(endX, midY),
                        strokeWidth = 7.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = StudioWhite,
                        radius = 2.8.dp.toPx(),
                        center = Offset(anchorX, midY)
                    )
                }
                TenseAspect.PERFECT -> {
                    val bridgeStart = (anchorX - usableW * 0.22f).coerceAtLeast(padX)
                    drawLine(
                        color = WarmAmber,
                        start = Offset(bridgeStart, midY),
                        end = Offset(anchorX, midY),
                        strokeWidth = 4.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = WarmAmber,
                        radius = 6.5.dp.toPx(),
                        center = Offset(bridgeStart, midY)
                    )
                    drawCircle(
                        color = ClayDeep,
                        radius = 5.5.dp.toPx(),
                        center = Offset(anchorX, midY)
                    )
                }
                TenseAspect.PERFECT_CONTINUOUS -> {
                    val spanStart = (anchorX - usableW * 0.25f).coerceAtLeast(padX)
                    drawLine(
                        color = ClayTerracotta.copy(alpha = 0.24f),
                        start = Offset(spanStart, midY),
                        end = Offset(anchorX, midY),
                        strokeWidth = 11.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = ClayTerracotta,
                        start = Offset(spanStart, midY),
                        end = Offset(anchorX, midY),
                        strokeWidth = 3.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = EmeraldMastery,
                        radius = 6.dp.toPx(),
                        center = Offset(anchorX, midY)
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "Past",
                style = MaterialTheme.typography.labelSmall,
                color = if (timeFrame == TenseTimeFrame.PAST) ClayTerracotta else MutedSlate
            )
            Text(
                "Now",
                style = MaterialTheme.typography.labelSmall,
                color = if (timeFrame == TenseTimeFrame.PRESENT) ClayTerracotta else MutedSlate
            )
            Text(
                "Future",
                style = MaterialTheme.typography.labelSmall,
                color = if (timeFrame == TenseTimeFrame.FUTURE) ClayTerracotta else MutedSlate
            )
        }
    }
}
