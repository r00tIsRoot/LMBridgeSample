package com.isroot.lmbridgesample.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Brand = Color(0xFF4C6FFF)

// 대화 화면은 흰 바탕 위 옅은 회색 면(입력창·사용자 말풍선)으로 층을 나눈다.
// 브랜드 색은 전송 버튼·아바타처럼 "행동/주체"에만 쓰고 넓은 면에는 쓰지 않는다.
private val LightColors = lightColorScheme(
    primary = Brand,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE6EBFF),
    onPrimaryContainer = Color(0xFF0F1B4D),
    secondary = Color(0xFF5A6472),
    secondaryContainer = Color(0xFFE9ECF1),
    onSecondaryContainer = Color(0xFF1B2230),
    background = Color.White,
    surface = Color.White,
    surfaceContainerLow = Color(0xFFF7F8FA),
    surfaceContainer = Color(0xFFF2F4F7),
    surfaceContainerHigh = Color(0xFFEDEFF3),
    surfaceContainerHighest = Color(0xFFE6E9EE),
    onSurfaceVariant = Color(0xFF5A6472),
    outlineVariant = Color(0xFFDDE1E7),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8EA4FF),
    onPrimary = Color(0xFF0A1440),
    primaryContainer = Color(0xFF26315C),
    onPrimaryContainer = Color(0xFFDDE3FF),
    secondary = Color(0xFFAAB4C2),
    secondaryContainer = Color(0xFF2A2F38),
    onSecondaryContainer = Color(0xFFE1E5EC),
    background = Color(0xFF121317),
    surface = Color(0xFF121317),
    surfaceContainerLow = Color(0xFF17191E),
    surfaceContainer = Color(0xFF1C1E24),
    surfaceContainerHigh = Color(0xFF23262D),
    surfaceContainerHighest = Color(0xFF2B2E36),
    onSurfaceVariant = Color(0xFFAAB4C2),
    outlineVariant = Color(0xFF353943),
)

@Composable
fun LMBridgeSampleTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
