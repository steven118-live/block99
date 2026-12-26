package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Background purple/indigo tech gradient matching reference screenshot
val BgIndigoTop = Color(0xFF281061)
val BgVioletMid = Color(0xFF471688)
val BgDeepBottom = Color(0xFF1A093E)
val HexGridLine = Color(0x28A76BFF)
val HexGridFill = Color(0x145E2AA8)

// HUD & Board frame palette
val HudNavyFill = Color(0xEB071638)
val HudNavySoft = Color(0xCC0A1F4D)
val HudBorderCyan = Color(0xFF1D9EFF)
val HudBorderBright = Color(0xFF4CE2FF)
val BoardBgTop = Color(0xEE061435)
val BoardBgBottom = Color(0xF5040D26)
val BoardGridLine = Color(0x332D6CD6)
val BoardBorderOuter = Color(0xFF1B86FF)
val BoardBorderInner = Color(0xFF5CEBFF)
val GhostStroke = Color(0xFF2684D6)
val GhostFill = Color(0x1C1D6AB8)

// Typography colors
val TextCyanLabel = Color(0xFF4EE7FF)
val TextWhiteDigit = Color(0xFFF6FAFF)
val TextMutedBlue = Color(0xFF8CB4E8)

// Accents & ranks
val PauseCyan = Color(0xFF2CE3FF)
val PauseBlue = Color(0xFF1072E8)
val TrailMagenta = Color(0xAAE04BFF)
val TrailPurple = Color(0x448A2BE2)
val SparkleGold = Color(0xFFFFF3B0)
val DangerRed = Color(0xFFFF4D5A)
val SuccessGreen = Color(0xFF69F05E)
val GoldRank = Color(0xFFFFD54F)
val SilverRank = Color(0xFFD0DCE8)
val BronzeRank = Color(0xFFFF9E5E)

// Material 3 mapping tokens
val PrimaryCyan = Color(0xFF33D6FF)
val OnPrimaryDark = Color(0xFF04142E)
val SecondaryViolet = Color(0xFFAE7DFF)
val SurfaceDark = Color(0xFF091A42)
val SurfaceVariantDark = Color(0xFF13285C)
val OnSurfaceLight = Color(0xFFF4F8FF)
val ErrorCoral = Color(0xFFFF5E6B)

// 7 Jewel Block Palettes directly inspired by the attached screenshot
data class JewelPalette(
    val base: Color,
    val lightBevel: Color,
    val leftBevel: Color,
    val rightBevel: Color,
    val darkBevel: Color,
    val innerFace: Color,
    val glow: Color,
)

// Red (O-piece in screenshot)
val JewelRed = JewelPalette(
    base = Color(0xFFEE3B2B),
    lightBevel = Color(0xFFFF8F80),
    leftBevel = Color(0xFFF86352),
    rightBevel = Color(0xFFC92418),
    darkBevel = Color(0xFF8E140B),
    innerFace = Color(0xFFE93224),
    glow = Color(0xFFFF4F42),
)

// Lime Green (top-left & bottom-right in screenshot)
val JewelGreen = JewelPalette(
    base = Color(0xFF6FD622),
    lightBevel = Color(0xFFC0F87E),
    leftBevel = Color(0xFF93E845),
    rightBevel = Color(0xFF4CA810),
    darkBevel = Color(0xFF2D6E04),
    innerFace = Color(0xFF65CC1B),
    glow = Color(0xFF8BFF3D),
)

// Sun Yellow (left mid in screenshot)
val JewelYellow = JewelPalette(
    base = Color(0xFFFFCF1F),
    lightBevel = Color(0xFFFFF49C),
    leftBevel = Color(0xFFFFE15A),
    rightBevel = Color(0xFFD69E00),
    darkBevel = Color(0xFF946600),
    innerFace = Color(0xFFFAC614),
    glow = Color(0xFFFFE04A),
)

// Vivid Orange (center-left in screenshot)
val JewelOrange = JewelPalette(
    base = Color(0xFFFF7A12),
    lightBevel = Color(0xFFFFC87A),
    leftBevel = Color(0xFFFF9E42),
    rightBevel = Color(0xFFCF5200),
    darkBevel = Color(0xFF8F3000),
    innerFace = Color(0xFFF7710C),
    glow = Color(0xFFFF9B3D),
)

// Electric Cyan (bottom-left & right in screenshot)
val JewelCyan = JewelPalette(
    base = Color(0xFF1FD3FF),
    lightBevel = Color(0xFFA6F2FF),
    leftBevel = Color(0xFF5CE2FF),
    rightBevel = Color(0xFF0A9CD1),
    darkBevel = Color(0xFF04618C),
    innerFace = Color(0xFF18C9FA),
    glow = Color(0xFF5EE8FF),
)

// Violet Purple (bottom-left-center in screenshot)
val JewelPurple = JewelPalette(
    base = Color(0xFF996BFF),
    lightBevel = Color(0xFFD9C4FF),
    leftBevel = Color(0xFFB591FF),
    rightBevel = Color(0xFF7244DB),
    darkBevel = Color(0xFF4922A3),
    innerFace = Color(0xFF8F5FF7),
    glow = Color(0xFFB894FF),
)

// Rose Pink (right side in screenshot)
val JewelPink = JewelPalette(
    base = Color(0xFFED5B97),
    lightBevel = Color(0xFFFFB2D1),
    leftBevel = Color(0xFFF781B2),
    rightBevel = Color(0xFFC23670),
    darkBevel = Color(0xFF851A48),
    innerFace = Color(0xFFE64E8D),
    glow = Color(0xFFFF7CB2),
)

// Royal Blue accent (also visible bottom-right in screenshot)
val JewelBlue = JewelPalette(
    base = Color(0xFF2B7BFF),
    lightBevel = Color(0xFF9AC2FF),
    leftBevel = Color(0xFF5A9BFF),
    rightBevel = Color(0xFF1856C9),
    darkBevel = Color(0xFF0C3487),
    innerFace = Color(0xFF2270F5),
    glow = Color(0xFF5CA2FF),
)
