package io.github.a39yile.keysggg.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * 可选的主题皮肤 (UI Style)。
 *
 * Material — Jetpack Compose 官方 Material 3（默认）
 * COUI      — ColorOS 17 风格的 COUI 皮肤（io.github.suqi8.coui.kmp）
 * 未来可在这里追加第三 、第四套第三方皮肤。
 */
enum class UiStyle(val displayName: String) {
    Material("Material 3"),
    COUI("COUI"),
}

/** 主题亮度模式。显示文案走语言包（[labelKey]），避免写死中文。 */
enum class ThemeMode(val labelKey: String) {
    System("key:modeSystem"),
    Light("key:modeLight"),
    Dark("key:modeDark"),
}

/**
 * 主题状态：当前皮肤 + 当前亮度模式。
 * 用可变状态保存，切换后自动通知 Compose 重组。
 */
class ThemeState {
    var style by mutableStateOf(UiStyle.Material)
    var mode by mutableStateOf(ThemeMode.System)
}

/**
 * 主题提供者接口（对应需求文档 3.1 的 ThemeProvider）。
 *
 * 业务代码通过它拿到当前生效的 [DesignTokens] 和 [UiStyle]，从而渲染界面；
 * 不直接 import 任何具体的 M3 或 COUI 组件，保证 UI 可替换。
 */
interface ThemeProvider {
    val style: UiStyle
    val tokens: DesignTokens

    /**
     * 用当前主题包一层界面内容。
     * 实现方负责正确提供 Material3 / COUI 各自的 CompositionLocal，
     * 这样页面里可以放心使用对应的组件库。
     */
    @Composable
    fun ProvideTheme(content: @Composable () -> Unit)
}

/**
 * 线程安全的全局主题状态。
 *
 * 持久化：[init] 时从 SharedPreferences 读回上次的皮肤与亮度模式，
 * [setStyle] / [setMode] 时写回 —— 切换 UI 后重启应用保持用户选择。
 * （SharedPreferences 足够轻量，不引 DataStore 依赖。）
 */
object ThemeStateHolder {
    private const val PREF_NAME = "theme_state"
    private const val KEY_STYLE = "ui_style"
    private const val KEY_MODE = "theme_mode"

    private var prefs: android.content.SharedPreferences? = null
    private var _state = ThemeState()
    val state: ThemeState get() = _state

    /** 启动时调用一次（MainActivity.onCreate），恢复上次的选择。 */
    fun init(context: android.content.Context) {
        val p = context.applicationContext
            .getSharedPreferences(PREF_NAME, android.content.Context.MODE_PRIVATE)
        prefs = p
        _state.style = runCatching {
            UiStyle.valueOf(p.getString(KEY_STYLE, UiStyle.Material.name).orEmpty())
        }.getOrDefault(UiStyle.Material)
        _state.mode = runCatching {
            ThemeMode.valueOf(p.getString(KEY_MODE, ThemeMode.System.name).orEmpty())
        }.getOrDefault(ThemeMode.System)
    }

    fun setStyle(newStyle: UiStyle) {
        _state.style = newStyle
        prefs?.edit()?.putString(KEY_STYLE, newStyle.name)?.apply()
    }

    fun setMode(newMode: ThemeMode) {
        _state.mode = newMode
        prefs?.edit()?.putString(KEY_MODE, newMode.name)?.apply()
    }
}