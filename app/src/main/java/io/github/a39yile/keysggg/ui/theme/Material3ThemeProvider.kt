package io.github.a39yile.keysggg.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color

private val LightM3Colors = lightColorScheme(
    primary = Color(0xFF3D5AFE),
    onPrimary = Color.White,
    background = Color(0xFFF7F8FA),
    onBackground = Color(0xFF1A1B1E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1B1E),
    surfaceVariant = Color(0xFFE9EBF0),
    onSurfaceVariant = Color(0xFF44474E),
    outline = Color(0xFF9DA0A8),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
)

private val DarkM3Colors = darkColorScheme(
    primary = Color(0xFF8FA1FF),
    onPrimary = Color(0xFF00227E),
    background = Color(0xFF111318),
    onBackground = Color(0xFFE2E2E6),
    surface = Color(0xFF1A1C21),
    onSurface = Color(0xFFE2E2E6),
    surfaceVariant = Color(0xFF2A2D34),
    onSurfaceVariant = Color(0xFFC4C6CF),
    outline = Color(0xFF9DA0A8),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)

/**
 * Material 3 主题提供者。实现 [ThemeProvider]，用 M3 的 MaterialTheme
 * 提供内容包裹，并把 M3 颜色映射成统一的 [DesignTokens]。
 */
class Material3ThemeProvider(
    override val style: UiStyle = UiStyle.Material,
) : ThemeProvider {

    override var tokens: DesignTokens
        get() = _currentTokens
        set(_) {} // tokens 由 ProvideTheme 根据当前亮度动态构造，不对外直接写

    private var _currentTokens: DesignTokens = Material3Tokens(
        fontFamily = AppFonts.RobotoFontFamily,
        primary = LightM3Colors.primary,
        onPrimary = LightM3Colors.onPrimary,
        background = LightM3Colors.background,
        onBackground = LightM3Colors.onBackground,
        surface = LightM3Colors.surface,
        onSurface = LightM3Colors.onSurface,
        surfaceVariant = LightM3Colors.surfaceVariant,
        onSurfaceVariant = LightM3Colors.onSurfaceVariant,
        outline = LightM3Colors.outline,
        error = LightM3Colors.error,
        onError = LightM3Colors.onError,
    )

    @Composable
    override fun ProvideTheme(content: @Composable () -> Unit) {
        val isDark = when (ThemeStateHolder.state.mode) {
            ThemeMode.System -> isSystemInDarkTheme()
            ThemeMode.Light -> false
            ThemeMode.Dark -> true
        }
        val scheme = if (isDark) DarkM3Colors else LightM3Colors
        _currentTokens = Material3Tokens(
            fontFamily = AppFonts.RobotoFontFamily,
            primary = scheme.primary,
            onPrimary = scheme.onPrimary,
            background = scheme.background,
            onBackground = scheme.onBackground,
            surface = scheme.surface,
            onSurface = scheme.onSurface,
            surfaceVariant = scheme.surfaceVariant,
            onSurfaceVariant = scheme.onSurfaceVariant,
            outline = scheme.outline,
            error = scheme.error,
            onError = scheme.onError,
        )
        MaterialTheme(
            colorScheme = scheme,
            // 需求：M3 界面全局使用 Roboto（Google 标准字体，中号）
            typography = remember { AppFonts.m3RobotoTypography(Typography()) },
            content = content,
        )
    }
}