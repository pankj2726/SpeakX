package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.TenseAspect
import com.example.model.TenseTimeFrame
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.prefersReducedMotion
import com.example.ui.theme.speakX
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Original SpeakX acoustic wave-ring emblem drawn natively in Compose Canvas.
 */
@Composable
fun SpeakXAcousticMark(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 26.dp,
    tint: Color = Color.Unspecified,
    animate: Boolean = false
) {
    val c = MaterialTheme.speakX
    val resolvedTint = if (tint.isSpecified) tint else c.accentInk
    val reduced = prefersReducedMotion()

    val pulsePhase = if (animate && !reduced) {
        val infinite = rememberInfiniteTransition(label = "speakxAcousticSpin")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "speakxAcousticPhase"
        ).value
    } else 0f

    Canvas(modifier = modifier.size(sizeDp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxR = size.minDimension * 0.44f
        val strokeW = (size.minDimension * 0.095f).coerceAtLeast(1.6.dp.toPx())
        val innerWave = ((sin(pulsePhase) + 1f) * 0.5f)
        val outerWave = ((cos(pulsePhase) + 1f) * 0.5f)

        // Core resonant voice anchor
        drawCircle(
            color = resolvedTint,
            radius = maxR * 0.24f,
            center = center
        )

        // Left & right symmetric acoustic wave arcs
        val innerArcR = maxR * (0.56f + if (animate && !reduced) 0.08f * innerWave else 0f)
        val outerArcR = maxR * (0.88f + if (animate && !reduced) 0.09f * outerWave else 0f)

        listOf(-46f to 92f, 134f to 92f).forEach { (startDeg, sweepDeg) ->
            drawArc(
                color = resolvedTint.copy(alpha = 0.88f),
                startAngle = startDeg,
                sweepAngle = sweepDeg,
                useCenter = false,
                topLeft = Offset(center.x - innerArcR, center.y - innerArcR),
                size = Size(innerArcR * 2f, innerArcR * 2f),
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
            drawArc(
                color = resolvedTint.copy(alpha = 0.48f),
                startAngle = startDeg + 8f,
                sweepAngle = sweepDeg - 16f,
                useCenter = false,
                topLeft = Offset(center.x - outerArcR, center.y - outerArcR),
                size = Size(outerArcR * 2f, outerArcR * 2f),
                style = Stroke(width = strokeW * 0.9f, cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Compact 48dp-safe Gemini HD audio pill button styled with dual-theme semantic tokens.
 */
@Composable
fun AudioPlayPill(
    label: String,
    isLoading: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    testTagName: String? = null
) {
    val c = MaterialTheme.speakX
    val resolvedBg = if (containerColor.isSpecified) containerColor else c.accentSoft
    val resolvedFg = if (contentColor.isSpecified) contentColor else c.accentInk
    val shape = SpeakXShape.pill

    Surface(
        modifier = modifier
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .minimumInteractiveComponentSize()
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = if (isPlaying) c.accentFill else resolvedBg,
        border = BorderStroke(1.dp, resolvedFg.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            when {
                isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        color = if (isPlaying) c.onAccent else resolvedFg,
                        strokeWidth = 2.dp
                    )
                }
                isPlaying -> {
                    AnimatedAudioWaveBars(
                        barColor = c.onAccent,
                        widthDp = 16.dp,
                        heightDp = 15.dp
                    )
                }
                else -> {
                    Icon(
                        imageVector = SpeakXIcons.VolumeUp,
                        contentDescription = "Play Gemini HD audio",
                        tint = resolvedFg,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            if (label.isNotBlank()) {
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isLoading) "Loading" else if (isPlaying) "Stop" else label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isPlaying) c.onAccent else resolvedFg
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
    val c = MaterialTheme.speakX
    Surface(
        modifier = modifier
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .minimumInteractiveComponentSize()
            .size(38.dp)
            .clip(SpeakXShape.chip)
            .clickable(onClick = onClick),
        shape = SpeakXShape.chip,
        color = if (saved) c.goldSoft else c.inset,
        border = BorderStroke(1.dp, if (saved) c.goldInk.copy(alpha = 0.4f) else c.hairline)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                contentDescription = if (saved) "Saved in Wordbook" else "Save to Wordbook",
                tint = if (saved) c.goldInk else c.inkMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Architectural circular Confidence Index / Daily Goal ring.
 */
@Composable
fun ConfidenceRingBadge(
    percent: Int,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 66.dp,
    ringColor: Color = Color.Unspecified,
    trackColor: Color = Color.Unspecified,
    textColor: Color = Color.Unspecified
) {
    val c = MaterialTheme.speakX
    val resolvedRing = if (ringColor.isSpecified) ringColor else c.accentFill
    val resolvedTrack = if (trackColor.isSpecified) trackColor else c.hairline
    val resolvedText = if (textColor.isSpecified) textColor else c.ink

    val reduced = prefersReducedMotion()
    var ringMounted by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { ringMounted = true }
    val targetSweep = if (reduced || ringMounted) (percent.coerceIn(0, 100) / 100f) * 360f else 0f
    val animatedSweep = animateFloatAsState(
        targetValue = targetSweep,
        animationSpec = if (reduced) snap() else spring(stiffness = 220f),
        label = "confidenceRing"
    )
    Box(
        modifier = modifier
            .size(sizeDp)
            .semantics {
                contentDescription = "Confidence $percent percent"
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(sizeDp)) {
            val strokePx = 5.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            drawArc(
                color = resolvedTrack,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = resolvedRing,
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
                color = resolvedText
            )
        }
    }
}

/**
 * Interactive visual timeline drawn in native Compose Canvas showing Past -> Now -> Future.
 */
@Composable
fun TenseTimelineVisual(
    timeFrame: TenseTimeFrame,
    aspect: TenseAspect,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.speakX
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
                color = c.hairline,
                start = Offset(padX, midY),
                end = Offset(size.width - padX, midY),
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round
            )

            drawLine(
                color = c.ink.copy(alpha = 0.35f),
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
                                color = c.accentFill,
                                radius = 5.dp.toPx(),
                                center = Offset(padX + usableW * frac, midY)
                            )
                        }
                    } else {
                        drawCircle(
                            color = c.accentFill,
                            radius = 7.5.dp.toPx(),
                            center = Offset(anchorX, midY)
                        )
                        drawCircle(
                            color = c.card,
                            radius = 2.8.dp.toPx(),
                            center = Offset(anchorX, midY)
                        )
                    }
                }
                TenseAspect.CONTINUOUS -> {
                    val startX = (anchorX - usableW * 0.13f).coerceAtLeast(padX)
                    val endX = (anchorX + usableW * 0.13f).coerceAtMost(size.width - padX)
                    drawLine(
                        color = c.emeraldFill,
                        start = Offset(startX, midY),
                        end = Offset(endX, midY),
                        strokeWidth = 7.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = c.card,
                        radius = 2.8.dp.toPx(),
                        center = Offset(anchorX, midY)
                    )
                }
                TenseAspect.PERFECT -> {
                    val bridgeStart = (anchorX - usableW * 0.22f).coerceAtLeast(padX)
                    drawLine(
                        color = c.goldFill,
                        start = Offset(bridgeStart, midY),
                        end = Offset(anchorX, midY),
                        strokeWidth = 4.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = c.goldFill,
                        radius = 6.5.dp.toPx(),
                        center = Offset(bridgeStart, midY)
                    )
                    drawCircle(
                        color = c.accentInk,
                        radius = 5.5.dp.toPx(),
                        center = Offset(anchorX, midY)
                    )
                }
                TenseAspect.PERFECT_CONTINUOUS -> {
                    val spanStart = (anchorX - usableW * 0.25f).coerceAtLeast(padX)
                    drawLine(
                        color = c.accentFill.copy(alpha = 0.28f),
                        start = Offset(spanStart, midY),
                        end = Offset(anchorX, midY),
                        strokeWidth = 11.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = c.accentFill,
                        start = Offset(spanStart, midY),
                        end = Offset(anchorX, midY),
                        strokeWidth = 3.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = c.emeraldFill,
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
                color = if (timeFrame == TenseTimeFrame.PAST) c.accentInk else c.inkMuted
            )
            Text(
                "Now",
                style = MaterialTheme.typography.labelSmall,
                color = if (timeFrame == TenseTimeFrame.PRESENT) c.accentInk else c.inkMuted
            )
            Text(
                "Future",
                style = MaterialTheme.typography.labelSmall,
                color = if (timeFrame == TenseTimeFrame.FUTURE) c.accentInk else c.inkMuted
            )
        }
    }
}
