package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalReducedMotion

private val SkyDayBg = Color(0xFF99D8FF)
private val SkyNightBg = Color(0xFF35366E)
private val SkyRimDay = Color(0xFF1B1A19)
private val SkyRimNight = Color(0xFFBDBCE4)
private val SkyInk = Color(0xFF1B1A19)
private val SkyCloudDay = Color(0xFFFFFDF4)
private val SkyHillLight = Color(0xFF70C689)
private val SkyHillTeal = Color(0xFF41A99A)
private val SkySunFill = Color(0xFFFFCF33)
private val SkySunCheek = Color(0xFFED7550)
private val SkyMoonFill = Color(0xFFFFF3BF)
private val SkyMoonCheek = Color(0xFFF3A477)
private val SkyStarGold = Color(0xFFFFDA65)
private val SkyStarSoft = Color(0xFFFFDD64)
private val SkyStarWhite = Color(0xFFFFF9DD)
private val SkyDotWhite = Color(0xFFFFF9DF)
private val SkyNightCloudBack = Color(0xFF9694E6)
private val SkyNightCloudFront = Color(0xFFD6CEFF)
private val SkyEase = CubicBezierEasing(0.3f, 0f, 0.16f, 1f)

/**
 * Exact 92×44 illustrated Sky Horizon Day/Night switch translated pixel-for-pixel from
 * `skySwitch()` in `SpeakX-Line-Art (1).html`.
 */
@Composable
fun ThemeToggleSwitch(
    isDark: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current

    val progress by animateFloatAsState(
        targetValue = if (isDark) 1f else 0f,
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 620, easing = SkyEase),
        label = "sky_switch_progress"
    )
    val skyColor by animateColorAsState(
        targetValue = if (isDark) SkyNightBg else SkyDayBg,
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 550),
        label = "sky_switch_paper"
    )
    val rimColor by animateColorAsState(
        targetValue = if (isDark) SkyRimNight else SkyRimDay,
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 520),
        label = "sky_switch_rim"
    )

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Switch,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggle()
                }
            )
            .semantics {
                contentDescription = if (isDark) "Switch to light mode" else "Switch to dark mode"
                stateDescription = if (isDark) "Dark mode" else "Light mode"
            }
            .testTag("theme_toggle")
            .padding(vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(width = 92.dp, height = 44.dp)) {
            val sx = size.width / 92f
            val sy = size.height / 44f
            fun p(x: Float, y: Float) = Offset(x * sx, y * sy)
            val sUnit = (sx + sy) / 2f

            val clipRound = Path().apply {
                addRoundRect(
                    RoundRect(
                        left = 1f * sx,
                        top = 1f * sy,
                        right = 91f * sx,
                        bottom = 43f * sy,
                        cornerRadius = CornerRadius(21f * sUnit, 21f * sUnit)
                    )
                )
            }

            clipPath(clipRound) {
                // Background sky fill
                drawRect(color = skyColor)

                // DAY LAYER (clouds, birds, rolling hills)
                val dayAlpha = (1f - progress * 1.45f).coerceIn(0f, 1f)
                if (dayAlpha > 0.01f) {
                    val dayShiftY = progress * 10f * sy
                    withTransform({ translate(0f, dayShiftY) }) {
                        // Top cloud: M38 20 c0-3 2-5 6-5 0-4 3-7 7-7 5 0 7 3 8 7 3-1 6 2 6 5 Z
                        val cloud1 = Path().apply {
                            moveTo(38f * sx, 20f * sy)
                            cubicTo(38f * sx, 17f * sy, 40f * sx, 15f * sy, 44f * sx, 15f * sy)
                            cubicTo(44f * sx, 11f * sy, 47f * sx, 8f * sy, 51f * sx, 8f * sy)
                            cubicTo(56f * sx, 8f * sy, 58f * sx, 11f * sy, 59f * sx, 15f * sy)
                            cubicTo(62f * sx, 14f * sy, 65f * sx, 17f * sy, 65f * sx, 20f * sy)
                            close()
                        }
                        drawPath(cloud1, SkyCloudDay.copy(alpha = dayAlpha))
                        drawPath(cloud1, SkyInk.copy(alpha = dayAlpha), style = Stroke(1.35f * sUnit, cap = StrokeCap.Round, join = StrokeJoin.Round))

                        // Two birds: M68 11 q3-1 5 3 1-4 5-4  &  M60 27 q2-1 4 2 1-3 4-3
                        val birds = Path().apply {
                            moveTo(68f * sx, 11f * sy)
                            quadraticTo(71f * sx, 10f * sy, 73f * sx, 14f * sy)
                            quadraticTo(74f * sx, 10f * sy, 78f * sx, 10f * sy)
                            moveTo(60f * sx, 27f * sy)
                            quadraticTo(62f * sx, 26f * sy, 64f * sx, 29f * sy)
                            quadraticTo(65f * sx, 26f * sy, 68f * sx, 26f * sy)
                        }
                        drawPath(birds, SkyInk.copy(alpha = dayAlpha), style = Stroke(1.6f * sUnit, cap = StrokeCap.Round, join = StrokeJoin.Round))

                        // Lower cloud: M69 32 q0-5 6-5 c1-7 11-9 14-2 l5 1 v7 Z
                        val cloud2 = Path().apply {
                            moveTo(69f * sx, 32f * sy)
                            quadraticTo(69f * sx, 27f * sy, 75f * sx, 27f * sy)
                            cubicTo(76f * sx, 20f * sy, 86f * sx, 18f * sy, 89f * sx, 25f * sy)
                            lineTo(94f * sx, 26f * sy)
                            lineTo(94f * sx, 33f * sy)
                            close()
                        }
                        drawPath(cloud2, SkyCloudDay.copy(alpha = dayAlpha))
                        drawPath(cloud2, SkyInk.copy(alpha = dayAlpha), style = Stroke(1.35f * sUnit, cap = StrokeCap.Round, join = StrokeJoin.Round))

                        // Back green hill: M31 46 Q42 27 67 35 Q86 29 95 37 V46
                        val hill1 = Path().apply {
                            moveTo(31f * sx, 46f * sy)
                            quadraticTo(42f * sx, 27f * sy, 67f * sx, 35f * sy)
                            quadraticTo(86f * sx, 29f * sy, 95f * sx, 37f * sy)
                            lineTo(95f * sx, 46f * sy)
                            close()
                        }
                        drawPath(hill1, SkyHillLight.copy(alpha = dayAlpha))
                        drawPath(hill1, SkyInk.copy(alpha = dayAlpha), style = Stroke(1.35f * sUnit, cap = StrokeCap.Round, join = StrokeJoin.Round))

                        // Front teal hill: M48 46 q19-17 49-10 v10
                        val hill2 = Path().apply {
                            moveTo(48f * sx, 46f * sy)
                            quadraticTo(67f * sx, 29f * sy, 97f * sx, 36f * sy)
                            lineTo(97f * sx, 46f * sy)
                            close()
                        }
                        drawPath(hill2, SkyHillTeal.copy(alpha = dayAlpha))
                        drawPath(hill2, SkyInk.copy(alpha = dayAlpha), style = Stroke(1.35f * sUnit, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }

                // NIGHT LAYER (gold stars, sparkles, dots, lilac clouds)
                val nightAlpha = ((progress - 0.15f) / 0.85f).coerceIn(0f, 1f)
                if (nightAlpha > 0.01f) {
                    val nightShiftY = (1f - progress) * -10f * sy
                    withTransform({ translate(0f, nightShiftY) }) {
                        // Two 4-point gold stars
                        val star1 = Path().apply {
                            moveTo(22f * sx, 6f * sy); lineTo(24f * sx, 11f * sy); lineTo(29f * sx, 13f * sy)
                            lineTo(24f * sx, 15f * sy); lineTo(22f * sx, 21f * sy); lineTo(20f * sx, 15f * sy)
                            lineTo(15f * sx, 13f * sy); lineTo(20f * sx, 11f * sy); close()
                        }
                        drawPath(star1, SkyStarGold.copy(alpha = nightAlpha))
                        drawPath(star1, SkyInk.copy(alpha = nightAlpha), style = Stroke(1.1f * sUnit, join = StrokeJoin.Round))

                        val star2 = Path().apply {
                            moveTo(47f * sx, 13f * sy); lineTo(48.8f * sx, 18f * sy); lineTo(53.5f * sx, 19.6f * sy)
                            lineTo(48.8f * sx, 21.5f * sy); lineTo(47f * sx, 26.5f * sy); lineTo(45.2f * sx, 21.5f * sy)
                            lineTo(40.5f * sx, 19.6f * sy); lineTo(45.2f * sx, 18f * sy); close()
                        }
                        drawPath(star2, SkyStarGold.copy(alpha = nightAlpha))
                        drawPath(star2, SkyInk.copy(alpha = nightAlpha), style = Stroke(1.1f * sUnit, join = StrokeJoin.Round))

                        // Cross-stars & dots
                        val cross = Path().apply {
                            moveTo(34f * sx, 8f * sy); lineTo(34f * sx, 13f * sy)
                            moveTo(31.5f * sx, 10.5f * sy); lineTo(36.5f * sx, 10.5f * sy)
                            moveTo(10f * sx, 22f * sy); lineTo(10f * sx, 26f * sy)
                            moveTo(8f * sx, 24f * sy); lineTo(12f * sx, 24f * sy)
                        }
                        drawPath(cross, SkyStarWhite.copy(alpha = nightAlpha), style = Stroke(1.6f * sUnit, cap = StrokeCap.Round))
                        drawCircle(SkyDotWhite.copy(alpha = nightAlpha), 1.3f * sUnit, p(29f, 23f))
                        drawCircle(SkyDotWhite.copy(alpha = nightAlpha), 1.2f * sUnit, p(55f, 9f))
                        drawCircle(SkyDotWhite.copy(alpha = nightAlpha), 1.0f * sUnit, p(18f, 28f))

                        // Night clouds
                        val nCloud1 = Path().apply {
                            moveTo(-2f * sx, 37f * sy)
                            quadraticTo(4f * sx, 27f * sy, 15f * sx, 33f * sy)
                            cubicTo(17f * sx, 28f * sy, 26f * sx, 27f * sy, 29f * sx, 34f * sy)
                            quadraticTo(39f * sx, 33f * sy, 41f * sx, 45f * sy)
                            lineTo(-2f * sx, 45f * sy)
                            close()
                        }
                        drawPath(nCloud1, SkyNightCloudBack.copy(alpha = nightAlpha))
                        drawPath(nCloud1, SkyInk.copy(alpha = nightAlpha), style = Stroke(1.35f * sUnit, cap = StrokeCap.Round, join = StrokeJoin.Round))

                        val nCloud2 = Path().apply {
                            moveTo(22f * sx, 46f * sy)
                            quadraticTo(24f * sx, 37f * sy, 33f * sx, 37f * sy)
                            cubicTo(35f * sx, 29f * sy, 45f * sx, 28f * sy, 50f * sx, 34f * sy)
                            quadraticTo(58f * sx, 30f * sy, 62f * sx, 37f * sy)
                            lineTo(69f * sx, 46f * sy)
                            close()
                        }
                        drawPath(nCloud2, SkyNightCloudFront.copy(alpha = nightAlpha))
                        drawPath(nCloud2, SkyInk.copy(alpha = nightAlpha), style = Stroke(1.35f * sUnit, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }

                // SLIDING PLANET (Sun ↔ Moon, translateX 0 -> 48)
                withTransform({ translate(progress * 48f * sx, 0f) }) {
                    // Smiling Sun
                    val sunAlpha = (1f - progress * 1.4f).coerceIn(0f, 1f)
                    if (sunAlpha > 0.01f) {
                        val sunScale = 1f - progress * 0.45f
                        withTransform({
                            rotate(progress * 80f, pivot = p(22f, 22f))
                            scale(sunScale, sunScale, pivot = p(22f, 22f))
                        }) {
                            val rays = Path().apply {
                                moveTo(22f * sx, 4f * sy); lineTo(22f * sx, 7f * sy)
                                moveTo(22f * sx, 37f * sy); lineTo(22f * sx, 40f * sy)
                                moveTo(4f * sx, 22f * sy); lineTo(7f * sx, 22f * sy)
                                moveTo(37f * sx, 22f * sy); lineTo(40f * sx, 22f * sy)
                                moveTo(9.5f * sx, 9.5f * sy); lineTo(11.7f * sx, 11.7f * sy)
                                moveTo(32.3f * sx, 32.3f * sy); lineTo(34.5f * sx, 34.5f * sy)
                                moveTo(34.5f * sx, 9.5f * sy); lineTo(32.3f * sx, 11.7f * sy)
                                moveTo(11.7f * sx, 32.3f * sy); lineTo(9.5f * sx, 34.5f * sy)
                            }
                            drawPath(rays, SkyInk.copy(alpha = sunAlpha), style = Stroke(2f * sUnit, cap = StrokeCap.Round))
                            drawCircle(SkySunFill.copy(alpha = sunAlpha), 12.6f * sUnit, p(22f, 22f))
                            drawCircle(SkyInk.copy(alpha = sunAlpha), 12.6f * sUnit, p(22f, 22f), style = Stroke(1.7f * sUnit))
                            val face = Path().apply {
                                moveTo(16f * sx, 20f * sy); quadraticTo(17.5f * sx, 17.5f * sy, 19f * sx, 20f * sy)
                                moveTo(25f * sx, 20f * sy); quadraticTo(26.5f * sx, 17.5f * sy, 28f * sx, 20f * sy)
                                moveTo(19f * sx, 24f * sy); quadraticTo(22f * sx, 28f * sy, 25f * sx, 24f * sy)
                            }
                            drawPath(face, SkyInk.copy(alpha = sunAlpha), style = Stroke(1.6f * sUnit, cap = StrokeCap.Round))
                            val cheeks = Path().apply {
                                moveTo(14.5f * sx, 23f * sy); lineTo(16.5f * sx, 23f * sy)
                                moveTo(27.5f * sx, 23f * sy); lineTo(29.5f * sx, 23f * sy)
                            }
                            drawPath(cheeks, SkySunCheek.copy(alpha = sunAlpha), style = Stroke(2.6f * sUnit, cap = StrokeCap.Round))
                        }
                    }

                    // Smiling Crescent Moon + companion star
                    val moonAlpha = ((progress - 0.1f) / 0.9f).coerceIn(0f, 1f)
                    if (moonAlpha > 0.01f) {
                        val moonScale = 0.55f + 0.45f * progress
                        withTransform({
                            rotate((1f - progress) * -50f, pivot = p(22f, 22f))
                            scale(moonScale, moonScale, pivot = p(22f, 22f))
                        }) {
                            val moonPath = Path().apply {
                                moveTo(25f * sx, 6f * sy)
                                // Outer left/bottom crescent arc approximating SVG A16 16 0 1 0 13 22
                                cubicTo(8f * sx, 4f * sy, 4f * sx, 24f * sy, 16f * sx, 34f * sy)
                                cubicTo(25f * sx, 41f * sy, 36f * sx, 35f * sy, 38f * sx, 28f * sy)
                                // Inner crescent bite: C24 32 16 16 25 6
                                cubicTo(24f * sx, 32f * sy, 16f * sx, 16f * sy, 25f * sx, 6f * sy)
                                close()
                            }
                            drawPath(moonPath, SkyMoonFill.copy(alpha = moonAlpha))
                            drawPath(moonPath, SkyInk.copy(alpha = moonAlpha), style = Stroke(1.7f * sUnit, cap = StrokeCap.Round, join = StrokeJoin.Round))

                            val mFace = Path().apply {
                                moveTo(12f * sx, 21f * sy); quadraticTo(14f * sx, 24f * sy, 16f * sx, 21f * sy)
                                moveTo(17f * sx, 27f * sy); quadraticTo(19f * sx, 29f * sy, 21f * sx, 27f * sy)
                            }
                            drawPath(mFace, SkyInk.copy(alpha = moonAlpha), style = Stroke(1.6f * sUnit, cap = StrokeCap.Round))
                            drawLine(
                                SkyMoonCheek.copy(alpha = moonAlpha),
                                p(12f, 25f),
                                p(14f, 25f),
                                strokeWidth = 2.6f * sUnit,
                                cap = StrokeCap.Round
                            )
                            val companionStar = Path().apply {
                                moveTo(31f * sx, 9f * sy); lineTo(32.6f * sx, 13.3f * sy); lineTo(37f * sx, 15f * sy)
                                lineTo(32.6f * sx, 16.6f * sy); lineTo(31f * sx, 21f * sy); lineTo(29.4f * sx, 16.6f * sy)
                                lineTo(25f * sx, 15f * sy); lineTo(29.4f * sx, 13.3f * sy); close()
                            }
                            drawPath(companionStar, SkyStarSoft.copy(alpha = moonAlpha))
                            drawPath(companionStar, SkyInk.copy(alpha = moonAlpha), style = Stroke(1.1f * sUnit, join = StrokeJoin.Round))
                        }
                    }
                }
            }

            // Outer rounded horizon rim (`stroke-width: 2`)
            drawRoundRect(
                color = rimColor,
                topLeft = p(1f, 1f),
                size = androidx.compose.ui.geometry.Size(90f * sx, 42f * sy),
                cornerRadius = CornerRadius(21f * sUnit, 21f * sUnit),
                style = Stroke(width = 2f * sUnit)
            )
        }
    }
}
