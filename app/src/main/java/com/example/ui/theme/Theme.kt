package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val M2070DarkColorScheme = darkColorScheme(
    primary = LaserCyan,
    onPrimary = DeepNavy,
    primaryContainer = SamsungBlue,
    onPrimaryContainer = TextPrimaryDark,
    secondary = CobaltAccent,
    onSecondary = Color.White,
    secondaryContainer = SlateElevated,
    onSecondaryContainer = TextPrimaryDark,
    tertiary = EcoEmerald,
    onTertiary = DeepNavy,
    background = DeepNavy,
    onBackground = TextPrimaryDark,
    surface = SlateSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = SlateCard,
    onSurfaceVariant = TextSecondaryDark,
    outline = DividerDark,
    error = AlertCoral,
    onError = Color.White
)

private val M2070LightColorScheme = lightColorScheme(
    primary = SamsungBlue,
    onPrimary = Color.White,
    primaryContainer = LightCard,
    onPrimaryContainer = TextPrimaryLight,
    secondary = CobaltAccent,
    onSecondary = Color.White,
    secondaryContainer = LightCard,
    onSecondaryContainer = TextPrimaryLight,
    tertiary = Color(0xFF008E46),
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightCard,
    onSurfaceVariant = TextSecondaryLight,
    outline = Color(0xFFCBD8EE),
    error = AlertCoral,
    onError = Color.White
)

val M2070Shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) M2070DarkColorScheme else M2070LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = M2070Shapes,
        content = content
    )
}
