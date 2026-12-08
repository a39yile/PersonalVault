package com.personalvault.vault.ui.password

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.vault.data.model.PasswordEntry
import com.personalvault.vault.ui.theme.DesignTokens
import com.personalvault.vault.ui.theme.LocalTokens

/**
 * 密码详情页：默认隐藏密码，点眼睛显示、点复制走敏感剪贴板。
 */
@Composable
fun PasswordDetailScreen(
    entry: PasswordEntry,
    vm: PasswordViewModel,
    onBack: () -> Unit,
    onEdit: () -> Unit,
) {
    val tokens = LocalTokens.current
    val ctx = LocalContext.current
    var showPw by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(tokens.background)
            .verticalScroll(rememberScrollState())
            .padding(tokens.spaceL),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回", tint = tokens.onBackground)
            }
            Text(
                entry.title.ifBlank { "(未命名)" },
                color = tokens.onBackground,
                fontFamily = tokens.fontFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onEdit) {
                Icon(Icons.Filled.Edit, "编辑", tint = tokens.primary)
            }
            IconButton(onClick = { confirmDelete = true }) {
                Icon(Icons.Filled.Delete, "删除", tint = tokens.error)
            }
        }
        Spacer(Modifier.height(tokens.spaceM))

        FieldCard(tokens, "用户名", entry.username,
            onCopy = { copySensitive(ctx, "用户名", entry.username) })
        Spacer(Modifier.height(tokens.spaceS))

        // 密码：默认隐藏
        FieldCard(
            tokens, "密码",
            if (showPw) entry.password else "••••••••••",
            onCopy = { copySensitive(ctx, "密码", entry.password) },
            extra = {
                IconButton(onClick = { showPw = !showPw }) {
                    Icon(
                        if (showPw) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        if (showPw) "隐藏" else "显示",
                        tint = tokens.onSurfaceVariant,
                    )
                }
            },
        )
        Spacer(Modifier.height(tokens.spaceS))

        if (entry.url.isNotBlank()) {
            FieldCard(tokens, "网址", entry.url,
                onCopy = { copySensitive(ctx, "网址", entry.url) })
            Spacer(Modifier.height(tokens.spaceS))
        }
        FieldCard(tokens, "分类", entry.category)
        Spacer(Modifier.height(tokens.spaceS))
        if (entry.notes.isNotBlank()) {
            FieldCard(tokens, "备注", entry.notes)
            Spacer(Modifier.height(tokens.spaceS))
        }
        entry.customFields.forEach { f ->
            var show by remember { mutableStateOf(!f.sensitive) }
            FieldCard(
                tokens, f.label,
                if (show) f.value else "••••••",
                onCopy = { copySensitive(ctx, f.label, f.value) },
                extra = if (f.sensitive) {
                    {
                        IconButton(onClick = { show = !show }) {
                            Icon(
                                if (show) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                "显示/隐藏", tint = tokens.onSurfaceVariant,
                            )
                        }
                    }
                } else null,
            )
            Spacer(Modifier.height(tokens.spaceS))
        }

        Text(
            "创建 ${formatTime(entry.createdAt)} · 更新 ${formatTime(entry.updatedAt)}",
            color = tokens.onSurfaceVariant,
            fontFamily = tokens.fontFamily,
            fontSize = 11.sp,
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("删除这条密码？", fontFamily = tokens.fontFamily) },
            text = { Text("「${entry.title}」将被永久删除，无法恢复。", fontFamily = tokens.fontFamily) },
            confirmButton = {
                TextButton(onClick = {
                    vm.delete(entry.id)
                    confirmDelete = false
                    onBack()
                }) { Text("删除", color = tokens.error, fontFamily = tokens.fontFamily) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("取消", fontFamily = tokens.fontFamily)
                }
            },
        )
    }
}

@Composable
private fun FieldCard(
    tokens: DesignTokens,
    label: String,
    value: String,
    onCopy: (() -> Unit)? = null,
    extra: (@Composable () -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(tokens.surface, RoundedCornerShape(tokens.cornerMedium))
            .padding(start = tokens.spaceM, top = 8.dp, bottom = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = tokens.onSurfaceVariant, fontFamily = tokens.fontFamily, fontSize = 11.sp)
            Text(
                value.ifBlank { "—" },
                color = tokens.onSurface,
                fontFamily = tokens.fontFamily,
                fontSize = 15.sp,
            )
        }
        extra?.invoke()
        if (onCopy != null && value.isNotBlank()) {
            IconButton(onClick = onCopy) {
                Icon(Icons.Filled.ContentCopy, "复制", tint = tokens.onSurfaceVariant)
            }
        }
    }
}

internal fun formatTime(ms: Long): String {
    val sdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())
    return sdf.format(java.util.Date(ms))
}