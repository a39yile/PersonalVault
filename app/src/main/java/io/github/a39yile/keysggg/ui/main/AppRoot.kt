package io.github.a39yile.keysggg.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.a39yile.keysggg.i18n.str
import io.github.a39yile.keysggg.ui.password.PasswordDetailScreen
import io.github.a39yile.keysggg.ui.password.PasswordEditScreen
import io.github.a39yile.keysggg.ui.password.PasswordListScreen
import io.github.a39yile.keysggg.ui.password.PasswordViewModel
import io.github.a39yile.keysggg.ui.theme.ThemeSelfCheckScreen
import io.github.a39yile.keysggg.ui.theme.contentSafePadding
import io.github.a39yile.keysggg.ui.tools.ToolsScreen
import androidx.compose.runtime.collectAsState
import io.github.a39yile.keysggg.ui.totp.ExportMenuDialog
import io.github.a39yile.keysggg.ui.totp.ExportState
import io.github.a39yile.keysggg.ui.totp.ImportDialog
import io.github.a39yile.keysggg.ui.totp.QrScannerScreen
import io.github.a39yile.keysggg.ui.totp.TotpEditScreen
import io.github.a39yile.keysggg.ui.totp.TotpListScreen
import io.github.a39yile.keysggg.ui.totp.TotpViewModel
import io.github.a39yile.keysggg.ui.totp.exportAndShare

/**
 * 应用导航宿主（轻量状态导航，未引入 navigation 库）。
 *
 * 结构（阶段3）：
 *   底部三个标签页：密码 / 验证码 / 工具
 *   全屏页面（覆盖标签栏）：密码详情与编辑、验证码编辑、扫码、设置
 * 每个标签页拥有独立的返回栈语义（返回键先回本页首页，再回到密码页）。
 */
private sealed interface Screen {
    data object Main : Screen             // 带底部标签栏的主界面
    data class Detail(val id: String) : Screen
    data class EditPassword(val id: String?) : Screen   // null = 新增
    data class EditTotp(val id: String?, val scannedUri: String? = null) : Screen
    data object Scanner : Screen
    data object Settings : Screen
}

private enum class Tab(val icon: ImageVector, val labelKey: String) {
    Passwords(Icons.Filled.Key, "key:tabPasswords"),
    Totp(Icons.Filled.VerifiedUser, "key:tabTotp"),
    Tools(Icons.Filled.Build, "key:tabTools"),
}

@Composable
fun AppRoot() {
    val pvm: PasswordViewModel = viewModel()
    val tvm: TotpViewModel = viewModel()

    var screen by remember { mutableStateOf<Screen>(Screen.Main) }
    var tab by remember { mutableStateOf(Tab.Passwords) }
    // 详情→编辑→保存后回到详情；列表→新增→保存后回列表
    var backAfterEdit by remember { mutableStateOf<Screen>(Screen.Main) }

    // 系统返回键/手势：二级页面回上一级，而不是直接退出应用
    BackHandler(enabled = screen != Screen.Main) {
        when (screen) {
            Screen.Main -> Unit
            is Screen.Detail -> screen = Screen.Main
            is Screen.EditPassword -> screen = backAfterEdit
            is Screen.EditTotp -> screen = backAfterEdit
            Screen.Scanner -> screen = Screen.Main
            Screen.Settings -> screen = Screen.Main
        }
    }

    // 整窗铺主题背景：contentSafePadding 会把内容让出状态栏/手势条区域，
    // 若不铺满，露出来的是窗口背景（跟系统浅色主题走），会出现「顶部一条颜色不一致」。
    Box(Modifier.fillMaxSize().background(io.github.a39yile.keysggg.ui.theme.LocalTokens.current.background)) {
        Box(Modifier.fillMaxSize().contentSafePadding()) {
        when (val s = screen) {            Screen.Main -> Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) {
                    when (tab) {
                        Tab.Passwords -> PasswordListScreen(
                            vm = pvm,
                            onOpen = { screen = Screen.Detail(it.id) },
                            onAdd = {
                                backAfterEdit = Screen.Main
                                screen = Screen.EditPassword(null)
                            },
                            onOpenTheme = { screen = Screen.Settings },
                        )

                        Tab.Totp -> TotpListScreen(
                            vm = tvm,
                            onOpenEditor = { e ->
                                backAfterEdit = Screen.Main
                                screen = Screen.EditTotp(e?.id)
                            },
                            onScan = { screen = Screen.Scanner },
                            onOpenTools = { tab = Tab.Tools },
                        )

                        Tab.Tools -> ToolsScreen(
                            onBack = { tab = Tab.Passwords },
                            onOpenSettings = { screen = Screen.Settings },
                            onOpenTotpImport = { tab = Tab.Totp; tvm.requestImport() },
                            onOpenTotpExport = { tab = Tab.Totp; tvm.requestExport() },
                        )
                    }
                }
                BottomBar(tab, onSelect = { tab = it })
            }

            is Screen.Detail -> {
                val entry = pvm.get(s.id)
                if (entry == null) {
                    screen = Screen.Main
                } else {
                    PasswordDetailScreen(
                        entry = entry,
                        vm = pvm,
                        onBack = { screen = Screen.Main },
                        onEdit = {
                            backAfterEdit = Screen.Detail(s.id)
                            screen = Screen.EditPassword(s.id)
                        },
                    )
                }
            }

            is Screen.EditPassword -> PasswordEditScreen(
                existing = s.id?.let { pvm.get(it) },
                vm = pvm,
                onDone = { screen = backAfterEdit },
            )

            is Screen.EditTotp -> TotpEditScreen(
                existing = s.id?.let { tvm.get(it) },
                scannedUri = s.scannedUri,
                vm = tvm,
                onDone = { screen = backAfterEdit },
                onScan = { screen = Screen.Scanner },
            )

            Screen.Scanner -> QrScannerScreen(
                onBack = { screen = Screen.Main },
                onScanned = { uri ->
                    backAfterEdit = Screen.Main
                    screen = Screen.EditTotp(null, uri)
                },
            )

            Screen.Settings -> ThemeSelfCheckScreen(onBack = { screen = Screen.Main })
        }
    }
    }

    // Compose 状态下不能直接解引用 StateFlow，用 collectAsState 订阅
    val importState by tvm.importState.collectAsState()
    val exportState by tvm.exportState.collectAsState()
    when (val es = exportState) {
        is ExportState.Menu -> ExportMenuDialog(
            onPrepare = { tvm.prepareExport() },
            onClose = { tvm.dismissExport() },
        )
        is ExportState.Ready -> TotpExportHost(tvm = tvm, json = es.json, uriText = es.uriText)
        else -> Unit
    }
    importState?.let { state ->
        ImportDialog(
            state = state,
            onRequestPaste = { tvm.pasteImport(it) },
            onBack = { tvm.requestImport() },
            onImportText = { text ->
                runCatching { tvm.importText(text) }
                    .getOrElse { e ->
                        tvm.setImportError(e.message ?: e.toString())
                        0 to 0
                    }
            },
            onClose = { tvm.dismissImport() },
        )
    }
}

/** 导出对话框：Ready 后由用户选择 JSON / otpauth 两种分享方式。 */
@Composable
private fun TotpExportHost(tvm: TotpViewModel, json: String, uriText: String) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    io.github.a39yile.keysggg.ui.totp.ExportDialogReady(
        json = json,
        uriText = uriText,
        onShare = { asJson ->
            val name = if (asJson) {
                "totp-export-${System.currentTimeMillis()}.json"
            } else {
                "totp-otpauth-${System.currentTimeMillis()}.txt"
            }
            exportAndShare(ctx, name, if (asJson) json else uriText)
        },
        onClose = { tvm.dismissExport() },
    )
}

/** 底部标签栏（自绘，避免依赖 M3 NavigationBar 的字体/颜色在各皮肤下不一致）。 */
@Composable
private fun BottomBar(current: Tab, onSelect: (Tab) -> Unit) {
    val tokens = io.github.a39yile.keysggg.ui.theme.LocalTokens.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(tokens.background)
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tab.entries.forEach { t ->
            val selected = t == current
            Column(
                Modifier
                    .weight(1f)
                    .clickable { onSelect(t) }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    t.icon,
                    contentDescription = str(t.labelKey),
                    tint = if (selected) tokens.primary else tokens.onSurfaceVariant,
                )
                Text(
                    str(t.labelKey),
                    color = if (selected) tokens.primary else tokens.onSurfaceVariant,
                    fontFamily = tokens.fontFamily,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                )
            }
        }
    }
}
