package com.dhikr.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Brand palette: calm emerald, warm ivory and restrained antique gold.
val Emerald = Color(0xFF1F5C4A)
val EmeraldDeep = Color(0xFF123B30)
val EmeraldSoft = Color(0xFFD5E8DE)
val Gold = Color(0xFF8A6A32)
val GoldLight = Color(0xFFC49A52)
val GoldPale = Color(0xFFF3E4C3)
val Ivory = Color(0xFFF6F3EA)
val Ink = Color(0xFF1B2923)

val LightColors = lightColorScheme(
    primary = Emerald,
    onPrimary = Color.White,
    primaryContainer = EmeraldSoft,
    onPrimaryContainer = Color(0xFF0B2B22),
    secondary = Gold,
    onSecondary = Color.White,
    secondaryContainer = GoldPale,
    onSecondaryContainer = Color(0xFF3B2B0C),
    tertiary = Color(0xFF4F6F62),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD2E8DC),
    onTertiaryContainer = Color(0xFF0C2018),
    background = Ivory,
    onBackground = Ink,
    surface = Ivory,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE9E6DA),
    onSurfaceVariant = Color(0xFF55645C),
    surfaceTint = Emerald,
    inverseSurface = Color(0xFF2D3530),
    inverseOnSurface = Color(0xFFF0F1EB),
    inversePrimary = Color(0xFF8FD4B8),
    outline = Color(0xFF849088),
    outlineVariant = Color(0xFFD6CFBF),
    scrim = Color.Black,
    surfaceBright = Color(0xFFFFFDF8),
    surfaceDim = Color(0xFFE7E2D6),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFCF9F2),
    surfaceContainer = Color(0xFFF2EDE1),
    surfaceContainerHigh = Color(0xFFEBE5D8),
    surfaceContainerHighest = Color(0xFFE4DDCE),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B)
)

val DarkColors = darkColorScheme(
    primary = Color(0xFF7FC8AC),
    onPrimary = Color(0xFF07382A),
    primaryContainer = Color(0xFF1C4B3D),
    onPrimaryContainer = Color(0xFFBDEEDB),
    secondary = Color(0xFFD8B36A),
    onSecondary = Color(0xFF3D2E10),
    secondaryContainer = Color(0xFF4E3D1C),
    onSecondaryContainer = Color(0xFFF5DEB0),
    tertiary = Color(0xFF9CCBB7),
    onTertiary = Color(0xFF0B382A),
    tertiaryContainer = Color(0xFF24513F),
    onTertiaryContainer = Color(0xFFB8ECD6),
    background = Color(0xFF0D1512),
    onBackground = Color(0xFFE6EDE8),
    surface = Color(0xFF0D1512),
    onSurface = Color(0xFFE6EDE8),
    surfaceVariant = Color(0xFF1A2621),
    onSurfaceVariant = Color(0xFFB5C2BA),
    surfaceTint = Color(0xFF7FC8AC),
    inverseSurface = Color(0xFFE6EDE8),
    inverseOnSurface = Color(0xFF26302B),
    inversePrimary = Emerald,
    outline = Color(0xFF89978F),
    outlineVariant = Color(0xFF2D3E36),
    scrim = Color.Black,
    surfaceBright = Color(0xFF33413B),
    surfaceDim = Color(0xFF0D1512),
    surfaceContainerLowest = Color(0xFF09100D),
    surfaceContainerLow = Color(0xFF111C18),
    surfaceContainer = Color(0xFF15211D),
    surfaceContainerHigh = Color(0xFF1F2D27),
    surfaceContainerHighest = Color(0xFF2A3832),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)
