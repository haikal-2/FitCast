package com.fitcast.cuacagaya.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object FitCastDimens {
    val Grid1 = 8.dp
    val Grid2 = 16.dp
    val Grid3 = 24.dp
    val Grid4 = 32.dp
    val RadiusCard = 16.dp
    val RadiusHero = 24.dp
    val MinTouchTarget = 48.dp
}

@Immutable
data class FitCastExtendedColors(
    val obsidianChrome: Color,
    val darkCardSurface: Color,
    val elevatedSurface: Color,
    val voltLime: Color,
    val onVoltLime: Color,
    val electricCobalt: Color,
    val onElectricCobalt: Color,
    val softIceTint: Color,
    val onSoftIceTint: Color,
    val laundryRed: Color,
    val dangerText: Color,
    val softDangerTint: Color,
    val garmentBackdrop: Color,
    val mutedText: Color,
    val subtleBorder: Color,
    val successGreen: Color,
    val successContainer: Color
)

private val FitCastDarkExtendedColors = FitCastExtendedColors(
    obsidianChrome = FitCastBackground,
    darkCardSurface = FitCastSurface,
    elevatedSurface = FitCastSurfaceElevated,
    voltLime = FitCastPrimary,
    onVoltLime = FitCastBackground,
    electricCobalt = FitCastInfo,
    onElectricCobalt = FitCastBackground,
    softIceTint = FitCastInfoContainer,
    onSoftIceTint = FitCastTextPrimary,
    laundryRed = FitCastDanger,
    dangerText = FitCastDangerText,
    softDangerTint = FitCastDangerContainer,
    garmentBackdrop = FitCastSurfaceElevated,
    mutedText = FitCastTextSecondary,
    subtleBorder = FitCastBorder,
    successGreen = FitCastSuccess,
    successContainer = FitCastSuccessContainer
)

private val FitCastLightExtendedColors = FitCastExtendedColors(
    obsidianChrome = Color(0xFFFFFFFF),
    darkCardSurface = Color(0xFFFFFFFF),
    elevatedSurface = Color(0xFFEDF2F4),
    voltLime = Color(0xFFBCFF5E),
    onVoltLime = Color(0xFF141817),
    electricCobalt = Color(0xFF0366FF),
    onElectricCobalt = Color(0xFFFFFFFF),
    softIceTint = Color(0xFFEEF2FF),
    onSoftIceTint = Color(0xFF141817),
    laundryRed = Color(0xFFDC2626),
    dangerText = Color(0xFFB91C1C),
    softDangerTint = Color(0xFFFEE2E2),
    garmentBackdrop = Color(0xFFF1F5F9),
    mutedText = Color(0xFF525C58),
    subtleBorder = Color(0xFFE2E8F0),
    successGreen = Color(0xFF15803D),
    successContainer = Color(0xFFDCFCE7)
)

val LocalFitCastColors = staticCompositionLocalOf { FitCastDarkExtendedColors }

private val FitCastDarkColorScheme = darkColorScheme(
    primary = FitCastPrimary,
    onPrimary = FitCastBackground,
    primaryContainer = FitCastSurfaceElevated,
    onPrimaryContainer = FitCastPrimary,
    secondary = FitCastInfo,
    onSecondary = FitCastBackground,
    secondaryContainer = FitCastInfoContainer,
    onSecondaryContainer = FitCastTextPrimary,
    tertiary = FitCastInfo,
    onTertiary = FitCastBackground,
    background = FitCastBackground,
    onBackground = FitCastTextPrimary,
    surface = FitCastSurface,
    onSurface = FitCastTextPrimary,
    surfaceVariant = FitCastSurfaceElevated,
    onSurfaceVariant = FitCastTextSecondary,
    outline = FitCastBorder,
    outlineVariant = FitCastBorder,
    error = FitCastDanger,
    onError = FitCastTextPrimary,
    errorContainer = FitCastDangerContainer,
    onErrorContainer = FitCastDangerText
)

private val FitCastLightColorScheme = lightColorScheme(
    primary = Color(0xFF436900),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFBCFF5E),
    onPrimaryContainer = Color(0xFF141817),
    secondary = Color(0xFF0366FF),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEEF2FF),
    onSecondaryContainer = Color(0xFF141817),
    tertiary = Color(0xFF0366FF),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF5F7F9),
    onBackground = Color(0xFF141817),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF141817),
    surfaceVariant = Color(0xFFEDF2F4),
    onSurfaceVariant = Color(0xFF525C58),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF991B1B)
)

object FitCastTheme {
    val colors: FitCastExtendedColors
        @Composable get() = LocalFitCastColors.current
}

/**
 * Automatically adapts between Light Mode and Dark Mode following the device's system theme.
 */
@Composable
fun FitCastTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    @Suppress("UNUSED_VARIABLE")
    val ignored = dynamicColor

    val extendedColors = if (darkTheme) FitCastDarkExtendedColors else FitCastLightExtendedColors
    val colorScheme = if (darkTheme) FitCastDarkColorScheme else FitCastLightColorScheme

    CompositionLocalProvider(LocalFitCastColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FitCastTypography,
            content = content
        )
    }
}
