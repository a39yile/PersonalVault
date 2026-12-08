package io.github.a39yile.keysggg.ui.theme

import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color

/**
 * 统一设计令牌 (Design Tokens)。
 *
 * 这是整个 UI 可扩展架构的核心抽象。它把「视觉参数」从具体的 UI 组件库
 * (Material 3 / COUI / 第三方主题) 中抽离出来，让页面代码只依赖这一套中立的
 * 参数，而不依赖任何一个具体主题的实现。
 *
 * 更换主题 = 换一个 DesignTokens 的实现，页面代码完全不用改。
 * 这正好对应需求文档 3.1 节的 ThemeProvider / ColorScheme / ShapeScheme 等接口。
 */
interface DesignTokens {
    /* ---------- 字体 ---------- */
    /** 当前皮肤的全局字体族（一个皮肤一个字体：M3=Roboto，COUI=OPPO）。 */
    val fontFamily: androidx.compose.ui.text.font.FontFamily

    /* ---------- 颜色 ---------- */
    val primary: Color
    val onPrimary: Color
    val background: Color
    val onBackground: Color
    val surface: Color          // 卡片/浮层背景
    val onSurface: Color        // 表面上的文字
    val surfaceVariant: Color   // 次级表面（输入框、分隔）
    val onSurfaceVariant: Color
    val outline: Color          
    val error: Color
    val onError: Color

    /* ---------- 圆角 ---------- */
    val cornerSmall: androidx.compose.ui.unit.Dp
    val cornerMedium: androidx.compose.ui.unit.Dp
    val cornerLarge: androidx.compose.ui.unit.Dp

    /* ---------- 间距 ---------- */
    val spaceS: androidx.compose.ui.unit.Dp
    val spaceM: androidx.compose.ui.unit.Dp
    val spaceL: androidx.compose.ui.unit.Dp
}

/** Material 3 设计令牌实现 —— 用 Material3 的颜色系统填充。 */
class Material3Tokens internal constructor(
    override val fontFamily: androidx.compose.ui.text.font.FontFamily =
        androidx.compose.ui.text.font.FontFamily.Default,
    override val primary: Color,
    override val onPrimary: Color,
    override val background: Color,
    override val onBackground: Color,
    override val surface: Color,
    override val onSurface: Color,
    override val surfaceVariant: Color,
    override val onSurfaceVariant: Color,
    override val outline: Color,
    override val error: Color,
    override val onError: Color,
    override val cornerSmall: androidx.compose.ui.unit.Dp = 8.dp,
    override val cornerMedium: androidx.compose.ui.unit.Dp = 12.dp,
    override val cornerLarge: androidx.compose.ui.unit.Dp = 28.dp,
    override val spaceS: androidx.compose.ui.unit.Dp = 8.dp,
    override val spaceM: androidx.compose.ui.unit.Dp = 16.dp,
    override val spaceL: androidx.compose.ui.unit.Dp = 24.dp,
) : DesignTokens