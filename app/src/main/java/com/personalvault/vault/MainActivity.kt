package com.personalvault.vault

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.personalvault.vault.ui.main.AppRoot
import com.personalvault.vault.ui.theme.AppTheme
import com.personalvault.vault.ui.theme.ProvideSafeAreaInsets

/**
 * Personal Vault 应用入口 Activity。
 *
 * 阶段1说明：
 * 这里只负责把 Compose 界面挂载到窗口上。真正的界面逻辑在 [AppRoot]，
 * 主题切换在 [AppTheme]（它由统一的 ThemeProvider 接口驱动，支持
 * Material 3、COUI 以及未来的第三方主题）。
 *
 * 阶段1 挖孔屏适配：
 * [ProvideSafeAreaInsets] 在最外层读取系统 insets（状态栏/挖孔/底部手势条），
 * 供所有页面通过 [LocalSafeAreaInsets] 或 contentSafePadding() 避让，保证内容
 * 在居中挖孔、刘海、角落打孔等不同屏幕上都不会被系统区域遮挡。
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 阶段2：初始化多档案管理器（每档案独立 AES-256-GCM 密钥 + 加密文件）
        com.personalvault.vault.data.VaultManager.init(this)
        // 多语言：内置中英文 + 用户导入的 JSON 语言包
        com.personalvault.vault.i18n.LocaleManager.init(this)
        enableEdgeToEdge()
        setContent {
            ProvideSafeAreaInsets {
                AppTheme {
                    AppRoot()
                }
            }
        }
    }
}