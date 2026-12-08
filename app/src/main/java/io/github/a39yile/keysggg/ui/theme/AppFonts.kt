package io.github.a39yile.keysggg.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import io.github.a39yile.keysggg.R
import io.github.suqi8.coui.kmp.theme.TextStyles

/**
 * 应用字体定义。
 *
 * 需求（用户约定）：**一个 UI 皮肤对应一个字体**
 * - 使用 COUI 皮肤时，全局界面使用 **OPPO 系统字体**（OPlusSans 3.0），
 *   与 ColorOS 系统视觉一致。文件 res/font/oppo_font.ttf。
 * - 使用 Material 3 皮肤时，全局界面使用 **Roboto**（Google M3 标准字体）。
 *   文件 res/font/roboto_regular.ttf。
 * - 两种皮肤只用「中号」（Regular）单一字重。
 *
 * 实现：每种皮肤通过各自的字体注入点全局套用——
 *   * COUI  → 自定义 TextStyles 传入 COUITheme(textStyles = ...)
 *   * M3    → 自定义 Typography 传入 MaterialTheme(typography = ...)
 */
object AppFonts {

    /** COUI 皮肤字体：OPPO OPlusSans 3.0（中号 Regular）。 */
    val OppoFontFamily: FontFamily = FontFamily(
        Font(R.font.oppo_font),
    )

    /** Material 3 皮肤字体：Roboto（中号 Regular）。 */
    val RobotoFontFamily: FontFamily = FontFamily(
        Font(R.font.roboto_regular),
    )

    /**
     * 把任意 [TextStyle] 应用到 [family] 上（保留原字号/字重/行高等全部参数，
     * 仅替换字体族）。
     */
    private fun withFamily(style: TextStyle, family: FontFamily): TextStyle =
        style.copy(fontFamily = family)

    /**
     * 生成 COUI 的 [TextStyles]：把 COUI 默认文本样式全部换成 OPPO 字体。
     *
     * @param base COUI 当前默认 TextStyles（由 COUITheme.textStyles 提供）。
     */
    fun oppoTextStyles(base: TextStyles): TextStyles = TextStyles(
        displayL = withFamily(base.displayL, OppoFontFamily),
        display = withFamily(base.display, OppoFontFamily),
        displayM = withFamily(base.displayM, OppoFontFamily),
        displayS = withFamily(base.displayS, OppoFontFamily),
        displayXS = withFamily(base.displayXS, OppoFontFamily),
        headlineL = withFamily(base.headlineL, OppoFontFamily),
        headlineM = withFamily(base.headlineM, OppoFontFamily),
        headlineS = withFamily(base.headlineS, OppoFontFamily),
        headlineXS = withFamily(base.headlineXS, OppoFontFamily),
        bodyXL = withFamily(base.bodyXL, OppoFontFamily),
        bodyL = withFamily(base.bodyL, OppoFontFamily),
        bodyM = withFamily(base.bodyM, OppoFontFamily),
        bodyS = withFamily(base.bodyS, OppoFontFamily),
        bodyXS = withFamily(base.bodyXS, OppoFontFamily),
        buttonL = withFamily(base.buttonL, OppoFontFamily),
        buttonM = withFamily(base.buttonM, OppoFontFamily),
        buttonS = withFamily(base.buttonS, OppoFontFamily),
        description = withFamily(base.description, OppoFontFamily),
        caption = withFamily(base.caption, OppoFontFamily),
        tag = withFamily(base.tag, OppoFontFamily),
    )

    /**
     * 生成 Material 3 的 [Typography]：所有字段字体替换为 Roboto。
     *
     * @param base 默认 Typography（androidx.compose.material3.Typography() 的默认值）。
     */
    fun m3RobotoTypography(base: Typography): Typography = Typography(
        displayLarge = withFamily(base.displayLarge, RobotoFontFamily),
        displayMedium = withFamily(base.displayMedium, RobotoFontFamily),
        displaySmall = withFamily(base.displaySmall, RobotoFontFamily),
        headlineLarge = withFamily(base.headlineLarge, RobotoFontFamily),
        headlineMedium = withFamily(base.headlineMedium, RobotoFontFamily),
        headlineSmall = withFamily(base.headlineSmall, RobotoFontFamily),
        titleLarge = withFamily(base.titleLarge, RobotoFontFamily),
        titleMedium = withFamily(base.titleMedium, RobotoFontFamily),
        titleSmall = withFamily(base.titleSmall, RobotoFontFamily),
        bodyLarge = withFamily(base.bodyLarge, RobotoFontFamily),
        bodyMedium = withFamily(base.bodyMedium, RobotoFontFamily),
        bodySmall = withFamily(base.bodySmall, RobotoFontFamily),
        labelLarge = withFamily(base.labelLarge, RobotoFontFamily),
        labelMedium = withFamily(base.labelMedium, RobotoFontFamily),
        labelSmall = withFamily(base.labelSmall, RobotoFontFamily),
    )
}