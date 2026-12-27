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
 * Semantic palette tokens switched reactively between Light (official SpeakX Colour Prototype)
 * and Dark (warm obsidian editorial journal) modes.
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
    val liveCaption: Color
)

private val LightSxPalette = SxPalette(
    white = Color(0xFFFFFFFF),
    paper = Color(0xFFFDFCF9),
    cardSoft = Color(0xFFFDFCF9),
    heroTop = Color(0xFFFCF9F4),
    heroBottom = Color(0xFFF2EEE6),
    well = Color(0xFFF2EEE6),
    wellSoft = Color(0xFFF7F4ED),
    track = Color(0xFFE1DDD5),

    line = Color(0xFFE4E0D9),
    lineStrong = Color(0xFFD5CFC2),
    divider = Color(0xFFE4E0D9),
    control = Color(0xFF8E8980),

    ink = Color(0xFF171714),
    inkSoft = Color(0xFF413D39),
    muted = Color(0xFF6C6963),

    blue = Color(0xFF2B668A),
    blueInk = Color(0xFF2B668A),
    blueSoft = Color(0xFFE3EFF7),
    blueWash = Color(0xFFE3EFF7),
    green = Color(0xFF31774C),
    greenSoft = Color(0xFFDCEEE0),
    red = Color(0xFFA84032),
    gold = Color(0xFFF9B54A),
    storyChip = Color(0xFFF2EEE6),

    protoWelcomeBg = Color(0xFFFCF9F4),
    protoYellow = Color(0xFFFFF1BE),
    protoLav = Color(0xFFEEE6F8),
    protoTeal = Color(0xFFD9EFEC),
    protoPink = Color(0xFFFAE2DC),
    protoTileInk = Color(0xFF282620),
    protoChoiceLine = Color(0xFFDFDBD2),
    protoRadioBlue = Color(0xFF277FB3),
    protoRadioIdle = Color(0xFFA9A49C),
    protoCheckIdle = Color(0xFFB2ADA4),
    protoStepBlue = Color(0xFF427B9C),
    protoNavMuted = Color(0xFF6B675E),
    protoBtnOutline = Color(0xFFBFBAB2),
    protoBtnSoftLine = Color(0xFFDED8CD),
    protoInputLine = Color(0xFFD9D4CA),
    protoInputFocus = Color(0xFF76A9CA),
    protoNoteLine = Color(0xFFE4DED3),
    protoProgressInk = Color(0xFF1F1D19),
    protoCorrectLine = Color(0xFF71A77C),
    protoWrongLine = Color(0xFFD88F83),
    protoAvatarBorder = Color(0xFFC4D9E7),
    protoTutorAvatarBg = Color(0xFFFAEDDB),
    protoEndBg = Color(0xFFFCE6E2),
    protoEndInk = Color(0xFFC8473F),
    protoHandle = Color(0xFFABA79F),
    protoTabWell = Color(0xFFEEEAE3),
    protoTabMuted = Color(0xFF534D45),
    protoTabInk = Color(0xFF191714),
    protoSwatchRing = Color(0xFF292622),
    protoGreenInk = Color(0xFF254B35),
    protoSheetBackdrop = Color(0x66171714),
    protoBubbleMineLine = Color(0xFFD4E7D9),
    protoComposeLine = Color(0xFFCDC8BF),
    protoComposeFocus = Color(0xFF778F89),
    protoSwitchOff = Color(0xFFCCCCCC),
    protoSwitchOn = Color(0xFF36784E),
    protoEndLink = Color(0xFFA74435),
    protoReturnBg = Color(0xFFE0EDF5),
    protoReturnInk = Color(0xFF235A7B),

    neoInk = Color(0xFF141413),
    neoButter = Color(0xFFFFF3B0),
    neoLavender = Color(0xFFECE4FF),
    neoSage = Color(0xFFDDF3E4),
    neoPowder = Color(0xFFDCEEFF),
    neoCoral = Color(0xFFFFE2D9),
    neoLime = Color(0xFFEBF7C8),

    terracottaWash = Color(0xFFFAE2DC),
    creamCard = Color(0xFFF4ECD5),
    creamBorder = Color(0xFFE6DBC0),
    charcoalMuted = Color(0xFF5E5D59),
    dangerWash = Color(0xFFFCEEEE),

    neoCobalt = Color(0xFFBFDBFE),
    neoOchre = Color(0xFFFDE68A),
    neoMint = Color(0xFFBBF7D0),
    neoBlush = Color(0xFFFBCFE8),
    neoPeach = Color(0xFFFED7AA),
    neoSky = Color(0xFFBAE6FD),
    neoPlum = Color(0xFFDDD6FE),
    neoRose = Color(0xFFFECDD3),
    neoTealSoft = Color(0xFF99F6E4),
    neoStone = Color(0xFFE7E5E4),

    liveBg = Color(0xFFFFFFFF),
    liveSurface = Color(0xFFF8FAFC),
    liveBorder = Color(0xFFE2E8F0),
    liveInk = Color(0xFF0F172A),
    liveMuted = Color(0xFF64748B),
    liveCaption = Color(0xFF334155)
)

private val DarkSxPalette = SxPalette(
    white = Color(0xFF1E1D1B),
    paper = Color(0xFF131210),
    cardSoft = Color(0xFF1B1A18),
    heroTop = Color(0xFF1C1B18),
    heroBottom = Color(0xFF24221E),
    well = Color(0xFF252320),
    wellSoft = Color(0xFF1D1C19),
    track = Color(0xFF33312C),

    line = Color(0xFF33302B),
    lineStrong = Color(0xFF45413A),
    divider = Color(0xFF2D2B26),
    control = Color(0xFF8C867C),

    ink = Color(0xFFF2EFE9),
    inkSoft = Color(0xFFD1CCC3),
    muted = Color(0xFFA09A90),

    blue = Color(0xFF6FAFD6),
    blueInk = Color(0xFF8CC5E8),
    blueSoft = Color(0xFF1E2F3B),
    blueWash = Color(0xFF1C2C38),
    green = Color(0xFF6BBF89),
    greenSoft = Color(0xFF1D3024),
    red = Color(0xFFEA8476),
    gold = Color(0xFFF9B54A),
    storyChip = Color(0xFF262420),

    protoWelcomeBg = Color(0xFF171614),
    protoYellow = Color(0xFF332D1B),
    protoLav = Color(0xFF2B2436),
    protoTeal = Color(0xFF1B2E2D),
    protoPink = Color(0xFF362220),
    protoTileInk = Color(0xFFE5E0D7),
    protoChoiceLine = Color(0xFF3A3731),
    protoRadioBlue = Color(0xFF62B2E0),
    protoRadioIdle = Color(0xFF706B63),
    protoCheckIdle = Color(0xFF6E6960),
    protoStepBlue = Color(0xFF7FB5D4),
    protoNavMuted = Color(0xFFA09A90),
    protoBtnOutline = Color(0xFF545049),
    protoBtnSoftLine = Color(0xFF3B3832),
    protoInputLine = Color(0xFF423E37),
    protoInputFocus = Color(0xFF76A9CA),
    protoNoteLine = Color(0xFF36332D),
    protoProgressInk = Color(0xFFF2EFE9),
    protoCorrectLine = Color(0xFF62A877),
    protoWrongLine = Color(0xFFD47B71),
    protoAvatarBorder = Color(0xFF3E5566),
    protoTutorAvatarBg = Color(0xFF2E2820),
    protoEndBg = Color(0xFF3A201E),
    protoEndInk = Color(0xFFF08A80),
    protoHandle = Color(0xFF5C5850),
    protoTabWell = Color(0xFF23221F),
    protoTabMuted = Color(0xFFB5AFA5),
    protoTabInk = Color(0xFFF2EFE9),
    protoSwatchRing = Color(0xFFF2EFE9),
    protoGreenInk = Color(0xFFA7D9B7),
    protoSheetBackdrop = Color(0x99000000),
    protoBubbleMineLine = Color(0xFF2D4A37),
    protoComposeLine = Color(0xFF423F38),
    protoComposeFocus = Color(0xFF77A69D),
    protoSwitchOff = Color(0xFF4A4741),
    protoSwitchOn = Color(0xFF4B9667),
    protoEndLink = Color(0xFFEA8476),
    protoReturnBg = Color(0xFF1D303E),
    protoReturnInk = Color(0xFF9ACAE8),

    neoInk = Color(0xFFF2EFE9),
    neoButter = Color(0xFF36301B),
    neoLavender = Color(0xFF2B243B),
    neoSage = Color(0xFF1D3024),
    neoPowder = Color(0xFF1E2D3B),
    neoCoral = Color(0xFF3A2420),
    neoLime = Color(0xFF29301B),

    terracottaWash = Color(0xFF38231E),
    creamCard = Color(0xFF2B261C),
    creamBorder = Color(0xFF423B2B),
    charcoalMuted = Color(0xFFB0AAA0),
    dangerWash = Color(0xFF382020),

    neoCobalt = Color(0xFF22344D),
    neoOchre = Color(0xFF3B311B),
    neoMint = Color(0xFF1B3427),
    neoBlush = Color(0xFF3B2432),
    neoPeach = Color(0xFF3A2A1E),
    neoSky = Color(0xFF1C3240),
    neoPlum = Color(0xFF2E2540),
    neoRose = Color(0xFF3D2228),
    neoTealSoft = Color(0xFF1B3534),
    neoStone = Color(0xFF2E2C29),

    liveBg = Color(0xFF131210),
    liveSurface = Color(0xFF1E1D1B),
    liveBorder = Color(0xFF33302B),
    liveInk = Color(0xFFF2EFE9),
    liveMuted = Color(0xFFA09A90),
    liveCaption = Color(0xFFD1CCC3)
)

/**
 * SpeakX "journal" design system, measured from the authorized SpeakX_Colour_Prototype.html
 * with full reactive Light / Dark editorial palettes.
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

    // Live voice (fixed dark stage)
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

    // Full-Book Reader Night Surface Tokens (fixed dark)
    val ReaderNightBg = Color(0xFF141413)
    val ReaderNightSurface = Color(0xFF1F1E1C)
    val ReaderNightInk = Color(0xFFF2EFE9)
    val ReaderNightMuted = Color(0xFFA9A39A)
    val ReaderNightLine = Color(0xFF32302C)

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
    onPrimary = DarkSxPalette.white,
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

/** True when the learner asked for reduced motion in Profile > Accessibility. */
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
            content = content
        )
    }
}

