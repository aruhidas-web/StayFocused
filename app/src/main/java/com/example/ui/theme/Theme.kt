package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class ReaderThemeMode {
    SEPIA,
    DARK
}

@Immutable
data class BookReaderExtendedColors(
    val isDark: Boolean,
    val canvas: Color,
    val surfaceElevated: Color,
    val card: Color,
    val inkPrimary: Color,
    val inkMuted: Color,
    val accent: Color,
    val hairline: Color,
    val hudScrim: Color,
    val pinFill: Color,
    val pinInk: Color
)

private val SepiaExtendedColors = BookReaderExtendedColors(
    isDark = false,
    canvas = SepiaCanvas,
    surfaceElevated = SepiaSurfaceElevated,
    card = SepiaCard,
    inkPrimary = SepiaInkPrimary,
    inkMuted = SepiaInkMuted,
    accent = SepiaAccentSienna,
    hairline = SepiaHairline,
    hudScrim = Color(0xEBEDE2C8),
    pinFill = SepiaAccentSienna,
    pinInk = SepiaOnAccent
)

private val DarkExtendedColors = BookReaderExtendedColors(
    isDark = true,
    canvas = DarkCanvas,
    surfaceElevated = DarkSurfaceElevated,
    card = DarkCard,
    inkPrimary = DarkInkPrimary,
    inkMuted = DarkInkMuted,
    accent = DarkAccentAmber,
    hairline = DarkHairline,
    hudScrim = Color(0xEB211D1A),
    pinFill = DarkAccentAmber,
    pinInk = DarkOnAccent
)

val LocalBookReaderColors = staticCompositionLocalOf { SepiaExtendedColors }

private val SepiaColorScheme = lightColorScheme(
    primary = SepiaAccentSienna,
    onPrimary = SepiaOnAccent,
    primaryContainer = SepiaCard,
    onPrimaryContainer = SepiaInkPrimary,
    secondary = SepiaInkMuted,
    onSecondary = SepiaOnAccent,
    secondaryContainer = SepiaSurfaceElevated,
    onSecondaryContainer = SepiaInkPrimary,
    background = SepiaCanvas,
    onBackground = SepiaInkPrimary,
    surface = SepiaCanvas,
    onSurface = SepiaInkPrimary,
    surfaceVariant = SepiaSurfaceElevated,
    onSurfaceVariant = SepiaInkMuted,
    outline = SepiaHairline,
    outlineVariant = SepiaHairline,
    error = SepiaError,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkAccentAmber,
    onPrimary = DarkOnAccent,
    primaryContainer = DarkCard,
    onPrimaryContainer = DarkInkPrimary,
    secondary = DarkInkMuted,
    onSecondary = DarkOnAccent,
    secondaryContainer = DarkSurfaceElevated,
    onSecondaryContainer = DarkInkPrimary,
    background = DarkCanvas,
    onBackground = DarkInkPrimary,
    surface = DarkCanvas,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkInkMuted,
    outline = DarkHairline,
    outlineVariant = DarkHairline,
    error = DarkError,
    onError = Color(0xFF1A0A08)
)

@Composable
fun BookReaderTheme(
    themeMode: ReaderThemeMode = ReaderThemeMode.SEPIA,
    content: @Composable () -> Unit
) {
    val isDark = themeMode == ReaderThemeMode.DARK
    val colorScheme = if (isDark) DarkColorScheme else SepiaColorScheme
    val extendedColors = if (isDark) DarkExtendedColors else SepiaExtendedColors

    CompositionLocalProvider(LocalBookReaderColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BookReaderTypography,
            content = content
        )
    }
}
