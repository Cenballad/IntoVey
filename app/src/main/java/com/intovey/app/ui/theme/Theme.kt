package com.intovey.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import android.app.Activity

/**
 * 两套配色，语义化命名。主色是淡蓝：深色用亮蓝，浅色用可读的深一点的蓝。
 * 对比度（WCAG）：正文 vs 背景 深色 12.9:1 / 浅色 15.0:1；
 * 次要文字 vs 背景 深色 6.2:1 / 浅色 4.8:1；强调色 vs 背景 深色 8.9:1 / 浅色 5.0:1。
 */
data class Palette(
    val background: Color,
    val surface: Color,
    val onBackground: Color,
    val onSurfaceVariant: Color,
    val userBubble: Color,
    val accent: Color,
    val onAccent: Color,
    val error: Color,
)

val DarkPalette = Palette(
    background = Color(0xFF0B0F14),
    surface = Color(0xFF151B24),
    onBackground = Color(0xFFE6EAF0),
    onSurfaceVariant = Color(0xFF8A94A6),
    userBubble = Color(0xFF24303D),
    accent = Color(0xFF8FC0F0),
    onAccent = Color(0xFF08131E),
    error = Color(0xFFD98B7A),
)

val LightPalette = Palette(
    background = Color(0xFFF4F7FA),
    surface = Color(0xFFFFFFFF),
    onBackground = Color(0xFF15181C),
    // 次要文字：原来的 #67707A 在 #F4F7FA 上只有 4.68:1，一加透明度就掉到 2:1 以下。
    // 压深到 #5A636C 后本身有 5.7:1，即使 90% 透明也有约 4.9:1，过 WCAG 4.5:1。
    onSurfaceVariant = Color(0xFF5A636C),
    userBubble = Color(0xFFE2EBF4),
    accent = Color(0xFF2E6F99),
    onAccent = Color(0xFFFFFFFF),
    error = Color(0xFFB4472F),
)

val LocalPalette = staticCompositionLocalOf { DarkPalette }

/** 旧的短名字保留下来，改成随主题走的 composable 取值，调用点不用动。 */
val Ink: Color
    @Composable get() = LocalPalette.current.background

val Card: Color
    @Composable get() = LocalPalette.current.surface

val TextPrimary: Color
    @Composable get() = LocalPalette.current.onBackground

val TextSecondary: Color
    @Composable get() = LocalPalette.current.onSurfaceVariant

val UserBubble: Color
    @Composable get() = LocalPalette.current.userBubble

val Accent: Color
    @Composable get() = LocalPalette.current.accent

val OnAccent: Color
    @Composable get() = LocalPalette.current.onAccent

val ErrorTint: Color
    @Composable get() = LocalPalette.current.error

private val typography = Typography(
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
)

@Composable
fun WhisperTheme(dark: Boolean, content: @Composable () -> Unit) {
    val palette = if (dark) DarkPalette else LightPalette
    val scheme = if (dark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.background,
            onBackground = palette.onBackground,
            surface = palette.surface,
            onSurface = palette.onBackground,
            surfaceVariant = palette.userBubble,
            onSurfaceVariant = palette.onSurfaceVariant,
            error = palette.error,
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.background,
            onBackground = palette.onBackground,
            surface = palette.surface,
            onSurface = palette.onBackground,
            surfaceVariant = palette.userBubble,
            onSurfaceVariant = palette.onSurfaceVariant,
            error = palette.error,
        )
    }
    CompositionLocalProvider(LocalPalette provides palette) {
        val view = LocalView.current
        if (!view.isInEditMode) {
            SideEffect {
                val window = (view.context as? Activity)?.window ?: return@SideEffect
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
        }
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}
