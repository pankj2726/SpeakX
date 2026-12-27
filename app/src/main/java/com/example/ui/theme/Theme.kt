package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.R

/**
 * SpeakX "journal" design system, measured from the 13 reference screens in
 * `design-references/` (1080 x 2400 px, i.e. 360 dp wide at 3x).
 */
object Sx {
    // Official SpeakX Colour Prototype surfaces (SpeakX_Colour_Prototype.html :root)
    val White = Color(0xFFFFFFFF)
    val Paper = Color(0xFFFDFCF9)
    val CardSoft = Color(0xFFFDFCF9)
    val HeroTop = Color(0xFFFCF9F4)
    val HeroBottom = Color(0xFFF2EEE6)
    val Well = Color(0xFFF2EEE6)
    val WellSoft = Color(0xFFF7F4ED)
    val Track = Color(0xFFE1DDD5)

    // Lines
    val Line = Color(0xFFE4E0D9)
    val LineStrong = Color(0xFFD5CFC2)
    val Divider = Color(0xFFE4E0D9)
    val Control = Color(0xFF8E8980)

    // Ink
    val Ink = Color(0xFF171714)
    val InkSoft = Color(0xFF413D39)
    val Muted = Color(0xFF6C6963)

    // Official Prototype Editorial Tints & Accents
    val Blue = Color(0xFF2B668A)
    val BlueInk = Color(0xFF2B668A)
    val BlueSoft = Color(0xFFE3EFF7)
    val BlueWash = Color(0xFFE3EFF7)
    val Green = Color(0xFF31774C)
    val GreenSoft = Color(0xFFDCEEE0)
    val Red = Color(0xFFA84032)
    val Gold = Color(0xFFF9B54A)
    val StoryChip = Color(0xFFF2EEE6)

    // Approved Prototype tokens (tile border, bottom shadow, pastel washes, coral orb & book covers)
    val ProtoWelcomeBg = Color(0xFFFCF9F4)
    val ProtoYellow = Color(0xFFFFF1BE)
    val ProtoLav = Color(0xFFEEE6F8)
    val ProtoTeal = Color(0xFFD9EFEC)
    val ProtoPink = Color(0xFFFAE2DC)
    val ProtoTileInk = Color(0xFF282620)
    val ProtoChoiceLine = Color(0xFFDFDBD2)
    val ProtoRadioBlue = Color(0xFF277FB3)
    val ProtoRadioIdle = Color(0xFFA9A49C)
    val ProtoCheckIdle = Color(0xFFB2ADA4)
    val ProtoStepBlue = Color(0xFF427B9C)
    val ProtoNavMuted = Color(0xFF6B675E)
    val ProtoBtnOutline = Color(0xFFBFBAB2)
    val ProtoBtnSoftLine = Color(0xFFDED8CD)
    val ProtoInputLine = Color(0xFFD9D4CA)
    val ProtoInputFocus = Color(0xFF76A9CA)
    val ProtoNoteLine = Color(0xFFE4DED3)
    val ProtoProgressInk = Color(0xFF1F1D19)
    val ProtoCorrectLine = Color(0xFF71A77C)
    val ProtoWrongLine = Color(0xFFD88F83)
    val ProtoAvatarBorder = Color(0xFFC4D9E7)
    val ProtoTutorAvatarBg = Color(0xFFFAEDDB)
    val ProtoEndBg = Color(0xFFFCE6E2)
    val ProtoEndInk = Color(0xFFC8473F)
    val ProtoHandle = Color(0xFFABA79F)
    val ProtoTabWell = Color(0xFFEEEAE3)
    val ProtoTabMuted = Color(0xFF534D45)
    val ProtoTabInk = Color(0xFF191714)
    val ProtoSwatchRing = Color(0xFF292622)
    val ProtoGreenInk = Color(0xFF254B35)
    val ProtoSheetBackdrop = Color(0x66171714)
    val ProtoBubbleMineLine = Color(0xFFD4E7D9)
    val ProtoComposeLine = Color(0xFFCDC8BF)
    val ProtoComposeFocus = Color(0xFF778F89)
    val ProtoSwitchOff = Color(0xFFCCCCCC)
    val ProtoSwitchOn = Color(0xFF36784E)
    val ProtoEndLink = Color(0xFFA74435)
    val ProtoReturnBg = Color(0xFFE0EDF5)
    val ProtoReturnInk = Color(0xFF235A7B)

    // Official Avatar Studio 8 Pastel Swatches (SpeakX_Avatar_Studio.html & SpeakX_Profile (2).html)
    val AvatarApricot = Color(0xFFFFE1AD)
    val AvatarSky = Color(0xFFBFDFFF)
    val AvatarMint = Color(0xFFB8ECD9)
    val AvatarRose = Color(0xFFF9C8D9)
    val AvatarLilac = Color(0xFFDACBFF)
    val AvatarCoral = Color(0xFFFFBFA6)
    val AvatarLemon = Color(0xFFFBEF91)
    val AvatarIce = Color(0xFFC9E7F3)

    // Official Live Tutor Pastel Portrait Stage Backgrounds (8 distinct Gemini voice tutors)
    val LiveStageKore = Color(0xFFFFE0D2)
    val LiveStageAoede = Color(0xFFFFECB6)
    val LiveStageCharon = Color(0xFFDAEEE7)
    val LiveStagePuck = Color(0xFFE9DFFF)
    val LiveStageZephyr = Color(0xFFFCE4F1)
    val LiveStageLeda = Color(0xFFE6F2D9)
    val LiveStageFenrir = Color(0xFFDCE9FF)
    val LiveStageOrus = Color(0xFFFFEAD5)

    val ProtoOrbCore = Color(0xFFFFE8BB)
    val ProtoOrbAmber = Color(0xFFF9B54A)
    val ProtoOrbCoral = Color(0xFFEF6D49)
    val ProtoOrbPeach = Color(0xFFF1AD79)
    val ProtoOrbDot1 = Color(0xFFCC4A26)
    val ProtoOrbDot2 = Color(0xFFEE7B24)
    val ProtoOrbDot3 = Color(0xFFF3B538)
    val ProtoOrbDot4 = Color(0xFFA33A1D)
    val ProtoOrbRing = Color(0xFFE5A87F)
    val ProtoCoverCream = Color(0xFFE6DEC3)
    val ProtoCoverCreamBorder = Color(0xFF5B604B)
    val ProtoCoverCreamInk = Color(0xFF514935)
    val ProtoCoverGreen = Color(0xFF456D56)
    val ProtoCoverGreenBorder = Color(0xFF214F37)
    val ProtoCoverCoral = Color(0xFFD98B76)
    val ProtoCoverCoralBorder = Color(0xFFA95B41)

    // Live voice (dark)
    val Night = Color(0xFF000000)
    val NightSurface = Color(0xFF161616)
    val NightLine = Color(0xFF2E2E2C)
    val NightChip = Color(0xFF061624)
    val NightChipLine = Color(0xFF103F66)
    val NightMuted = Color(0xFFA6A29C)
    val NightWave = Color(0xFF6B6B6B)
    val NightEndSurface = Color(0xFF1F1412)
    val NightEndLine = Color(0xFF4A2520)
    val NightEnd = Color(0xFFF07E6C)

    // Neo-Brutalist Learn & Grammar tokens (Sprint 4 D1-T1)
    val NeoInk = Color(0xFF141413)
    val NeoButter = Color(0xFFFFF3B0)
    val NeoLavender = Color(0xFFECE4FF)
    val NeoSage = Color(0xFFDDF3E4)
    val NeoPowder = Color(0xFFDCEEFF)
    val NeoCoral = Color(0xFFFFE2D9)
    val NeoLime = Color(0xFFEBF7C8)

    // Editorial accents & screen-specific surfaces consolidated from UI files
    val Terracotta = Color(0xFFE76F51)
    val TerracottaWash = Color(0xFFFAE2DC)
    val CreamCard = Color(0xFFF4ECD5)
    val CreamBorder = Color(0xFFE6DBC0)
    val CharcoalMuted = Color(0xFF5E5D59)
    val BarInactive = Color(0xFF30302E)
    val DangerWash = Color(0xFFFCEEEE)
    val NavyBanner = Color(0xFF1A283A)

    // Google brand mark colors
    val GoogleRed = Color(0xFFEA4335)
    val GoogleYellow = Color(0xFFFBBC05)
    val GoogleGreen = Color(0xFF34A853)
    val GoogleBlue = Color(0xFF4285F4)

    // Live Dual-Orb Acoustic Tokens (zero hardcoded hex in UI)
    val OrbCyan = Color(0xFF38BDF8)
    val OrbTeal = Color(0xFF14B8A6)
    val OrbViolet = Color(0xFF7C3AED)
    val OrbIndigo = Color(0xFF4F46E5)
    val OrbPeriwinkle = Color(0xFF6366F1)
    val OrbCoral = Color(0xFFF97316)
    val OrbIce = Color(0xFFE0F2FE)
    val OrbDepth = Color(0xFF0F2942)
    val OrbRim = Color(0xFF1D4ED8)
    val OrbSlateLight = Color(0xFFD1D5DB)
    val OrbSlateMid = Color(0xFF9CA3AF)
    val OrbSlateDark = Color(0xFF6B7280)
    val OrbSpark = Color(0xFFBAE6FD)

    // Cosmic Dust Vortex Tokens (09_LIVE — pin.it/7Ba5ymUIq "Dust Logo")
    val DustVoid = Color(0xFF000000)
    val DustSurface = Color(0xFF0D0D12)
    val DustBorder = Color(0xFF272733)
    val DustFrosted = Color(0xFF181822)
    val DustDangerBg = Color(0xFF291417)
    val DustDangerBorder = Color(0xFF5C262B)
    val DustDangerInk = Color(0xFFF88A82)
    val DustViolet = Color(0xFF7B2CBF)
    val DustPurple = Color(0xFF9D4EDD)
    val DustMagenta = Color(0xFFC77DFF)
    val DustIndigo = Color(0xFF3C096C)
    val DustCoolBlue = Color(0xFF5A4FCF)
    val DustLilac = Color(0xFFE0AAFF)
    val DustSpark = Color(0xFFF3D9FF)
    val DustMutedBright = Color(0xFF9CA3AF)
    val DustMutedMid = Color(0xFF6B7280)
    val DustMutedDim = Color(0xFF4B5563)
    val DustCaptionInk = Color(0xFFF5F3FF)
    val DustCaptionSub = Color(0xFFA1A1AA)

    // Pure White Light-Theme Iridescent Breathing Orb Tokens (09_LIVE — pin.it/wnCarNH5N)
    val LiveBg = Color(0xFFFFFFFF)
    val LiveSurface = Color(0xFFF8FAFC)
    val LiveBorder = Color(0xFFE2E8F0)
    val LiveInk = Color(0xFF0F172A)
    val LiveMuted = Color(0xFF64748B)
    val LiveCaption = Color(0xFF334155)
    val LiveMutedActiveBg = Color(0xFFEEF2FF)
    val LiveMutedActiveBorder = Color(0xFFC7D2FE)
    val LiveMutedActiveInk = Color(0xFF4F46E5)
    val LiveDangerBg = Color(0xFFFEF2F2)
    val LiveDangerBorder = Color(0xFFFECACA)
    val LiveDangerInk = Color(0xFFDC2626)

    // Iridescent Soap-Bubble Plasma Palette
    val IrisCyan = Color(0xFF67E8F9)
    val IrisAqua = Color(0xFF22D3EE)
    val IrisSky = Color(0xFF38BDF8)
    val IrisBlue = Color(0xFF3B82F6)
    val IrisIndigo = Color(0xFF4F46E5)
    val IrisViolet = Color(0xFF8B5CF6)
    val IrisOrchid = Color(0xFFA855F7)
    val IrisMagenta = Color(0xFFD946EF)
    val IrisPink = Color(0xFFEC4899)
    val IrisRose = Color(0xFFF49AC2)
    val IrisBlush = Color(0xFFFFF6FA)
    val IrisHaloBlue = Color(0xFFE0E7FF)
    val IrisHaloPink = Color(0xFFFCE7F3)
    val IrisShadow = Color(0xFFC4C9E2)
    val IrisMutedRim = Color(0xFFCBD5E1)
    val IrisMutedLobe = Color(0xFFE2E8F0)

    // Editorial ChatGPT Voice Mode Liquid Circle Palettes (v2.3.0 — calm, warm, zero neon confetti)
    // Kore: Serene Sky / Slate / Mist (classic ChatGPT Voice Mode look)
    val KoreDeep = Color(0xFF3B526B)
    val KoreMid = Color(0xFF5B82A6)
    val KoreBright = Color(0xFF8FB8DE)
    val KoreAccent = Color(0xFFC4DCF0)
    val KoreSpark = Color(0xFFF4F8FC)
    val KoreHalo = Color(0xFFE9F2FA)

    // Aoede: Calm Sage / Teal / Cloud
    val AoedeDeep = Color(0xFF2D5A54)
    val AoedeMid = Color(0xFF4B847B)
    val AoedeBright = Color(0xFF7EB0A3)
    val AoedeAccent = Color(0xFFAED3C9)
    val AoedeSpark = Color(0xFFF1F7F5)
    val AoedeHalo = Color(0xFFE4F0EC)

    // Charon: Editorial Ink / Steel / Indigo
    val CharonDeep = Color(0xFF1E293B)
    val CharonMid = Color(0xFF3F5175)
    val CharonBright = Color(0xFF6B7FA8)
    val CharonAccent = Color(0xFFA2B0CE)
    val CharonSpark = Color(0xFFF0F2F7)
    val CharonHalo = Color(0xFFE4E8F1)

    // Puck: SpeakX Warm Terracotta / Sand / Cream
    val PuckDeep = Color(0xFF8C4A32)
    val PuckMid = Color(0xFFC46D4E)
    val PuckBright = Color(0xFFE09F83)
    val PuckAccent = Color(0xFFF0C9B5)
    val PuckSpark = Color(0xFFFDF5F0)
    val PuckHalo = Color(0xFFF8EAE2)

    // Luminous Apple "hello" Neon Glass Ribbon Tokens (v2.6.0 — pin.it/17trAORyW)
    val HelloCyan = Color(0xFF00AEFF)
    val HelloBlue = Color(0xFF2563EB)
    val HelloViolet = Color(0xFF9333EA)
    val HelloMagenta = Color(0xFFD946EF)
    val HelloCoral = Color(0xFFFB4F68)
    val HelloOrange = Color(0xFFFF7A2F)
    val HelloAmber = Color(0xFFFFAA2B)

    // Full-Book Reader Night Surface Tokens (v2.3.0)
    val ReaderNightBg = Color(0xFF141413)
    val ReaderNightSurface = Color(0xFF1F1E1C)
    val ReaderNightInk = Color(0xFFF2EFE9)
    val ReaderNightMuted = Color(0xFFA9A39A)
    val ReaderNightLine = Color(0xFF32302C)

    // Extended Neo-Brutalist SVG Badge & Practice Accent Tokens
    val NeoCobalt = Color(0xFFBFDBFE)
    val NeoOchre = Color(0xFFFDE68A)
    val NeoMint = Color(0xFFBBF7D0)
    val NeoBlush = Color(0xFFFBCFE8)
    val NeoPeach = Color(0xFFFED7AA)
    val NeoSky = Color(0xFFBAE6FD)
    val NeoPlum = Color(0xFFDDD6FE)
    val NeoRose = Color(0xFFFECDD3)
    val NeoTealSoft = Color(0xFF99F6E4)
    val NeoStone = Color(0xFFE7E5E4)

    val CardRadius = 16.dp
    val ScreenPadding = 21.dp
}

val Serif = FontFamily(
    Font(R.font.newsreader_regular, FontWeight.Normal, FontStyle.Normal),
    Font(R.font.newsreader_italic, FontWeight.Normal, FontStyle.Italic)
)

val Sans = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold)
)

val Mono = FontFamily(
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_regular, FontWeight.Medium)
)

val Devanagari = FontFamily(Font(R.font.noto_sans_devanagari, FontWeight.Normal))

/** Named text styles used across the 13 screens. Sizes are calibrated against the references. */
object SxType {
    val DisplayXl = TextStyle(fontFamily = Serif, fontSize = 34.sp, lineHeight = 37.sp, letterSpacing = (-0.5).sp)
    val Display = TextStyle(fontFamily = Serif, fontSize = 31.sp, lineHeight = 34.sp, letterSpacing = (-0.4).sp)
    val Title = TextStyle(fontFamily = Serif, fontSize = 25.sp, lineHeight = 29.sp, letterSpacing = (-0.3).sp)
    val TopBar = TextStyle(fontFamily = Serif, fontSize = 23.sp, lineHeight = 26.sp, letterSpacing = (-0.2).sp)
    val Quote = TextStyle(fontFamily = Serif, fontSize = 20.sp, lineHeight = 25.sp, letterSpacing = (-0.2).sp)
    val Stat = TextStyle(fontFamily = Serif, fontSize = 26.sp, lineHeight = 28.sp)

    val Section = TextStyle(fontFamily = Serif, fontSize = 23.sp, lineHeight = 27.sp, letterSpacing = (-0.2).sp)
    val CardTitle = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 19.sp)
    val Option = TextStyle(fontFamily = Sans, fontSize = 15.sp, lineHeight = 20.sp)
    val Body = TextStyle(fontFamily = Sans, fontSize = 14.sp, lineHeight = 20.sp)
    val BodySmall = TextStyle(fontFamily = Sans, fontSize = 12.sp, lineHeight = 17.sp)
    val Button = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp)
    val ButtonSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 15.sp)
    val Nav = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 13.sp)
    val BigNumber = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 32.sp, lineHeight = 36.sp, letterSpacing = (-0.8).sp)

    // Official prototype `.mono`: uppercase Inter/Sans 11sp SemiBold tracked .07em
    val Label = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 10.5.sp, lineHeight = 14.sp, letterSpacing = 0.75.sp)
    val LabelMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 10.5.sp, lineHeight = 14.sp, letterSpacing = 0.75.sp)
    val MonoBody = TextStyle(fontFamily = Sans, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.1.sp)
    val MonoRow = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp)

    val Hindi = TextStyle(fontFamily = Devanagari, fontSize = 14.sp, lineHeight = 22.sp)
}

private val SpeakXColorScheme = lightColorScheme(
    primary = Sx.Ink,
    onPrimary = Sx.White,
    secondary = Sx.Blue,
    onSecondary = Sx.White,
    background = Sx.Paper,
    onBackground = Sx.Ink,
    surface = Sx.Paper,
    onSurface = Sx.Ink,
    surfaceVariant = Sx.WellSoft,
    onSurfaceVariant = Sx.Muted,
    outline = Sx.Line,
    error = Sx.Red
)

private val SpeakXTypography = Typography(
    bodyLarge = SxType.Body,
    bodyMedium = SxType.Body,
    bodySmall = SxType.BodySmall,
    titleMedium = SxType.CardTitle,
    labelLarge = SxType.Button
)

/** True when the learner asked for reduced motion in Profile > Accessibility. */
val LocalReducedMotion = staticCompositionLocalOf { false }

@Composable
fun SpeakXTheme(
    darkSystemBars: Boolean = false,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        DisposableEffect(darkSystemBars) {
            val window = (view.context as? Activity)?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            controller?.isAppearanceLightStatusBars = !darkSystemBars
            controller?.isAppearanceLightNavigationBars = !darkSystemBars
            onDispose { }
        }
    }
    CompositionLocalProvider(LocalReducedMotion provides reducedMotion) {
        MaterialTheme(
            colorScheme = SpeakXColorScheme,
            typography = SpeakXTypography,
            content = content
        )
    }
}
