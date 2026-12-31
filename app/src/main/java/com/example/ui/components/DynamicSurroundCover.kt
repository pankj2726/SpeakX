package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import coil.request.ImageRequest

/**
 * Displays remote cover art fully visible ([ContentScale.Fit]) inside a dynamic surround frame
 * sampled directly from the loaded image's edge colors (plus an ambient blurred halo on API 31+).
 * Eliminates cropped headlines and awkward letterbox bars across cards and book covers.
 */
@Composable
fun DynamicSurroundCoverImage(
    imageUrl: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    fallbackSurround: Color = Color.Transparent,
    cornerRadius: Dp = 14.dp,
    innerPadding: Dp = 0.dp,
    showShimmerWhileLoading: Boolean = false,
    fallbackContent: @Composable () -> Unit
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(cornerRadius)
    var surroundColors by remember(imageUrl, fallbackSurround) {
        mutableStateOf(fallbackSurround to fallbackSurround)
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(surroundColors.first, surroundColors.second)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (imageUrl.startsWith("https://")) {
            val request = remember(context, imageUrl) {
                ImageRequest.Builder(context)
                    .data(imageUrl)
                    // Disable hardware bitmaps so edge colors can be sampled safely on every API level.
                    .allowHardware(false)
                    .crossfade(true)
                    .build()
            }
            SubcomposeAsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
                onSuccess = { state ->
                    val sampled = extractSurroundGradient(state.result.drawable)
                    if (sampled != null) surroundColors = sampled
                },
                loading = {
                    if (showShimmerWhileLoading) {
                        Box(Modifier.fillMaxSize().sxShimmer())
                    } else {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            fallbackContent()
                        }
                    }
                },
                error = {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        fallbackContent()
                    }
                },
                success = {
                    val loadedPainter = painter
                    val loadedDescription = contentDescription
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Image(
                                painter = loadedPainter,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                alpha = 0.45f,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = 1.35f
                                        scaleY = 1.35f
                                    }
                                    .blur(20.dp)
                            )
                        }
                        Image(
                            painter = loadedPainter,
                            contentDescription = loadedDescription,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        )
                    }
                }
            )
        } else {
            fallbackContent()
        }
    }
}

/**
 * Samples edge pixels along top/left and bottom/right borders to produce a cohesive 2-stop
 * gradient surround frame matching the cover art without external palette dependencies.
 */
internal fun extractSurroundGradient(drawable: Drawable): Pair<Color, Color>? = runCatching {
    val source = when (drawable) {
        is BitmapDrawable -> drawable.bitmap
        else -> {
            val w = drawable.intrinsicWidth.coerceIn(1, 64)
            val h = drawable.intrinsicHeight.coerceIn(1, 64)
            val created = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(created)
            drawable.setBounds(0, 0, w, h)
            drawable.draw(canvas)
            created
        }
    } ?: return@runCatching null

    if (source.isRecycled || source.width < 2 || source.height < 2) return@runCatching null
    val w = source.width
    val h = source.height
    val sampleCount = 8

    var r1 = 0L; var g1 = 0L; var b1 = 0L; var c1 = 0L
    var r2 = 0L; var g2 = 0L; var b2 = 0L; var c2 = 0L

    fun addPixel(pixel: Int, startBucket: Boolean) {
        val a = (pixel ushr 24) and 0xFF
        if (a < 180) return
        val r = (pixel ushr 16) and 0xFF
        val g = (pixel ushr 8) and 0xFF
        val b = pixel and 0xFF
        if (startBucket) {
            r1 += r; g1 += g; b1 += b; c1++
        } else {
            r2 += r; g2 += g; b2 += b; c2++
        }
    }

    for (i in 0 until sampleCount) {
        val x = ((w - 1) * i) / (sampleCount - 1)
        val y = ((h - 1) * i) / (sampleCount - 1)
        // Top + left edges feed the start color; bottom + right edges feed the end color.
        addPixel(source.getPixel(x, 0), startBucket = true)
        addPixel(source.getPixel(0, y), startBucket = true)
        addPixel(source.getPixel(x, h - 1), startBucket = false)
        addPixel(source.getPixel(w - 1, y), startBucket = false)
    }

    if (c1 == 0L && c2 == 0L) return@runCatching null
    val start = if (c1 > 0L) {
        Color((r1 / c1).toInt(), (g1 / c1).toInt(), (b1 / c1).toInt())
    } else {
        Color((r2 / c2).toInt(), (g2 / c2).toInt(), (b2 / c2).toInt())
    }
    val end = if (c2 > 0L) {
        Color((r2 / c2).toInt(), (g2 / c2).toInt(), (b2 / c2).toInt())
    } else {
        start
    }
    start to end
}.getOrNull()

/**
 * Displays an original article image (featured or inline) preserving its natural aspect ratio
 * with a shimmer loading placeholder and optional fallback only when genuinely unavailable.
 */
@Composable
fun OriginalArticleImage(
    imageUrl: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    fallbackContent: (@Composable () -> Unit)? = null
) {
    if (!imageUrl.startsWith("https://") && !imageUrl.startsWith("http://")) {
        fallbackContent?.invoke()
        return
    }
    val context = LocalContext.current
    val request = remember(context, imageUrl) {
        ImageRequest.Builder(context)
            .data(imageUrl)
            .crossfade(true)
            .build()
    }
    SubcomposeAsyncImage(
        model = request,
        contentDescription = contentDescription,
        contentScale = ContentScale.FillWidth,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(cornerRadius)),
        loading = {
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 164.dp)
                    .clip(RoundedCornerShape(cornerRadius))
                    .sxShimmer()
            )
        },
        error = {
            fallbackContent?.invoke()
        }
    )
}
