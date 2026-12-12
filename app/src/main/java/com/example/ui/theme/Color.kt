package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Transparent Frosted Glass — Midnight Obsidian, Electric Cyan & Burnished Gold
val DeepObsidianBg = Color(0xFF010308)
val GlassCardBg = Color(0x520A111A)
val GlassCardElevated = Color(0xD90E1724)
val GlassPillDark = Color(0x47070F19)
val GlassBorder = Color(0x667CA4C4)
val GlassBorderSubtle = Color(0x387CA4C4)

val ElectricCyan = Color(0xFF28E0F4)
val OnElectricCyan = Color(0xFF041820)
val CyanGlassBg = Color(0x520F3A48)
val CyanBorder = Color(0xB328D2E8)
val CyanTextBright = Color(0xFF78EEFF)

val CloudMint = Color(0xFF39E096)
val CloudMintContainer = Color(0x660F3426)

val BurnishedGold = Color(0xFFE8B949)
val OnBurnishedGold = Color(0xFF241700)
val GoldGlassBg = Color(0x523B2B0D)
val GoldBorder = Color(0xCCB5882B)

val IvoryText = Color(0xFFF4F8FC)
val MutedSlateText = Color(0xFFB3C4D6)
val CrimsonCheck = Color(0xFFF26464)
val CrimsonContainer = Color(0x7A4A181D)
val OnCrimson = Color(0xFF2B0000)

// Keep legacy color aliases for board/eval components
val ChampagneGold = BurnishedGold
val TournamentJade = CloudMint

// Chessboard themes
data class BoardColors(
    val id: String,
    val titleAr: String,
    val lightSquare: Color,
    val darkSquare: Color,
    val selectedSquare: Color,
    val lastMoveLight: Color,
    val lastMoveDark: Color,
    val coordLight: Color,
    val coordDark: Color,
    val arrowColor: Color
)

val WalnutBoardTheme = BoardColors(
    id = "WALNUT",
    titleAr = "الجوز الكلاسيكي",
    lightSquare = Color(0xFFECD9B9),
    darkSquare = Color(0xFFA8784E),
    selectedSquare = Color(0xFFE8B949),
    lastMoveLight = Color(0xFFE4CC7A),
    lastMoveDark = Color(0xFFC29B44),
    coordLight = Color(0xFF7D532F),
    coordDark = Color(0xFFF5E6CB),
    arrowColor = Color(0xCC28E0F4)
)

val EmeraldBoardTheme = BoardColors(
    id = "EMERALD",
    titleAr = "زمرد البطولات",
    lightSquare = Color(0xFFE8EFE6),
    darkSquare = Color(0xFF4E7E63),
    selectedSquare = Color(0xFFE8B949),
    lastMoveLight = Color(0xFFD5E59A),
    lastMoveDark = Color(0xFF7FA65E),
    coordLight = Color(0xFF39614B),
    coordDark = Color(0xFFE8EFE6),
    arrowColor = Color(0xCCE8B949)
)

val MidnightBoardTheme = BoardColors(
    id = "MIDNIGHT",
    titleAr = "أردواز منتصف الليل",
    lightSquare = Color(0xFFDCE3EC),
    darkSquare = Color(0xFF4A627A),
    selectedSquare = Color(0xFF28E0F4),
    lastMoveLight = Color(0xFFB5CCE4),
    lastMoveDark = Color(0xFF5D82A6),
    coordLight = Color(0xFF33475B),
    coordDark = Color(0xFFDCE3EC),
    arrowColor = Color(0xCC39E096)
)

val AllBoardThemes = listOf(WalnutBoardTheme, EmeraldBoardTheme, MidnightBoardTheme)

fun boardThemeById(id: String): BoardColors =
    AllBoardThemes.firstOrNull { it.id == id } ?: WalnutBoardTheme
