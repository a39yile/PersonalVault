package io.github.a39yile.keysggg.ui.totp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.a39yile.keysggg.i18n.fmt
import io.github.a39yile.keysggg.i18n.str
import io.github.a39yile.keysggg.ui.theme.LocalTokens

/**
 * 导入向导：
 * 1) 选文件（任意 .json / 文本，系统文件选择器）或粘贴文本
 * 2) 解析 → 显示「新增 N 条，跳过 M 条」
 */
@Composable
fun ImportDialog(
    state: ImportState,
    onRequestPaste: (String) -> Unit,
    onBack: () -> Unit,
    onImportText: (String) -> Pair<Int, Int>,
    onClose: () -> Unit,
) {
    val tokens = LocalTokens.current
    var failure by remember { mutableStateOf<String?>(null) }

    val picker = rememberTextFilePicker(
        onPicked = { _, text ->
            runCatching { onImportText(text) }
                .onFailure { failure = it.message ?: it.toString() }
        },
        onError = { failure = it },
    )

    when (state) {
        ImportState.Picking -> AlertDialog(
            onDismissRequest = onClose,
            title = { Text(str("key:importTitle"), fontFamily = tokens.fontFamily) },
            text = {
                Column {
                    Text(
                        str("key:importHint"),
                        color = tokens.onSurfaceVariant, fontFamily = tokens.fontFamily, fontSize = 12.sp,
                    )
                    failure?.let {
                        Spacer(Modifier.height(6.dp))
                        Text(it, color = tokens.error, fontFamily = tokens.fontFamily, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { failure = null; picker() }) {
                    Text(str("key:importPick"), color = tokens.primary, fontFamily = tokens.fontFamily)
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { onRequestPaste("") }) {
                        Text(str("key:importPaste"), fontFamily = tokens.fontFamily)
                    }
                    TextButton(onClick = onClose) {
                        Text(str("key:cancel"), fontFamily = tokens.fontFamily)
                    }
                }
            },
        )

        is ImportState.Paste -> {
            var text by remember(state) { mutableStateOf(state.text) }
            AlertDialog(
                onDismissRequest = onClose,
                title = { Text(str("key:importPaste"), fontFamily = tokens.fontFamily) },
                text = {
                    Column {
                        OutlinedTextField(
                            text, { text = it },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp),
                            placeholder = {
                                Text(str("key:importPasteHint"), fontFamily = tokens.fontFamily, fontSize = 12.sp)
                            },
                            textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                        )
                        failure?.let {
                            Spacer(Modifier.height(6.dp))
                            Text(it, color = tokens.error, fontFamily = tokens.fontFamily, fontSize = 12.sp)
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = text.isNotBlank(),
                        onClick = {
                            runCatching { onImportText(text) }
                                .onFailure { failure = it.message ?: it.toString() }
                        },
                    ) { Text(str("key:importRun"), color = tokens.primary, fontFamily = tokens.fontFamily) }
                },
                dismissButton = {
                    TextButton(onClick = { failure = null; onBack() }) {
                        Text(str("key:back"), fontFamily = tokens.fontFamily)
                    }
                },
            )
        }

        is ImportState.Done -> AlertDialog(
            onDismissRequest = onClose,
            title = { Text(str("key:importTitle"), fontFamily = tokens.fontFamily) },
            text = {
                Text(
                    if (state.added == 0 && state.skipped == 0) str("key:importNone")
                    else fmt("key:importResult", state.added, state.skipped),
                    fontFamily = tokens.fontFamily,
                )
            },
            confirmButton = {
                TextButton(onClick = onClose) {
                    Text("OK", color = tokens.primary, fontFamily = tokens.fontFamily)
                }
            },
        )

        is ImportState.Failed -> AlertDialog(
            onDismissRequest = onClose,
            title = { Text(str("key:importTitle"), fontFamily = tokens.fontFamily) },
            text = {
                Text(
                    fmt("key:importFailed", state.message),
                    fontFamily = tokens.fontFamily, color = tokens.error, fontSize = 13.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = onClose) { Text("OK", fontFamily = tokens.fontFamily) }
            },
        )
    }
}

/**
 * 导出对话框：可选导出 JSON / otpauth 链接。
 * 两种格式都是明文密钥，弹窗里会明确提醒；导出后拉起系统分享（用户自存）。
 */
@Composable
fun ExportDialogReady(
    json: String,
    uriText: String,
    onShare: (asJson: Boolean) -> Unit,
    onClose: () -> Unit,
) {
    val tokens = LocalTokens.current
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(str("key:exportTitle"), fontFamily = tokens.fontFamily) },
        text = {
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                Text(
                    str("key:exportHint"),
                    color = tokens.error, fontFamily = tokens.fontFamily, fontSize = 11.sp,
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier.fillMaxWidth()
                        .background(tokens.surfaceVariant, RoundedCornerShape(tokens.cornerSmall))
                        .padding(8.dp),
                ) {
                    SelectionContainer {
                        Text(
                            json,
                            fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = tokens.onSurface,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onShare(true) }) {
                Text(str("key:exportJson"), color = tokens.primary, fontFamily = tokens.fontFamily)
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { onShare(false) }) {
                    Text(str("key:exportUri"), fontFamily = tokens.fontFamily)
                }
                TextButton(onClick = onClose) {
                    Text(str("key:cancel"), fontFamily = tokens.fontFamily)
                }
            }
        },
    )
}

/** 导出入口：选择导出格式（随后 AppRoot 用 Ready 对话框展示并分享）。 */
@Composable
fun ExportMenuDialog(onPrepare: () -> Unit, onClose: () -> Unit) {
    val tokens = LocalTokens.current
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(str("key:exportTitle"), fontFamily = tokens.fontFamily) },
        text = {
            Text(
                str("key:exportHint"),
                color = tokens.error, fontFamily = tokens.fontFamily, fontSize = 12.sp,
            )
        },
        confirmButton = {
            TextButton(onClick = onPrepare) {
                Text(str("key:exportJson"), color = tokens.primary, fontFamily = tokens.fontFamily)
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onPrepare) {
                    Text(str("key:exportUri"), fontFamily = tokens.fontFamily)
                }
                TextButton(onClick = onClose) {
                    Text(str("key:cancel"), fontFamily = tokens.fontFamily)
                }
            }
        },
    )
}
