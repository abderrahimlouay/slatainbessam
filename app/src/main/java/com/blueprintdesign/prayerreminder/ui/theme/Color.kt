package com.blueprintdesign.prayerreminder.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Brand palette — "quiet spirituality": deep emerald, warm sand-gold, warm off-white.
val Emerald = Color(0xFF0F5C4D)
val EmeraldDeep = Color(0xFF0A4238)
val EmeraldLight = Color(0xFF5FD1B5)
val SandGold = Color(0xFFC9A24B)
val SandGoldLight = Color(0xFFE3C47A)
val Terracotta = Color(0xFFB3422E)
val NightGreenBlack = Color(0xFF0B1512)

val LightColors = lightColorScheme(
    primary = Emerald,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCDEBE2),
    onPrimaryContainer = Color(0xFF00201A),
    inversePrimary = EmeraldLight,
    secondary = Color(0xFF7A5D14), // gold darkened for AA text contrast on light surfaces
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF3E3B8),
    onSecondaryContainer = Color(0xFF3A2C00),
    tertiary = Color(0xFF3D6373),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC1E8FB),
    onTertiaryContainer = Color(0xFF001F29),
    background = Color(0xFFF8F5EE),
    onBackground = Color(0xFF1B1C19),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1B1C19),
    surfaceVariant = Color(0xFFEFEADF),
    onSurfaceVariant = Color(0xFF4B4A42),
    surfaceTint = Emerald,
    inverseSurface = Color(0xFF30312D),
    inverseOnSurface = Color(0xFFF2F0E9),
    error = Terracotta,
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD2),
    onErrorContainer = Color(0xFF3E0500),
    outline = Color(0xFF7B7869),
    outlineVariant = Color(0xFFD6D0C2),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE2DDD2),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFCFAF5),
    surfaceContainer = Color(0xFFF5F1E8),
    surfaceContainerHigh = Color(0xFFEFEADF),
    surfaceContainerHighest = Color(0xFFE9E3D6),
)

val DarkColors = darkColorScheme(
    primary = EmeraldLight,
    onPrimary = Color(0xFF00382D),
    primaryContainer = Emerald,
    onPrimaryContainer = Color(0xFFB9F2E1),
    inversePrimary = Emerald,
    secondary = SandGoldLight,
    onSecondary = Color(0xFF3D2E00),
    secondaryContainer = Color(0xFF5A4511),
    onSecondaryContainer = Color(0xFFF7E2AE),
    tertiary = Color(0xFFA5CCDF),
    onTertiary = Color(0xFF073543),
    tertiaryContainer = Color(0xFF244C5B),
    onTertiaryContainer = Color(0xFFC1E8FB),
    background = NightGreenBlack,
    onBackground = Color(0xFFE1E6E2),
    surface = Color(0xFF12201B),
    onSurface = Color(0xFFE1E6E2),
    surfaceVariant = Color(0xFF2A3833),
    onSurfaceVariant = Color(0xFFBCC9C3),
    surfaceTint = EmeraldLight,
    inverseSurface = Color(0xFFE1E6E2),
    inverseOnSurface = Color(0xFF1B2420),
    error = Color(0xFFF0A08F),
    onError = Color(0xFF5C1407),
    errorContainer = Color(0xFF8A2E1D),
    onErrorContainer = Color(0xFFFFDAD2),
    outline = Color(0xFF87938E),
    outlineVariant = Color(0xFF3E4B46),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF2C3A35),
    surfaceDim = NightGreenBlack,
    surfaceContainerLowest = Color(0xFF08110E),
    surfaceContainerLow = Color(0xFF0F1C17),
    surfaceContainer = Color(0xFF12201B),
    surfaceContainerHigh = Color(0xFF1A2A24),
    surfaceContainerHighest = Color(0xFF22332D),
)

/** Hero card gradients, tinted by the time of day of the *next* prayer. White text passes AA on all. */
enum class HeroTint(val start: Color, val end: Color) {
    DAWN(Color(0xFF0F5C4D), Color(0xFF1F3B5E)),
    DAY(Color(0xFF13705D), Color(0xFF0A4238)),
    DUSK(Color(0xFF0F5C4D), Color(0xFF5B3A26)),
    NIGHT(Color(0xFF0B4A3F), Color(0xFF0A1B26)),
}
