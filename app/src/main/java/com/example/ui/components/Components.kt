package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType
import kotlin.math.roundToInt

/** Turns `*word*` markers into italics, as used in grammar explanations. */
fun markup(text: String): AnnotatedString = buildAnnotatedString {
    text.split('*').forEachIndexed { index, part ->
        if (index % 2 == 1) withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(part) } else append(part)
    }
}

@DrawableRes
fun avatarRes(id: Int): Int = when (id) {
    1 -> R.drawable.av_01
    2 -> R.drawable.av_02
    3 -> R.drawable.av_03
    4 -> R.drawable.av_04
    5 -> R.drawable.av_05
    6 -> R.drawable.av_06
    7 -> R.drawable.av_07
    8 -> R.drawable.av_08
    9 -> R.drawable.av_09
    10 -> R.drawable.av_10
    11 -> R.drawable.av_11
    12 -> R.drawable.av_12
    13 -> R.drawable.av_13
    14 -> R.drawable.av_14
    15 -> R.drawable.av_15
    16 -> R.drawable.av_16
    17 -> R.drawable.av_17
    18 -> R.drawable.av_18
    19 -> R.drawable.av_19
    20 -> R.drawable.av_20
    21 -> R.drawable.av_21
    22 -> R.drawable.av_22
    23 -> R.drawable.av_23
    24 -> R.drawable.av_24
    25 -> R.drawable.av_25
    26 -> R.drawable.av_26
    27 -> R.drawable.av_27
    28 -> R.drawable.av_28
    29 -> R.drawable.av_29
    30 -> R.drawable.av_30
    31 -> R.drawable.av_31
    32 -> R.drawable.av_32
    33 -> R.drawable.av_33
    34 -> R.drawable.av_34
    35 -> R.drawable.av_35
    36 -> R.drawable.av_36
    37 -> R.drawable.av_37
    38 -> R.drawable.av_38
    39 -> R.drawable.av_39
    40 -> R.drawable.av_40
    41 -> R.drawable.av_41
    42 -> R.drawable.av_42
    43 -> R.drawable.av_43
    44 -> R.drawable.av_44
    45 -> R.drawable.av_45
    46 -> R.drawable.av_46
    47 -> R.drawable.av_47
    48 -> R.drawable.av_48
    49 -> R.drawable.av_49
    50 -> R.drawable.av_50
    51 -> R.drawable.av_51
    52 -> R.drawable.av_52
    53 -> R.drawable.av_53
    54 -> R.drawable.av_54
    55 -> R.drawable.av_55
    56 -> R.drawable.av_56
    57 -> R.drawable.av_57
    58 -> R.drawable.av_58
    59 -> R.drawable.av_59
    60 -> R.drawable.av_60
    61 -> R.drawable.av_61
    62 -> R.drawable.av_62
    63 -> R.drawable.av_63
    64 -> R.drawable.av_64
    else -> R.drawable.av_01
}

/** Exact 8 Avatar Studio pastel swatches (`SpeakX_Avatar_Studio.html`). */
fun avatarBgColor(tintIndex: Int): Color = when (tintIndex.coerceIn(0, 7)) {
    0 -> Sx.AvatarApricot
    1 -> Sx.AvatarSky
    2 -> Sx.AvatarMint
    3 -> Sx.AvatarRose
    4 -> Sx.AvatarLilac
    5 -> Sx.AvatarCoral
    6 -> Sx.AvatarLemon
    else -> Sx.AvatarIce
}

/** Crisp circular avatar portrait with dynamic Avatar Studio swatch background. */
@Composable
fun ProtoAvatar(
    avatarId: Int,
    tintIndex: Int = com.example.data.avatarOption(avatarId).defaultColorIndex,
    size: Dp = 46.dp,
    borderColor: Color = Sx.ProtoAvatarBorder,
    borderWidth: Dp = 1.dp,
    contentDescription: String? = "Avatar",
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(avatarBgColor(tintIndex))
            .then(if (borderWidth > 0.dp) Modifier.border(borderWidth, borderColor, CircleShape) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(avatarRes(avatarId)),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().clip(CircleShape)
        )
    }
}

/** Official prototype `.choice` card (12.dp radius, 2.dp #292722 bottom shadow when selected). */
@Composable
fun ProtoChoiceCard(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    correct: Boolean = false,
    wrong: Boolean = false,
    role: Role = Role.RadioButton,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    val bg = when {
        correct -> Sx.GreenSoft
        wrong -> Sx.ProtoPink
        selected -> Sx.BlueSoft
        else -> Sx.White
    }
    val border = when {
        correct -> Sx.ProtoCorrectLine
        wrong -> Sx.ProtoWrongLine
        selected -> Sx.ProtoTileInk
        else -> Sx.ProtoChoiceLine
    }
    val shadowDp = if (selected && !correct && !wrong) 2.dp else 0.dp
    Box(modifier = modifier.fillMaxWidth()) {
        if (shadowDp > 0.dp) {
            Box(
                Modifier
                    .matchParentSize()
                    .padding(top = shadowDp)
                    .background(Sx.ProtoTileInk, shape)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .padding(bottom = shadowDp)
                .clip(shape)
                .background(bg)
                .border(1.dp, border, shape)
                .clickable(role = role, onClick = onClick)
                .semantics { this.selected = selected }
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

/** Official prototype `.pill` button (10.dp radius, 8dp x 12dp pad, dark fill when selected). */
@Composable
fun ProtoPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (selected) Sx.Ink else Sx.White)
            .border(1.dp, if (selected) Sx.Ink else Sx.Line, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = SxType.BodySmall.copy(color = if (selected) Sx.White else Sx.Ink),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Official prototype `.section-title`: 23.sp serif heading with optional muted right label. */
@Composable
fun ProtoSectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = SxType.Section,
            color = Sx.Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!trailing.isNullOrBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = trailing,
                style = SxType.BodySmall,
                color = Sx.Muted,
                maxLines = 1
            )
        }
    }
}

/** Official prototype `.input` field (11.dp radius, white bg, #D9D4CA idle / #76A9CA focus border). */
@Composable
fun ProtoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minHeight: Dp = 44.dp,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(11.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = minHeight)
            .clip(shape)
            .background(Sx.White)
            .border(1.dp, if (focused) Sx.ProtoInputFocus else Sx.ProtoInputLine, shape)
            .padding(horizontal = 13.dp, vertical = 12.dp),
        contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            textStyle = SxType.Body.copy(color = Sx.Ink),
            cursorBrush = SolidColor(Sx.Ink),
            keyboardOptions = keyboardOptions,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focused = it.isFocused }
                .semantics { if (value.isEmpty()) contentDescription = placeholder },
            decorationBox = { innerTextField ->
                Box(contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart) {
                    if (value.isEmpty()) {
                        Text(placeholder, style = SxType.Body, color = Sx.Control, maxLines = if (singleLine) 1 else 3)
                    }
                    innerTextField()
                }
            }
        )
    }
}

/** Uppercase monospace caption, e.g. "DAILY TARGET". */
@Composable
fun MonoLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Sx.Muted,
    style: TextStyle = SxType.Label
) {
    Text(text = text.uppercase(), style = style, color = color, modifier = modifier, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
fun Chip(
    text: String,
    modifier: Modifier = Modifier,
    background: Color = Sx.BlueSoft,
    foreground: Color = Sx.BlueInk,
    border: Color? = null,
    padding: PaddingValues = PaddingValues(horizontal = 7.dp, vertical = 4.dp)
) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(background)
            .then(if (border != null) Modifier.border(1.dp, border, shape) else Modifier)
            .padding(padding)
    ) {
        MonoLabel(text, color = foreground, style = SxType.LabelMedium)
    }
}

@Composable
fun SxCard(
    modifier: Modifier = Modifier,
    color: Color = Sx.White,
    borderColor: Color = Sx.Line,
    borderWidth: Dp = 1.dp,
    shape: Shape = RoundedCornerShape(Sx.CardRadius),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(color)
            .border(BorderStroke(borderWidth, borderColor), shape)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        content = content
    )
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tag: String = ""
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(25.dp))
            .background(if (enabled) Sx.Ink else Sx.Control)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .then(if (tag.isNotEmpty()) Modifier.testTag(tag) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = SxType.Button, color = Sx.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * Official SpeakX Colour Prototype `.tile`:
 * 16.dp radius, 1.dp #282620 border, crisp 2.dp bottom shadow (`box-shadow: 0 2px 0 #282620`).
 */
@Composable
fun ProtoTile(
    modifier: Modifier = Modifier,
    color: Color = Sx.White,
    borderColor: Color = Sx.ProtoTileInk,
    shadowColor: Color = Sx.ProtoTileInk,
    shape: Shape = RoundedCornerShape(16.dp),
    shadowDp: Dp = 2.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier) {
        if (shadowDp > 0.dp) {
            Box(
                Modifier
                    .matchParentSize()
                    .padding(top = shadowDp)
                    .background(shadowColor, shape)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = shadowDp)
                .clip(shape)
                .background(color)
                .border(BorderStroke(1.dp, borderColor), shape)
                .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
            content = content
        )
    }
}

@Composable
fun OutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    borderColor: Color = Sx.ProtoBtnOutline,
    icon: ImageVector? = null,
    height: Dp = 50.dp,
    shape: Shape = CircleShape,
    tag: String = ""
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(Sx.White)
            .border(1.dp, borderColor, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .then(if (tag.isNotEmpty()) Modifier.testTag(tag) else Modifier),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = Sx.InkSoft, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = SxType.Button, color = if (enabled) Sx.Ink else Sx.Muted)
    }
}

/** Prototype `.iconbtn`: 38.dp white rounded 13.dp card with 1.dp Line border inside a 48.dp touch target. */
@Composable
fun ProtoIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Sx.Ink,
    background: Color = Sx.White,
    borderColor: Color = Sx.Line
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(background)
                .border(1.dp, borderColor, RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
    }
}

/** 48dp accessible touch target with prototype `.iconbtn` chrome. */
@Composable
fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier, tint: Color = Sx.Ink) {
    ProtoIconButton(
        icon = SxIcons.ChevronLeft,
        contentDescription = "Back",
        onClick = onClick,
        modifier = modifier,
        tint = tint
    )
}

/** Top bar matching `.top` (padding 10/21/13, centred title, 48.dp icon buttons). */
@Composable
fun SxTopBar(
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null,
    center: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        if (onBack != null) BackButton(onBack, Modifier.align(Alignment.CenterStart))
        Box(Modifier.align(Alignment.Center)) { center() }
        if (trailing != null) {
            Box(Modifier.align(Alignment.CenterEnd).padding(end = 4.dp)) { trailing() }
        }
    }
}

/**
 * Draws line-art cropped from the references with a multiply blend, so its paper-white
 * background disappears into whatever card colour sits underneath.
 */
@Composable
fun ArtImage(
    @DrawableRes res: Int,
    modifier: Modifier = Modifier,
    multiply: Boolean = true,
    contentDescription: String? = null
) {
    if (!multiply) {
        Image(
            painter = painterResource(res),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = ContentScale.Fit
        )
        return
    }
    val bitmap = androidx.compose.ui.graphics.ImageBitmap.imageResource(res)
    // Compensate for the paper tint in the supplied art before blending with the card.
    val paper = when (res) {
        R.drawable.img_home_hero, R.drawable.img_course_folder -> 1.08f
        else -> 1.025f
    }
    val filter = remember(paper) {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToScale(paper, paper, paper, 1f) })
    }
    Canvas(
        modifier = modifier.semantics { if (contentDescription != null) this.contentDescription = contentDescription }
    ) {
        val scale = minOf(size.width / bitmap.width, size.height / bitmap.height)
        val w = (bitmap.width * scale).roundToInt()
        val h = (bitmap.height * scale).roundToInt()
        drawImage(
            image = bitmap,
            dstOffset = IntOffset(((size.width - w) / 2).roundToInt(), ((size.height - h) / 2).roundToInt()),
            dstSize = IntSize(w, h),
            colorFilter = filter,
            blendMode = BlendMode.Multiply
        )
    }
}

@Composable
fun SxProgressBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    color: Color = Sx.ProtoProgressInk,
    track: Color = Sx.Track,
    height: Dp = 5.dp
) {
    Canvas(modifier.fillMaxWidth().height(height)) {
        val stroke = size.height
        val y = size.height / 2
        val start = Offset(stroke / 2, y)
        val end = Offset(size.width - stroke / 2, y)
        drawLine(track, start, end, strokeWidth = stroke, cap = StrokeCap.Round)
        val f = fraction.coerceIn(0f, 1f)
        if (f > 0f) {
            drawLine(
                color,
                start,
                Offset(start.x + (end.x - start.x) * f, y),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}

/** Hairline divider that works inside cards. */
@Composable
fun Hairline(modifier: Modifier = Modifier, color: Color = Sx.Line) {
    Box(modifier.fillMaxWidth().height(1.dp).background(color))
}

@Composable
fun VerticalHairline(modifier: Modifier = Modifier, color: Color = Sx.Line) {
    Box(modifier.width(1.dp).background(color))
}

/** Prototype `.note` box: 12.dp radius, cream bg, 1.dp #E4DED3 border, 13.dp pad. */
@Composable
fun NoteBox(
    label: String,
    modifier: Modifier = Modifier,
    labelColor: Color = Sx.BlueInk,
    color: Color = Sx.Well,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(color)
            .border(1.dp, Sx.ProtoNoteLine, shape)
            .padding(13.dp)
    ) {
        if (label.isNotBlank()) {
            MonoLabel(label, color = labelColor)
            Spacer(Modifier.height(5.dp))
        }
        content()
    }
}

enum class SxTab(val title: String, val icon: ImageVector, val tag: String) {
    HOME("Home", SxIcons.Home, "nav_home"),
    LEARN("Learn", SxIcons.Book, "nav_learn"),
    SPEAK("Live", SxIcons.MicWave, "nav_speak"),
    PRACTICE("Practice", SxIcons.CheckSquare, "nav_practice"),
    PROFILE("Profile", SxIcons.Person, "nav_profile")
}

@Composable
fun SxBottomBar(selected: SxTab, onSelect: (SxTab) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().background(Sx.White)) {
        Hairline(color = Sx.Divider)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SxTab.entries.forEach { tab ->
                val isSelected = tab == selected
                if (tab == SxTab.SPEAK) {
                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab,
                                onClick = { onSelect(tab) }
                            )
                            .semantics { this.selected = isSelected }
                            .testTag(tab.tag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .offset(y = (-6).dp)
                                .shadow(4.dp, CircleShape)
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Sx.Ink),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                tab.icon,
                                contentDescription = "Live",
                                tint = Sx.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            tab.title,
                            style = SxType.Nav,
                            color = if (isSelected) Sx.BlueInk else Sx.ProtoNavMuted,
                            maxLines = 1,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    val tint = if (isSelected) Sx.BlueInk else Sx.ProtoNavMuted
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) Sx.BlueSoft else Color.Transparent)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab,
                                onClick = { onSelect(tab) }
                            )
                            .semantics { this.selected = isSelected }
                            .testTag(tab.tag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(tab.icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(tab.title, style = SxType.Nav, color = tint, maxLines = 1, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

/** Radio dot matching prototype `.radio` (19.dp, #277FB3 active ring & 10.dp dot, #A9A49C idle). */
@Composable
fun RadioDot(selected: Boolean, modifier: Modifier = Modifier, color: Color = Sx.ProtoRadioBlue, idle: Color = Sx.ProtoRadioIdle) {
    Canvas(modifier.size(19.dp)) {
        val stroke = 1.25.dp.toPx()
        if (selected) {
            drawCircle(color, radius = size.minDimension / 2 - stroke / 2, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke * 1.15f))
            drawCircle(color, radius = size.minDimension / 3.8f)
        } else {
            drawCircle(idle, radius = size.minDimension / 2 - stroke / 2, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
        }
    }
}

/** Filled status circle with a check or a cross. */
@Composable
fun StatusBadge(ok: Boolean, modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Box(
        modifier = modifier.size(size).clip(CircleShape).background(if (ok) Sx.Green else Sx.Red),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            if (ok) SxIcons.Check else SxIcons.Close,
            contentDescription = if (ok) "Correct" else "Needs work",
            tint = Sx.White,
            modifier = Modifier.size(size * 0.62f)
        )
    }
}

@Suppress("unused")
private val UnusedSize = Size.Zero
