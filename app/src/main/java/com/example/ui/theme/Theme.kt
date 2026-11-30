package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightTriageColors = lightColorScheme(
    primary = BrandTeal,
    onPrimary = Color.White,
    primaryContainer = BrandMint,
    onPrimaryContainer = BrandTeal,
    secondary = BrandCoral,
    onSecondary = Color.White,
    secondaryContainer = PriorityHighBgLight,
    onSecondaryContainer = PriorityHighText,
    tertiary = KpiBlue,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightCard,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSubSurface,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = RejectRed,
    onError = Color.White
)

private val DarkTriageColors = darkColorScheme(
    primary = BrandMint,
    onPrimary = WelcomeTealDeep,
    primaryContainer = BrandTeal,
    onPrimaryContainer = BrandMint,
    secondary = BrandCoral,
    onSecondary = Color.White,
    secondaryContainer = PriorityHighBgDark,
    onSecondaryContainer = Color(0xFFF0A5A3),
    tertiary = KpiBlue,
    onTertiary = Color.White,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkCard,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSubSurface,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = Color(0xFFF2AAAA),
    onError = Color(0xFF422B2C)
)

val TriageShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(17.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun TriageRayTheme(
    darkTheme: Boolean,
    isArabic: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkTriageColors else LightTriageColors,
        typography = buildTriageTypography(isArabic = isArabic),
        shapes = TriageShapes,
        content = content
    )
}
