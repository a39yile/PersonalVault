package io.github.a39yile.keysggg.ui.password

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.a39yile.keysggg.data.VaultMeta
import io.github.a39yile.keysggg.i18n.fmt
import io.github.a39yile.keysggg.i18n.observeLocale
import io.github.a39yile.keysggg.i18n.str
import io.github.a39yile.keysggg.ui.theme.LocalTokens

/**
 * 档案管理对话框：切换 / 新建 / 重命名 / 删除。
 * 每个档案独立加密文件 + 独立密钥；删除会销毁密钥（不可恢复），有确认。
 */
@Composable
fun VaultSwitcherDialog(vm: PasswordViewModel, onDismiss: () -> Unit) {
    observeLocale()   // 档案名 displayName() 派生自数据
    val tokens = LocalTokens.current
    val vaults by vm.vaults.collectAsState()
    val activeId by vm.activeVaultId.collectAsState()
    var newName by remember { mutableStateOf("") }
    var renaming by remember { mutableStateOf<VaultMeta?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<VaultMeta?>(null) }

    fun tf() = TextStyle(fontFamily = tokens.fontFamily, fontSize = 14.sp)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(str("key:vaultManage"), fontFamily = tokens.fontFamily) },
        text = {
            Column {
                Text(
                    str("key:vaultManageHint"),
                    color = tokens.onSurfaceVariant, fontFamily = tokens.fontFamily, fontSize = 12.sp,
                )
                Spacer(Modifier.height(8.dp))
                vaults.forEach { v ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { vm.switchVault(v.id); onDismiss() }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            tint = if (v.id == activeId) tokens.primary else androidx.compose.ui.graphics.Color.Transparent,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            v.displayName(),
                            color = tokens.onSurface, fontFamily = tokens.fontFamily, fontSize = 15.sp,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { renaming = v; renameText = v.name }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Filled.Edit, str("key:rename"), tint = tokens.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        }
                        if (vaults.size > 1) {
                            IconButton(onClick = { deleting = v }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Filled.Delete, str("key:delete"), tint = tokens.error, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        newName, { newName = it },
                        Modifier.weight(1f),
                        placeholder = { Text(str("key:vaultNewPlaceholder"), fontFamily = tokens.fontFamily, fontSize = 13.sp) },
                        singleLine = true, textStyle = tf(),
                    )
                    TextButton(
                        onClick = {
                            if (newName.isNotBlank()) {
                                vm.createVault(newName)
                                onDismiss()
                            }
                        },
                        enabled = newName.isNotBlank(),
                    ) { Text(str("key:create"), color = tokens.primary, fontFamily = tokens.fontFamily) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(str("key:close"), fontFamily = tokens.fontFamily) }
        },
    )

    // 重命名
    renaming?.let { v ->
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text(str("key:renameVault"), fontFamily = tokens.fontFamily) },
            text = {
                OutlinedTextField(renameText, { renameText = it }, singleLine = true, textStyle = tf())
            },
            confirmButton = {
                TextButton(onClick = { vm.renameVault(v.id, renameText); renaming = null }) {
                    Text(str("key:save"), color = tokens.primary, fontFamily = tokens.fontFamily)
                }
            },
            dismissButton = {
                TextButton(onClick = { renaming = null }) { Text(str("key:cancel"), fontFamily = tokens.fontFamily) }
            },
        )
    }

    // 删除确认
    deleting?.let { v ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(fmt("key:deleteVaultTitle", v.displayName()), fontFamily = tokens.fontFamily) },
            text = {
                Text(
                    str("key:deleteVaultBody"),
                    fontFamily = tokens.fontFamily, color = tokens.error, fontSize = 14.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = { vm.deleteVault(v.id); deleting = null }) {
                    Text(str("key:deleteForever"), color = tokens.error, fontFamily = tokens.fontFamily)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text(str("key:cancel"), fontFamily = tokens.fontFamily) }
            },
        )
    }
}