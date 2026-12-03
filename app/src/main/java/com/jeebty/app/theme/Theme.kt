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
    val googleBg: Color,
    val googleText: Color,
    val googleBorder: Color,
)

val LightPalette = JeebtyPalette(
    isDark = false,
    background = Color(0xFFF8F6F1),
    foreground = Color(0xFF161616),
    primary = Color(0xFF034139),
    primaryForeground = Color(0xFFF8F6F1),
    secondary = Color(0xFFEDEBE0),
    secondaryForeground = Color(0xFF034139),
    muted = Color(0xFFEDEBE0),
    mutedForeground = Color(0xFF6F6B6A),
    accent = Color(0xFFD4E6E0),
    border = Color(0xFFE4E0D3),
    card = Color(0xFFFDFCF9),
    gold = Color(0xFFB7A779),
    goldStrong = Color(0xFF968460),
    teal = Color(0xFF438176),
    burgundy = Color(0xFF6C212E),
    hero = Color(0xFF034139),
    heroForeground = Color(0xFFF8F6F1),
    googleBg = Color(0xFFFFFFFF),
    googleText = Color(0xFF1F1F1F),
    googleBorder = Color(0xFF747774),
)

val DarkPalette = JeebtyPalette(
    isDark = true,
    background = Color(0xFF091814),
    foreground = Color(0xFFF3F2EA),
    primary = Color(0xFF92C4B2),
    primaryForeground = Color(0xFF081A16),
    secondary = Color(0xFF172824),
    secondaryForeground = Color(0xFFD3E2DC),
    muted = Color(0xFF172824),
    mutedForeground = Color(0xFF929F9A),
    accent = Color(0xFF1D332E),
    border = Color(0xFF273D37),
    card = Color(0xFF121F1C),
    gold = Color(0xFFB7A779),
    goldStrong = Color(0xFFC4B385),
    teal = Color(0xFF74B3A7),
    burgundy = Color(0xFFE98791),
    hero = Color(0xFF00352C),
    heroForeground = Color(0xFFF8F6F1),
    googleBg = Color(0xFF131415),
    googleText = Color(0xFFE3E3E1),
    googleBorder = Color(0xFF909390),
)

val LocalJeebtyPalette = staticCompositionLocalOf { LightPalette }

@Composable
fun JeebtyTheme(
    darkTheme: Boolean = false,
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
