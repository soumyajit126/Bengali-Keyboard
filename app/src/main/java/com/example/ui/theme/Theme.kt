package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LipiLightColorScheme = lightColorScheme(
    primary = Terracotta,
    onPrimary = Color.White,
    primaryContainer = TerracottaContainerLight,
    onPrimaryContainer = Color(0xFF5D1D10),
    secondary = IndigoInk,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDE3EF),
    onSecondaryContainer = IndigoInkDeep,
    tertiary = PrivacyTeal,
    onTertiary = Color.White,
    tertiaryContainer = PrivacyTealContainerLight,
    onTertiaryContainer = Color(0xFF0A3A35),
    background = AlabasterBg,
    onBackground = InkTextPrimary,
    surface = AlabasterSurface,
    onSurface = InkTextPrimary,
    surfaceVariant = AlabasterSurfaceVariant,
    onSurfaceVariant = InkTextSecondary,
    outline = AlabasterOutline,
    outlineVariant = AlabasterOutlineVariant,
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

private val LipiDarkColorScheme = darkColorScheme(
    primary = TerracottaBright,
    onPrimary = Color(0xFF2B0A04),
    primaryContainer = TerracottaContainerDark,
    onPrimaryContainer = Color(0xFFFFDAD2),
    secondary = Color(0xFFB4C5E4),
    onSecondary = IndigoInkDeep,
    secondaryContainer = IndigoInkLight,
    onSecondaryContainer = Color(0xFFE5ECFA),
    tertiary = PrivacyTealBright,
    onTertiary = Color(0xFF00201C),
    tertiaryContainer = PrivacyTealContainerDark,
    onTertiaryContainer = Color(0xFFB7ECE5),
    background = ObsidianBg,
    onBackground = ObsidianTextPrimary,
    surface = ObsidianSurface,
    onSurface = ObsidianTextPrimary,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = ObsidianTextSecondary,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val LipiShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Immutable
data class KeyboardPalette(
    val canvas: Color,
    val toolbar: Color,
    val keySurface: Color,
    val keyFnSurface: Color,
    val keyPressed: Color,
    val keyText: Color,
    val keyHintText: Color,
    val keyBorder: Color,
    val accent: Color,
    val onAccent: Color,
    val voiceSurface: Color,
    val voiceActive: Color,
    val offlineBadge: Color
)

val LightKeyboardPalette = KeyboardPalette(
    canvas = KeyboardCanvasLight,
    toolbar = Color(0xFFF5F1EB),
    keySurface = KeyBgLight,
    keyFnSurface = KeyFnBgLight,
    keyPressed = Color(0xFFDED6C9),
    keyText = InkTextPrimary,
    keyHintText = Color(0xFF7B756B),
    keyBorder = KeyBorderLight,
    accent = Terracotta,
    onAccent = Color.White,
    voiceSurface = IndigoInk,
    voiceActive = Terracotta,
    offlineBadge = PrivacyTeal
)

val DarkKeyboardPalette = KeyboardPalette(
    canvas = KeyboardCanvasDark,
    toolbar = Color(0xFF151C28),
    keySurface = KeyBgDark,
    keyFnSurface = KeyFnBgDark,
    keyPressed = Color(0xFF334059),
    keyText = ObsidianTextPrimary,
    keyHintText = Color(0xFF8390A6),
    keyBorder = KeyBorderDark,
    accent = TerracottaBright,
    onAccent = Color.White,
    voiceSurface = IndigoInkLight,
    voiceActive = TerracottaBright,
    offlineBadge = PrivacyTealBright
)

val LocalKeyboardPalette = staticCompositionLocalOf { LightKeyboardPalette }

@Composable
fun LipiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) LipiDarkColorScheme else LipiLightColorScheme
    val keyboardPalette = if (darkTheme) DarkKeyboardPalette else LightKeyboardPalette

    CompositionLocalProvider(LocalKeyboardPalette provides keyboardPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LipiTypography,
            shapes = LipiShapes,
            content = content
        )
    }
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    LipiTheme(darkTheme = darkTheme, content = content)
}
