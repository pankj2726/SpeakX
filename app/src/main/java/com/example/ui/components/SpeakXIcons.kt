package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Unified editorial outline iconography for SpeakX.
 * All icons share a 24x24 viewport, uniform 1.8f stroke weight, and round caps/joins.
 */
object SpeakXIcons {

    private fun outlineIcon(
        name: String,
        strokeWidth: Float = 1.8f,
        block: PathBuilder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block
        )
    }.build()

    private fun filledIcon(
        name: String,
        block: PathBuilder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = SolidColor(Color.Black),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.5f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathFillType = PathFillType.NonZero,
            pathBuilder = block
        )
    }.build()

    val Sparkles: ImageVector by lazy {
        outlineIcon("SpeakXSparkles") {
            moveTo(12f, 3f)
            lineTo(13.9f, 8.6f)
            lineTo(19.5f, 10.5f)
            lineTo(13.9f, 12.4f)
            lineTo(12f, 18f)
            lineTo(10.1f, 12.4f)
            lineTo(4.5f, 10.5f)
            lineTo(10.1f, 8.6f)
            close()
            moveTo(19f, 16f)
            lineTo(19.7f, 17.8f)
            lineTo(21.5f, 18.5f)
            lineTo(19.7f, 19.2f)
            lineTo(19f, 21f)
            lineTo(18.3f, 19.2f)
            lineTo(16.5f, 18.5f)
            lineTo(18.3f, 17.8f)
            close()
        }
    }

    val Play: ImageVector by lazy {
        outlineIcon("SpeakXPlay") {
            moveTo(7f, 5f)
            lineTo(19f, 12f)
            lineTo(7f, 19f)
            close()
        }
    }

    val Stop: ImageVector by lazy {
        outlineIcon("SpeakXStop") {
            moveTo(7f, 7f)
            lineTo(17f, 7f)
            lineTo(17f, 17f)
            lineTo(7f, 17f)
            close()
        }
    }

    val Pause: ImageVector by lazy {
        outlineIcon("SpeakXPause") {
            moveTo(8f, 6f); lineTo(10.5f, 6f); lineTo(10.5f, 18f); lineTo(8f, 18f); close()
            moveTo(13.5f, 6f); lineTo(16f, 6f); lineTo(16f, 18f); lineTo(13.5f, 18f); close()
        }
    }

    val VolumeUp: ImageVector by lazy {
        outlineIcon("SpeakXVolumeUp") {
            moveTo(11f, 5f)
            lineTo(6f, 9f)
            lineTo(3f, 9f)
            lineTo(3f, 15f)
            lineTo(6f, 15f)
            lineTo(11f, 19f)
            close()
            moveTo(15.5f, 8.5f)
            curveTo(16.8f, 9.8f, 16.8f, 14.2f, 15.5f, 15.5f)
            moveTo(18.5f, 6f)
            curveTo(21f, 8.8f, 21f, 15.2f, 18.5f, 18f)
        }
    }

    val Mic: ImageVector by lazy {
        outlineIcon("SpeakXMic") {
            moveTo(12f, 3f)
            curveTo(10.3f, 3f, 9f, 4.3f, 9f, 6f)
            lineTo(9f, 11f)
            curveTo(9f, 12.7f, 10.3f, 14f, 12f, 14f)
            curveTo(13.7f, 14f, 15f, 12.7f, 15f, 11f)
            lineTo(15f, 6f)
            curveTo(15f, 4.3f, 13.7f, 3f, 12f, 3f)
            close()
            moveTo(5.5f, 11f)
            curveTo(5.5f, 14.6f, 8.4f, 17.5f, 12f, 17.5f)
            curveTo(15.6f, 17.5f, 18.5f, 14.6f, 18.5f, 11f)
            moveTo(12f, 17.5f)
            lineTo(12f, 21f)
            moveTo(8.5f, 21f)
            lineTo(15.5f, 21f)
        }
    }

    val MicOff: ImageVector by lazy {
        outlineIcon("SpeakXMicOff") {
            moveTo(9f, 9.5f)
            lineTo(9f, 11f)
            curveTo(9f, 12.7f, 10.3f, 14f, 12f, 14f)
            curveTo(12.6f, 14f, 13.2f, 13.8f, 13.7f, 13.5f)
            moveTo(15f, 10.5f)
            lineTo(15f, 6f)
            curveTo(15f, 4.3f, 13.7f, 3f, 12f, 3f)
            curveTo(10.8f, 3f, 9.7f, 3.7f, 9.3f, 4.8f)
            moveTo(5.5f, 11f)
            curveTo(5.5f, 14.6f, 8.4f, 17.5f, 12f, 17.5f)
            curveTo(13.6f, 17.5f, 15.1f, 16.9f, 16.2f, 15.9f)
            moveTo(12f, 17.5f); lineTo(12f, 21f)
            moveTo(8.5f, 21f); lineTo(15.5f, 21f)
            moveTo(4f, 4f); lineTo(20f, 20f)
        }
    }

    val Phone: ImageVector by lazy {
        outlineIcon("SpeakXPhone") {
            moveTo(20f, 16.5f)
            lineTo(20f, 19.2f)
            curveTo(20f, 20.2f, 19.2f, 21f, 18.2f, 21f)
            curveTo(9.8f, 20.4f, 3.6f, 14.2f, 3f, 5.8f)
            curveTo(3f, 4.8f, 3.8f, 4f, 4.8f, 4f)
            lineTo(7.5f, 4f)
            curveTo(8.3f, 4f, 9f, 4.6f, 9.2f, 5.4f)
            lineTo(9.8f, 8.1f)
            curveTo(9.9f, 8.7f, 9.7f, 9.4f, 9.2f, 9.8f)
            lineTo(7.8f, 11f)
            curveTo(9f, 13.3f, 10.7f, 15f, 13f, 16.2f)
            lineTo(14.2f, 14.8f)
            curveTo(14.6f, 14.3f, 15.3f, 14.1f, 15.9f, 14.2f)
            lineTo(18.6f, 14.8f)
            curveTo(19.4f, 15f, 20f, 15.7f, 20f, 16.5f)
            close()
        }
    }

    val PhoneOff: ImageVector by lazy {
        outlineIcon("SpeakXPhoneOff") {
            moveTo(4.2f, 14.6f)
            curveTo(8.6f, 10.5f, 15.4f, 10.5f, 19.8f, 14.6f)
            lineTo(21.4f, 13f)
            curveTo(21.8f, 12.6f, 21.8f, 11.9f, 21.4f, 11.4f)
            curveTo(16.2f, 6.8f, 7.8f, 6.8f, 2.6f, 11.4f)
            curveTo(2.2f, 11.9f, 2.2f, 12.6f, 2.6f, 13f)
            close()
            moveTo(7f, 14.8f); lineTo(5f, 16.5f)
            moveTo(17f, 14.8f); lineTo(19f, 16.5f)
        }
    }

    val Captions: ImageVector by lazy {
        outlineIcon("SpeakXCaptions") {
            moveTo(4f, 5f); lineTo(20f, 5f)
            curveTo(21.1f, 5f, 22f, 5.9f, 22f, 7f)
            lineTo(22f, 17f)
            curveTo(22f, 18.1f, 21.1f, 19f, 20f, 19f)
            lineTo(4f, 19f)
            curveTo(2.9f, 19f, 2f, 18.1f, 2f, 17f)
            lineTo(2f, 7f)
            curveTo(2f, 5.9f, 2.9f, 5f, 4f, 5f)
            close()
            moveTo(6.5f, 10f); lineTo(11f, 10f)
            moveTo(13.5f, 10f); lineTo(17.5f, 10f)
            moveTo(6.5f, 14f); lineTo(13.5f, 14f)
            moveTo(16f, 14f); lineTo(17.5f, 14f)
        }
    }

    val Keyboard: ImageVector by lazy {
        outlineIcon("SpeakXKeyboard") {
            moveTo(3f, 6f); lineTo(21f, 6f)
            curveTo(21.6f, 6f, 22f, 6.4f, 22f, 7f)
            lineTo(22f, 17f)
            curveTo(22f, 17.6f, 21.6f, 18f, 21f, 18f)
            lineTo(3f, 18f)
            curveTo(2.4f, 18f, 2f, 17.6f, 2f, 17f)
            lineTo(2f, 7f)
            curveTo(2f, 6.4f, 2.4f, 6f, 3f, 6f)
            close()
            moveTo(6f, 10f); lineTo(7f, 10f)
            moveTo(10f, 10f); lineTo(11f, 10f)
            moveTo(14f, 10f); lineTo(15f, 10f)
            moveTo(18f, 10f); lineTo(19f, 10f)
            moveTo(8f, 14f); lineTo(16f, 14f)
        }
    }

    val Sliders: ImageVector by lazy {
        outlineIcon("SpeakXSliders") {
            moveTo(4f, 7f); lineTo(20f, 7f)
            moveTo(9f, 5f); lineTo(9f, 9f)
            moveTo(4f, 12f); lineTo(20f, 12f)
            moveTo(15f, 10f); lineTo(15f, 14f)
            moveTo(4f, 17f); lineTo(20f, 17f)
            moveTo(10f, 15f); lineTo(10f, 19f)
        }
    }

    val Search: ImageVector by lazy {
        outlineIcon("SpeakXSearch") {
            moveTo(17.5f, 11f)
            arcTo(6.5f, 6.5f, 0f, true, true, 4.5f, 11f)
            arcTo(6.5f, 6.5f, 0f, true, true, 17.5f, 11f)
            moveTo(16f, 16f); lineTo(20.5f, 20.5f)
        }
    }

    val ArrowForward: ImageVector by lazy {
        outlineIcon("SpeakXArrowForward") {
            moveTo(5f, 12f); lineTo(19f, 12f)
            moveTo(13.5f, 6.5f); lineTo(19f, 12f); lineTo(13.5f, 17.5f)
        }
    }

    val ArrowBack: ImageVector by lazy {
        outlineIcon("SpeakXArrowBack") {
            moveTo(19f, 12f); lineTo(5f, 12f)
            moveTo(10.5f, 6.5f); lineTo(5f, 12f); lineTo(10.5f, 17.5f)
        }
    }

    val ChevronRight: ImageVector by lazy {
        outlineIcon("SpeakXChevronRight") {
            moveTo(9f, 6f); lineTo(15f, 12f); lineTo(9f, 18f)
        }
    }

    val ExpandMore: ImageVector by lazy {
        outlineIcon("SpeakXExpandMore") {
            moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f)
        }
    }

    val ExpandLess: ImageVector by lazy {
        outlineIcon("SpeakXExpandLess") {
            moveTo(6f, 15f); lineTo(12f, 9f); lineTo(18f, 15f)
        }
    }

    val NorthEast: ImageVector by lazy {
        outlineIcon("SpeakXNorthEast") {
            moveTo(7f, 17f); lineTo(17f, 7f)
            moveTo(9f, 7f); lineTo(17f, 7f); lineTo(17f, 15f)
        }
    }

    val Edit: ImageVector by lazy {
        outlineIcon("SpeakXEdit") {
            moveTo(4f, 20f); lineTo(8.2f, 19.2f); lineTo(19.2f, 8.2f)
            curveTo(19.8f, 7.6f, 19.8f, 6.6f, 19.2f, 6f)
            lineTo(18f, 4.8f)
            curveTo(17.4f, 4.2f, 16.4f, 4.2f, 15.8f, 4.8f)
            lineTo(4.8f, 15.8f)
            close()
            moveTo(13.5f, 7.1f); lineTo(16.9f, 10.5f)
        }
    }

    val BookmarkFilled: ImageVector by lazy {
        filledIcon("SpeakXBookmarkFilled") {
            moveTo(6f, 4f); lineTo(18f, 4f)
            lineTo(18f, 20f); lineTo(12f, 15.5f); lineTo(6f, 20f)
            close()
        }
    }

    val BookmarkOutline: ImageVector by lazy {
        outlineIcon("SpeakXBookmarkOutline") {
            moveTo(6f, 4f); lineTo(18f, 4f)
            lineTo(18f, 20f); lineTo(12f, 15.5f); lineTo(6f, 20f)
            close()
        }
    }

    val BookmarkAdd: ImageVector by lazy {
        outlineIcon("SpeakXBookmarkAdd") {
            moveTo(17f, 20f); lineTo(11f, 15.8f); lineTo(5f, 20f); lineTo(5f, 6f)
            curveTo(5f, 4.9f, 5.9f, 4f, 7f, 4f); lineTo(12f, 4f)
            moveTo(17f, 4f); lineTo(17f, 10f)
            moveTo(14f, 7f); lineTo(20f, 7f)
        }
    }

    val Refresh: ImageVector by lazy {
        outlineIcon("SpeakXRefresh") {
            moveTo(20f, 11f)
            arcTo(8f, 8f, 0f, false, false, 6.2f, 6.5f)
            lineTo(4f, 8.5f)
            moveTo(4f, 4f); lineTo(4f, 8.5f); lineTo(8.5f, 8.5f)
            moveTo(4f, 13f)
            arcTo(8f, 8f, 0f, false, false, 17.8f, 17.5f)
            lineTo(20f, 15.5f)
        }
    }

    val CheckCircle: ImageVector by lazy {
        outlineIcon("SpeakXCheckCircle") {
            moveTo(21f, 12f)
            arcTo(9f, 9f, 0f, true, true, 3f, 12f)
            arcTo(9f, 9f, 0f, true, true, 21f, 12f)
            moveTo(8.5f, 12.2f); lineTo(11f, 14.7f); lineTo(15.8f, 9.5f)
        }
    }

    val RadioUnchecked: ImageVector by lazy {
        outlineIcon("SpeakXRadioUnchecked") {
            moveTo(20.5f, 12f)
            arcTo(8.5f, 8.5f, 0f, true, true, 3.5f, 12f)
            arcTo(8.5f, 8.5f, 0f, true, true, 20.5f, 12f)
        }
    }

    val Close: ImageVector by lazy {
        outlineIcon("SpeakXClose") {
            moveTo(6f, 6f); lineTo(18f, 18f)
            moveTo(18f, 6f); lineTo(6f, 18f)
        }
    }

    val DeleteOutline: ImageVector by lazy {
        outlineIcon("SpeakXDeleteOutline") {
            moveTo(4f, 7f); lineTo(20f, 7f)
            moveTo(9f, 7f); lineTo(9f, 4.5f); lineTo(15f, 4.5f); lineTo(15f, 7f)
            moveTo(6.5f, 7f); lineTo(7.5f, 19.5f); lineTo(16.5f, 19.5f); lineTo(17.5f, 7f)
            moveTo(10f, 11f); lineTo(10f, 16f)
            moveTo(14f, 11f); lineTo(14f, 16f)
        }
    }

    val DeleteForever: ImageVector by lazy {
        outlineIcon("SpeakXDeleteForever") {
            moveTo(4f, 7f); lineTo(20f, 7f)
            moveTo(9f, 7f); lineTo(9f, 4.5f); lineTo(15f, 4.5f); lineTo(15f, 7f)
            moveTo(6.5f, 7f); lineTo(7.5f, 19.5f); lineTo(16.5f, 19.5f); lineTo(17.5f, 7f)
            moveTo(10f, 11f); lineTo(14f, 15f)
            moveTo(14f, 11f); lineTo(10f, 15f)
        }
    }

    val Download: ImageVector by lazy {
        outlineIcon("SpeakXDownload") {
            moveTo(12f, 4f); lineTo(12f, 15f)
            moveTo(7.5f, 11f); lineTo(12f, 15.5f); lineTo(16.5f, 11f)
            moveTo(4f, 19f); lineTo(20f, 19f)
        }
    }

    val Logout: ImageVector by lazy {
        outlineIcon("SpeakXLogout") {
            moveTo(14f, 4f); lineTo(5f, 4f); lineTo(5f, 20f); lineTo(14f, 20f)
            moveTo(10f, 12f); lineTo(20f, 12f)
            moveTo(16.5f, 8.5f); lineTo(20f, 12f); lineTo(16.5f, 15.5f)
        }
    }

    val School: ImageVector by lazy {
        outlineIcon("SpeakXSchool") {
            moveTo(2f, 9.5f); lineTo(12f, 4.5f); lineTo(22f, 9.5f); lineTo(12f, 14.5f); close()
            moveTo(6f, 12f); lineTo(6f, 17f)
            curveTo(6f, 18.7f, 8.7f, 20f, 12f, 20f)
            curveTo(15.3f, 20f, 18f, 18.7f, 18f, 17f)
            lineTo(18f, 12f)
            moveTo(22f, 10f); lineTo(22f, 16f)
        }
    }

    val Timer: ImageVector by lazy {
        outlineIcon("SpeakXTimer") {
            moveTo(9f, 3f); lineTo(15f, 3f)
            moveTo(20f, 13f)
            arcTo(8f, 8f, 0f, true, true, 4f, 13f)
            arcTo(8f, 8f, 0f, true, true, 20f, 13f)
            moveTo(12f, 13f); lineTo(15.5f, 9.5f)
        }
    }

    val Layers: ImageVector by lazy {
        outlineIcon("SpeakXLayers") {
            moveTo(12f, 3f); lineTo(21f, 8f); lineTo(12f, 13f); lineTo(3f, 8f); close()
            moveTo(3f, 12.5f); lineTo(12f, 17.5f); lineTo(21f, 12.5f)
            moveTo(3f, 16.5f); lineTo(12f, 21.5f); lineTo(21f, 16.5f)
        }
    }

    val MenuBook: ImageVector by lazy {
        outlineIcon("SpeakXMenuBook") {
            moveTo(2f, 6f)
            curveTo(6f, 4.5f, 9.5f, 5f, 12f, 7f)
            curveTo(14.5f, 5f, 18f, 4.5f, 22f, 6f)
            lineTo(22f, 18.5f)
            curveTo(18f, 17f, 14.5f, 17.5f, 12f, 19.5f)
            curveTo(9.5f, 17.5f, 6f, 17f, 2f, 18.5f)
            close()
            moveTo(12f, 7f); lineTo(12f, 19.5f)
        }
    }

    val Assessment: ImageVector by lazy {
        outlineIcon("SpeakXAssessment") {
            moveTo(4f, 4f); lineTo(20f, 4f); lineTo(20f, 20f); lineTo(4f, 20f); close()
            moveTo(8f, 16f); lineTo(8f, 12f)
            moveTo(12f, 16f); lineTo(12f, 8.5f)
            moveTo(16f, 16f); lineTo(16f, 11f)
        }
    }

    val Face: ImageVector by lazy {
        outlineIcon("SpeakXFace") {
            moveTo(21f, 12f)
            arcTo(9f, 9f, 0f, true, true, 3f, 12f)
            arcTo(9f, 9f, 0f, true, true, 21f, 12f)
            moveTo(9f, 10f); lineTo(9f, 10.5f)
            moveTo(15f, 10f); lineTo(15f, 10.5f)
            moveTo(8.5f, 14.5f)
            curveTo(9.7f, 16.2f, 14.3f, 16.2f, 15.5f, 14.5f)
        }
    }

    val ErrorOutline: ImageVector by lazy {
        outlineIcon("SpeakXErrorOutline") {
            moveTo(21f, 12f)
            arcTo(9f, 9f, 0f, true, true, 3f, 12f)
            arcTo(9f, 9f, 0f, true, true, 21f, 12f)
            moveTo(12f, 8f); lineTo(12f, 13f)
            moveTo(12f, 16.2f); lineTo(12f, 16.5f)
        }
    }

    val Check: ImageVector by lazy {
        outlineIcon("SpeakXCheck") {
            moveTo(5f, 12.5f); lineTo(10f, 17.5f); lineTo(19f, 7f)
        }
    }

    val Send: ImageVector by lazy {
        outlineIcon("SpeakXSend") {
            moveTo(21f, 3f); lineTo(10f, 14f)
            moveTo(21f, 3f); lineTo(14.5f, 21f); lineTo(10f, 14f); lineTo(3f, 9.5f); close()
        }
    }

    val RecordVoiceOver: ImageVector by lazy {
        outlineIcon("SpeakXRecordVoiceOver") {
            moveTo(12f, 9f)
            arcTo(3.5f, 3.5f, 0f, true, true, 5f, 9f)
            arcTo(3.5f, 3.5f, 0f, true, true, 12f, 9f)
            moveTo(3f, 19.5f)
            curveTo(3.5f, 16.8f, 6f, 15.5f, 8.5f, 15.5f)
            curveTo(11f, 15.5f, 13.5f, 16.8f, 14f, 19.5f)
            moveTo(16f, 7f); curveTo(17.5f, 8.5f, 17.5f, 11.5f, 16f, 13f)
            moveTo(19f, 5f); curveTo(21.5f, 7.8f, 21.5f, 12.2f, 19f, 15f)
        }
    }

    val ContentCopy: ImageVector by lazy {
        outlineIcon("SpeakXContentCopy") {
            moveTo(9f, 9f); lineTo(20f, 9f); lineTo(20f, 20f); lineTo(9f, 20f); close()
            moveTo(15f, 9f); lineTo(15f, 4f); lineTo(4f, 4f); lineTo(4f, 15f); lineTo(9f, 15f)
        }
    }

    val DeleteSweep: ImageVector by lazy {
        outlineIcon("SpeakXDeleteSweep") {
            moveTo(3f, 7f); lineTo(15f, 7f)
            moveTo(7f, 7f); lineTo(7f, 4.5f); lineTo(11f, 4.5f); lineTo(11f, 7f)
            moveTo(5f, 7f); lineTo(5.8f, 19f); lineTo(12.2f, 19f); lineTo(13f, 7f)
            moveTo(16f, 11f); lineTo(21f, 11f)
            moveTo(16f, 15f); lineTo(20f, 15f)
            moveTo(16f, 19f); lineTo(19f, 19f)
        }
    }

    val Visibility: ImageVector by lazy {
        outlineIcon("SpeakXVisibility") {
            moveTo(2.5f, 12f)
            curveTo(5f, 7.2f, 9f, 5.5f, 12f, 5.5f)
            curveTo(15f, 5.5f, 19f, 7.2f, 21.5f, 12f)
            curveTo(19f, 16.8f, 15f, 18.5f, 12f, 18.5f)
            curveTo(9f, 18.5f, 5f, 16.8f, 2.5f, 12f)
            close()
            moveTo(14.8f, 12f)
            arcTo(2.8f, 2.8f, 0f, true, true, 9.2f, 12f)
            arcTo(2.8f, 2.8f, 0f, true, true, 14.8f, 12f)
        }
    }

    val Shield: ImageVector by lazy {
        outlineIcon("SpeakXShield") {
            moveTo(12f, 3f)
            lineTo(19.5f, 6f)
            lineTo(19.5f, 11.5f)
            curveTo(19.5f, 16.2f, 16.3f, 19.6f, 12f, 21f)
            curveTo(7.7f, 19.6f, 4.5f, 16.2f, 4.5f, 11.5f)
            lineTo(4.5f, 6f)
            close()
        }
    }

    val NavHome: ImageVector by lazy {
        outlineIcon("SpeakXNavHome") {
            moveTo(3.5f, 10.5f)
            lineTo(12f, 3.5f)
            lineTo(20.5f, 10.5f)
            lineTo(20.5f, 20f)
            lineTo(14.5f, 20f)
            lineTo(14.5f, 14.5f)
            lineTo(9.5f, 14.5f)
            lineTo(9.5f, 20f)
            lineTo(3.5f, 20f)
            close()
        }
    }

    val NavLearn: ImageVector by lazy {
        outlineIcon("SpeakXNavLearn") {
            moveTo(2.5f, 6f)
            curveTo(6.2f, 4.6f, 9.6f, 5f, 12f, 7f)
            curveTo(14.4f, 5f, 17.8f, 4.6f, 21.5f, 6f)
            lineTo(21.5f, 18.5f)
            curveTo(17.8f, 17f, 14.4f, 17.4f, 12f, 19.2f)
            curveTo(9.6f, 17.4f, 6.2f, 17f, 2.5f, 18.5f)
            close()
            moveTo(12f, 7f); lineTo(12f, 19.2f)
        }
    }

    val NavPractice: ImageVector by lazy {
        outlineIcon("SpeakXNavPractice") {
            moveTo(6.5f, 7.5f)
            lineTo(17.5f, 7.5f)
            curveTo(19.8f, 7.5f, 21.5f, 9.4f, 21.5f, 12f)
            lineTo(21f, 16.5f)
            curveTo(20.8f, 18f, 19.4f, 19f, 18f, 18.4f)
            lineTo(15.2f, 16.5f)
            lineTo(8.8f, 16.5f)
            lineTo(6f, 18.4f)
            curveTo(4.6f, 19f, 3.2f, 18f, 3f, 16.5f)
            lineTo(2.5f, 12f)
            curveTo(2.5f, 9.4f, 4.2f, 7.5f, 6.5f, 7.5f)
            close()
            moveTo(6.5f, 12f); lineTo(9.5f, 12f)
            moveTo(8f, 10.5f); lineTo(8f, 13.5f)
            moveTo(15.5f, 11.2f); lineTo(15.6f, 11.2f)
            moveTo(17.5f, 12.8f); lineTo(17.6f, 12.8f)
        }
    }

    val NavProfile: ImageVector by lazy {
        outlineIcon("SpeakXNavProfile") {
            moveTo(15.5f, 8f)
            arcTo(3.5f, 3.5f, 0f, true, true, 8.5f, 8f)
            arcTo(3.5f, 3.5f, 0f, true, true, 15.5f, 8f)
            moveTo(4.5f, 20f)
            curveTo(5.3f, 16.4f, 8.4f, 14.5f, 12f, 14.5f)
            curveTo(15.6f, 14.5f, 18.7f, 16.4f, 19.5f, 20f)
        }
    }

    val Bell: ImageVector by lazy {
        outlineIcon("SpeakXBell") {
            moveTo(18f, 15f)
            lineTo(18f, 10f)
            curveTo(18f, 6.7f, 15.3f, 4f, 12f, 4f)
            curveTo(8.7f, 4f, 6f, 6.7f, 6f, 10f)
            lineTo(6f, 15f)
            lineTo(4f, 17.5f)
            lineTo(20f, 17.5f)
            close()
            moveTo(10f, 19.5f)
            curveTo(10.6f, 20.5f, 13.4f, 20.5f, 14f, 19.5f)
        }
    }

    val ArrowDown: ImageVector by lazy {
        outlineIcon("SpeakXArrowDown") {
            moveTo(12f, 5f); lineTo(12f, 19f)
            moveTo(6.5f, 13.5f); lineTo(12f, 19f); lineTo(17.5f, 13.5f)
        }
    }
}
