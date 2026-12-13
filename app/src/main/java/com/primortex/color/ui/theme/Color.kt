package com.primortex.color.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// "Color Nook" palette: warm paper ground, cocoa ink. Chrome stays quiet so the
// user's picked colors carry the screen. Swatches should sit on Paper/Cream mats.
private val Oat = Color(0xFFF3EADB)
private val Paper = Color(0xFFFFFDF8)
private val Cocoa = Color(0xFF3B2A22)
private val CocoaSoft = Color(0xFF6B5547)
private val Sand = Color(0xFFE8DCC8)
private val SandLine = Color(0xFFE0D2BC)

// Dark mirrors the light ladder step for step: ground (Oat/Night), card (Paper/NightCard),
// fill drawn on a card (Sand/NightFill), hairline (SandLine/NightLine). Each step must stay
// visibly apart from the one before it, or chips and tags vanish into their card.
private val Night = Color(0xFF241C19)
private val NightCard = Color(0xFF3A2D27)
private val NightFill = Color(0xFF4F3F36)
private val Cream = Color(0xFFF6EBDD)
private val CreamSoft = Color(0xFFCDB9A6)
private val NightLine = Color(0xFF64524A)

/** Mascot pastels, also the fills of icon badges. The same in light and dark. */
val PastelSky = Color(0xFF8ECAE6)
val PastelButter = Color(0xFFFFD166)
val PastelSage = Color(0xFFB8D8B8)
val PastelPink = Color(0xFFFFB3AB)
val PastelLilac = Color(0xFFC3B1E1)

/** Border drawn around every swatch so colors read true on the warm ground ("sticker" look). */
val ColorScheme.swatchMat: Color
    get() = if (background.luminance() < 0.5f) Cream else Paper

/** Cocoa or paper ink, whichever reads on [fill]. Same 0.179 luminance split as WCAG contrast. */
fun readableInkOn(fill: Color): Color = if (fill.luminance() > 0.179f) Cocoa else Paper

val CozyLightColorScheme = lightColorScheme(
    primary = Cocoa,
    onPrimary = Paper,
    primaryContainer = Color(0xFFEBDCC6),
    onPrimaryContainer = Cocoa,
    inversePrimary = Cream,

    secondary = CocoaSoft,
    onSecondary = Paper,
    secondaryContainer = Sand,
    onSecondaryContainer = Cocoa,

    tertiary = Color(0xFFB8482A),
    onTertiary = Paper,
    tertiaryContainer = Color(0xFFF7D9CC),
    onTertiaryContainer = Color(0xFF5A2412),

    background = Oat,
    onBackground = Cocoa,
    surface = Oat,
    onSurface = Cocoa,
    surfaceVariant = Sand,
    onSurfaceVariant = CocoaSoft,
    surfaceTint = Cocoa,

    inverseSurface = Cocoa,
    inverseOnSurface = Oat,

    error = Color(0xFFB3261E),
    onError = Paper,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),

    outline = Color(0xFF9C8773),
    outlineVariant = SandLine,
    scrim = Color(0x99241C19),

    surfaceBright = Paper,
    surfaceDim = Color(0xFFE6DAC6),
    surfaceContainerLowest = Paper,
    surfaceContainerLow = Paper,
    surfaceContainer = Color(0xFFFBF5EA),
    surfaceContainerHigh = Color(0xFFF7EFE2),
    surfaceContainerHighest = Paper,
)

val CozyDarkColorScheme = darkColorScheme(
    primary = Cream,
    onPrimary = Night,
    primaryContainer = NightFill,
    onPrimaryContainer = Cream,
    inversePrimary = Cocoa,

    secondary = CreamSoft,
    onSecondary = Night,
    secondaryContainer = NightFill,
    onSecondaryContainer = Cream,

    tertiary = Color(0xFFF08A66),
    onTertiary = Color(0xFF3A1608),
    // Dusty clay, the night version of the light theme's peach: tinted, not saturated.
    tertiaryContainer = Color(0xFF5E3D32),
    onTertiaryContainer = Color(0xFFFBD9CC),

    background = Night,
    onBackground = Cream,
    surface = Night,
    onSurface = Cream,
    surfaceVariant = NightFill,
    onSurfaceVariant = CreamSoft,
    surfaceTint = Cream,

    inverseSurface = Cream,
    inverseOnSurface = Night,

    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),

    outline = Color(0xFF9A8676),
    outlineVariant = NightLine,
    scrim = Color(0xB3000000),

    surfaceBright = NightFill,
    surfaceDim = Color(0xFF1E1714),
    // The app uses surfaceContainerLowest as its card color (Paper in light), so in dark
    // it must be lighter than the ground, not darker as the Material default would be.
    surfaceContainerLowest = NightCard,
    surfaceContainerLow = Color(0xFF2E2420),
    surfaceContainer = Color(0xFF332823),
    surfaceContainerHigh = NightCard,
    surfaceContainerHighest = NightCard,
)
