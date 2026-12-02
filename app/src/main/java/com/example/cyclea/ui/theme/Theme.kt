package com.example.cyclea.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LightColors = lightColorScheme(
    primary = Rose, onPrimary = Color(0xFF3B2F32),
    primaryContainer = RoseContainer, onPrimaryContainer = WarmGray,
    secondary = Lavender, onSecondary = Color(0xFF2F2840),
    secondaryContainer = LavenderContainer, onSecondaryContainer = WarmGray,
    tertiary = Sage, onTertiary = Color(0xFF29372C),
    tertiaryContainer = SageContainer, onTertiaryContainer = WarmGray,
    background = Cream, onBackground = WarmGray,
    surface = Color.White, onSurface = WarmGray,
    surfaceVariant = SurfaceTint, onSurfaceVariant = WarmGrayLight,
    outline = Outline, outlineVariant = Outline,
)

private val DarkColors = darkColorScheme(
    primary = Rose, onPrimary = Color(0xFF3B2F32),
    primaryContainer = RoseDeep, onPrimaryContainer = PlumText,
    secondary = Lavender, onSecondary = Color(0xFF2F2840),
    secondaryContainer = LavenderDeep, onSecondaryContainer = PlumText,
    tertiary = Sage, onTertiary = Color(0xFF29372C),
    tertiaryContainer = Color(0xFF3F5144), onTertiaryContainer = PlumText,
    background = Plum, onBackground = PlumText,
    surface = PlumSurface, onSurface = PlumText,
    surfaceVariant = PlumSurfaceHigh, onSurfaceVariant = PlumTextMuted,
    outline = PlumSurfaceHigh, outlineVariant = PlumSurfaceHigh,
)

// Swap in Nunito / DM Sans by adding font files under res/font and building a FontFamily here.
private val SoftFont = FontFamily.SansSerif

private val SoftTypography = Typography(
    headlineLarge = TextStyle(fontFamily = SoftFont, fontWeight = FontWeight.SemiBold, fontSize = 30.sp, lineHeight = 38.sp),
    headlineMedium = TextStyle(fontFamily = SoftFont, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 32.sp),
    titleLarge = TextStyle(fontFamily = SoftFont, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = SoftFont, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontFamily = SoftFont, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = SoftFont, fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = SoftFont, fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = SoftFont, fontWeight = FontWeight.Medium, fontSize = 14.sp),
)

private val SoftShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun SoftTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = SoftTypography,
        shapes = SoftShapes,
        content = content,
    )
}
