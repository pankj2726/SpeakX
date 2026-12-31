package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.Sx

/** Subtle, reduced-motion-safe shimmer brush matching SpeakX surface polarity. */
fun Modifier.sxShimmer(): Modifier = composed {
    val reduced = LocalReducedMotion.current
    val base = if (Sx.isDark) Sx.Soft else Sx.Well
    val highlight = if (Sx.isDark) Sx.Line else Sx.White
    if (reduced) {
        background(base)
    } else {
        val transition = rememberInfiniteTransition(label = "SxShimmer")
        val shift by transition.animateFloat(
            initialValue = -300f,
            targetValue = 900f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1250, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ShimmerShift"
        )
        background(
            Brush.linearGradient(
                colors = listOf(base, highlight, base),
                start = Offset(shift, 0f),
                end = Offset(shift + 320f, 180f)
            )
        )
    }
}

/** Skeleton matching `LeadArticleCard` dimensions to eliminate layout shift while loading. */
@Composable
fun LeadArticleSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(21.dp))
            .background(Sx.White)
            .padding(start = 19.dp, end = 19.dp, top = 12.dp, bottom = 17.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(152.dp)
                .clip(RoundedCornerShape(14.dp))
                .sxShimmer()
        )
        Box(Modifier.width(104.dp).height(12.dp).clip(RoundedCornerShape(6.dp)).sxShimmer())
        Box(Modifier.fillMaxWidth(0.92f).height(24.dp).clip(RoundedCornerShape(6.dp)).sxShimmer())
        Box(Modifier.fillMaxWidth(0.66f).height(24.dp).clip(RoundedCornerShape(6.dp)).sxShimmer())
        Spacer(Modifier.height(2.dp))
        Box(Modifier.width(92.dp).height(14.dp).clip(RoundedCornerShape(6.dp)).sxShimmer())
    }
}

/** Skeleton matching `CompactArticleRow` (`96×84.dp` thumbnail + publisher + 2-line title). */
@Composable
fun CompactArticleSkeleton(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Box(
                Modifier
                    .size(width = 96.dp, height = 84.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .sxShimmer()
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Box(Modifier.width(90.dp).height(11.dp).clip(RoundedCornerShape(5.dp)).sxShimmer())
                Box(Modifier.fillMaxWidth(0.95f).height(18.dp).clip(RoundedCornerShape(5.dp)).sxShimmer())
                Box(Modifier.fillMaxWidth(0.68f).height(18.dp).clip(RoundedCornerShape(5.dp)).sxShimmer())
            }
        }
        Hairline(color = Sx.Line)
    }
}

/** Skeleton matching full article paragraphs + inline image while fetching reader content. */
@Composable
fun ArticleBodySkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(3) { idx ->
            Box(Modifier.fillMaxWidth(if (idx == 2) 0.72f else 1f).height(17.dp).clip(RoundedCornerShape(5.dp)).sxShimmer())
        }
        Spacer(Modifier.height(4.dp))
        Box(Modifier.fillMaxWidth().height(172.dp).clip(RoundedCornerShape(14.dp)).sxShimmer())
        Spacer(Modifier.height(4.dp))
        repeat(4) { idx ->
            Box(Modifier.fillMaxWidth(if (idx == 3) 0.6f else 1f).height(17.dp).clip(RoundedCornerShape(5.dp)).sxShimmer())
        }
    }
}
