package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * Semantic dual-theme palette resolved through [MaterialTheme.speakX].
 * Every UI component and screen reads from this instead of hardcoding light-only or dark-only tokens.
 */
@Immutable
data class SpeakXColors(
    val isDark: Boolean,
    val canvas: Color,
    val card: Color,
    val inset: Color,
    val hairline: Color,
    val controlBorder: Color,
    val ink: Color,
    val inkMuted: Color,
    val inkSubtle: Color,
    val accentFill: Color,
    val accentAction: Color,
    val onAccent: Color,
    val accentInk: Color,
    val accentSoft: Color,
    val goldFill: Color,
    val onGold: Color,
    val goldInk: Color,
    val goldSoft: Color,
    val emeraldFill: Color,
    val onEmerald: Color,
    val emeraldInk: Color,
    val emeraldSoft: Color,
    val roseFill: Color,
    val onRose: Color,
    val roseInk: Color,
    val roseSoft: Color,
    val skyFill: Color,
    val skyInk: Color,
    val skySoft: Color,
    val plumFill: Color,
    val plumInk: Color,
    val plumSoft: Color,
    val primaryActionBg: Color,
    val primaryActionFg: Color
)

val LightSpeakXColors = SpeakXColors(
    isDark = false,
    canvas = ParchmentCanvas,
    card = ParchmentCard,
    inset = ParchmentInset,
    hairline = ParchmentHairline,
    controlBorder = ParchmentControl,
    ink = InkPrimary,
    inkMuted = InkMuted,
    inkSubtle = InkSubtle,
    accentFill = LavenderBoardFill,
    accentAction = LavenderBoardFill,
    onAccent = InkPrimary,
    accentInk = LavenderTextLight,
    accentSoft = LavenderSoftLight,
    goldFill = OchreBoardFill,
    onGold = InkPrimary,
    goldInk = OchreTextLight,
    goldSoft = OchreSoftLight,
    emeraldFill = SageBoardFill,
    onEmerald = InkPrimary,
    emeraldInk = SageTextLight,
    emeraldSoft = SageSoftLight,
    roseFill = ClayBoardFill,
    onRose = InkPrimary,
    roseInk = ClayTextLight,
    roseSoft = ClaySoftLight,
    skyFill = SkyBoardFill,
    skyInk = SkyTextLight,
    skySoft = SkySoftLight,
    plumFill = LavenderBoardFill,
    plumInk = PlumTextLight,
    plumSoft = PlumSoftLight,
    primaryActionBg = DeepPlumPrimary,
    primaryActionFg = ParchmentCard
)

val DarkSpeakXColors = SpeakXColors(
    isDark = true,
    canvas = NightCanvas,
    card = NightCard,
    inset = NightInset,
    hairline = NightHairline,
    controlBorder = NightControl,
    ink = IvoryInk,
    inkMuted = IvoryMuted,
    inkSubtle = IvorySubtle,
    accentFill = LavenderFill,
    accentAction = LavenderAction,
    onAccent = NightCard,
    accentInk = LavenderInk,
    accentSoft = LavenderSoft,
    goldFill = GoldFill,
    onGold = NightCard,
    goldInk = GoldInk,
    goldSoft = GoldSoft,
    emeraldFill = EmeraldFill,
    onEmerald = NightCard,
    emeraldInk = EmeraldInk,
    emeraldSoft = EmeraldSoft,
    roseFill = RoseFill,
    onRose = NightCard,
    roseInk = RoseInk,
    roseSoft = RoseSoft,
    skyFill = SkyFill,
    skyInk = SkyFill,
    skySoft = SkySoft,
    plumFill = PlumFill,
    plumInk = PlumFill,
    plumSoft = PlumSoft,
    primaryActionBg = IvoryInk,
    primaryActionFg = NightCard
)

val DarkLiveSpeakXColors = DarkSpeakXColors.copy(
    canvas = ObsidianBg,
    card = ObsidianCard,
    inset = ObsidianSurface,
    hairline = ObsidianBorder,
    controlBorder = ObsidianControlBorder,
    ink = ObsidianInk,
    inkMuted = ObsidianMuted
)

val LocalSpeakXColors = staticCompositionLocalOf { LightSpeakXColors }

val MaterialTheme.speakX: SpeakXColors
    @Composable
    @ReadOnlyComposable
    get() = LocalSpeakXColors.current

/**
 * Light "Warm Parchment" scheme — featured across SpeakX editorial daylight surfaces.
 */
private val SpeakXLightColorScheme = lightColorScheme(
    primary = LavenderBoardFill,
    onPrimary = InkPrimary,
    primaryContainer = LavenderSoftLight,
    onPrimaryContainer = LavenderTextLight,
    secondary = SageBoardFill,
    onSecondary = InkPrimary,
    secondaryContainer = SageSoftLight,
    onSecondaryContainer = SageTextLight,
    tertiary = OchreBoardFill,
    onTertiary = InkPrimary,
    tertiaryContainer = OchreSoftLight,
    onTertiaryContainer = OchreTextLight,
    background = ParchmentCanvas,
    onBackground = InkPrimary,
    surface = ParchmentCard,
    onSurface = InkPrimary,
    surfaceVariant = ParchmentInset,
    onSurfaceVariant = InkMuted,
    outline = ParchmentControl,
    outlineVariant = ParchmentHairline,
    error = ClayBoardFill,
    onError = InkPrimary,
    errorContainer = ClaySoftLight,
    onErrorContainer = ClayTextLight
)

/**
 * Dark "Night Studio" scheme.
 */
private val SpeakXNightColorScheme = darkColorScheme(
    primary = LavenderAction,
    onPrimary = NightCard,
    primaryContainer = LavenderSoft,
    onPrimaryContainer = LavenderInk,
    secondary = EmeraldFill,
    onSecondary = NightCard,
    secondaryContainer = EmeraldSoft,
    onSecondaryContainer = IvoryInk,
    tertiary = GoldFill,
    onTertiary = NightCard,
    tertiaryContainer = GoldSoft,
    onTertiaryContainer = GoldInk,
    background = NightCanvas,
    onBackground = IvoryInk,
    surface = NightCard,
    onSurface = IvoryInk,
    surfaceVariant = NightInset,
    onSurfaceVariant = IvoryMuted,
    outline = NightControl,
    outlineVariant = NightHairline,
    error = RoseFill,
    onError = NightCard,
    errorContainer = RoseSoft,
    onErrorContainer = IvoryInk
)

/**
 * Deep "Live Studio" scheme for dark immersive live calls.
 */
private val SpeakXLiveColorScheme = darkColorScheme(
    primary = AuroraCyan,
    onPrimary = ObsidianBg,
    primaryContainer = ObsidianCard,
    onPrimaryContainer = ObsidianInk,
    secondary = AuroraEmerald,
    onSecondary = ObsidianBg,
    secondaryContainer = ObsidianCard,
    onSecondaryContainer = ObsidianInk,
    tertiary = GoldInk,
    onTertiary = NightCard,
    tertiaryContainer = ObsidianCard,
    onTertiaryContainer = ObsidianInk,
    background = ObsidianBg,
    onBackground = ObsidianInk,
    surface = ObsidianSurface,
    onSurface = ObsidianInk,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = ObsidianMuted,
    outline = ObsidianControlBorder,
    outlineVariant = ObsidianBorder,
    error = RoseFill,
    onError = ObsidianBg,
    errorContainer = RoseSoft,
    onErrorContainer = ObsidianInk
)

val SpeakXShapes: Shapes = SpeakXShapeScale

val LocalReducedMotionOverride = compositionLocalOf { false }

enum class AppThemeMode(val storageKey: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromStorage(raw: String?): AppThemeMode =
            entries.firstOrNull { it.storageKey.equals(raw, ignoreCase = true) } ?: LIGHT
    }
}

@Composable
fun prefersReducedMotion(): Boolean {
    if (LocalReducedMotionOverride.current) return true
    val context = LocalContext.current
    val contentResolver = context.contentResolver
    var systemReduced by remember(contentResolver) {
        mutableStateOf(
            try {
                Settings.Global.getFloat(
                    contentResolver,
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f
                ) == 0f
            } catch (_: Exception) {
                false
            }
        )
    }
    DisposableEffect(contentResolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                systemReduced = try {
                    Settings.Global.getFloat(
                        contentResolver,
                        Settings.Global.ANIMATOR_DURATION_SCALE,
                        1f
                    ) == 0f
                } catch (_: Exception) {
                    false
                }
            }
        }
        runCatching {
            contentResolver.registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
                false,
                observer
            )
        }
        onDispose {
            runCatching { contentResolver.unregisterContentObserver(observer) }
        }
    }
    return systemReduced
}

/**
 * The SpeakX dual theme. Respects [themeMode] (`System`, `Light`, `Dark`) and exposes
 * [MaterialTheme.speakX] semantic colors throughout the subtree.
 */
@Composable
fun SpeakXTheme(
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    immersive: Boolean = false,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    val speakXColors = when {
        !useDark -> LightSpeakXColors
        immersive -> DarkLiveSpeakXColors
        else -> DarkSpeakXColors
    }
    val m3Scheme = when {
        !useDark -> SpeakXLightColorScheme
        immersive -> SpeakXLiveColorScheme
        else -> SpeakXNightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        DisposableEffect(view, useDark) {
            val window = view.context.findActivity()?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            val previousLightStatus = controller?.isAppearanceLightStatusBars
            val previousLightNav = controller?.isAppearanceLightNavigationBars
            controller?.isAppearanceLightStatusBars = !useDark
            controller?.isAppearanceLightNavigationBars = !useDark
            onDispose {
                if (controller != null && previousLightStatus != null) {
                    controller.isAppearanceLightStatusBars = previousLightStatus
                }
                if (controller != null && previousLightNav != null) {
                    controller.isAppearanceLightNavigationBars = previousLightNav
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalReducedMotionOverride provides reducedMotion,
        LocalSpeakXColors provides speakXColors
    ) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = Typography,
            shapes = SpeakXShapes,
            content = content
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
