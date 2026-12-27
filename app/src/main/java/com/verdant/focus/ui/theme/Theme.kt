package com.verdant.focus.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val DeepForestGreen = Color(0xFF073B2B)
val DarkGreen = Color(0xFF0B5138)
val EmeraldGreen = Color(0xFF168A58)
val SoftGreen = Color(0xFFB8E6C8)
val PureWhite = Color(0xFFFFFFFF)
val DarkBackground = Color(0xFF07130F)
val DarkSurface = Color(0xFF0C1E18)
val DarkSurfaceElevated = Color(0xFF112A22)
val MutedGreyGreen = Color(0xFF8CA89C)
val SubtleBorderDark = Color(0xFF1A3A2F)

val LightBackground = Color(0xFFF3F8F5)
val LightSurface = Color(0xFFFFFFFF)
val LightMutedText = Color(0xFF4F6B60)

private val ForestDarkColorScheme = darkColorScheme(
    primary = EmeraldGreen,
    onPrimary = PureWhite,
    primaryContainer = DarkGreen,
    onPrimaryContainer = SoftGreen,
    secondary = SoftGreen,
    onSecondary = DarkBackground,
    secondaryContainer = DeepForestGreen,
    onSecondaryContainer = SoftGreen,
    background = DarkBackground,
    onBackground = PureWhite,
    surface = DarkSurface,
    onSurface = PureWhite,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = MutedGreyGreen,
    outline = SubtleBorderDark
)

private val EmeraldCanopyColorScheme = ForestDarkColorScheme.copy(
    primary = Color(0xFF1CA368),
    background = Color(0xFF051812),
    surface = Color(0xFF09251C),
    surfaceVariant = Color(0xFF0E3427)
)

private val LightSageColorScheme = lightColorScheme(
    primary = DeepForestGreen,
    onPrimary = PureWhite,
    primaryContainer = SoftGreen,
    onPrimaryContainer = DarkBackground,
    secondary = EmeraldGreen,
    onSecondary = PureWhite,
    secondaryContainer = Color(0xFFD8F0E1),
    onSecondaryContainer = DeepForestGreen,
    background = LightBackground,
    onBackground = Color(0xFF0A1F18),
    surface = LightSurface,
    onSurface = Color(0xFF0A1F18),
    surfaceVariant = Color(0xFFE7F2EC),
    onSurfaceVariant = LightMutedText,
    outline = Color(0xFFC5DDD0)
)

private val VerdantTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Light,
        fontSize = 52.sp,
        lineHeight = 58.sp,
        letterSpacing = (-1.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.5).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun VerdantTheme(
    themeId: String = "forest_dark",
    content: @Composable () -> Unit
) {
    val scheme = when (themeId) {
        "light_sage" -> LightSageColorScheme
        "emerald_night" -> EmeraldCanopyColorScheme
        else -> ForestDarkColorScheme
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = VerdantTypography,
        content = content
    )
}
