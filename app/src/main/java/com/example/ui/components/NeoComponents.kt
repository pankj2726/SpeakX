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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressSemantics
import kotlin.math.roundToInt
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.AuroraIndigo
import com.example.ui.theme.AuroraRose
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.ClaySoft
import com.example.ui.theme.ClayTerracotta
import com.example.ui.theme.ControlBorder
import com.example.ui.theme.EmeraldMastery
import com.example.ui.theme.SurfaceRole
import com.example.ui.theme.isDarkTheme
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.FeedbackTokens
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OrbTokens
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianControlBorder
import com.example.ui.theme.ObsidianInk
import com.example.ui.theme.ObsidianMuted
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RoseSignal
import com.example.ui.theme.RoseSoft
import com.example.ui.theme.RoyalIndigoFill
import com.example.ui.theme.SoftStoneSurface
import com.example.ui.theme.StudioWhite
import com.example.ui.theme.prefersReducedMotion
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

    // Defaults resolve from the role, so a call site that says nothing gets a correct,
    // hierarchical card. Explicit arguments still win — which is what keeps all 68 existing call
    // sites compiling *and rendering byte-identically*, so migrating screens one at a time
    // cannot introduce a regression somewhere I was not looking.
    val resolvedColor = containerColor ?: role.fill(dark)
    val resolvedShape = RoundedCornerShape(cornerRadius)
    val resolvedBorder = BorderStroke(borderWidth, borderColor ?: role.hairline(dark))

    // Deliberately still 0.dp by default.
    //
    // It would have been easy to default this to `role.elevation.blur` and give all 68 existing
    // call sites a shadow "for free". That is a 68-screen visual change I cannot screenshot, and
    // 6dp of shadow on every row of a long list is not obviously an improvement. If a role asks
    // for elevation it must be opted into per call site, where it can be looked at.
    val shadowElevation = elevation

    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .pressScale(interactionSource, pressedScale = 0.986f)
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
        shadowElevation = shadowElevation,
        border = resolvedBorder
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * Map a legacy corner radius onto the shape scale.
 *
 * 23 call sites pass a hand-picked `cornerRadius` (8/10/12/14/16/18/20/24dp). Those numbers are
 * exactly the drift this system exists to stop, but they are load-bearing right now. This helper
 * lets a screen snap to the scale without a big-bang edit, and makes the mapping explicit rather
 * than leaving it to whoever picks the next number.
 */
fun radiusForLegacyDp(dp: Dp): RoundedCornerShape = when {
    dp.value <= 5f -> SpeakXShape.badge
    dp.value <= 9f -> SpeakXShape.chip
    dp.value <= 12f -> SpeakXShape.field
    dp.value <= 17f -> SpeakXShape.card
    else -> SpeakXShape.panel
}

/**
 * Quiet, tactile Anthropic-inspired button with flat surface precision and 48dp minimum touch target.
 */
@Composable
fun StudioButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    // Default fill uses the AA-verified action tone: white on ClayTerracotta measured only
    // 3.12:1, while white on ClayAction measures 4.75:1.
    containerColor: Color = ClayAction,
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
    val shape = SpeakXShape.chip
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
            .semantics {
                role = Role.RadioButton
                this.selected = selected
            }
            .clickable(role = Role.RadioButton, onClick = onClick),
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
    modifier: Modifier = Modifier,
    backgroundColor: Color = ClaySoft,
    contentColor: Color = ClayTerracotta
) {
    // Was labelSmall, which at 11sp with wide tracking turned every call site that passed
    // "CEFR B1 · 1240 XP · ARIA VOICE" into an unreadable strip. labelMedium is the floor for
    // content anyone is expected to read.
    //
    // The shape is the badge radius from the scale, not a hardcoded 8.dp, so badges are
    // visibly tighter than the chips and cards they sit next to.
    Surface(
        modifier = modifier,
        shape = SpeakXShape.badge,
        color = backgroundColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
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
    // A segmented control is a tappable boundary, so it uses the control border, not the
    // decorative hairline. At 1.4.11 the outline of a control needs 3:1 against its surroundings.
    val border = SurfaceRole.CARD.controlBorder(darkTheme)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = SpeakXShape.field,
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
                        // 38dp was below the 48dp Android minimum touch target; the bar is a
                        // primary navigation control and must be hit reliably.
                        .heightIn(min = 48.dp)
                        .then(if (testTagPrefix != null) Modifier.testTag("${testTagPrefix}_$idx") else Modifier)
                        .clip(SpeakXShape.chip)
                        .semantics {
                            role = Role.Tab
                            this.selected = active
                        }
                        .clickable(role = Role.Tab) { onSelect(idx) },
                    shape = SpeakXShape.chip,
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
    height: Dp = 6.dp,
    label: String? = null,
    showValueText: Boolean = false,
    valueTextColor: Color = MutedSlate
) {
    val clamped = progress.coerceIn(0f, 1f)
    // Kept as a State (not `by`) so the fill fraction is read in the Layout phase by
    // `fillMaxWidth { }` below, instead of invalidating this composable's Composition pass on
    // every frame of the spring. See: deferring-state-reads.
    val animated = animateFloatAsState(
        targetValue = clamped,
        animationSpec = spring(stiffness = 260f),
        label = "studioProgress"
    )
    val shape = SpeakXShape.pill
    val percent = (clamped * 100).roundToInt()
    // Fully-rounded pill: radius is half the bar height. Computed in Composition (height is not
    // animated) so the Draw lambda stays allocation-free.
    val fillCornerPx = with(LocalDensity.current) { height.toPx() / 2f }

    // Progress used to be a pair of unlabelled Boxes: TalkBack saw absolutely nothing, so a
    // screen-reader user had no way to know their mastery had moved. `progressSemantics` maps
    // the 0..1 fraction onto the platform's native ProgressBar node, which announces
    // "42 percent" and participates in the accessibility tree.
    //
    // The bar itself is still a `Box`, so a caller that passes `Modifier.weight(1f)` inside a
    // parent `Row` keeps its original measurement behaviour — the ROW/COLUMN distinction mattered
    // at several call sites (e.g. ChapterLearnScreen draws the bar beside a "3/6 done" label).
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
                .background(trackColor)
        ) {
            // The fill is drawn rather than measured. `fillMaxWidth(fraction)` takes a Float, so
            // passing the animation there would read it during Composition and invalidate this
            // subtree every frame. Inside `drawBehind` the read happens in the Draw phase, which
            // invalidates drawing only. Corner radius is resolved from the same density Compose
            // uses for `clip(shape)`, so the fill still tracks the rounded track exactly.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val r = fillCornerPx
                        drawRoundRect(
                            color = fillColor,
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
                color = valueTextColor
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
    val bg = FeedbackTokens.errorFill(darkSurface)
    val border = if (darkSurface) RoseSignal.copy(alpha = 0.45f) else RoseSignal.copy(alpha = 0.25f)
    val textColor = FeedbackTokens.errorText(darkSurface)

    // Errors appear asynchronously (a failed write, a timed-out generation). Without a live
    // region the banner silently pops in and a screen-reader user never learns the action
    // failed. `Assertive` is correct here: a failure interrupts and must be heard.
    StudioCard(
        modifier = modifier.semantics {
            // `Assertive` is the correct announcement mode for a failure; role is omitted
            // because Role.Alert does not exist in androidx.compose.ui.semantics.Role.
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
                // Decorative: the sibling Text already carries the message, so announcing
                // "Error" first just delays the content.
                contentDescription = null,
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
                        .clip(SpeakXShape.badge)
                        .clickable(role = Role.Button, onClickLabel = "Retry the failed action", onClick = onRetry),
                    shape = SpeakXShape.badge,
                    color = if (darkSurface) ObsidianSurface else StudioWhite,
                    border = BorderStroke(1.dp, border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            // The adjacent "Retry" Text already names the action.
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
    darkTheme: Boolean = false,
    isError: Boolean = false,
    errorMessage: String? = null,
    imeAction: ImeAction = ImeAction.Default,
    keyboardType: KeyboardType = KeyboardType.Text,
    onImeAction: (() -> Unit)? = null
) {
    val container = if (darkTheme) ObsidianSurface else SoftStoneSurface.copy(alpha = 0.55f)
    val textColor = if (darkTheme) ObsidianInk else CharcoalInk
    val hintColor = if (darkTheme) ObsidianMuted else MutedSlate

    // WCAG 1.4.11: an input's boundary is the only thing telling a low-vision user where the
    // field is. HairlineBorder measured 1.15:1 on the field fill and ClayTerracotta only
    // 3.12:1 when focused, so the field was effectively invisible until you tapped it.
    val unfocusedBorder = when {
        isError -> RoseSignal
        darkTheme -> ObsidianControlBorder
        else -> ControlBorder
    }
    val focusedBorder = if (isError) RoseSignal else if (darkTheme) AuroraCyan else RoyalIndigoFill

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
        // Surface the message to assistive tech as part of the field's description, not as a
        // detached sentence somewhere else on screen.
        supportingText = errorMessage?.takeIf { it.isNotBlank() }?.let {
            {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (darkTheme) AuroraRose else RoseSignal
                )
            }
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = if (darkTheme) ObsidianCard else StudioWhite,
            unfocusedContainerColor = container,
            focusedBorderColor = focusedBorder,
            unfocusedBorderColor = unfocusedBorder,
            errorBorderColor = RoseSignal,
            focusedTextColor = textColor,
            unfocusedTextColor = textColor,
            cursorColor = if (darkTheme) AuroraCyan else RoyalIndigoFill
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
    sizeDp: Dp = 188.dp,
    /**
     * When true the orb is announced ("Coach is speaking") as a live region. If the caller
     * already renders a live-region headline beside the orb, leave this false so TalkBack
     * does not announce the same state twice.
     */
    announceState: Boolean = false
) {
    val orbDescription = when (mode) {
        OrbVisualMode.IDLE -> "Voice orb, idle"
        OrbVisualMode.CONNECTING -> "Voice orb, connecting"
        OrbVisualMode.LISTENING -> "Voice orb, listening"
        OrbVisualMode.USER_SPEAKING -> "Voice orb, picking up your voice"
        OrbVisualMode.AI_SPEAKING -> "Voice orb, coach is speaking"
        OrbVisualMode.MUTED -> "Voice orb, microphone muted"
    }
    // The orb is the most visually active element in the app and it animates forever. Users
    // who enable "Remove animations" in OS accessibility settings must not get a pulsing,
    // spinning target — WCAG 2.3.3 (Animation from Interactions) and the Android guidance both
    // expect us to honour that preference. When reduced motion is on we freeze at a calm
    // mid-pulse, which still conveys state via colour without any movement.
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
            OrbVisualMode.AI_SPEAKING -> AuroraCyan
            OrbVisualMode.USER_SPEAKING -> AuroraRose
            OrbVisualMode.LISTENING -> AuroraIndigo
            OrbVisualMode.CONNECTING -> AuroraViolet
            OrbVisualMode.MUTED -> OrbTokens.muted
            OrbVisualMode.IDLE -> OrbTokens.idle
        },
        label = "orbColor1"
    )
    val coreColor2 by animateColorAsState(
        targetValue = when (mode) {
            OrbVisualMode.AI_SPEAKING -> AuroraIndigo
            OrbVisualMode.USER_SPEAKING -> OrbTokens.userSpeakingAccent
            OrbVisualMode.LISTENING -> AuroraEmerald
            OrbVisualMode.CONNECTING -> AuroraIndigo
            OrbVisualMode.MUTED -> OrbTokens.idle
            OrbVisualMode.IDLE -> AuroraCyan
        },
        label = "orbColor2"
    )

    Box(
        modifier = modifier
            .size(sizeDp)
            // The orb is pure decoration for sighted users, but it is the primary state
            // indicator of the call. Expose it as a labelled image so TalkBack users hear the
            // same thing, and optionally as a live region.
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
                        StudioWhite.copy(alpha = 0.92f),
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
