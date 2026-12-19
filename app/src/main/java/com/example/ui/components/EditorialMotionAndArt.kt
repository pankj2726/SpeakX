package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Duration
import com.example.ui.theme.Ease
import com.example.ui.theme.InstrumentSerifFontFamily
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.prefersReducedMotion
import com.example.ui.theme.speakX
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Tactile spring press detent (0.96f -> 1f) honoring reduced motion.
 */
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.96f
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val reduced = prefersReducedMotion()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = if (reduced) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        },
        label = "editorialPressScale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Visible calm editorial fade + upward glide reveal honoring reduced motion.
 */
@Composable
fun EditorialReveal(
    modifier: Modifier = Modifier,
    delayMillis: Int = 0,
    offsetDp: Dp = 20.dp,
    durationMillis: Int = 360,
    content: @Composable () -> Unit
) {
    val reduced = prefersReducedMotion()
    var visible by remember { mutableStateOf(reduced) }

    LaunchedEffect(reduced, delayMillis) {
        if (reduced) {
            visible = true
            return@LaunchedEffect
        }
        visible = false
        if (delayMillis > 0) delay(delayMillis.toLong())
        visible = true
    }

    val offsetPx = with(LocalDensity.current) { offsetDp.roundToPx() }
    val enterAnim = if (reduced) {
        fadeIn(animationSpec = tween(durationMillis = 0))
    } else {
        fadeIn(
            animationSpec = tween(
                durationMillis = durationMillis,
                easing = FastOutSlowInEasing
            )
        ) + slideInVertically(
            animationSpec = tween(
                durationMillis = durationMillis,
                easing = FastOutSlowInEasing
            ),
            initialOffsetY = { offsetPx }
        )
    }

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = enterAnim
    ) {
        content()
    }
}

/**
 * Framed editorial illustration wrapper using SpeakXShape tokens.
 */
@Composable
fun EditorialHeroArtwork(
    @DrawableRes drawableRes: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    aspectRatio: Float = 16f / 9f,
    cornerRadius: Dp = 16.dp,
    borderColor: Color = Color.Unspecified,
    showBottomParchmentFade: Boolean = false
) {
    val c = MaterialTheme.speakX
    val resolvedBorder = if (borderColor.isSpecified) borderColor else c.hairline
    val shape = SpeakXShape.card

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio),
        shape = shape,
        color = c.inset,
        border = BorderStroke(1.dp, resolvedBorder)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (showBottomParchmentFade) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, c.card.copy(alpha = 0.88f))
                            )
                        )
                )
            }
        }
    }
}

/**
 * Unified calm archival empty-state card featuring minimal hand-drawn artwork.
 */
@Composable
fun EditorialEmptyStateCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    badge: String? = null,
    actionLabel: String? = null,
    actionIcon: ImageVector? = null,
    onAction: (() -> Unit)? = null,
    darkSurface: Boolean? = null,
    testTagName: String? = null
) {
    val c = MaterialTheme.speakX
    val container = c.card
    val border = c.hairline
    val titleColor = c.ink
    val bodyColor = c.inkMuted

    StudioCard(
        modifier = modifier,
        containerColor = container,
        borderColor = border,
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BookLeafArt(
                modifier = Modifier
                    .widthIn(max = 120.dp)
                    .size(96.dp)
            )

            if (!badge.isNullOrBlank()) {
                StudioBadge(
                    text = badge,
                    backgroundColor = c.accentSoft,
                    contentColor = c.accentInk
                )
            }

            Text(
                text = title,
                fontFamily = InstrumentSerifFontFamily,
                fontWeight = FontWeight.Normal,
                style = MaterialTheme.typography.headlineSmall,
                color = titleColor,
                textAlign = TextAlign.Center
            )

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = bodyColor,
                textAlign = TextAlign.Center
            )

            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Spacer(Modifier.height(4.dp))
                StudioButton(
                    text = actionLabel,
                    onClick = onAction,
                    icon = actionIcon,
                    containerColor = c.accentFill,
                    contentColor = c.onAccent,
                    testTagName = testTagName
                )
            }
        }
    }
}

/**
 * Calm warm-parchment / night-studio breathing skeleton placeholder for AI loading states.
 */
@Composable
fun WarmParchmentShimmer(
    modifier: Modifier = Modifier,
    lineFractions: List<Float> = listOf(0.55f, 0.96f, 0.84f),
    lineHeight: Dp = 12.dp,
    darkSurface: Boolean? = null
) {
    val c = MaterialTheme.speakX
    val reduceMotion = prefersReducedMotion()
    val infinite = rememberInfiniteTransition(label = "parchmentShimmer")
    val alpha by if (reduceMotion) {
        remember { mutableFloatStateOf(0.66f) } as State<Float>
    } else {
        infinite.animateFloat(
            initialValue = 0.42f,
            targetValue = 0.92f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "shimmerAlpha"
        )
    }
    val baseColor = c.inset

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        lineFractions.forEach { frac ->
            Box(
                modifier = Modifier
                    .fillMaxWidth(frac.coerceIn(0.2f, 1f))
                    .height(lineHeight)
                    .clip(SpeakXShape.badge)
                    .background(baseColor.copy(alpha = alpha))
            )
        }
    }
}

/**
 * Live 4-bar organic acoustic waveform drawn on Canvas during Gemini HD audio playback.
 */
@Composable
fun AnimatedAudioWaveBars(
    barColor: Color,
    modifier: Modifier = Modifier,
    widthDp: Dp = 16.dp,
    heightDp: Dp = 15.dp,
    active: Boolean = true
) {
    val reduced = prefersReducedMotion()
    val infinite = rememberInfiniteTransition(label = "audioWaveBars")
    val phase by if (reduced || !active) {
        remember { mutableFloatStateOf(0.8f) } as State<Float>
    } else {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 780, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wavePhase"
        )
    }

    Canvas(modifier = modifier.size(width = widthDp, height = heightDp)) {
        val barCount = 4
        val gap = size.width * 0.12f
        val barW = (size.width - gap * (barCount - 1)) / barCount
        val phases = floatArrayOf(0f, 1.35f, 2.55f, 3.85f)

        for (i in 0 until barCount) {
            val wave = ((sin(phase + phases[i]) + 1f) * 0.5f)
            val barH = (size.height * (0.30f + 0.68f * wave)).coerceAtLeast(3.dp.toPx())
            val x = i * (barW + gap)
            val topY = (size.height - barH) / 2f
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, topY),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

/**
 * Six bespoke animated geometric ink-and-pastel emblems for SpeakX's 6 Chapters.
 */
@Composable
fun AnimatedChapterEmblem(
    chapterNumber: Int,
    active: Boolean,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 46.dp
) {
    val c = MaterialTheme.speakX
    val reduced = prefersReducedMotion()
    val infinite = rememberInfiniteTransition(label = "chapterEmblem_$chapterNumber")
    val breath by if (reduced) {
        remember { mutableFloatStateOf(0.5f) } as State<Float>
    } else {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (active) 1900 else 3600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "emblemBreath"
        )
    }
    val phase by if (reduced) {
        remember { mutableFloatStateOf(0f) } as State<Float>
    } else {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (active) 7200 else 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "emblemPhase"
        )
    }

    val containerBg = if (active) c.accentSoft else c.inset
    val borderCol = if (active) c.accentInk.copy(alpha = 0.42f) else c.hairline

    Surface(
        modifier = modifier.size(sizeDp),
        shape = SpeakXShape.card,
        color = containerBg,
        border = BorderStroke(1.dp, borderCol)
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(7.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = size.minDimension / 2f
            val ink = c.ink
            val clay = c.accentInk
            val sage = c.emeraldInk
            val ochre = c.goldInk
            val thinStroke = 1.4.dp.toPx()

            when (((chapterNumber - 1) % 6) + 1) {
                1 -> {
                    drawLine(
                        color = ink.copy(alpha = 0.45f),
                        start = Offset(0f, cy + r * 0.42f),
                        end = Offset(size.width, cy + r * 0.42f),
                        strokeWidth = thinStroke,
                        cap = StrokeCap.Round
                    )
                    drawArc(
                        color = ink.copy(alpha = 0.65f),
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(cx - r * 0.78f, cy - r * 0.36f),
                        size = Size(r * 1.56f, r * 1.56f),
                        style = Stroke(width = thinStroke, cap = StrokeCap.Round)
                    )
                    drawCircle(
                        color = clay,
                        radius = r * (0.28f + 0.08f * breath),
                        center = Offset(cx, cy + r * 0.14f - r * 0.12f * breath)
                    )
                }

                2 -> {
                    drawRoundRect(
                        color = ink.copy(alpha = 0.65f),
                        topLeft = Offset(cx - r * 0.76f, cy - r * 0.76f),
                        size = Size(r * 1.52f, r * 1.52f),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        style = Stroke(width = thinStroke)
                    )
                    val angle = (-0.55f + 0.42f * breath)
                    val dx = cos(angle) * r * 0.56f
                    val dy = sin(angle) * r * 0.56f
                    drawLine(
                        color = clay,
                        start = Offset(cx - dx * 0.45f, cy - dy * 0.45f),
                        end = Offset(cx + dx, cy + dy),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(color = ink, radius = 2.2.dp.toPx(), center = Offset(cx, cy))
                }

                3 -> {
                    drawLine(
                        color = ink.copy(alpha = 0.42f),
                        start = Offset(r * 0.08f, cy),
                        end = Offset(size.width - r * 0.08f, cy),
                        strokeWidth = thinStroke,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = ink.copy(alpha = 0.55f),
                        radius = r * 0.64f,
                        center = Offset(cx, cy),
                        style = Stroke(width = thinStroke)
                    )
                    val orbX = cx + cos(phase) * r * 0.64f
                    val orbY = cy + sin(phase) * r * 0.64f
                    drawCircle(color = clay, radius = 3.2.dp.toPx(), center = Offset(orbX, orbY))
                    drawCircle(color = sage, radius = 2.2.dp.toPx(), center = Offset(cx, cy))
                }

                4 -> {
                    val path1 = Path()
                    val path2 = Path()
                    val steps = 16
                    for (i in 0..steps) {
                        val t = i.toFloat() / steps
                        val x = t * size.width
                        val y1 = cy - r * 0.22f + sin(t * PI.toFloat() * 2f + phase) * r * 0.28f
                        val y2 = cy + r * 0.22f + sin(t * PI.toFloat() * 2f + phase + 1.4f) * r * 0.24f
                        if (i == 0) {
                            path1.moveTo(x, y1)
                            path2.moveTo(x, y2)
                        } else {
                            path1.lineTo(x, y1)
                            path2.lineTo(x, y2)
                        }
                    }
                    drawPath(path1, color = clay, style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(path2, color = ink.copy(alpha = 0.72f), style = Stroke(width = thinStroke, cap = StrokeCap.Round))
                }

                5 -> {
                    val shift = r * (0.26f + 0.06f * breath)
                    drawCircle(
                        color = clay,
                        radius = r * 0.56f,
                        center = Offset(cx - shift, cy),
                        style = Stroke(width = 1.7.dp.toPx())
                    )
                    drawCircle(
                        color = sage,
                        radius = r * 0.56f,
                        center = Offset(cx + shift, cy),
                        style = Stroke(width = 1.7.dp.toPx())
                    )
                    drawCircle(color = ink, radius = 2.dp.toPx(), center = Offset(cx, cy))
                }

                else -> {
                    val rays = 12
                    val inner = r * 0.24f
                    val outer = r * (0.82f + 0.08f * breath)
                    for (i in 0 until rays) {
                        val a = (i * (2.0 * PI / rays) + phase * 0.15).toFloat()
                        val end = if (i % 2 == 0) outer else outer * 0.72f
                        drawLine(
                            color = if (i % 3 == 0) ochre else clay,
                            start = Offset(cx + cos(a) * inner, cy + sin(a) * inner),
                            end = Offset(cx + cos(a) * end, cy + sin(a) * end),
                            strokeWidth = 1.6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    drawCircle(color = ink, radius = r * 0.16f, center = Offset(cx, cy))
                }
            }
        }
    }
}

/**
 * Refined editorial completion flourish.
 */
@Composable
fun EditorialCelebrationBurst(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 82.dp
) {
    val c = MaterialTheme.speakX
    val reduced = prefersReducedMotion()
    var triggered by remember { mutableStateOf(reduced) }
    LaunchedEffect(Unit) { triggered = true }

    val progress by animateFloatAsState(
        targetValue = if (triggered) 1f else 0f,
        animationSpec = if (reduced) snap() else spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
        label = "celebrationBloom"
    )

    val infinite = rememberInfiniteTransition(label = "celebrationGlow")
    val gentleSpin by if (reduced) {
        remember { mutableFloatStateOf(0f) } as State<Float>
    } else {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 24000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "celebrationSpin"
        )
    }

    Box(
        modifier = modifier.size(sizeDp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension * 0.46f
            val rays = 12
            val spinRad = (gentleSpin * PI / 180.0).toFloat()

            drawCircle(
                color = c.emeraldSoft,
                radius = maxR * 0.78f * progress,
                center = center
            )
            drawCircle(
                color = c.accentFill.copy(alpha = 0.28f * progress),
                radius = maxR * 0.94f * progress,
                center = center,
                style = Stroke(width = 1.3.dp.toPx())
            )

            for (i in 0 until rays) {
                val angle = spinRad + (i * (2.0 * PI / rays)).toFloat()
                val startR = maxR * 0.44f * progress
                val endR = maxR * (if (i % 2 == 0) 0.96f else 0.76f) * progress
                drawLine(
                    color = if (i % 2 == 0) c.accentInk else c.emeraldInk,
                    start = Offset(center.x + cos(angle) * startR, center.y + sin(angle) * startR),
                    end = Offset(center.x + cos(angle) * endR, center.y + sin(angle) * endR),
                    strokeWidth = 2.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            drawCircle(
                color = c.emeraldFill,
                radius = maxR * 0.42f * progress,
                center = center
            )

            if (progress > 0.35f) {
                val checkP = ((progress - 0.35f) / 0.65f).coerceIn(0f, 1f)
                val checkPath = Path().apply {
                    moveTo(center.x - maxR * 0.16f, center.y + maxR * 0.01f)
                    lineTo(center.x - maxR * 0.03f, center.y + maxR * 0.14f)
                    lineTo(center.x + maxR * 0.19f, center.y - maxR * 0.12f)
                }
                drawPath(
                    path = checkPath,
                    color = c.onEmerald.copy(alpha = checkP),
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}

/**
 * Animated concentric acoustic ring avatar for Gemini Live voice cards.
 */
@Composable
fun VoiceAcousticAvatar(
    initial: String,
    isActive: Boolean,
    accentColor: Color = Color.Unspecified,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 44.dp
) {
    val c = MaterialTheme.speakX
    val resolvedAccent = if (accentColor.isSpecified) accentColor else c.accentFill
    val reduced = prefersReducedMotion()
    val infinite = rememberInfiniteTransition(label = "voiceAvatarRing")
    val pulse by if (reduced) {
        remember { mutableFloatStateOf(0.5f) } as State<Float>
    } else {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "voiceRingPulse"
        )
    }

    Box(
        modifier = modifier.size(sizeDp),
        contentAlignment = Alignment.Center
    ) {
        if (isActive) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension * (0.42f + 0.07f * pulse)
                drawCircle(
                    color = resolvedAccent.copy(alpha = 0.35f + 0.25f * pulse),
                    radius = r,
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }
        }
        Surface(
            modifier = Modifier.size(sizeDp * 0.78f),
            shape = CircleShape,
            color = if (isActive) resolvedAccent else c.inset,
            border = BorderStroke(1.dp, if (isActive) resolvedAccent else c.hairline)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = initial.take(1).uppercase(),
                    fontFamily = InstrumentSerifFontFamily,
                    fontWeight = FontWeight.Normal,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isActive) c.onAccent else c.ink
                )
            }
        }
    }
}
