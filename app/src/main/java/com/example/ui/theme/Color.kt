package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.example.data.model.AppThemeId

// Theme 1: Blender Studio (Charcoal + Blender Orange + Viewport Cyan)
val BlenderStudioColorScheme = darkColorScheme(
    primary = Color(0xFFF5792A),
    onPrimary = Color(0xFF1A0A00),
    primaryContainer = Color(0xFF4A2108),
    onPrimaryContainer = Color(0xFFFFDCC7),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF002438),
    secondaryContainer = Color(0xFF0D3349),
    onSecondaryContainer = Color(0xFFC8ECFF),
    tertiary = Color(0xFF94A3B8),
    onTertiary = Color(0xFF111827),
    background = Color(0xFF11131A),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF171A24),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF212636),
    onSurfaceVariant = Color(0xFFB4BED2),
    surfaceContainerLowest = Color(0xFF0C0E14),
    surfaceContainerLow = Color(0xFF151822),
    surfaceContainer = Color(0xFF1B1F2C),
    surfaceContainerHigh = Color(0xFF232838),
    surfaceContainerHighest = Color(0xFF2C3246),
    outline = Color(0xFF3D455E),
    outlineVariant = Color(0xFF282E40),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF2E0004)
)

// Theme 2: Cyber Neon (Obsidian + Electric Cyan + Neon Violet)
val CyberNeonColorScheme = darkColorScheme(
    primary = Color(0xFF00E5FF),
    onPrimary = Color(0xFF002229),
    primaryContainer = Color(0xFF003B47),
    onPrimaryContainer = Color(0xFFB8F8FF),
    secondary = Color(0xFFC084FC),
    onSecondary = Color(0xFF23053D),
    secondaryContainer = Color(0xFF3B1261),
    onSecondaryContainer = Color(0xFFF0DBFF),
    tertiary = Color(0xFFF472B6),
    onTertiary = Color(0xFF31001A),
    background = Color(0xFF090D16),
    onBackground = Color(0xFFEAF6FF),
    surface = Color(0xFF101626),
    onSurface = Color(0xFFEAF6FF),
    surfaceVariant = Color(0xFF192238),
    onSurfaceVariant = Color(0xFF9DB5D4),
    surfaceContainerLowest = Color(0xFF060911),
    surfaceContainerLow = Color(0xFF0E1422),
    surfaceContainer = Color(0xFF141C2E),
    surfaceContainerHigh = Color(0xFF1C263D),
    surfaceContainerHighest = Color(0xFF25324F),
    outline = Color(0xFF2F4063),
    outlineVariant = Color(0xFF1E2942),
    error = Color(0xFFFF5E7E),
    onError = Color(0xFF2D000D)
)

// Theme 3: Warm Daylight (Studio Ivory + Terracotta Orange + Deep Slate)
val WarmDaylightColorScheme = lightColorScheme(
    primary = Color(0xFFD9531E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFE1D3),
    onPrimaryContainer = Color(0xFF541800),
    secondary = Color(0xFF0284C7),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD8F0FF),
    onSecondaryContainer = Color(0xFF002D47),
    tertiary = Color(0xFF475569),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF9F7F3),
    onBackground = Color(0xFF171A21),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF171A21),
    surfaceVariant = Color(0xFFEDE8E0),
    onSurfaceVariant = Color(0xFF535B6B),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5F2EC),
    surfaceContainer = Color(0xFFEEEAE2),
    surfaceContainerHigh = Color(0xFFE7E2D8),
    surfaceContainerHighest = Color(0xFFDFD9CE),
    outline = Color(0xFFBDB5A8),
    outlineVariant = Color(0xFFE2DDD3),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF)
)

// Theme 4: Emerald Terminal (Matrix Obsidian + Mint Emerald + Amber)
val EmeraldTerminalColorScheme = darkColorScheme(
    primary = Color(0xFF10B981),
    onPrimary = Color(0xFF002418),
    primaryContainer = Color(0xFF08422E),
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = Color(0xFFF59E0B),
    onSecondary = Color(0xFF291800),
    secondaryContainer = Color(0xFF4A2E04),
    onSecondaryContainer = Color(0xFFFDE68A),
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF002116),
    background = Color(0xFF08120E),
    onBackground = Color(0xFFE6F9F1),
    surface = Color(0xFF0E1D17),
    onSurface = Color(0xFFE6F9F1),
    surfaceVariant = Color(0xFF162C23),
    onSurfaceVariant = Color(0xFF9ACBB6),
    surfaceContainerLowest = Color(0xFF050D0A),
    surfaceContainerLow = Color(0xFF0C1813),
    surfaceContainer = Color(0xFF12231C),
    surfaceContainerHigh = Color(0xFF192E25),
    surfaceContainerHighest = Color(0xFF213B30),
    outline = Color(0xFF2E5243),
    outlineVariant = Color(0xFF1D352B),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF2E0004)
)

// Theme 5: Sunset Render (Velvet Plum + Coral Rose + Warm Gold)
val SunsetPlumColorScheme = darkColorScheme(
    primary = Color(0xFFFB7185),
    onPrimary = Color(0xFF38000F),
    primaryContainer = Color(0xFF5E1125),
    onPrimaryContainer = Color(0xFFFFD9DF),
    secondary = Color(0xFFFBBF24),
    onSecondary = Color(0xFF291C00),
    secondaryContainer = Color(0xFF4B3502),
    onSecondaryContainer = Color(0xFFFEF08A),
    tertiary = Color(0xFFA78BFA),
    onTertiary = Color(0xFF1D0D42),
    background = Color(0xFF150F1E),
    onBackground = Color(0xFFF7EFFA),
    surface = Color(0xFF1E162B),
    onSurface = Color(0xFFF7EFFA),
    surfaceVariant = Color(0xFF2B203D),
    onSurfaceVariant = Color(0xFFCBBAD9),
    surfaceContainerLowest = Color(0xFF0F0A16),
    surfaceContainerLow = Color(0xFF1A1326),
    surfaceContainer = Color(0xFF221A31),
    surfaceContainerHigh = Color(0xFF2B213D),
    surfaceContainerHighest = Color(0xFF362A4C),
    outline = Color(0xFF4B3B66),
    outlineVariant = Color(0xFF322745),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF2E0004)
)

fun colorSchemeForTheme(themeId: AppThemeId): ColorScheme = when (themeId) {
    AppThemeId.BLENDER_STUDIO -> BlenderStudioColorScheme
    AppThemeId.CYBER_NEON -> CyberNeonColorScheme
    AppThemeId.WARM_DAYLIGHT -> WarmDaylightColorScheme
    AppThemeId.EMERALD_TERMINAL -> EmeraldTerminalColorScheme
    AppThemeId.SUNSET_PLUM -> SunsetPlumColorScheme
}
