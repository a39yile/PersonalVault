package io.github.a39yile.keysggg.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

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
 * 又可以放心使用对应的组件库。
 */
@Composable
fun AppTheme(content: @Composable () -> Unit) {
    // 皮肤切换会把 ProvideTheme 换成另一个 composable 函数（M3 ↔ COUI），
    // Compose 视其为不同调用点 → 整棵子树重启 → 页面里 remember 的状态全丢
    // （表现：切皮肤后跳回主页）。movableContentOf 让内容连同状态一起搬进新主题。
    val movable = movableContentOf { content() }
    val state = ThemeStateHolder.state
    val isDark = when (state.mode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    SyncSystemBars(isDark)

    val provider: ThemeProvider = when (state.style) {
        UiStyle.Material -> Material3ThemeProvider(UiStyle.Material)
        UiStyle.COUI -> COUIThemeProvider(UiStyle.COUI)
    }

    provider.ProvideTheme {
        CompositionLocalProvider(
            LocalTokens provides provider.tokens,
            LocalUiStyle provides provider.style,
        ) {
            movable()
        }
    }
}

/**
 * 状态栏/导航栏图标颜色跟随应用内明暗设置。
 *
 * enableEdgeToEdge() 只在启动时按系统主题设一次；应用内切深色/浅色时
 * 图标颜色不会自动变，这里在每次明暗变化时同步。
 */
@Composable
private fun SyncSystemBars(isDark: Boolean) {
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !isDark
            isAppearanceLightNavigationBars = !isDark
        }
    }
}
