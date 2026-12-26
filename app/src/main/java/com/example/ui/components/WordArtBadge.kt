package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Compatibility shim delegating every legacy `WordArtBadge` call directly to
 * the emoji-free, zero-hardcoded-hex Neo-Brutalist SVG renderer [NeoSvgBadge].
 */
@Composable
fun WordArtBadge(
    artKey: String,
    wordFallback: String = "",
    size: Dp = 84.dp,
    monochrome: Boolean = false,
    modifier: Modifier = Modifier
) {
    NeoSvgBadge(
        artKey = artKey,
        wordFallback = wordFallback,
        size = size,
        monochrome = monochrome,
        modifier = modifier
    )
}
