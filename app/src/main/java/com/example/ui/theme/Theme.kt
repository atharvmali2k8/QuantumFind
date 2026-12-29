package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val QuantumLightColorScheme = lightColorScheme(
    primary = QfElectricIndigo,
    onPrimary = QfSurfaceWhite,
    primaryContainer = QfElectricIndigoSoft,
    onPrimaryContainer = QfElectricIndigo,
    secondary = QfElectricAmber,
    onSecondary = QfSurfaceWhite,
    secondaryContainer = QfElectricAmberSoft,
    onSecondaryContainer = QfElectricAmber,
    tertiary = QfVerifiedGreen,
    onTertiary = QfSurfaceWhite,
    tertiaryContainer = QfVerifiedGreenSoft,
    onTertiaryContainer = QfVerifiedGreen,
    background = QfBackgroundZinc,
    onBackground = QfObsidian,
    surface = QfSurfaceWhite,
    onSurface = QfObsidian,
    surfaceVariant = QfSurfaceSubtle,
    onSurfaceVariant = QfZincTextSecondary,
    outline = QfBorderLight,
    outlineVariant = QfBorderStrong,
    error = QfUrgentRed,
    onError = QfSurfaceWhite,
    errorContainer = QfUrgentRedSoft,
    onErrorContainer = QfUrgentRed,
)

private val QuantumDarkColorScheme = darkColorScheme(
    primary = QfElectricIndigo,
    onPrimary = QfSurfaceWhite,
    secondary = QfElectricAmber,
    onSecondary = QfObsidian,
    tertiary = QfVerifiedGreen,
    onTertiary = QfObsidian,
    background = QfDarkBackground,
    onBackground = QfDarkOnSurface,
    surface = QfDarkSurface,
    onSurface = QfDarkOnSurface,
    surfaceVariant = QfDarkSurface,
    onSurfaceVariant = QfZincTextTertiary,
    outline = QfDarkBorder,
    outlineVariant = QfSurfaceWhite,
    error = QfUrgentRed,
    onError = QfSurfaceWhite,
)

val QuantumFindShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp),
)

@Composable
fun QuantumFindTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) QuantumDarkColorScheme else QuantumLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = QuantumFindTypography,
        shapes = QuantumFindShapes,
        content = content,
    )
}
