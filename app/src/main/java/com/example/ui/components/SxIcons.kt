package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Sx

/** Thin outline icon set for SpeakX: 24 x 24 viewport, round caps and joins. */
object SxIcons {

    private fun outline(name: String, stroke: Float = 1.6f, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = stroke,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = block
            )
        }.build()

    private fun filled(name: String, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Black),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = block
            )
        }.build()

    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        moveTo(cx + r, cy)
        arcTo(r, r, 0f, true, true, cx - r, cy)
        arcTo(r, r, 0f, true, true, cx + r, cy)
    }

    private fun PathBuilder.roundRect(l: Float, t: Float, r: Float, b: Float, rad: Float) {
        moveTo(l + rad, t)
        lineTo(r - rad, t)
        arcTo(rad, rad, 0f, false, true, r, t + rad)
        lineTo(r, b - rad)
        arcTo(rad, rad, 0f, false, true, r - rad, b)
        lineTo(l + rad, b)
        arcTo(rad, rad, 0f, false, true, l, b - rad)
        lineTo(l, t + rad)
        arcTo(rad, rad, 0f, false, true, l + rad, t)
        close()
    }

    /** Official 4-color Google "G" mark (24x24 viewport) using Theme.kt brand tokens. */
    val GoogleG: ImageVector by lazy {
        ImageVector.Builder("GoogleG", 24.dp, 24.dp, 24f, 24f).apply {
            addPath(
                pathData = PathParser().parsePathString(
                    "M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z"
                ).toNodes(),
                fill = SolidColor(Sx.GoogleBlue)
            )
            addPath(
                pathData = PathParser().parsePathString(
                    "M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z"
                ).toNodes(),
                fill = SolidColor(Sx.GoogleGreen)
            )
            addPath(
                pathData = PathParser().parsePathString(
                    "M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l2.85-2.22.81-.62z"
                ).toNodes(),
                fill = SolidColor(Sx.GoogleYellow)
            )
            addPath(
                pathData = PathParser().parsePathString(
                    "M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z"
                ).toNodes(),
                fill = SolidColor(Sx.GoogleRed)
            )
        }.build()
    }

    val ChevronLeft: ImageVector by lazy {
        outline("ChevronLeft", 1.8f) { moveTo(14.5f, 5.5f); lineTo(8f, 12f); lineTo(14.5f, 18.5f) }
    }

    val ChevronRight: ImageVector by lazy {
        outline("ChevronRight") { moveTo(9.5f, 6f); lineTo(15.5f, 12f); lineTo(9.5f, 18f) }
    }

    val ArrowRight: ImageVector by lazy {
        outline("ArrowRight", 1.4f) {
            moveTo(4f, 12f); lineTo(20f, 12f)
            moveTo(15.5f, 7.5f); lineTo(20f, 12f); lineTo(15.5f, 16.5f)
        }
    }

    val ArrowUp: ImageVector by lazy {
        outline("ArrowUp") {
            moveTo(12f, 19f); lineTo(12f, 5f)
            moveTo(6.5f, 10.5f); lineTo(12f, 5f); lineTo(17.5f, 10.5f)
        }
    }

    val Close: ImageVector by lazy {
        outline("Close", 1.8f) { moveTo(6.5f, 6.5f); lineTo(17.5f, 17.5f); moveTo(17.5f, 6.5f); lineTo(6.5f, 17.5f) }
    }

    val Check: ImageVector by lazy {
        outline("Check", 2.2f) { moveTo(6f, 12.5f); lineTo(10.2f, 16.5f); lineTo(18f, 8f) }
    }

    val Bell: ImageVector by lazy {
        outline("Bell") {
            moveTo(18f, 15.5f); lineTo(18f, 10.5f)
            curveTo(18f, 7f, 15.3f, 4.5f, 12f, 4.5f)
            curveTo(8.7f, 4.5f, 6f, 7f, 6f, 10.5f)
            lineTo(6f, 15.5f); lineTo(4.5f, 17.5f); lineTo(19.5f, 17.5f); close()
            moveTo(10.5f, 20.5f); curveTo(11.2f, 21.2f, 12.8f, 21.2f, 13.5f, 20.5f)
        }
    }

    val Chat: ImageVector by lazy {
        outline("Chat") {
            moveTo(5.5f, 5f); lineTo(18.5f, 5f)
            arcTo(1.5f, 1.5f, 0f, false, true, 20f, 6.5f)
            lineTo(20f, 15f)
            arcTo(1.5f, 1.5f, 0f, false, true, 18.5f, 16.5f)
            lineTo(9f, 16.5f); lineTo(5.5f, 19.5f); lineTo(5.5f, 16.5f)
            arcTo(1.5f, 1.5f, 0f, false, true, 4f, 15f)
            lineTo(4f, 6.5f)
            arcTo(1.5f, 1.5f, 0f, false, true, 5.5f, 5f)
            close()
        }
    }

    val ChatDots: ImageVector by lazy {
        outline("ChatDots") {
            moveTo(5.5f, 4.5f); lineTo(18.5f, 4.5f)
            arcTo(1.5f, 1.5f, 0f, false, true, 20f, 6f)
            lineTo(20f, 15f)
            arcTo(1.5f, 1.5f, 0f, false, true, 18.5f, 16.5f)
            lineTo(9f, 16.5f); lineTo(5.5f, 19.8f); lineTo(5.5f, 16.5f)
            arcTo(1.5f, 1.5f, 0f, false, true, 4f, 15f)
            lineTo(4f, 6f)
            arcTo(1.5f, 1.5f, 0f, false, true, 5.5f, 4.5f)
            close()
            moveTo(8.5f, 10.5f); lineTo(8.6f, 10.5f)
            moveTo(12f, 10.5f); lineTo(12.1f, 10.5f)
            moveTo(15.5f, 10.5f); lineTo(15.6f, 10.5f)
        }
    }

    val Home: ImageVector by lazy {
        outline("Home") {
            moveTo(4f, 10.5f); lineTo(12f, 4f); lineTo(20f, 10.5f); lineTo(20f, 19.5f)
            lineTo(14.5f, 19.5f); lineTo(14.5f, 14f); lineTo(9.5f, 14f); lineTo(9.5f, 19.5f)
            lineTo(4f, 19.5f); close()
        }
    }

    val Book: ImageVector by lazy {
        outline("Book") {
            moveTo(3f, 5.5f); lineTo(9f, 5.5f)
            curveTo(10.7f, 5.5f, 12f, 6.8f, 12f, 8.5f)
            lineTo(12f, 19.5f)
            curveTo(12f, 18.4f, 11.1f, 17.5f, 10f, 17.5f)
            lineTo(3f, 17.5f); close()
            moveTo(21f, 5.5f); lineTo(15f, 5.5f)
            curveTo(13.3f, 5.5f, 12f, 6.8f, 12f, 8.5f)
            lineTo(12f, 19.5f)
            curveTo(12f, 18.4f, 12.9f, 17.5f, 14f, 17.5f)
            lineTo(21f, 17.5f); close()
        }
    }

    val CheckSquare: ImageVector by lazy {
        outline("CheckSquare") {
            roundRect(4.5f, 4.5f, 19.5f, 19.5f, 2.5f)
            moveTo(8.5f, 12.2f); lineTo(11f, 14.7f); lineTo(15.5f, 9.5f)
        }
    }

    val Person: ImageVector by lazy {
        outline("Person") {
            circle(12f, 8.5f, 3.5f)
            moveTo(5f, 20f)
            curveTo(5.6f, 16.6f, 8.5f, 15f, 12f, 15f)
            curveTo(15.5f, 15f, 18.4f, 16.6f, 19f, 20f)
        }
    }

    val BarChart: ImageVector by lazy {
        outline("BarChart") {
            moveTo(4f, 4.5f); lineTo(4f, 19.5f); lineTo(20f, 19.5f)
            moveTo(8.5f, 16f); lineTo(8.5f, 11f)
            moveTo(12.5f, 16f); lineTo(12.5f, 8f)
            moveTo(16.5f, 16f); lineTo(16.5f, 12.5f)
        }
    }

    val Sliders: ImageVector by lazy {
        outline("Sliders") {
            moveTo(4f, 7f); lineTo(9f, 7f); moveTo(13f, 7f); lineTo(20f, 7f); circle(11f, 7f, 2f)
            moveTo(4f, 12f); lineTo(13f, 12f); moveTo(17f, 12f); lineTo(20f, 12f); circle(15f, 12f, 2f)
            moveTo(4f, 17f); lineTo(7f, 17f); moveTo(11f, 17f); lineTo(20f, 17f); circle(9f, 17f, 2f)
        }
    }

    val Mic: ImageVector by lazy {
        outline("Mic") {
            roundRect(9f, 3.5f, 15f, 14f, 3f)
            moveTo(5.5f, 11f)
            curveTo(5.5f, 14.6f, 8.4f, 17.5f, 12f, 17.5f)
            curveTo(15.6f, 17.5f, 18.5f, 14.6f, 18.5f, 11f)
            moveTo(12f, 17.5f); lineTo(12f, 20.5f)
        }
    }

    val MicOff: ImageVector by lazy {
        outline("MicOff") {
            moveTo(9f, 9.5f); lineTo(9f, 11f)
            curveTo(9f, 12.7f, 10.3f, 14f, 12f, 14f)
            curveTo(12.7f, 14f, 13.3f, 13.8f, 13.8f, 13.4f)
            moveTo(15f, 10.5f); lineTo(15f, 6.5f)
            curveTo(15f, 4.8f, 13.7f, 3.5f, 12f, 3.5f)
            curveTo(10.8f, 3.5f, 9.8f, 4.2f, 9.3f, 5.2f)
            moveTo(5.5f, 11f)
            curveTo(5.5f, 14.6f, 8.4f, 17.5f, 12f, 17.5f)
            curveTo(13.6f, 17.5f, 15f, 16.9f, 16.2f, 16f)
            moveTo(18.2f, 12.8f); curveTo(18.4f, 12.2f, 18.5f, 11.6f, 18.5f, 11f)
            moveTo(12f, 17.5f); lineTo(12f, 20.5f)
            moveTo(4.5f, 4.5f); lineTo(19.5f, 19.5f)
        }
    }

    val Wave: ImageVector by lazy {
        outline("Wave", 1.8f) {
            moveTo(5f, 10.5f); lineTo(5f, 13.5f)
            moveTo(8.5f, 7.5f); lineTo(8.5f, 16.5f)
            moveTo(12f, 4.5f); lineTo(12f, 19.5f)
            moveTo(15.5f, 7.5f); lineTo(15.5f, 16.5f)
            moveTo(19f, 10.5f); lineTo(19f, 13.5f)
        }
    }

    /** Custom mic-wave SVG glyph for the circular Live tab button. */
    val MicWave: ImageVector by lazy {
        outline("MicWave", 1.9f) {
            moveTo(4f, 10f); lineTo(4f, 14f)
            moveTo(7.5f, 7.5f); lineTo(7.5f, 16.5f)
            roundRect(10.2f, 4.5f, 13.8f, 13.5f, 1.8f)
            moveTo(12f, 15.8f); lineTo(12f, 19.5f)
            moveTo(16.5f, 7.5f); lineTo(16.5f, 16.5f)
            moveTo(20f, 10f); lineTo(20f, 14f)
        }
    }

    val Lock: ImageVector by lazy {
        outline("Lock", 1.7f) {
            roundRect(5f, 11f, 19f, 20f, 2.2f)
            moveTo(8.5f, 11f); lineTo(8.5f, 8f)
            arcTo(3.5f, 3.5f, 0f, false, true, 15.5f, 8f)
            lineTo(15.5f, 11f)
        }
    }

    val Heart: ImageVector by lazy {
        outline("Heart", 1.7f) {
            moveTo(12f, 19.5f)
            curveTo(6.5f, 15.5f, 4f, 12.2f, 4f, 8.8f)
            arcTo(4.2f, 4.2f, 0f, false, true, 12f, 6.8f)
            arcTo(4.2f, 4.2f, 0f, false, true, 20f, 8.8f)
            curveTo(20f, 12.2f, 17.5f, 15.5f, 12f, 19.5f)
            close()
        }
    }

    val HeartFilled: ImageVector by lazy {
        filled("HeartFilled") {
            moveTo(12f, 19.5f)
            curveTo(6.5f, 15.5f, 4f, 12.2f, 4f, 8.8f)
            arcTo(4.2f, 4.2f, 0f, false, true, 12f, 6.8f)
            arcTo(4.2f, 4.2f, 0f, false, true, 20f, 8.8f)
            curveTo(20f, 12.2f, 17.5f, 15.5f, 12f, 19.5f)
            close()
        }
    }

    val Bookmark: ImageVector by lazy {
        outline("Bookmark", 1.7f) {
            moveTo(6.5f, 4.5f); lineTo(17.5f, 4.5f)
            lineTo(17.5f, 20f); lineTo(12f, 15.8f); lineTo(6.5f, 20f); close()
        }
    }

    val BookmarkFilled: ImageVector by lazy {
        filled("BookmarkFilled") {
            moveTo(6.5f, 4.5f); lineTo(17.5f, 4.5f)
            lineTo(17.5f, 20f); lineTo(12f, 15.8f); lineTo(6.5f, 20f); close()
        }
    }

    val Accessibility: ImageVector by lazy {
        outline("Accessibility") {
            circle(12f, 12f, 8.5f)
            moveTo(12f, 7.6f); lineTo(12.1f, 7.6f)
            moveTo(8f, 10f); lineTo(16f, 10f)
            moveTo(12f, 10f); lineTo(12f, 13.5f)
            moveTo(9.8f, 17f); lineTo(12f, 13.5f); lineTo(14.2f, 17f)
        }
    }

    val Shield: ImageVector by lazy {
        outline("Shield") {
            moveTo(12f, 3.5f); lineTo(19f, 6f); lineTo(19f, 11.5f)
            curveTo(19f, 16f, 16f, 19.3f, 12f, 20.5f)
            curveTo(8f, 19.3f, 5f, 16f, 5f, 11.5f)
            lineTo(5f, 6f); close()
        }
    }

    val Card: ImageVector by lazy {
        outline("Card") {
            roundRect(3.5f, 6f, 20.5f, 18f, 2f)
            moveTo(3.5f, 10f); lineTo(20.5f, 10f)
        }
    }

    val Logout: ImageVector by lazy {
        outline("Logout") {
            moveTo(10f, 4.5f); lineTo(6f, 4.5f)
            arcTo(1.5f, 1.5f, 0f, false, false, 4.5f, 6f)
            lineTo(4.5f, 18f)
            arcTo(1.5f, 1.5f, 0f, false, false, 6f, 19.5f)
            lineTo(10f, 19.5f)
            moveTo(10f, 12f); lineTo(20f, 12f)
            moveTo(16.5f, 8.5f); lineTo(20f, 12f); lineTo(16.5f, 15.5f)
        }
    }

    val Volume: ImageVector by lazy {
        outline("Volume") {
            moveTo(11.5f, 6f); lineTo(7.5f, 9.5f); lineTo(4.5f, 9.5f); lineTo(4.5f, 14.5f)
            lineTo(7.5f, 14.5f); lineTo(11.5f, 18f); close()
            moveTo(15f, 9.5f); curveTo(16.2f, 10.8f, 16.2f, 13.2f, 15f, 14.5f)
            moveTo(17.5f, 7f); curveTo(20f, 9.8f, 20f, 14.2f, 17.5f, 17f)
        }
    }

    val Pen: ImageVector by lazy {
        outline("Pen") {
            moveTo(4.5f, 19.5f); lineTo(5.5f, 15f); lineTo(15f, 5.5f)
            curveTo(15.8f, 4.7f, 17f, 4.7f, 17.8f, 5.5f)
            lineTo(18.5f, 6.2f)
            curveTo(19.3f, 7f, 19.3f, 8.2f, 18.5f, 9f)
            lineTo(9f, 18.5f); close()
            moveTo(13.5f, 7f); lineTo(17f, 10.5f)
            moveTo(4.5f, 19.5f); lineTo(8.5f, 15.5f)
        }
    }

    val Play: ImageVector by lazy {
        filled("Play") { moveTo(8.5f, 6f); lineTo(18f, 12f); lineTo(8.5f, 18f); close() }
    }

    val Pause: ImageVector by lazy {
        filled("Pause") {
            moveTo(8f, 6.5f); lineTo(10f, 6.5f); lineTo(10f, 17.5f); lineTo(8f, 17.5f); close()
            moveTo(14f, 6.5f); lineTo(16f, 6.5f); lineTo(16f, 17.5f); lineTo(14f, 17.5f); close()
        }
    }

    val Search: ImageVector by lazy {
        outline("Search", stroke = 1.9f) {
            moveTo(11f, 4f)
            curveTo(14.866f, 4f, 18f, 7.134f, 18f, 11f)
            curveTo(18f, 14.866f, 14.866f, 18f, 11f, 18f)
            curveTo(7.134f, 18f, 4f, 14.866f, 4f, 11f)
            curveTo(4f, 7.134f, 7.134f, 4f, 11f, 4f)
            close()
            moveTo(16.2f, 16.2f); lineTo(20.5f, 20.5f)
        }
    }

    // Exact `lineArt` bottom navigation vectors from `SpeakX-Line-Art (1).html`
    fun navHome(active: Boolean): ImageVector = outline("NavHome_${active}", if (active) 2.0f else 1.8f) {
        moveTo(3f, 10f); lineTo(12f, 3f); lineTo(21f, 10f); lineTo(21f, 21f)
        lineTo(14f, 21f); lineTo(14f, 14f); lineTo(10f, 14f); lineTo(10f, 21f)
        lineTo(3f, 21f); close()
    }

    fun navLearn(active: Boolean): ImageVector = outline("NavLearn_${active}", if (active) 2.0f else 1.8f) {
        moveTo(12f, 6f)
        curveTo(9f, 4.5f, 6f, 4f, 2f, 4f)
        lineTo(2f, 19f)
        curveTo(6f, 19f, 9f, 19.5f, 12f, 21f)
        curveTo(15f, 19.5f, 18f, 19f, 22f, 19f)
        lineTo(22f, 4f)
        curveTo(18f, 4f, 15f, 4.5f, 12f, 6f)
        close()
        moveTo(12f, 6f); lineTo(12f, 21f)
    }

    fun navLive(active: Boolean): ImageVector = outline("NavLive_${active}", if (active) 2.0f else 1.8f) {
        moveTo(3f, 10f); lineTo(3f, 14f)
        moveTo(7.5f, 6f); lineTo(7.5f, 18f)
        moveTo(12f, 3f); lineTo(12f, 21f)
        moveTo(16.5f, 7f); lineTo(16.5f, 17f)
        moveTo(21f, 10f); lineTo(21f, 14f)
    }

    fun navPractice(active: Boolean): ImageVector = outline("NavPractice_${active}", if (active) 2.0f else 1.8f) {
        roundRect(3f, 3f, 21f, 21f, 3f)
        moveTo(7.5f, 12f); lineTo(10.5f, 15f); lineTo(16.5f, 9f)
    }

    fun navProfile(active: Boolean): ImageVector = outline("NavProfile_${active}", if (active) 2.0f else 1.8f) {
        circle(12f, 7f, 4f)
        moveTo(4f, 21f)
        curveTo(4f, 17f, 7.5f, 15f, 12f, 15f)
        curveTo(16.5f, 15f, 20f, 17f, 20f, 21f)
    }

    val HangUp: ImageVector by lazy {
        filled("HangUp") {
            moveTo(3f, 12f)
            quadTo(12f, 5f, 21f, 12f)
            lineTo(22f, 16f)
            quadTo(22f, 17f, 20f, 17f)
            lineTo(16f, 16f)
            lineTo(15f, 13f)
            quadTo(12f, 12f, 9f, 13f)
            lineTo(8f, 16f)
            lineTo(4f, 17f)
            quadTo(2f, 17f, 2f, 16f)
            close()
        }
    }

    val Tiles: ImageVector by lazy {
        outline("Tiles", 1.75f) {
            roundRect(3f, 3f, 10f, 10f, 2f)
            roundRect(14f, 3f, 21f, 10f, 2f)
            roundRect(3f, 14f, 10f, 21f, 2f)
            roundRect(14f, 14f, 21f, 21f, 2f)
        }
    }

    val Refresh: ImageVector by lazy {
        outline("Refresh", 1.75f) {
            moveTo(20f, 7f)
            arcTo(9f, 9f, 0f, true, false, 21f, 16f)
            moveTo(20f, 2f); lineTo(20f, 7f); lineTo(15f, 7f)
        }
    }

    val SendUp: ImageVector by lazy {
        outline("SendUp", 2.0f) {
            moveTo(12f, 20f); lineTo(12f, 4f)
            moveTo(5f, 11f); lineTo(12f, 4f); lineTo(19f, 11f)
        }
    }

    val Sun: ImageVector by lazy {
        outline("Sun", 1.8f) {
            circle(12f, 12f, 4.5f)
            moveTo(12f, 2f); lineTo(12f, 4.5f)
            moveTo(12f, 19.5f); lineTo(12f, 22f)
            moveTo(2f, 12f); lineTo(4.5f, 12f)
            moveTo(19.5f, 12f); lineTo(22f, 12f)
            moveTo(4.9f, 4.9f); lineTo(6.7f, 6.7f)
            moveTo(17.3f, 17.3f); lineTo(19.1f, 19.1f)
            moveTo(4.9f, 19.1f); lineTo(6.7f, 17.3f)
            moveTo(17.3f, 6.7f); lineTo(19.1f, 4.9f)
        }
    }

    val Moon: ImageVector by lazy {
        outline("Moon", 1.8f) {
            moveTo(20f, 14.5f)
            arcTo(8.5f, 8.5f, 0f, false, true, 9.5f, 4f)
            arcTo(8.5f, 8.5f, 0f, true, false, 20f, 14.5f)
            close()
        }
    }
}
