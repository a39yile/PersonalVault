package io.github.a39yile.keysggg.ui.password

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
import io.github.a39yile.keysggg.data.model.PasswordEntry
import io.github.a39yile.keysggg.i18n.fmt
import io.github.a39yile.keysggg.i18n.str
import io.github.a39yile.keysggg.ui.theme.DesignTokens
import io.github.a39yile.keysggg.ui.theme.LocalTokens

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
                Icon(Icons.AutoMirrored.Filled.ArrowBack, str("key:back"), tint = tokens.onBackground)
            }
            Text(
                entry.title.ifBlank { str("key:unnamed") },
                color = tokens.onBackground,
                fontFamily = tokens.fontFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onEdit) {
                Icon(Icons.Filled.Edit, str("key:edit"), tint = tokens.primary)
            }
            IconButton(onClick = { confirmDelete = true }) {
                Icon(Icons.Filled.Delete, str("key:delete"), tint = tokens.error)
            }
        }
        Spacer(Modifier.height(tokens.spaceM))

        val lblUser = str("key:usernameLabel")
        FieldCard(tokens, lblUser, entry.username,
            onCopy = { copySensitive(ctx, lblUser, entry.username) })
        Spacer(Modifier.height(tokens.spaceS))

        // 密码：默认隐藏
        val lblPw = str("key:passwordLabel")
        FieldCard(
            tokens, lblPw,
            if (showPw) entry.password else "••••••••••",
            onCopy = { copySensitive(ctx, lblPw, entry.password) },
            extra = {
                IconButton(onClick = { showPw = !showPw }) {
                    Icon(
                        if (showPw) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        if (showPw) str("key:hide") else str("key:show"),
                        tint = tokens.onSurfaceVariant,
                    )
                }
            },
        )
        Spacer(Modifier.height(tokens.spaceS))

        if (entry.url.isNotBlank()) {
            val lblUrl = str("key:url")
            FieldCard(tokens, lblUrl, entry.url,
                onCopy = { copySensitive(ctx, lblUrl, entry.url) })
            Spacer(Modifier.height(tokens.spaceS))
        }
        FieldCard(tokens, str("key:categoryField"), entry.categoryLabel())
        Spacer(Modifier.height(tokens.spaceS))
        if (entry.notes.isNotBlank()) {
            FieldCard(tokens, str("key:notes"), entry.notes)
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
                                str("key:show"), tint = tokens.onSurfaceVariant,
                            )
                        }
                    }
                } else null,
            )
            Spacer(Modifier.height(tokens.spaceS))
        }

        Text(
            fmt("key:createdAt", formatTime(entry.createdAt), formatTime(entry.updatedAt)),
            color = tokens.onSurfaceVariant,
            fontFamily = tokens.fontFamily,
            fontSize = 11.sp,
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(str("key:deletePasswordTitle"), fontFamily = tokens.fontFamily) },
            text = { Text(fmt("key:deletePasswordBody", entry.title), fontFamily = tokens.fontFamily) },
            confirmButton = {
                TextButton(onClick = {
                    vm.delete(entry.id)
                    confirmDelete = false
                    onBack()
                }) { Text(str("key:delete"), color = tokens.error, fontFamily = tokens.fontFamily) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(str("key:cancel"), fontFamily = tokens.fontFamily)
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
                Icon(Icons.Filled.ContentCopy, str("key:copy"), tint = tokens.onSurfaceVariant)
            }
        }
    }
}

internal fun formatTime(ms: Long): String {
    val sdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())
    return sdf.format(java.util.Date(ms))
}