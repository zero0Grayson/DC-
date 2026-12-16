package com.aistudio.nightpatrol.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val NightPatrolColorScheme =
    darkColorScheme(
        primary = NightGoldFill,
        onPrimary = NightOnGold,
        primaryContainer = NightControl,
        onPrimaryContainer = NightGold,
        secondary = NightCardRaised,
        onSecondary = NightInk,
        secondaryContainer = NightCard,
        onSecondaryContainer = NightInk,
        tertiary = NightGold,
        background = NightBg,
        onBackground = NightInk,
        surface = NightCard,
        onSurface = NightInk,
        surfaceVariant = NightControl,
        onSurfaceVariant = NightInkSecondary,
        outline = NightBorder,
        error = NightDanger,
        onError = NightBg,
    )

private val NightPatrolTypography =
    Typography(
        // MaterialTheme 会把 bodyLarge 作为全局 LocalTextStyle，因此这里必须把它的行高与字距
        // 设为中性值，否则每个只写 fontSize 的 Text 都会继承 24sp 行高与 0.5sp 字距。
        bodyLarge =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                letterSpacing = 0.sp,
            ),
        displaySmall =
            TextStyle(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 30.sp,
                letterSpacing = 1.sp,
            ),
        headlineMedium =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 24.sp,
            ),
        titleMedium =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
            ),
        bodyMedium =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            ),
        labelMedium =
            TextStyle(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                letterSpacing = 1.5.sp,
            ),
    )

/** The app is dark-only by design: a night-patrol theme with no light variant. */
@Composable
fun NightPatrolTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NightPatrolColorScheme,
        typography = NightPatrolTypography,
        content = content,
    )
}
