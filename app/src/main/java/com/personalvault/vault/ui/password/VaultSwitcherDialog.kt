package com.personalvault.vault.ui.password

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
import com.personalvault.vault.data.VaultMeta
import com.personalvault.vault.ui.theme.LocalTokens

/**
 * 档案管理对话框：切换 / 新建 / 重命名 / 删除。
 * 每个档案独立加密文件 + 独立密钥；删除会销毁密钥（不可恢复），有确认。
 */
@Composable
fun VaultSwitcherDialog(vm: PasswordViewModel, onDismiss: () -> Unit) {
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
        title = { Text("档案管理", fontFamily = tokens.fontFamily) },
        text = {
            Column {
                Text(
                    "每个档案是独立加密的密码库（独立密钥）",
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
                            v.name,
                            color = tokens.onSurface, fontFamily = tokens.fontFamily, fontSize = 15.sp,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { renaming = v; renameText = v.name }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Filled.Edit, "重命名", tint = tokens.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        }
                        if (vaults.size > 1) {
                            IconButton(onClick = { deleting = v }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Filled.Delete, "删除", tint = tokens.error, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        newName, { newName = it },
                        Modifier.weight(1f),
                        placeholder = { Text("新档案名（如：工作）", fontFamily = tokens.fontFamily, fontSize = 13.sp) },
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
                    ) { Text("新建", color = tokens.primary, fontFamily = tokens.fontFamily) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭", fontFamily = tokens.fontFamily) }
        },
    )

    // 重命名
    renaming?.let { v ->
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("重命名档案", fontFamily = tokens.fontFamily) },
            text = {
                OutlinedTextField(renameText, { renameText = it }, singleLine = true, textStyle = tf())
            },
            confirmButton = {
                TextButton(onClick = { vm.renameVault(v.id, renameText); renaming = null }) {
                    Text("保存", color = tokens.primary, fontFamily = tokens.fontFamily)
                }
            },
            dismissButton = {
                TextButton(onClick = { renaming = null }) { Text("取消", fontFamily = tokens.fontFamily) }
            },
        )
    }

    // 删除确认
    deleting?.let { v ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("删除档案「${v.name}」？", fontFamily = tokens.fontFamily) },
            text = {
                Text(
                    "该档案内全部密码及其加密密钥将被永久销毁，无法恢复。",
                    fontFamily = tokens.fontFamily, color = tokens.error, fontSize = 14.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = { vm.deleteVault(v.id); deleting = null }) {
                    Text("永久删除", color = tokens.error, fontFamily = tokens.fontFamily)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text("取消", fontFamily = tokens.fontFamily) }
            },
        )
    }
}