package com.jeebty.app.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import com.jeebty.app.R

val BeirutiFont = FontFamily(
    Font(R.font.beiruti_medium, FontWeight.Medium),
    Font(R.font.beiruti_bold, FontWeight.Bold),
    Font(R.font.beiruti_extrabold, FontWeight.ExtraBold),
)

val IbmPlexFont = FontFamily(
    Font(R.font.ibm_plex_sans_arabic_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.SemiBold),
)

@Immutable
data class JeebtyPalette(
    val isDark: Boolean,
    val background: Color,
    val foreground: Color,
    val primary: Color,
    val primaryForeground: Color,
    val secondary: Color,
    val secondaryForeground: Color,
    val muted: Color,
    val mutedForeground: Color,
    val accent: Color,
    val border: Color,
    val card: Color,
    val gold: Color,
    val goldStrong: Color,
    val teal: Color,
    val burgundy: Color,
    val hero: Color,
    val heroForeground: Color,
    val glow: Color,
    val googleBg: Color,
    val googleText: Color,
    val googleBorder: Color,
)

val LightPalette = JeebtyPalette(
    isDark = false,
    background = Color(0xFFF4F7FB),
    foreground = Color(0xFF0B192C),
    primary = Color(0xFFF15A24),
    primaryForeground = Color(0xFFFFFFFF),
    secondary = Color(0xFFE8EFF7),
    secondaryForeground = Color(0xFF0B192C),
    muted = Color(0xFFE8EFF7),
    mutedForeground = Color(0xFF546A85),
    accent = Color(0xFFE0F5FA),
    border = Color(0xFFD6E1EF),
    card = Color(0xFFFFFFFF),
    gold = Color(0xFFF4A261),
    goldStrong = Color(0xFFD4792B),
    teal = Color(0xFF0092B3),
    burgundy = Color(0xFFD93848),
    hero = Color(0xFF0B192C),
    heroForeground = Color(0xFFFFFFFF),
    glow = Color(0xFFF15A24),
    googleBg = Color(0xFFFFFFFF),
    googleText = Color(0xFF1F1F1F),
    googleBorder = Color(0xFF747774),
)

val DarkPalette = JeebtyPalette(
    isDark = true,
    background = Color(0xFF0B192C),
    foreground = Color(0xFFFFFFFF),
    primary = Color(0xFFF15A24),
    primaryForeground = Color(0xFFFFFFFF),
    secondary = Color(0xFF182D4D),
    secondaryForeground = Color(0xFFE3EDF8),
    muted = Color(0xFF182D4D),
    mutedForeground = Color(0xFF94A8C4),
    accent = Color(0xFF15324B),
    border = Color(0xFF1E355A),
    card = Color(0xFF12233D),
    gold = Color(0xFFF4A261),
    goldStrong = Color(0xFFF4A261),
    teal = Color(0xFF00B4D8),
    burgundy = Color(0xFFFF5A5F),
    hero = Color(0xFF12233D),
    heroForeground = Color(0xFFFFFFFF),
    glow = Color(0xFFF15A24),
    googleBg = Color(0xFF131415),
    googleText = Color(0xFFE3E3E1),
    googleBorder = Color(0xFF909390),
)

val LocalJeebtyPalette = staticCompositionLocalOf { DarkPalette }

@Composable
fun JeebtyTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkPalette else LightPalette
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.primaryForeground,
            secondary = palette.secondary,
            onSecondary = palette.secondaryForeground,
            background = palette.background,
            onBackground = palette.foreground,
            surface = palette.card,
            onSurface = palette.foreground,
            outline = palette.border,
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.primaryForeground,
            secondary = palette.secondary,
            onSecondary = palette.secondaryForeground,
            background = palette.background,
            onBackground = palette.foreground,
            surface = palette.card,
            onSurface = palette.foreground,
            outline = palette.border,
        )
    }

    CompositionLocalProvider(LocalJeebtyPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
