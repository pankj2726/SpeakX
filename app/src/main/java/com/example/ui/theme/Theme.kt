package com.example.ui.theme

import android.app.Activity
import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
 * Semantic palette tokens switched reactively between Light (official SpeakX-Line-Art prototype)
 * and Dark (exact `.dusk` slate-midnight editorial journal).
 */
data class SxPalette(
    val white: Color,
    val paper: Color,
    val cardSoft: Color,
    val heroTop: Color,
    val heroBottom: Color,
    val well: Color,
    val wellSoft: Color,
    val track: Color,

    val line: Color,
    val lineStrong: Color,
    val divider: Color,
    val control: Color,

    val ink: Color,
    val inkSoft: Color,
    val muted: Color,

    val blue: Color,
    val blueInk: Color,
    val blueSoft: Color,
    val blueWash: Color,
    val green: Color,
    val greenSoft: Color,
    val red: Color,
    val gold: Color,
    val storyChip: Color,

    val protoWelcomeBg: Color,
    val protoYellow: Color,
    val protoLav: Color,
    val protoTeal: Color,
    val protoPink: Color,
    val protoTileInk: Color,
    val protoChoiceLine: Color,
    val protoRadioBlue: Color,
    val protoRadioIdle: Color,
    val protoCheckIdle: Color,
    val protoStepBlue: Color,
    val protoNavMuted: Color,
    val protoBtnOutline: Color,
    val protoBtnSoftLine: Color,
    val protoInputLine: Color,
    val protoInputFocus: Color,
    val protoNoteLine: Color,
    val protoProgressInk: Color,
    val protoCorrectLine: Color,
    val protoWrongLine: Color,
    val protoAvatarBorder: Color,
    val protoTutorAvatarBg: Color,
    val protoEndBg: Color,
    val protoEndInk: Color,
    val protoHandle: Color,
    val protoTabWell: Color,
    val protoTabMuted: Color,
    val protoTabInk: Color,
    val protoSwatchRing: Color,
    val protoGreenInk: Color,
    val protoSheetBackdrop: Color,
    val protoBubbleMineLine: Color,
    val protoComposeLine: Color,
    val protoComposeFocus: Color,
    val protoSwitchOff: Color,
    val protoSwitchOn: Color,
    val protoEndLink: Color,
    val protoReturnBg: Color,
    val protoReturnInk: Color,

    // SpeakX-Line-Art new tokens
    val navSelected: Color,
    val navQuiet: Color,
    val duskArtMatte: Color,
    val voiceForest: Color,
    val voiceForestInk: Color,
    val voiceModeActive: Color,
    val voiceModeActiveInk: Color,
    val voiceMuteTile: Color,
    val voiceActivitiesTile: Color,
    val voiceLeaveBg: Color,
    val voiceLeaveInk: Color,
    val coachCardBg: Color,
    val coachCardInk: Color,
    val coachCardMuted: Color,

    val neoInk: Color,
    val neoButter: Color,
    val neoLavender: Color,
    val neoSage: Color,
    val neoPowder: Color,
    val neoCoral: Color,
    val neoLime: Color,

    val terracottaWash: Color,
    val creamCard: Color,
    val creamBorder: Color,
    val charcoalMuted: Color,
    val dangerWash: Color,

    val neoCobalt: Color,
    val neoOchre: Color,
    val neoMint: Color,
    val neoBlush: Color,
    val neoPeach: Color,
    val neoSky: Color,
    val neoPlum: Color,
    val neoRose: Color,
    val neoTealSoft: Color,
    val neoStone: Color,

    val liveBg: Color,
    val liveSurface: Color,
    val liveBorder: Color,
    val liveInk: Color,
    val liveMuted: Color,
    val liveCaption: Color,

    // Prototype-04 overlay & pill surface tokens
    val soft: Color,
    val sheetScrim: Color
)

private val LightSxPalette = SxPalette(
    white = Color(0xFFFFFFFF),         // --sheet
    paper = Color(0xFFFDFBF8),         // --paper
    cardSoft = Color(0xFFFAF7F2),
    heroTop = Color(0xFFFDFBF8),
    heroBottom = Color(0xFFF1EDE6),
    well = Color(0xFFF1EDE6),          // --soft
    wellSoft = Color(0xFFF6F3EC),
    track = Color(0xFFE0DDD4),

    line = Color(0xFFDBD8CF),          // --line
    lineStrong = Color(0xFFCCC8BE),
    divider = Color(0xFFDBD8CF),
    control = Color(0xFF8A867D),

    ink = Color(0xFF191815),           // --ink
    inkSoft = Color(0xFF47443F),
    muted = Color(0xFF64615C),         // --dim

    blue = Color(0xFF2385C4),
    blueInk = Color(0xFF226690),
    blueSoft = Color(0xFFE0F2FF),      // .sel
    blueWash = Color(0xFFE4F1FB),      // .soft
    green = Color(0xFF256D43),
    greenSoft = Color(0xFFCCF5D9),     // .win
    red = Color(0xFFAE3625),           // .end ink
    gold = Color(0xFFFFCC59),          // --tone
    storyChip = Color(0xFFF1EDE6),

    protoWelcomeBg = Color(0xFFFDFBF8),
    protoYellow = Color(0xFFFFF1C9),   // --wash
    protoLav = Color(0xFFEEE5F7),
    protoTeal = Color(0xFFE0EFE5),
    protoPink = Color(0xFFFCE4DD),
    protoTileInk = Color(0xFF191815),
    protoChoiceLine = Color(0xFFDBD8CF),
    protoRadioBlue = Color(0xFF236B9B),
    protoRadioIdle = Color(0xFF989893),
    protoCheckIdle = Color(0xFF918E84),
    protoStepBlue = Color(0xFF2385C4),
    protoNavMuted = Color(0xFF64615C),
    protoBtnOutline = Color(0xFFDBD8CF),
    protoBtnSoftLine = Color(0xFFDBD8CF),
    protoInputLine = Color(0xFFDBD8CF),
    protoInputFocus = Color(0xFF3182BD),
    protoNoteLine = Color(0xFFDBD8CF),
    protoProgressInk = Color(0xFF191815),
    protoCorrectLine = Color(0xFF64A67A),
    protoWrongLine = Color(0xFFD88F83),
    protoAvatarBorder = Color(0xFFDBD8CF),
    protoTutorAvatarBg = Color(0xFFFFF1C9),
    protoEndBg = Color(0xFFFFE0D6),
    protoEndInk = Color(0xFFAE3625),
    protoHandle = Color(0xFFB5B1A7),
    protoTabWell = Color(0xFFF1EDE6),
    protoTabMuted = Color(0xFF64615C),
    protoTabInk = Color(0xFF191815),
    protoSwatchRing = Color(0xFF191815),
    protoGreenInk = Color(0xFF143421),
    protoSheetBackdrop = Color(0x62181510),
    protoBubbleMineLine = Color(0xFF231E17),
    protoComposeLine = Color(0xFFDBD8CF),
    protoComposeFocus = Color(0xFF3182BD),
    protoSwitchOff = Color(0xFFCCC8BE),
    protoSwitchOn = Color(0xFF256D43),
    protoEndLink = Color(0xFF191815),
    protoReturnBg = Color(0xFFE0F2FF),
    protoReturnInk = Color(0xFF172A39),

    navSelected = Color(0xFFBF3D19),   // footer .here
    navQuiet = Color(0xFF64615C),      // --dim
    duskArtMatte = Color.Transparent,
    voiceForest = Color(0xFF191815),
    voiceForestInk = Color(0xFFFDFBF8),
    voiceModeActive = Color(0xFFFFCC59), // --tone
    voiceModeActiveInk = Color(0xFF171717),
    voiceMuteTile = Color(0xFFF1EDE6),
    voiceActivitiesTile = Color(0xFFFFF1C9),
    voiceLeaveBg = Color(0xFFFFE0D6),  // .end bg
    voiceLeaveInk = Color(0xFFAE3625), // .end color
    coachCardBg = Color(0xFFEEE5F7),
    coachCardInk = Color(0xFF191815),
    coachCardMuted = Color(0xFF5A5463),

    neoInk = Color(0xFF191815),
    neoButter = Color(0xFFFFF1C9),
    neoLavender = Color(0xFFEEE5F7),
    neoSage = Color(0xFFE0EFE5),
    neoPowder = Color(0xFFE1EFF9),
    neoCoral = Color(0xFFFCE4DD),
    neoLime = Color(0xFFEBF7C8),

    terracottaWash = Color(0xFFFCE4DD),
    creamCard = Color(0xFFFFF1C9),
    creamBorder = Color(0xFFDBD8CF),
    charcoalMuted = Color(0xFF64615C),
    dangerWash = Color(0xFFFFDBCD),

    neoCobalt = Color(0xFFCCE4FF),
    neoOchre = Color(0xFFFFE7A9),
    neoMint = Color(0xFFCCF5D9),
    neoBlush = Color(0xFFFADCEB),
    neoPeach = Color(0xFFFFDFC7),
    neoSky = Color(0xFFE0F2FF),
    neoPlum = Color(0xFFE9E1FF),
    neoRose = Color(0xFFFFD8CE),
    neoTealSoft = Color(0xFFD5F7E9),
    neoStone = Color(0xFFECEAE3),

    liveBg = Color(0xFFFFFFFF),        // #app
    liveSurface = Color(0xFFF3F5F8),
    liveBorder = Color(0xFFDBD8CF),
    liveInk = Color(0xFF191815),
    liveMuted = Color(0xFF64615C),
    liveCaption = Color(0xFF191815),

    soft = Color(0xFFF1EDE6),          // --soft
    sheetScrim = Color(0x62181510)
)

/** Authoritative Prototype-04 `body.night` warm charcoal dark tokens. */
private val DarkSxPalette = SxPalette(
    white = Color(0xFF282B2A),         // --sheet
    paper = Color(0xFF1E201F),         // --paper
    cardSoft = Color(0xFF242726),
    heroTop = Color(0xFF1E201F),
    heroBottom = Color(0xFF282B2A),
    well = Color(0xFF353835),          // --soft
    wellSoft = Color(0xFF252827),
    track = Color(0xFF474943),

    line = Color(0xFF55564F),          // --line
    lineStrong = Color(0xFF66675F),
    divider = Color(0xFF55564F),
    control = Color(0xFF9C9A92),

    ink = Color(0xFFFFF9EF),           // --ink
    inkSoft = Color(0xFFE6E1D7),
    muted = Color(0xFFC9C7BF),         // --dim

    blue = Color(0xFF9AD7FF),
    blueInk = Color(0xFF9ACDF3),       // .night .definition b
    blueSoft = Color(0xFF2B435E),
    blueWash = Color(0xFF263B52),
    green = Color(0xFF98E2B4),
    greenSoft = Color(0xFF213C2D),
    red = Color(0xFFFFA599),
    gold = Color(0xFFFFCC59),          // --tone
    storyChip = Color(0xFF353835),

    protoWelcomeBg = Color(0xFF1E201F),
    protoYellow = Color(0xFF443B22),
    protoLav = Color(0xFF383247),
    protoTeal = Color(0xFF223D3D),
    protoPink = Color(0xFF4A2E2B),
    protoTileInk = Color(0xFFFFF9EF),
    protoChoiceLine = Color(0xFF55564F),
    protoRadioBlue = Color(0xFF9AD7FF),
    protoRadioIdle = Color(0xFF8C8B84),
    protoCheckIdle = Color(0xFF8C8B84),
    protoStepBlue = Color(0xFF9AD7FF),
    protoNavMuted = Color(0xFFC9C7BF),
    protoBtnOutline = Color(0xFF55564F),
    protoBtnSoftLine = Color(0xFF55564F),
    protoInputLine = Color(0xFF55564F),
    protoInputFocus = Color(0xFF9AD7FF),
    protoNoteLine = Color(0xFF55564F),
    protoProgressInk = Color(0xFFFFF9EF),
    protoCorrectLine = Color(0xFF6BBF89),
    protoWrongLine = Color(0xFFE08C7E),
    protoAvatarBorder = Color(0xFF55564F),
    protoTutorAvatarBg = Color(0xFF353835),
    protoEndBg = Color(0xFF4A302B),
    protoEndInk = Color(0xFFFFB2A3),
    protoHandle = Color(0xFF6D6E66),
    protoTabWell = Color(0xFF282B2A),
    protoTabMuted = Color(0xFFC9C7BF),
    protoTabInk = Color(0xFFFFF9EF),
    protoSwatchRing = Color(0xFFFFF9EF),
    protoGreenInk = Color(0xFFCCF5D9),
    protoSheetBackdrop = Color(0x88090A0E),
    protoBubbleMineLine = Color(0xFF55564F),
    protoComposeLine = Color(0xFF55564F),
    protoComposeFocus = Color(0xFF9AD7FF),
    protoSwitchOff = Color(0xFF55564F),
    protoSwitchOn = Color(0xFF4DA673),
    protoEndLink = Color(0xFFFFF9EF),
    protoReturnBg = Color(0xFF2B435E),
    protoReturnInk = Color(0xFF9AD7FF),

    navSelected = Color(0xFFFF9875),   // .night footer .here
    navQuiet = Color(0xFFC9C7BF),      // --dim
    duskArtMatte = Color(0xFFE8E2D5),
    voiceForest = Color(0xFFFFCC59),
    voiceForestInk = Color(0xFF191815),
    voiceModeActive = Color(0xFFFFCC59),
    voiceModeActiveInk = Color(0xFF171717),
    voiceMuteTile = Color(0xFF282B2A),
    voiceActivitiesTile = Color(0xFF443B22),
    voiceLeaveBg = Color(0xFF4A302B),
    voiceLeaveInk = Color(0xFFFFB2A3),
    coachCardBg = Color(0xFF383247),
    coachCardInk = Color(0xFFFFF9EF),
    coachCardMuted = Color(0xFFC9C7BF),

    neoInk = Color(0xFFFFF9EF),
    neoButter = Color(0xFF443B22),
    neoLavender = Color(0xFF383247),
    neoSage = Color(0xFF213C2D),
    neoPowder = Color(0xFF2B435E),
    neoCoral = Color(0xFF4A2E2B),
    neoLime = Color(0xFF2F3A26),

    terracottaWash = Color(0xFF4A2E2B),
    creamCard = Color(0xFF353835),
    creamBorder = Color(0xFF55564F),
    charcoalMuted = Color(0xFFC9C7BF),
    dangerWash = Color(0xFF4A2E2B),

    neoCobalt = Color(0xFF2B435E),
    neoOchre = Color(0xFF443B22),
    neoMint = Color(0xFF213C2D),
    neoBlush = Color(0xFF472D38),
    neoPeach = Color(0xFF443226),
    neoSky = Color(0xFF223D3D),
    neoPlum = Color(0xFF383247),
    neoRose = Color(0xFF4A2E2B),
    neoTealSoft = Color(0xFF223D3D),
    neoStone = Color(0xFF353835),

    liveBg = Color(0xFF191B1C),        // .night #app
    liveSurface = Color(0xFF292C31),
    liveBorder = Color(0xFF55564F),
    liveInk = Color(0xFFFFF9EF),
    liveMuted = Color(0xFFC9C7BF),
    liveCaption = Color(0xFFFFF9EF),

    soft = Color(0xFF353835),          // --soft
    sheetScrim = Color(0x88090A0E)
)

/**
 * SpeakX "Line-Art Journal" design system, measured pixel-for-pixel from
 * `SpeakX-Line-Art (1).html` with reactive Light and `.dusk` Dark palettes.
 */
object Sx {
    private const val PREFS_NAME = "journal_v1"
    private const val KEY_DARK_MODE = "dark_mode"

    var isDark by mutableStateOf(false)
        private set

    private val palette: SxPalette
        get() = if (isDark) DarkSxPalette else LightSxPalette

    fun initDarkMode(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        isDark = prefs.getBoolean(KEY_DARK_MODE, false)
    }

    fun setDarkMode(context: Context, enabled: Boolean) {
        isDark = enabled
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DARK_MODE, enabled)
            .apply()
    }

    // Reactive surface tokens
    val White: Color get() = palette.white
    val Paper: Color get() = palette.paper
    val CardSoft: Color get() = palette.cardSoft
    val HeroTop: Color get() = palette.heroTop
    val HeroBottom: Color get() = palette.heroBottom
    val Well: Color get() = palette.well
    val WellSoft: Color get() = palette.wellSoft
    val Track: Color get() = palette.track

    // Lines
    val Line: Color get() = palette.line
    val LineStrong: Color get() = palette.lineStrong
    val Divider: Color get() = palette.divider
    val Control: Color get() = palette.control

    // Ink
    val Ink: Color get() = palette.ink
    val InkSoft: Color get() = palette.inkSoft
    val Muted: Color get() = palette.muted

    // Editorial Tints & Accents
    val Blue: Color get() = palette.blue
    val BlueInk: Color get() = palette.blueInk
    val BlueSoft: Color get() = palette.blueSoft
    val BlueWash: Color get() = palette.blueWash
    val Green: Color get() = palette.green
    val GreenSoft: Color get() = palette.greenSoft
    val Red: Color get() = palette.red
    val Gold: Color get() = palette.gold
    val StoryChip: Color get() = palette.storyChip

    // Approved Prototype tokens
    val ProtoWelcomeBg: Color get() = palette.protoWelcomeBg
    val ProtoYellow: Color get() = palette.protoYellow
    val ProtoLav: Color get() = palette.protoLav
    val ProtoTeal: Color get() = palette.protoTeal
    val ProtoPink: Color get() = palette.protoPink
    val ProtoTileInk: Color get() = palette.protoTileInk
    val ProtoChoiceLine: Color get() = palette.protoChoiceLine
    val ProtoRadioBlue: Color get() = palette.protoRadioBlue
    val ProtoRadioIdle: Color get() = palette.protoRadioIdle
    val ProtoCheckIdle: Color get() = palette.protoCheckIdle
    val ProtoStepBlue: Color get() = palette.protoStepBlue
    val ProtoNavMuted: Color get() = palette.protoNavMuted
    val ProtoBtnOutline: Color get() = palette.protoBtnOutline
    val ProtoBtnSoftLine: Color get() = palette.protoBtnSoftLine
    val ProtoInputLine: Color get() = palette.protoInputLine
    val ProtoInputFocus: Color get() = palette.protoInputFocus
    val ProtoNoteLine: Color get() = palette.protoNoteLine
    val ProtoProgressInk: Color get() = palette.protoProgressInk
    val ProtoCorrectLine: Color get() = palette.protoCorrectLine
    val ProtoWrongLine: Color get() = palette.protoWrongLine
    val ProtoAvatarBorder: Color get() = palette.protoAvatarBorder
    val ProtoTutorAvatarBg: Color get() = palette.protoTutorAvatarBg
    val ProtoEndBg: Color get() = palette.protoEndBg
    val ProtoEndInk: Color get() = palette.protoEndInk
    val ProtoHandle: Color get() = palette.protoHandle
    val ProtoTabWell: Color get() = palette.protoTabWell
    val ProtoTabMuted: Color get() = palette.protoTabMuted
    val ProtoTabInk: Color get() = palette.protoTabInk
    val ProtoSwatchRing: Color get() = palette.protoSwatchRing
    val ProtoGreenInk: Color get() = palette.protoGreenInk
    val ProtoSheetBackdrop: Color get() = palette.protoSheetBackdrop
    val ProtoBubbleMineLine: Color get() = palette.protoBubbleMineLine
    val ProtoComposeLine: Color get() = palette.protoComposeLine
    val ProtoComposeFocus: Color get() = palette.protoComposeFocus
    val ProtoSwitchOff: Color get() = palette.protoSwitchOff
    val ProtoSwitchOn: Color get() = palette.protoSwitchOn
    val ProtoEndLink: Color get() = palette.protoEndLink
    val ProtoReturnBg: Color get() = palette.protoReturnBg
    val ProtoReturnInk: Color get() = palette.protoReturnInk

    // SpeakX-Line-Art tokens
    val NavSelected: Color get() = palette.navSelected
    val NavQuiet: Color get() = palette.navQuiet
    val DuskArtMatte: Color get() = palette.duskArtMatte
    val VoiceForest: Color get() = palette.voiceForest
    val VoiceForestInk: Color get() = palette.voiceForestInk
    val VoiceModeActive: Color get() = palette.voiceModeActive
    val VoiceModeActiveInk: Color get() = palette.voiceModeActiveInk
    val VoiceMuteTile: Color get() = palette.voiceMuteTile
    val VoiceActivitiesTile: Color get() = palette.voiceActivitiesTile
    val VoiceLeaveBg: Color get() = palette.voiceLeaveBg
    val VoiceLeaveInk: Color get() = palette.voiceLeaveInk
    val CoachCardBg: Color get() = palette.coachCardBg
    val CoachCardInk: Color get() = palette.coachCardInk
    val CoachCardMuted: Color get() = palette.coachCardMuted

    // Official Reading Studio highlight swatches (`colorsX`)
    val HighlightYellow = Color(0xFFFFE27E)
    val HighlightGreen = Color(0xFFA3E3C7)
    val HighlightPeach = Color(0xFFFEBEB2)
    val HighlightViolet = Color(0xFFD2BCFD)
    val SpokenYellow = Color(0xFFFFEDAB)
    val HighlightPalette = listOf(HighlightYellow, HighlightGreen, HighlightPeach, HighlightViolet)

    // Reading Mode theme surfaces (Paper / Sepia / Night)
    val ReaderPaperBg = Color(0xFFFDFBF8)
    val ReaderPaperInk = Color(0xFF191815)
    val ReaderPaperMuted = Color(0xFF64615C)
    val ReaderPaperLine = Color(0xFFDBD8CF)
    val ReaderPaperSurface = Color(0xFFFFFFFF)
    val ReaderPaperBlueInk = Color(0xFF226690)

    val ReaderSepiaBg = Color(0xFFF6E9CD)
    val ReaderSepiaSurface = Color(0xFFFFF7E9)

    val ReaderNightBg = Color(0xFF232628)
    val ReaderNightSurface = Color(0xFF333638)
    val ReaderNightInk = Color(0xFFFFF9ED)
    val ReaderNightMuted = Color(0xFFCCC6BD)
    val ReaderNightLine = Color(0xFF43474A)
    val ReaderNightBlueInk = Color(0xFF9DD9FF)

    // Lead / news card pastel tints from `SpeakX-Line-Art (1).html`
    val LeadPastels = listOf(
        Color(0xFFFFE6A8),
        Color(0xFFDCEDFC),
        Color(0xFFFBDACE),
        Color(0xFFD8F0E3),
        Color(0xFFEAE2FD)
    )

    // Featured lead reading card: pure black in Light Mode, pure white in Dark Mode.
    val LeadCardBg: Color get() = if (isDark) Color(0xFFFFFFFF) else Color(0xFF000000)
    val LeadCardInk: Color get() = if (isDark) Color(0xFF000000) else Color(0xFFFFFFFF)
    val LeadCardMuted: Color get() = if (isDark) Color(0xFF525860) else Color(0xFFC2C6CC)

    // Official Avatar Studio 8 Pastel Swatches (stay bright for portrait charm)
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

    // Chat activity card pastels
    val ChatActivityBlue = Color(0xFFE2ECFB)
    val ChatActivityGreen = Color(0xFFE0EFDF)
    val ChatActivityButter = Color(0xFFFFE8B5)
    val ChatActivityLavender = Color(0xFFF0EAFE)
    val ChatActivityPurpleInk = Color(0xFF685093)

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

    // Live voice (fixed dark stage fallback tokens)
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

    // Reactive Learn & Grammar pastel tokens
    val NeoInk: Color get() = palette.neoInk
    val NeoButter: Color get() = palette.neoButter
    val NeoLavender: Color get() = palette.neoLavender
    val NeoSage: Color get() = palette.neoSage
    val NeoPowder: Color get() = palette.neoPowder
    val NeoCoral: Color get() = palette.neoCoral
    val NeoLime: Color get() = palette.neoLime

    // Editorial accents & screen-specific surfaces
    val Terracotta = Color(0xFFE76F51)
    val TerracottaWash: Color get() = palette.terracottaWash
    val CreamCard: Color get() = palette.creamCard
    val CreamBorder: Color get() = palette.creamBorder
    val CharcoalMuted: Color get() = palette.charcoalMuted
    val BarInactive = Color(0xFF30302E)
    val DangerWash: Color get() = palette.dangerWash
    val NavyBanner = Color(0xFF1A283A)

    // Google brand mark colors
    val GoogleRed = Color(0xFFEA4335)
    val GoogleYellow = Color(0xFFFBBC05)
    val GoogleGreen = Color(0xFF34A853)
    val GoogleBlue = Color(0xFF4285F4)

    // Live Dual-Orb Acoustic Tokens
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

    // Cosmic Dust Vortex Tokens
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

    // Reactive Live Theme Tokens
    val LiveBg: Color get() = palette.liveBg
    val LiveSurface: Color get() = palette.liveSurface
    val LiveBorder: Color get() = palette.liveBorder
    val LiveInk: Color get() = palette.liveInk
    val LiveMuted: Color get() = palette.liveMuted
    val LiveCaption: Color get() = palette.liveCaption
    val Soft: Color get() = palette.soft
    val SheetScrim: Color get() = palette.sheetScrim

    data class TutorAccent(val tone: Color, val wash: Color, val shade: Color)

    /** Prototype-04 accent palettes tied strictly to the 4 locked tutors (Koda, Polaris, Eris, Equinox). */
    fun tutorAccent(voiceId: String): TutorAccent = when (voiceId.substringAfterLast('-').lowercase()) {
        "polaris" -> TutorAccent(Color(0xFFBEABFF), Color(0xFFE9E1FF), Color(0xFF8B76E6))
        "eris" -> TutorAccent(Color(0xFF7ADBBB), Color(0xFFD5F7E9), Color(0xFF1AB298))
        "equinox" -> TutorAccent(Color(0xFFFF9275), Color(0xFFFFDFD5), Color(0xFFFA6945))
        else -> TutorAccent(Color(0xFFFFCB51), Color(0xFFFFF0C0), Color(0xFFF59C22))
    }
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

    // Editorial Voice Mode Palettes
    val KoreDeep = Color(0xFF3B526B)
    val KoreMid = Color(0xFF5B82A6)
    val KoreBright = Color(0xFF8FB8DE)
    val KoreAccent = Color(0xFFC4DCF0)
    val KoreSpark = Color(0xFFF4F8FC)
    val KoreHalo = Color(0xFFE9F2FA)

    val AoedeDeep = Color(0xFF2D5A54)
    val AoedeMid = Color(0xFF4B847B)
    val AoedeBright = Color(0xFF7EB0A3)
    val AoedeAccent = Color(0xFFAED3C9)
    val AoedeSpark = Color(0xFFF1F7F5)
    val AoedeHalo = Color(0xFFE4F0EC)

    val CharonDeep = Color(0xFF1E293B)
    val CharonMid = Color(0xFF3F5175)
    val CharonBright = Color(0xFF6B7FA8)
    val CharonAccent = Color(0xFFA2B0CE)
    val CharonSpark = Color(0xFFF0F2F7)
    val CharonHalo = Color(0xFFE4E8F1)

    val PuckDeep = Color(0xFF8C4A32)
    val PuckMid = Color(0xFFC46D4E)
    val PuckBright = Color(0xFFE09F83)
    val PuckAccent = Color(0xFFF0C9B5)
    val PuckSpark = Color(0xFFFDF5F0)
    val PuckHalo = Color(0xFFF8EAE2)

    val HelloCyan = Color(0xFF00AEFF)
    val HelloBlue = Color(0xFF2563EB)
    val HelloViolet = Color(0xFF9333EA)
    val HelloMagenta = Color(0xFFD946EF)
    val HelloCoral = Color(0xFFFB4F68)
    val HelloOrange = Color(0xFFFF7A2F)
    val HelloAmber = Color(0xFFFFAA2B)

    // Reactive Extended Neo-Brutalist Badge & Practice Accent Tokens
    val NeoCobalt: Color get() = palette.neoCobalt
    val NeoOchre: Color get() = palette.neoOchre
    val NeoMint: Color get() = palette.neoMint
    val NeoBlush: Color get() = palette.neoBlush
    val NeoPeach: Color get() = palette.neoPeach
    val NeoSky: Color get() = palette.neoSky
    val NeoPlum: Color get() = palette.neoPlum
    val NeoRose: Color get() = palette.neoRose
    val NeoTealSoft: Color get() = palette.neoTealSoft
    val NeoStone: Color get() = palette.neoStone

    val CardRadius = 18.dp
    val ScreenPadding = 21.dp
}

val Serif = FontFamily(
    Font(R.font.lora_regular, FontWeight.Normal, FontStyle.Normal),
    Font(R.font.lora_italic, FontWeight.Normal, FontStyle.Italic)
)

val Sans = FontFamily(
    Font(R.font.dm_sans_regular, FontWeight.Normal),
    Font(R.font.dm_sans_medium, FontWeight.Medium),
    Font(R.font.dm_sans_bold, FontWeight.SemiBold),
    Font(R.font.dm_sans_bold, FontWeight.Bold)
)

val Mono = FontFamily(
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_regular, FontWeight.Medium)
)

val Devanagari = FontFamily(Font(R.font.noto_sans_devanagari, FontWeight.Normal))

/** Named text styles calibrated against authoritative `SpeakX-Prototype-04 (1).html`. */
object SxType {
    val DisplayXl = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Normal, fontSize = 35.sp, lineHeight = 39.sp, letterSpacing = (-1.5).sp)
    val Display = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Normal, fontSize = 33.sp, lineHeight = 37.sp, letterSpacing = (-1.45).sp)
    val Title = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Normal, fontSize = 26.sp, lineHeight = 29.sp, letterSpacing = (-1.1).sp)
    val TopBar = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Normal, fontSize = 24.sp, lineHeight = 27.sp, letterSpacing = (-0.9).sp)
    val Quote = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Normal, fontSize = 21.sp, lineHeight = 27.sp, letterSpacing = (-0.45).sp)
    val Stat = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Normal, fontSize = 26.sp, lineHeight = 29.sp, letterSpacing = (-0.8).sp)

    val Section = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Normal, fontSize = 21.sp, lineHeight = 24.sp, letterSpacing = (-0.85).sp)
    val CardTitle = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = (-0.1).sp)
    val Option = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 20.sp)
    val Body = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.4.sp)
    val BodySmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp)
    val Button = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 20.sp)
    val ButtonSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 16.sp)
    val Nav = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 14.sp)
    val BigNumber = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 36.sp, letterSpacing = (-0.8).sp)

    val Label = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.6.sp)
    val LabelMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.6.sp)
    val MonoBody = TextStyle(fontFamily = Sans, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.1.sp)
    val MonoRow = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp)

    val Hindi = TextStyle(fontFamily = Devanagari, fontSize = 14.sp, lineHeight = 22.sp)
}

private val SpeakXLightColorScheme = lightColorScheme(
    primary = LightSxPalette.ink,
    onPrimary = LightSxPalette.white,
    secondary = LightSxPalette.blue,
    onSecondary = LightSxPalette.white,
    background = LightSxPalette.paper,
    onBackground = LightSxPalette.ink,
    surface = LightSxPalette.paper,
    onSurface = LightSxPalette.ink,
    surfaceVariant = LightSxPalette.wellSoft,
    onSurfaceVariant = LightSxPalette.muted,
    outline = LightSxPalette.line,
    error = LightSxPalette.red
)

private val SpeakXDarkColorScheme = darkColorScheme(
    primary = DarkSxPalette.ink,
    onPrimary = DarkSxPalette.paper,
    secondary = DarkSxPalette.blue,
    onSecondary = DarkSxPalette.paper,
    background = DarkSxPalette.paper,
    onBackground = DarkSxPalette.ink,
    surface = DarkSxPalette.paper,
    onSurface = DarkSxPalette.ink,
    surfaceVariant = DarkSxPalette.wellSoft,
    onSurfaceVariant = DarkSxPalette.muted,
    outline = DarkSxPalette.line,
    error = DarkSxPalette.red
)

private val SpeakXTypography = Typography(
    bodyLarge = SxType.Body,
    bodyMedium = SxType.Body,
    bodySmall = SxType.BodySmall,
    titleMedium = SxType.CardTitle,
    labelLarge = SxType.Button
)

val LocalReducedMotion = staticCompositionLocalOf { false }

@Composable
fun SpeakXTheme(
    darkTheme: Boolean = Sx.isDark,
    darkSystemBars: Boolean = darkTheme,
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
            colorScheme = if (darkTheme) SpeakXDarkColorScheme else SpeakXLightColorScheme,
            typography = SpeakXTypography,
        ) {
            CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onBackground,
                content = content
            )
        }
    }
}
