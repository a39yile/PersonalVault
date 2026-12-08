package io.github.a39yile.keysggg.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable

/** Compose 内读文案：str("key:xxx") / fmt("key:copied", label) —— 切换语言后自动重组。 */
@Composable
@ReadOnlyComposable
fun str(key: String): String {
    LocaleManager.version
    return LocaleManager.t(key)
}

@Composable
@ReadOnlyComposable
fun fmt(key: String, vararg args: Any?): String {
    LocaleManager.version
    return LocaleManager.t(key, *args)
}

/** 非 Composable（如 ViewModel / 数据层）读文案。 */
fun tr(key: String, vararg args: Any?): String = LocaleManager.t(key, *args)

/**
 * 订阅语言变化。
 *
 * 有些文案是从数据派生的（分类名、档案名），不经过 [str]，
 * 因此在组合里不会被语言状态触发重组。在这类组件顶部调用一次本函数即可。
 */
@Composable
@ReadOnlyComposable
fun observeLocale() {
    LocaleManager.version
}
