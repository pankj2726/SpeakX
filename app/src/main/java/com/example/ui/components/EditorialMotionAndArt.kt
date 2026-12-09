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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.prefersReducedMotion
import com.example.ui.theme.AlabasterCanvas
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.ClaySoft
import com.example.ui.theme.ClayTerracotta
import com.example.ui.theme.EmeraldMastery
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.Duration
import com.example.ui.theme.Ease
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianInk
import com.example.ui.theme.ObsidianMuted
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SoftStoneSurface
import com.example.ui.theme.StudioWhite
import com.example.ui.theme.WarmAmber
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Subtle letterpress tactile press detent using critically-damped spring physics.
 */
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.985f
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    // Press feedback must stay immediate (~90ms). A spring here reads as lag on a tap, because
    // the detent is still travelling when the finger has already lifted.
    //
    // Reduced motion: the press still responds, it just snaps instead of easing. Suppressing the
    // feedback entirely would remove the only acknowledgement a press gets on a device where
    // haptics are off.
    val reduced = prefersReducedMotion()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = if (reduced) {
            snap()
        } else {
            tween(durationMillis = Duration.PRESS, easing = Ease.standard)
        },
        label = "editorialPressScale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Calm staggered editorial reveal that lifts content gently into place on first appearance.
 */
@Composable
fun EditorialReveal(
    modifier: Modifier = Modifier,
    delayMillis: Int = 0,
    offsetDp: Dp = 10.dp,
    content: @Composable () -> Unit
) {
    // Reduced motion must short-circuit to "already visible". Previously this component ran a
    // 260ms fade plus a spring slide regardless of the accessibility setting, which is a genuine
    // vestibular-trigger bug, not a style preference.
    val reduced = prefersReducedMotion()
    var visible by remember { mutableStateOf(reduced) }
    val offsetPx = with(LocalDensity.current) { offsetDp.roundToPx() }

    LaunchedEffect(reduced) {
        if (reduced) {
            visible = true
            return@LaunchedEffect
        }
        if (delayMillis > 0) delay(delayMillis.toLong())
        visible = true
    }

    // The vertical slide is gone. "Fade and slide up on each section" is named in Anthropic's
    // published guidance as the generic default that makes an interface read as machine-made.
    // A short opacity-only entrance keeps the transition without the tell, and fades are not a
    // vestibular trigger the way translation is.
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(
            animationSpec = tween(
                durationMillis = if (reduced) 0 else Duration.STANDARD,
                easing = Ease.standard
            )
        )
    ) {
        content()
    }
}

/**
 * Framed Anthropic Warm Editorial Ink & Risograph raster illustration.
 */
@Composable
fun EditorialHeroArtwork(
    @DrawableRes drawableRes: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    aspectRatio: Float = 16f / 9f,
    cornerRadius: Dp = 16.dp,
    borderColor: Color = HairlineBorder,
    showBottomParchmentFade: Boolean = false
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio),
        shape = shape,
        color = AlabasterCanvas,
        border = BorderStroke(1.dp, borderColor)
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
                                colors = listOf(Color.Transparent, StudioWhite.copy(alpha = 0.88f))
                            )
                        )
                )
            }
        }
    }
}

/**
 * Unified calm archival empty-state card featuring the 4:3 Editorial Index Cards illustration.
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
    darkSurface: Boolean = false,
    testTagName: String? = null
) {
    val container = if (darkSurface) ObsidianCard else StudioWhite
    val border = if (darkSurface) ObsidianBorder else HairlineBorder
    val titleColor = if (darkSurface) ObsidianInk else CharcoalInk
    val bodyColor = if (darkSurface) ObsidianMuted else MutedSlate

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
            EditorialHeroArtwork(
                drawableRes = R.drawable.img_review_art,
                contentDescription = null,
                aspectRatio = 4f / 3f,
                cornerRadius = 14.dp,
                borderColor = border,
                modifier = Modifier.widthIn(max = 260.dp)
            )

            if (!badge.isNullOrBlank()) {
                StudioBadge(
                    text = badge,
                    backgroundColor = if (darkSurface) ClayTerracotta.copy(alpha = 0.2f) else ClaySoft,
                    contentColor = ClayTerracotta
                )
            }

            Text(
                text = title,
                fontFamily = FrauncesFontFamily,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.titleLarge,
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
                    containerColor = ClayTerracotta,
                    contentColor = StudioWhite,
                    testTagName = testTagName
                )
            }
        }
    }
}

/**
 * Calm warm-parchment breathing skeleton placeholder for AI loading states.
 */
@Composable
fun WarmParchmentShimmer(
    modifier: Modifier = Modifier,
    lineFractions: List<Float> = listOf(0.55f, 0.96f, 0.84f),
    lineHeight: Dp = 12.dp,
    darkSurface: Boolean = false
) {
    // Loading skeletons pulse forever; honour the OS "Remove animations" preference by
    // holding a static mid-tone so the placeholder still reads as a placeholder.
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
    val baseColor = if (darkSurface) ObsidianSurface else SoftStoneSurface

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
 * Live 4-bar organic terracotta acoustic waveform drawn on Canvas during Gemini HD audio playback.
 */
@Composable
fun AnimatedAudioWaveBars(
    barColor: Color,
    modifier: Modifier = Modifier,
    widthDp: Dp = 16.dp,
    heightDp: Dp = 15.dp
) {
    val infinite = rememberInfiniteTransition(label = "audioWaveBars")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 780, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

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
 * Six bespoke Anthropic-inspired animated geometric ink-and-clay emblems for SpeakX's 6 Chapters.
 */
@Composable
fun AnimatedChapterEmblem(
    chapterNumber: Int,
    active: Boolean,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 46.dp
) {
    val infinite = rememberInfiniteTransition(label = "chapterEmblem_$chapterNumber")
    val breath by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (active) 1900 else 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "emblemBreath"
    )
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (active) 7200 else 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "emblemPhase"
    )

    val containerBg = if (active) ClaySoft else SoftStoneSurface
    val borderCol = if (active) ClayTerracotta.copy(alpha = 0.42f) else HairlineBorder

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
            val ink = CharcoalInk
            val clay = ClayTerracotta
            val sage = EmeraldMastery
            val ochre = WarmAmber
            val thinStroke = 1.4.dp.toPx()

            when (((chapterNumber - 1) % 6) + 1) {
                1 -> {
                    // Chapter 1: Daily Foundations — concentric dawn horizon arcs & rising clay sun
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
                    // Chapter 2: Workplace Clarity — architectural frame & gently pivoting compass needle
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
                    // Chapter 3: Natural Tenses — editorial timeline orbit with gliding tense node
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
                    // Chapter 4: Persuasion & Storytelling — flowing dual calligraphic acoustic waves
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
                    // Chapter 5: Global Etiquette — dual interlocking meridian rings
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
                    // Chapter 6: Executive Presence — living 12-ray sunburst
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
 * Refined Anthropic editorial completion flourish: animated terracotta-and-sage radial petals + calm center mark.
 */
@Composable
fun EditorialCelebrationBurst(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 82.dp
) {
    var triggered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { triggered = true }

    val progress by animateFloatAsState(
        targetValue = if (triggered) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessLow
        ),
        label = "celebrationBloom"
    )

    val infinite = rememberInfiniteTransition(label = "celebrationGlow")
    val gentleSpin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "celebrationSpin"
    )

    Box(
        modifier = modifier.size(sizeDp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension * 0.46f
            val rays = 12
            val spinRad = (gentleSpin * PI / 180.0).toFloat()

            // Outer soft botanical aura ring
            drawCircle(
                color = EmeraldSoft,
                radius = maxR * 0.78f * progress,
                center = center
            )
            drawCircle(
                color = ClayTerracotta.copy(alpha = 0.25f * progress),
                radius = maxR * 0.94f * progress,
                center = center,
                style = Stroke(width = 1.3.dp.toPx())
            )

            // 12 blooming ink-and-clay celebration rays
            for (i in 0 until rays) {
                val angle = spinRad + (i * (2.0 * PI / rays)).toFloat()
                val startR = maxR * 0.44f * progress
                val endR = maxR * (if (i % 2 == 0) 0.96f else 0.76f) * progress
                drawLine(
                    color = if (i % 2 == 0) ClayTerracotta else EmeraldMastery,
                    start = Offset(center.x + cos(angle) * startR, center.y + sin(angle) * startR),
                    end = Offset(center.x + cos(angle) * endR, center.y + sin(angle) * endR),
                    strokeWidth = 2.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Crisp botanical sage core medallion
            drawCircle(
                color = EmeraldMastery,
                radius = maxR * 0.42f * progress,
                center = center
            )

            // Drawn checkmark stroke inside medallion
            if (progress > 0.35f) {
                val checkP = ((progress - 0.35f) / 0.65f).coerceIn(0f, 1f)
                val checkPath = Path().apply {
                    moveTo(center.x - maxR * 0.16f, center.y + maxR * 0.01f)
                    lineTo(center.x - maxR * 0.03f, center.y + maxR * 0.14f)
                    lineTo(center.x + maxR * 0.19f, center.y - maxR * 0.12f)
                }
                drawPath(
                    path = checkPath,
                    color = StudioWhite.copy(alpha = checkP),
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
    accentColor: Color = ClayTerracotta,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 44.dp
) {
    val infinite = rememberInfiniteTransition(label = "voiceAvatarRing")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "voiceRingPulse"
    )

    Box(
        modifier = modifier.size(sizeDp),
        contentAlignment = Alignment.Center
    ) {
        if (isActive) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension * (0.42f + 0.07f * pulse)
                drawCircle(
                    color = accentColor.copy(alpha = 0.32f + 0.25f * pulse),
                    radius = r,
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }
        }
        Surface(
            modifier = Modifier.size(sizeDp * 0.78f),
            shape = CircleShape,
            color = if (isActive) accentColor else SoftStoneSurface,
            border = BorderStroke(1.dp, if (isActive) accentColor else HairlineBorder)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = initial.take(1).uppercase(),
                    fontFamily = FrauncesFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isActive) StudioWhite else CharcoalInk
                )
            }
        }
    }
}
