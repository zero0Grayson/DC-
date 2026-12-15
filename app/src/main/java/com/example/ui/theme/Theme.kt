package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val NightPatrolColorScheme = darkColorScheme(
    primary = FlootGoldBtn,
    onPrimary = FlootBtnInk,
    primaryContainer = FlootControlBg,
    onPrimaryContainer = FlootGold,
    secondary = FlootCardAlt,
    onSecondary = FlootInkLight,
    secondaryContainer = FlootCard,
    onSecondaryContainer = FlootInk,
    tertiary = FlootGoldAccent,
    background = FlootBg,
    onBackground = FlootInk,
    surface = FlootCard,
    onSurface = FlootInk,
    surfaceVariant = FlootControlBg,
    onSurfaceVariant = FlootInkMuted,
    outline = FlootBorder,
    error = FlootDanger,
    onError = FlootBg
)

val NightPatrolTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 30.sp,
        letterSpacing = 1.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 1.5.sp
    )
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NightPatrolColorScheme,
        typography = NightPatrolTypography,
        content = content
    )
}
