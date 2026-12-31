package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.Serif
import com.example.ui.theme.Sx
import com.example.ui.theme.SxMotion
import com.example.ui.theme.SxType
import kotlinx.coroutines.delay

/** Unified Prototype-04 bottom sheet (`27.dp` top radius, `#62181510` scrim). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SxBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Sx.Paper,
    scrimColor: Color = Sx.SheetScrim,
    content: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        containerColor = containerColor,
        scrimColor = scrimColor,
        shape = RoundedCornerShape(topStart = 27.dp, topEnd = 27.dp),
        content = content
    )
}

/** Prototype-04 `.sheet > .row:first-child`: serif heading + circular close button. */
@Composable
fun SxSheetHeader(
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            title,
            style = SxType.Title.copy(fontFamily = Serif, fontSize = 24.sp),
            color = Sx.Ink,
            modifier = Modifier.weight(1f)
        )
        ProtoIconButton(
            icon = SxIcons.Close,
            contentDescription = "Close",
            onClick = onClose,
            background = Sx.White,
            borderColor = Sx.Line
        )
    }
}

/**
 * Centered pill toast matching Prototype-04 `.toast` (`24.dp` radius, `Sx.Ink` / `Sx.Paper`).
 * Automatically clears after [SxMotion.ToastDurationMs] and respects reduced motion.
 */
@Composable
fun SxPillToast(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    LaunchedEffect(message) {
        if (message != null) {
            delay(SxMotion.ToastDurationMs)
            onDismiss()
        }
    }
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        modifier = modifier.navigationBarsPadding(),
        enter = if (reduced) fadeIn(tween(0)) else fadeIn(tween(180)) + slideInVertically(tween(220, easing = SxMotion.EaseOut)) { it / 2 },
        exit = if (reduced) fadeOut(tween(0)) else fadeOut(tween(160)) + slideOutVertically(tween(180)) { it / 2 }
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .shadow(8.dp, RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .background(Sx.Ink)
                .semantics { liveRegion = LiveRegionMode.Polite }
                .padding(horizontal = 20.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                message.orEmpty(),
                style = SxType.Body.copy(fontSize = 14.sp),
                color = Sx.Paper,
                textAlign = TextAlign.Center
            )
        }
    }
}
