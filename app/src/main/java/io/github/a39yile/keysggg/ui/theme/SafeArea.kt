package io.github.a39yile.keysggg.ui.theme

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 统一的安全区信息（顶部/底部 inset）。
 *
 * 作用：真机屏幕各异 —— 有的顶部是居中挖孔（灵动岛/胶囊），有的是刘海，
 * 有的角落打孔；底部有手势导航条。这套信息让所有页面用同一套 API 避让，
 * 保证内容不落入系统区域。
 *
 * 由 [ProvideSafeAreaInsets] 在 App 根部计算并注入，页面通过 [LocalSafeAreaInsets]
 * 读取，或用 [Modifier.contentSafePadding] 一条链避让上下。
 */
data class SafeAreaInsets(
    val top: Dp,
    val bottom: Dp,
)

/** 根提供给所有页面的当前安全区。默认 0，未包裹时不会出问题。 */
val LocalSafeAreaInsets = staticCompositionLocalOf { SafeAreaInsets(top = 0.dp, bottom = 0.dp) }

/**
 * 在 App 根部调用一次，读取系统 insets 并注入 [LocalSafeAreaInsets]。
 * 顶部用 statusBars（避让状态栏/挖孔），底部用 navigationBars（避让手势条）。
 */
@Composable
fun ProvideSafeAreaInsets(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val top = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    val bottom = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
    androidx.compose.runtime.CompositionLocalProvider(
        LocalSafeAreaInsets provides SafeAreaInsets(top = top, bottom = bottom),
    ) {
        content()
    }
}

/**
 * 页面根容器遮罩：同时避让顶部系统区（状态栏/挖孔）与底部导航/手势条。
 * 这是最简单安全的全屏内容适配方式。
 */
@Composable
fun Modifier.contentSafePadding() = this.windowInsetsPadding(WindowInsets.safeDrawing)

/**
 * 顶部安全区 padding：专用于避让顶部挖孔/状态栏。
 * 适合从固定顶部开始、但不想让状态栏盖住标题的容器。
 */
@Composable
fun Modifier.topSafePadding() = this.windowInsetsPadding(WindowInsets.statusBars)

/**
 * 底部安全区 padding：专用于避让底部导航/手势条。
 * 适合底部固定按钮、列表末尾内容。
 */
@Composable
fun Modifier.bottomSafePadding() = this.windowInsetsPadding(WindowInsets.navigationBars)