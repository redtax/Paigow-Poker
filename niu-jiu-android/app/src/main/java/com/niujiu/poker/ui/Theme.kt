package com.niujiu.poker.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * 国风暗金配色 Token。
 */
object NiuJiuColors {
    // 金色主色
    val Gold = Color(0xFFB8860B)
    val GoldLight = Color(0xFFDAA520)
    val GoldDark = Color(0xFF8B6914)

    // 红色强调
    val Red = Color(0xFFC41E3A)
    val RedLight = Color(0xFFE8364F)
    val RedDark = Color(0xFF9B1730)

    // 背景
    val Background = Color(0xFF1A1410)
    val TableBg = Color(0xFF2C2218)
    val Surface = Color(0xFF3D2E1F)
    val Elevated = Color(0xFF4A3828)
    val CardBg = Color(0xFF3A2D1E)

    // 文字
    val TextPrimary = Color(0xFFF5E6C8)
    val TextSecondary = Color(0xFFC4A882)
    val TextMuted = Color(0xFF8B7355)
    val TextGold = Color(0xFFFFD700)

    // 边框
    val Border = Color(0xFF5C4A35)
    val BorderLight = Color(0xFF6B5640)

    // 状态色
    val Success = Color(0xFF4CAF50)
    val Warning = Color(0xFFFF9800)
    val Error = Color(0xFFE53935)
    val Info = Color(0xFF2196F3)

    // 牌色
    val CardSuitRed = Color(0xFFC41E3A)
    val CardSuitBlack = Color(0xFF1A1A1A)
    val CardBack = Color(0xFF8B1A1A)
}

private val NiuJiuDarkColorScheme = darkColorScheme(
    primary = NiuJiuColors.Gold,
    onPrimary = Color(0xFF1A1410),
    primaryContainer = NiuJiuColors.GoldDark,
    onPrimaryContainer = NiuJiuColors.TextPrimary,
    secondary = NiuJiuColors.GoldLight,
    onSecondary = Color(0xFF1A1410),
    secondaryContainer = NiuJiuColors.Surface,
    onSecondaryContainer = NiuJiuColors.TextPrimary,
    tertiary = NiuJiuColors.Red,
    onTertiary = NiuJiuColors.TextPrimary,
    background = NiuJiuColors.Background,
    onBackground = NiuJiuColors.TextPrimary,
    surface = NiuJiuColors.Surface,
    onSurface = NiuJiuColors.TextPrimary,
    surfaceVariant = NiuJiuColors.Elevated,
    onSurfaceVariant = NiuJiuColors.TextSecondary,
    outline = NiuJiuColors.Border,
    outlineVariant = NiuJiuColors.BorderLight,
    error = NiuJiuColors.Red,
    onError = NiuJiuColors.TextPrimary
)

@Composable
fun NiuJiuTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NiuJiuDarkColorScheme,
        content = content
    )
}
