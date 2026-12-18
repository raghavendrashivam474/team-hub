package com.teamhub.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/**
 * Adaptive, equal-priority Light and Dark color schemes for Team Hub.
 * Expresses: Modern Technology, Human Collaborative, Quietly Premium.
 */
private val DarkColorScheme = darkColorScheme(
    primary = TeamHubColors.ElectricBlue,
    onPrimary = TeamHubColors.PureWhite,
    primaryContainer = TeamHubColors.ElectricBlueContainer,
    onPrimaryContainer = TeamHubColors.ElectricBlueLight,

    secondary = TeamHubColors.ElectricBlueLight,
    onSecondary = TeamHubColors.MidnightNavy,
    secondaryContainer = TeamHubColors.SlateNavy,
    onSecondaryContainer = TeamHubColors.TextPrimaryDark,

    tertiary = TeamHubColors.Info,
    onTertiary = TeamHubColors.MidnightNavy,

    background = TeamHubColors.DeepNavy,
    onBackground = TeamHubColors.TextPrimaryDark,

    surface = TeamHubColors.MidnightNavy,
    onSurface = TeamHubColors.TextPrimaryDark,
    surfaceVariant = TeamHubColors.SlateNavy,
    onSurfaceVariant = TeamHubColors.TextSecondaryDark,

    outline = TeamHubColors.BorderNavy,
    outlineVariant = TeamHubColors.SlateNavy,

    error = TeamHubColors.Error,
    onError = TeamHubColors.PureWhite,
    errorContainer = TeamHubColors.ErrorContainer,
    onErrorContainer = TeamHubColors.PureWhite,
)

private val LightColorScheme = lightColorScheme(
    primary = TeamHubColors.ElectricBlueDark,
    onPrimary = TeamHubColors.PureWhite,
    primaryContainer = TeamHubColors.LightElectricBlueContainer,
    onPrimaryContainer = TeamHubColors.ElectricBlueDark,

    secondary = TeamHubColors.SlateNavy,
    onSecondary = TeamHubColors.PureWhite,
    secondaryContainer = TeamHubColors.LightSurface,
    onSecondaryContainer = TeamHubColors.TextPrimaryLight,

    tertiary = TeamHubColors.ElectricBlue,
    onTertiary = TeamHubColors.PureWhite,

    background = TeamHubColors.OffWhite,
    onBackground = TeamHubColors.TextPrimaryLight,

    surface = TeamHubColors.PureWhite,
    onSurface = TeamHubColors.TextPrimaryLight,
    surfaceVariant = TeamHubColors.LightSurface,
    onSurfaceVariant = TeamHubColors.TextSecondaryLight,

    outline = TeamHubColors.LightBorder,
    outlineVariant = TeamHubColors.LightBorder,

    error = TeamHubColors.Error,
    onError = TeamHubColors.PureWhite,
    errorContainer = TeamHubColors.LightErrorContainer,
    onErrorContainer = TeamHubColors.Error,
)

/**
 * Global root Theme wrapper for Team Hub.
 *
 * @param darkTheme whether to render in dark mode (defaults to system preference)
 * @param content composable child hierarchy
 */
@Composable
fun TeamHubTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        content = content,
    )
}