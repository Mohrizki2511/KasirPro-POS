package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val KasirDarkColorScheme = darkColorScheme(
    primary = NeonGreen,
    onPrimary = OnNeonGreen,
    primaryContainer = NeonGreenDim,
    onPrimaryContainer = NeonGreen,
    secondary = InfoBlue,
    onSecondary = BgPrimary,
    secondaryContainer = SurfaceGlassBright,
    onSecondaryContainer = TextPrimary,
    tertiary = PurpleAccent,
    background = BgPrimary,
    onBackground = TextPrimary,
    surface = SurfaceGlass,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceGlassBright,
    onSurfaceVariant = TextSecondary,
    outline = BorderGlassStrong,
    outlineVariant = BorderGlass,
    error = DangerRed,
    onError = TextPrimary,
    errorContainer = DangerRedBg,
    onErrorContainer = DangerRed
)

val KasirShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KasirProTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = KasirDarkColorScheme,
        typography = KasirTypography,
        shapes = KasirShapes,
        content = content
    )
}
