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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    1 -> R.drawable.img_avatar_01
    2 -> R.drawable.img_avatar_02
    3 -> R.drawable.img_avatar_03
    4 -> R.drawable.img_avatar_04
    5 -> R.drawable.img_avatar_05
    6 -> R.drawable.img_avatar_06
    7 -> R.drawable.img_avatar_07
    8 -> R.drawable.img_avatar_08
    9 -> R.drawable.img_avatar_09
    10 -> R.drawable.img_avatar_10
    11 -> R.drawable.img_avatar_11
    12 -> R.drawable.img_avatar_12
    13 -> R.drawable.img_avatar_13
    14 -> R.drawable.img_avatar_14
    15 -> R.drawable.img_avatar_15
    16 -> R.drawable.img_avatar_16
    else -> R.drawable.img_avatar_01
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
    val shape = RoundedCornerShape(4.dp)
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
            .height(50.dp)
            .clip(CircleShape)
            .background(if (enabled) Sx.Ink else Sx.Control)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .then(if (tag.isNotEmpty()) Modifier.testTag(tag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = SxType.Button, color = Sx.White)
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

/** 44dp touch target with the thin back chevron from the designs. */
@Composable
fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier, tint: Color = Sx.Ink) {
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Back" },
        contentAlignment = Alignment.Center
    ) {
        Icon(SxIcons.ChevronLeft, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
    }
}

/** Top bar: back chevron at the left edge, centred content, optional trailing content. */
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
            .height(48.dp)
            .padding(horizontal = 8.dp)
    ) {
        if (onBack != null) BackButton(onBack, Modifier.align(Alignment.CenterStart))
        Box(Modifier.align(Alignment.Center)) { center() }
        if (trailing != null) {
            Box(Modifier.align(Alignment.CenterEnd).padding(end = 12.dp)) { trailing() }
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
    color: Color = Sx.Ink,
    track: Color = Sx.Track,
    height: Dp = 4.dp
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

/** Beige note box with a mono label, body text and an optional Hindi line. */
@Composable
fun NoteBox(
    label: String,
    modifier: Modifier = Modifier,
    labelColor: Color = Sx.Ink,
    color: Color = Sx.Well,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Sx.CardRadius))
            .background(color)
            .border(1.dp, Sx.Line, RoundedCornerShape(Sx.CardRadius))
            .padding(horizontal = 14.dp, vertical = 16.dp)
    ) {
        MonoLabel(label, color = labelColor)
        Spacer(Modifier.height(6.dp))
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
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) Sx.Blue else Sx.Ink)
                                .border(2.dp, Sx.BlueSoft, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                tab.icon,
                                contentDescription = "Live",
                                tint = Sx.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            tab.title,
                            style = SxType.Nav,
                            color = if (isSelected) Sx.BlueInk else Sx.Ink,
                            maxLines = 1,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    val tint = if (isSelected) Sx.BlueInk else Sx.Muted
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

/** Radio dot used on the language screen (blue) and Practice (green/neutral). */
@Composable
fun RadioDot(selected: Boolean, modifier: Modifier = Modifier, color: Color = Sx.Blue, idle: Color = Sx.Line) {
    Canvas(modifier.size(20.dp)) {
        val stroke = 1.5.dp.toPx()
        if (selected) {
            drawCircle(color, radius = size.minDimension / 2 - stroke / 2, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke * 1.2f))
            drawCircle(color, radius = size.minDimension / 4.2f)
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
