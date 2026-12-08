package io.github.a39yile.keysggg.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.suqi8.coui.kmp.theme.ColorSchemeMode
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.Colors
import io.github.suqi8.coui.kmp.theme.TextStyles
import io.github.suqi8.coui.kmp.theme.ThemeController
import io.github.suqi8.coui.kmp.theme.darkColorScheme
import io.github.suqi8.coui.kmp.theme.lightColorScheme

/**
 * COUI 主题提供者。实现 [ThemeProvider]，用 COUI 的 [COUITheme] 包裹内容。
 *
 * 通过 COUI 的 [ThemeController] 驱动深浅色与系统跟随，
 * 并把 COUI 的颜色映射成统一的 [DesignTokens]，供页面代码使用。
 *
 * 颜色字段对齐 COUI 2.1.0 的 [Colors] 类真实定义。
 */
class COUIThemeProvider(
    override val style: UiStyle = UiStyle.COUI,
) : ThemeProvider {

    override var tokens: DesignTokens
        get() = _currentTokens
        set(_) {}

    private var _currentTokens: DesignTokens = mapTokens(lightColorScheme())

    /** 把 COUI 的 [Colors] 映射成中立的设计令牌 [DesignTokens]。 */
    private fun mapTokens(c: Colors) = Material3Tokens(
        fontFamily = AppFonts.OppoFontFamily,
        primary = c.primary,
        onPrimary = c.onPrimary,
        background = c.background,
        onBackground = c.labelPrimary,
        surface = c.surface,
        onSurface = c.labelPrimary,
        surfaceVariant = c.backgroundWithCard,
        onSurfaceVariant = c.labelSecondary,
        outline = c.outline,
        error = c.error,
        onError = c.onError,
    )

    @Composable
    override fun ProvideTheme(content: @Composable () -> Unit) {
        val mode = ThemeStateHolder.state.mode
        // COUI 的 ThemeController 用 `val by mutableStateOf` 声明，只读；
        // 因此在 mode 变化时通过 remember(mode) 重建，而不是原地改它。
        val controller = remember(mode) {
            when (mode) {
                ThemeMode.System -> ThemeController(colorSchemeMode = ColorSchemeMode.System)
                ThemeMode.Light -> ThemeController(colorSchemeMode = ColorSchemeMode.Light)
                ThemeMode.Dark -> ThemeController(colorSchemeMode = ColorSchemeMode.Dark)
            }
        }

        // 映射当前生效的那套颜色（深浅色不同）
        _currentTokens = when (mode) {
            ThemeMode.Light -> mapTokens(controller.lightColors)
            ThemeMode.Dark -> mapTokens(controller.darkColors)
            ThemeMode.System -> if (androidx.compose.foundation.isSystemInDarkTheme()) {
                mapTokens(controller.darkColors)
            } else {
                mapTokens(controller.lightColors)
            }
        }

        // 基于 COUI 默认文本样式（@Composable 读取），把字体全部换成 OPPO。
        val baseText: TextStyles = COUITheme.textStyles
        val couiTextStyles = remember(baseText) { AppFonts.oppoTextStyles(baseText) }
        COUITheme(controller = controller, textStyles = couiTextStyles) {
            // 需求：COUI 模式下全局使用 OPPO 字体（OPlusSans 3.0）。
            // 通过自定义 TextStyles 传入，COUI 的文本组件全部采用 OPPO 字体。
            content()
        }
    }
}