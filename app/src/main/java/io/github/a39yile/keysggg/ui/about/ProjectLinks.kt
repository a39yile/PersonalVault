package io.github.a39yile.keysggg.ui.about

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import io.github.a39yile.keysggg.i18n.LocaleManager

/**
 * 设置页「项目与开源」分区的数据源。
 *
 * 分两类：
 * - [SELF_NAME] / [SELF_URL]：本项目地址（源码、Issue、APK 发布页）。
 * - [refs]：本项目直接引用/依赖的开源项目地址，含用途说明的 i18n key。
 *
 * 名称与 URL 属于专有名词，不做翻译；用途说明走 [descKey] 交给语言包，
 * 这样第三方语言包（.json）也能一起翻译。
 *
 * 注意：本应用**没有 INTERNET 权限**，这里只做两件事——
 * 交给系统浏览器打开（[openUrl]），或复制到剪贴板（[copyUrl]），
 * 应用自身不发起任何网络请求。
 */
object ProjectLinks {

    /** 应用展示名（与 res/values/strings.xml 的 app_name 一致）。 */
    const val SELF_NAME = "Personal Vault"

    /** 本项目仓库地址。 */
    const val SELF_URL = "https://github.com/a39yile/PersonalVault"

    const val SELF_DESC_KEY = "key:projectSelfDesc"

    /** 当前 applicationId，展示在「关于」里便于核对安装包。 */
    const val APPLICATION_ID = "io.github.a39yile.keysggg"

    /** 真机测试机型（用户指定记录在自述/关于里）。 */
    const val TESTED_DEVICE = "一加 13 (OnePlus 13) · PJZ110_17.0.1.202 · Android 17"

    /** 一条引用项目记录。 */
    data class Ref(
        val name: String,
        val url: String,
        val descKey: String,
    )

    /** 依赖 / 引用项目清单，顺序按「对本项目的重要程度」排列。 */
    val refs: List<Ref> = listOf(
        // UI 皮肤：COUI（ColorOS 17 风格），双皮肤方案的另一半
        Ref("COUI (Compose Multiplatform)", "https://github.com/suqi8/coui", "key:refCoui"),
        // 声明式 UI 框架本体
        Ref("Jetpack Compose", "https://developer.android.com/jetpack/compose", "key:refCompose"),
        // 相机预览 + 二维码扫描（TOTP 扫码录入）
        Ref("Camposer", "https://github.com/ujizin/camposer", "key:refCamposer"),
        // 相机底层实现
        Ref("AndroidX CameraX", "https://developer.android.com/training/camerax", "key:refCamerax"),
        // 二维码识别引擎（APK 内的 libbarhopper_v3.so）
        Ref(
            "ML Kit Barcode Scanning",
            "https://developers.google.com/ml-kit/vision/barcode-scanning/android",
            "key:refMlkit",
        ),
        // 档案 JSON 序列化
        Ref("kotlinx.serialization", "https://github.com/Kotlin/kotlinx.serialization", "key:refSerialization"),
        // 开发语言
        Ref("Kotlin", "https://kotlinlang.org", "key:refKotlin"),
        // 字体：COUI 皮肤使用
        Ref("OPPO Sans", "https://open.oppomobile.com/", "key:refOppoFont"),
        // 字体：Material 3 皮肤使用
        Ref("Roboto", "https://fonts.google.com/specimen/Roboto", "key:refRoboto"),
        // 发布包的 APK 加固工具（仅构建期使用，不随包分发代码）
        Ref("XopProtector", "https://github.com/xopJack/XopProtector", "key:refXop"),
    )

    /** 交给系统浏览器打开；返回 false 表示设备上没有可处理的应用。 */
    fun openUrl(context: Context, url: String): Boolean = runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        true
    }.getOrDefault(false)

    /** 打开链接，失败（设备上没有浏览器等）时给出提示。 */
    fun openOrToast(context: Context, url: String) {
        if (!openUrl(context, url)) {
            Toast.makeText(context, LocaleManager.t("key:openLinkFailed"), Toast.LENGTH_SHORT).show()
        }
    }

    /** 复制 URL 到剪贴板。URL 非敏感内容，故不打 EXTRA_IS_SENSITIVE 标记。 */
    fun copyUrl(context: Context, url: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("url", url))
        Toast.makeText(context, LocaleManager.t("key:linkCopied"), Toast.LENGTH_SHORT).show()
    }
}
