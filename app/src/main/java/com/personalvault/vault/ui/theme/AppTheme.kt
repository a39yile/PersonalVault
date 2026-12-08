package com.personalvault.vault.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

/** 提供当前生效设计令牌的 CompositionLocal。页面代码通过它读取颜色/间距/圆角。 */
val LocalTokens = staticCompositionLocalOf<DesignTokens> {
    error("LocalTokens 未初始化，请在 AppTheme { } 内部使用")
}

/** 提供当前主题皮肤（UIStyle）。页面可据它切换 M3/COUI 组件的混合使用。 */
val LocalUiStyle = staticCompositionLocalOf { UiStyle.Material }

/**
 * 统一的主题入口。
 *
 * 根据全局 [ThemeStateHolder] 中用户选择的皮肤，动态选择 Material3 或 COUI
 * 的 [ThemeProvider] 实现，并在其上提供统一的设计令牌。
 *
 * 业务代码写 AppTheme { ... }，内部既能用 M3 组件，也能用 COUI 组件，
 * 还能通过 LocalTokens 读取主题无关的中立参数。
 */
@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val state = ThemeStateHolder.state
    val provider: ThemeProvider = when (state.style) {
        UiStyle.Material -> Material3ThemeProvider(UiStyle.Material)
        UiStyle.COUI -> COUIThemeProvider(UiStyle.COUI)
    }

    provider.ProvideTheme {
        CompositionLocalProvider(
            LocalTokens provides provider.tokens,
            LocalUiStyle provides provider.style,
        ) {
            content()
        }
    }
}