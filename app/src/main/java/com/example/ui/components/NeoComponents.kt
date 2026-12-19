package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.AuroraIndigo
import com.example.ui.theme.AuroraRose
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.FeedbackTokens
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OrbTokens
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.SurfaceRole
import com.example.ui.theme.isDarkTheme
import com.example.ui.theme.prefersReducedMotion
import com.example.ui.theme.speakX
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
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
 * Calm Warm-Parchment / Night-Studio surface card with crisp 1dp hairline border.
 */
@Composable
fun StudioCard(
    modifier: Modifier = Modifier,
    role: SurfaceRole = SurfaceRole.CARD,
    containerColor: Color? = null,
    borderColor: Color? = null,
    borderWidth: Dp = 1.dp,
    cornerRadius: Dp = 16.dp,
    elevation: Dp = 0.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val dark = isDarkTheme()
    val resolvedColor = containerColor ?: role.fill(dark)
    val resolvedShape = if (cornerRadius == 16.dp || cornerRadius == 18.dp) SpeakXShape.card else RoundedCornerShape(cornerRadius)
    val resolvedBorder = BorderStroke(borderWidth, borderColor ?: role.hairline(dark))

    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .pressScale(interactionSource, pressedScale = 0.96f)
                        .clip(resolvedShape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = androidx.compose.material3.ripple(),
                            onClick = onClick
                        )
                } else Modifier
            ),
        shape = resolvedShape,
        color = resolvedColor,
        shadowElevation = elevation,
        border = resolvedBorder
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun StudioButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    borderColor: Color? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    cornerRadius: Dp = 999.dp,
    testTagName: String? = null
) {
    val c = MaterialTheme.speakX
    val resolvedBg = if (containerColor.isSpecified) containerColor else c.accentAction
    val resolvedFg = if (contentColor.isSpecified) contentColor else c.onAccent
    val shape = when (cornerRadius) {
        999.dp -> SpeakXShape.pill
        12.dp -> SpeakXShape.chip
        else -> RoundedCornerShape(cornerRadius)
    }
    val interactionSource = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        targetValue = if (enabled) resolvedBg else resolvedBg.copy(alpha = 0.42f),
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "studioBtnBg"
    )

    Surface(
        modifier = modifier
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .pressScale(interactionSource, pressedScale = 0.96f)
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
                    color = resolvedFg,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(10.dp))
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = resolvedFg,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = resolvedFg,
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
    selectedContainerColor: Color = Color.Unspecified,
    selectedContentColor: Color = Color.Unspecified,
    unselectedContainerColor: Color = Color.Unspecified,
    unselectedContentColor: Color = Color.Unspecified,
    borderColor: Color = Color.Unspecified,
    testTagName: String? = null
) {
    val c = MaterialTheme.speakX
    val resolvedSelectedBg = if (selectedContainerColor.isSpecified) selectedContainerColor else c.primaryActionBg
    val resolvedSelectedFg = if (selectedContentColor.isSpecified) selectedContentColor else c.primaryActionFg
    val resolvedUnselectedBg = if (unselectedContainerColor.isSpecified) unselectedContainerColor else c.card
    val resolvedUnselectedFg = if (unselectedContentColor.isSpecified) unselectedContentColor else c.ink
    val resolvedBorder = if (borderColor.isSpecified) borderColor else c.hairline

    val shape = SpeakXShape.pill
    val interactionSource = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        targetValue = if (selected) resolvedSelectedBg else resolvedUnselectedBg,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "chipBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) resolvedSelectedFg else resolvedUnselectedFg,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "chipFg"
    )
    val stroke by animateColorAsState(
        targetValue = if (selected) resolvedSelectedBg else resolvedBorder,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "chipBorder"
    )

    Surface(
        modifier = modifier
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .minimumInteractiveComponentSize()
            .pressScale(interactionSource, pressedScale = 0.96f)
            .clip(shape)
            .semantics {
                role = Role.RadioButton
                this.selected = selected
            }
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                role = Role.RadioButton,
                onClick = onClick
            ),
        shape = shape,
        color = bg,
        border = BorderStroke(1.dp, stroke)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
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
 * Minimal editorial metadata pill.
 */
@Composable
fun StudioBadge(
    text: String,
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified
) {
    val c = MaterialTheme.speakX
    val resolvedBg = if (backgroundColor.isSpecified) backgroundColor else c.accentSoft
    val resolvedFg = if (contentColor.isSpecified) contentColor else c.accentInk

    Surface(
        modifier = modifier,
        shape = SpeakXShape.badge,
        color = resolvedBg
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = resolvedFg,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Architectural segmented bar built on warm parchment/night wells and crisp lavender active pills.
 */
@Composable
fun StudioSegmentedBar(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    darkTheme: Boolean? = null,
    testTagPrefix: String? = null
) {
    val c = MaterialTheme.speakX
    val dark = darkTheme ?: c.isDark
    val containerBg = if (dark) SurfaceRole.INSET.fill(true) else c.card
    val activeBg = c.primaryActionBg
    val activeText = c.primaryActionFg
    val inactiveText = c.inkMuted
    val border = SurfaceRole.CARD.hairline(dark)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = SpeakXShape.pill,
        color = containerBg,
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { idx, label ->
                val active = idx == selectedIndex
                val segBg by animateColorAsState(
                    targetValue = if (active) activeBg else Color.Transparent,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                    label = "segBg_$idx"
                )
                val segFg by animateColorAsState(
                    targetValue = if (active) activeText else inactiveText,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                    label = "segFg_$idx"
                )
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .then(if (testTagPrefix != null) Modifier.testTag("${testTagPrefix}_$idx") else Modifier)
                        .clip(SpeakXShape.pill)
                        .semantics {
                            role = Role.Tab
                            this.selected = active
                        }
                        .clickable(role = Role.Tab) { onSelect(idx) },
                    shape = SpeakXShape.pill,
                    color = segBg
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = segFg,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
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
    fillColor: Color = Color.Unspecified,
    trackColor: Color = Color.Unspecified,
    height: Dp = 6.dp,
    label: String? = null,
    showValueText: Boolean = false,
    valueTextColor: Color = Color.Unspecified
) {
    val c = MaterialTheme.speakX
    val resolvedFill = if (fillColor.isSpecified) fillColor else c.accentFill
    val resolvedTrack = if (trackColor.isSpecified) trackColor else c.inset
    val resolvedValueColor = if (valueTextColor.isSpecified) valueTextColor else c.inkMuted

    val clamped = progress.coerceIn(0f, 1f)
    val reduced = prefersReducedMotion()
    val started = remember { androidx.compose.runtime.mutableStateOf(reduced) }
    androidx.compose.runtime.LaunchedEffect(Unit) { started.value = true }
    val animated = animateFloatAsState(
        targetValue = if (started.value) clamped else 0f,
        animationSpec = if (reduced) snap() else tween(durationMillis = 620, easing = FastOutSlowInEasing),
        label = "studioProgress"
    )
    val shape = SpeakXShape.pill
    val percent = (clamped * 100).roundToInt()
    val fillCornerPx = with(LocalDensity.current) { height.toPx() / 2f }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .progressSemantics(clamped)
            .semantics {
                if (label != null) {
                    contentDescription = "$label: $percent percent"
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(shape)
                .background(resolvedTrack)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val r = fillCornerPx
                        drawRoundRect(
                            color = resolvedFill,
                            size = Size(
                                width = size.width * animated.value.coerceIn(0f, 1f),
                                height = size.height
                            ),
                            cornerRadius = CornerRadius(r, r)
                        )
                    }
            )
        }
        if (showValueText) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.labelSmall,
                color = resolvedValueColor
            )
        }
    }
}

@Composable
fun StudioSectionHeader(
    title: String,
    subtitle: String? = null,
    titleColor: Color = Color.Unspecified,
    subtitleColor: Color = Color.Unspecified,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    val c = MaterialTheme.speakX
    val resolvedTitleColor = if (titleColor.isSpecified) titleColor else c.ink
    val resolvedSubColor = if (subtitleColor.isSpecified) subtitleColor else c.inkMuted

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = resolvedTitleColor
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = resolvedSubColor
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
    darkSurface: Boolean? = null,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.speakX
    val useDark = darkSurface ?: c.isDark
    val bg = FeedbackTokens.errorFill(useDark)
    val border = c.roseInk.copy(alpha = 0.28f)
    val textColor = FeedbackTokens.errorText(useDark)

    StudioCard(
        modifier = modifier.semantics {
            liveRegion = LiveRegionMode.Assertive
        },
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
                contentDescription = null,
                tint = textColor,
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
                        .clip(SpeakXShape.pill)
                        .clickable(role = Role.Button, onClickLabel = "Retry the failed action", onClick = onRetry),
                    shape = SpeakXShape.pill,
                    color = c.card,
                    border = BorderStroke(1.dp, border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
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
    darkTheme: Boolean? = null,
    isError: Boolean = false,
    errorMessage: String? = null,
    imeAction: ImeAction = ImeAction.Default,
    keyboardType: KeyboardType = KeyboardType.Text,
    onImeAction: (() -> Unit)? = null
) {
    val c = MaterialTheme.speakX
    val useDark = darkTheme ?: c.isDark
    val container = if (useDark) SurfaceRole.INSET.fill(true) else c.card
    val textColor = c.ink
    val hintColor = c.inkMuted
    val unfocusedBorder = when {
        isError -> c.roseInk
        else -> SurfaceRole.CARD.controlBorder(useDark)
    }
    val focusedBorder = if (isError) c.roseInk else c.accentInk

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = label?.let { { Text(it, style = MaterialTheme.typography.labelMedium) } },
        placeholder = { Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = hintColor) },
        modifier = modifier.fillMaxWidth(),
        singleLine = singleLine,
        minLines = minLines,
        isError = isError,
        shape = SpeakXShape.field,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = imeAction
        ),
        keyboardActions = KeyboardActions(
            onDone = { onImeAction?.invoke() },
            onGo = { onImeAction?.invoke() },
            onSend = { onImeAction?.invoke() },
            onSearch = { onImeAction?.invoke() }
        ),
        supportingText = errorMessage?.takeIf { it.isNotBlank() }?.let {
            {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.roseInk
                )
            }
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = c.card,
            unfocusedContainerColor = container,
            focusedBorderColor = focusedBorder,
            unfocusedBorderColor = unfocusedBorder,
            errorBorderColor = c.roseInk,
            focusedTextColor = textColor,
            unfocusedTextColor = textColor,
            cursorColor = c.accentInk
        )
    )
}

@Composable
fun GeminiLiveOrb(
    mode: OrbVisualMode,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 188.dp,
    announceState: Boolean = false
) {
    val c = MaterialTheme.speakX
    val orbDescription = when (mode) {
        OrbVisualMode.IDLE -> "Voice orb, idle"
        OrbVisualMode.CONNECTING -> "Voice orb, connecting"
        OrbVisualMode.LISTENING -> "Voice orb, listening"
        OrbVisualMode.USER_SPEAKING -> "Voice orb, picking up your voice"
        OrbVisualMode.AI_SPEAKING -> "Voice orb, coach is speaking"
        OrbVisualMode.MUTED -> "Voice orb, microphone muted"
    }
    val reduceMotion = prefersReducedMotion()

    val infinite = rememberInfiniteTransition(label = "warmOrganicOrb")
    val pulse by if (reduceMotion) {
        remember { mutableFloatStateOf(0.5f) } as State<Float>
    } else {
        infinite.animateFloat(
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
    }
    val spin by if (reduceMotion) {
        remember { mutableFloatStateOf(0f) } as State<Float>
    } else {
        infinite.animateFloat(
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
    }

    val coreColor1 by animateColorAsState(
        targetValue = when (mode) {
            OrbVisualMode.AI_SPEAKING -> c.accentFill
            OrbVisualMode.USER_SPEAKING -> AuroraRose
            OrbVisualMode.LISTENING -> AuroraIndigo
            OrbVisualMode.CONNECTING -> AuroraViolet
            OrbVisualMode.MUTED -> OrbTokens.muted
            OrbVisualMode.IDLE -> c.accentFill
        },
        label = "orbColor1"
    )
    val coreColor2 by animateColorAsState(
        targetValue = when (mode) {
            OrbVisualMode.AI_SPEAKING -> c.goldFill
            OrbVisualMode.USER_SPEAKING -> OrbTokens.userSpeakingAccent
            OrbVisualMode.LISTENING -> AuroraEmerald
            OrbVisualMode.CONNECTING -> AuroraIndigo
            OrbVisualMode.MUTED -> c.hairline
            OrbVisualMode.IDLE -> AuroraCyan
        },
        label = "orbColor2"
    )

    val centerSparkColor = if (c.isDark) ObsidianBg else c.ink

    Box(
        modifier = modifier
            .size(sizeDp)
            .semantics(mergeDescendants = true) {
                contentDescription = orbDescription
                if (announceState) liveRegion = LiveRegionMode.Polite
            },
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

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        coreColor1.copy(alpha = if (mode == OrbVisualMode.IDLE || mode == OrbVisualMode.MUTED) 0.18f else 0.34f),
                        coreColor2.copy(alpha = 0.09f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * 0.49f
                ),
                radius = size.minDimension * 0.49f,
                center = center
            )

            drawCircle(
                color = coreColor1.copy(alpha = if (mode == OrbVisualMode.AI_SPEAKING || mode == OrbVisualMode.USER_SPEAKING) 0.48f else 0.24f),
                radius = activeRadius * (1.28f + 0.11f * pulse),
                center = center,
                style = Stroke(width = 1.4.dp.toPx())
            )

            drawCircle(
                color = coreColor2.copy(alpha = if (mode == OrbVisualMode.AI_SPEAKING || mode == OrbVisualMode.USER_SPEAKING) 0.26f else 0.12f),
                radius = activeRadius * (1.50f + 0.14f * (1f - pulse)),
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            val focalCenter = Offset(
                center.x + cos(spin) * activeRadius * 0.20f,
                center.y + sin(spin) * activeRadius * 0.20f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        c.card.copy(alpha = 0.92f),
                        coreColor1,
                        coreColor2.copy(alpha = 0.88f)
                    ),
                    center = focalCenter,
                    radius = activeRadius * 1.18f
                ),
                radius = activeRadius,
                center = center
            )

            // Concentric SpeakX acoustic wave nodes inside the orb core
            val waveCount = 3
            for (i in 0 until waveCount) {
                val waveRadius = activeRadius * (0.28f + i * 0.18f + 0.04f * pulse)
                drawArc(
                    color = centerSparkColor.copy(alpha = 0.42f - i * 0.09f),
                    startAngle = -55f + (spin * 28f),
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(center.x - waveRadius, center.y - waveRadius),
                    size = Size(waveRadius * 2f, waveRadius * 2f),
                    style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = centerSparkColor.copy(alpha = 0.42f - i * 0.09f),
                    startAngle = 125f + (spin * 28f),
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(center.x - waveRadius, center.y - waveRadius),
                    size = Size(waveRadius * 2f, waveRadius * 2f),
                    style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            drawCircle(
                color = centerSparkColor.copy(alpha = 0.56f),
                radius = activeRadius * (0.13f + 0.03f * pulse),
                center = center
            )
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
            .clip(SpeakXShape.field)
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
