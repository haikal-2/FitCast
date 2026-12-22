package com.fitcast.cuacagaya.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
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

object FitCastTheme {
    val colors: FitCastExtendedColors
        @Composable get() = LocalFitCastColors.current
}

@Composable
fun FitCastTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    // FitCast v1.0 enforces its high-contrast dark editorial palette (#141817 / #1E2322 / #BDFF5E).
    @Suppress("UNUSED_VARIABLE")
    val ignored = darkTheme to dynamicColor

    CompositionLocalProvider(LocalFitCastColors provides FitCastDarkExtendedColors) {
        MaterialTheme(
            colorScheme = FitCastDarkColorScheme,
            typography = FitCastTypography,
            content = content
        )
    }
}
