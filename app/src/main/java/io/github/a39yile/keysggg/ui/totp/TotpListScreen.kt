package io.github.a39yile.keysggg.ui.totp

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.a39yile.keysggg.data.model.TotpEntry
import io.github.a39yile.keysggg.domain.Totp
import io.github.a39yile.keysggg.i18n.LocaleManager
import io.github.a39yile.keysggg.i18n.fmt
import io.github.a39yile.keysggg.i18n.observeLocale
import io.github.a39yile.keysggg.i18n.str
import io.github.a39yile.keysggg.ui.password.copySensitive
import io.github.a39yile.keysggg.ui.theme.DesignTokens
import io.github.a39yile.keysggg.ui.theme.LocalTokens
import kotlinx.coroutines.delay

/**
 * 验证码列表页（认证器）。
 *
 * - 每张卡片：服务名/账号、分组显示的验证码、剩余秒数倒计时环；
 *   双击整卡复制验证码（敏感剪贴板），单击只提示手势以免误复制。
 *   倒计时环最后 5 秒变红提示。
 * - 刷新：每 250ms 检查一次周期边界，到点整体重算，不在每帧重算 HMAC。
 * - 右下 FAB 展开：扫描二维码 / 手动输入 / 导入、导出。
 */
@Composable
fun TotpListScreen(
    vm: TotpViewModel,
    onOpenEditor: (TotpEntry?) -> Unit,
    onScan: () -> Unit,
    onOpenTools: () -> Unit,
) {
    val tokens = LocalTokens.current
    val ctx = LocalContext.current
    val list by vm.entries.collectAsState()
    var menuOpen by remember { mutableStateOf(false) }

    // ---- 多选删除（与密码页同一套交互：长按进多选 / 标题栏按钮进多选） ----
    var selecting by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    var confirmDelete by remember { mutableStateOf(false) }
    fun exitSelection() {
        selecting = false
        selected = emptySet()
    }

    // 统一时钟：只在周期切换或秒数变化时更新，避免每帧计算
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(250)
        }
    }

    Box(Modifier.fillMaxSize().background(tokens.background)) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = tokens.spaceL).padding(top = tokens.spaceM),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    str("key:totpTitle"),
                    color = tokens.onBackground,
                    fontFamily = tokens.fontFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                if (!selecting && list.isNotEmpty()) {
                    IconButton(onClick = { selecting = true }) {
                        Icon(Icons.Filled.SelectAll, str("key:selectMode"), tint = tokens.onSurfaceVariant)
                    }
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.MoreVert, str("key:menu"), tint = tokens.onSurfaceVariant)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(str("key:totpScan"), fontFamily = tokens.fontFamily) },
                            leadingIcon = { Icon(Icons.Filled.QrCodeScanner, null) },
                            onClick = { menuOpen = false; onScan() },
                        )
                        DropdownMenuItem(
                            text = { Text(str("key:totpManual"), fontFamily = tokens.fontFamily) },
                            leadingIcon = { Icon(Icons.Filled.Add, null) },
                            onClick = { menuOpen = false; onOpenEditor(null) },
                        )
                        DropdownMenuItem(
                            text = { Text(str("key:importTitle"), fontFamily = tokens.fontFamily) },
                            onClick = { menuOpen = false; vm.requestImport() },
                        )
                        DropdownMenuItem(
                            text = { Text(str("key:exportTitle"), fontFamily = tokens.fontFamily) },
                            onClick = { menuOpen = false; vm.requestExport() },
                        )
                    }
                }
            }

            // 多选模式工具条：已选数量 / 全选 / 删除所选 / 退出
            if (selecting) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(tokens.surfaceVariant, RoundedCornerShape(tokens.cornerMedium))
                        .padding(horizontal = tokens.spaceS, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        fmt("key:selectedCount", selected.size),
                        color = tokens.onSurface,
                        fontFamily = tokens.fontFamily,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f).padding(start = 8.dp),
                    )
                    IconButton(onClick = { selected = list.map { it.id }.toSet() }) {
                        Icon(Icons.Filled.SelectAll, str("key:selectAll"), tint = tokens.onSurfaceVariant)
                    }
                    TextButton(onClick = { confirmDelete = true }, enabled = selected.isNotEmpty()) {
                        Icon(Icons.Filled.Delete, null, modifier = Modifier.size(16.dp), tint = tokens.error)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            str("key:deleteSelected"),
                            color = tokens.error, fontFamily = tokens.fontFamily, fontSize = 13.sp,
                        )
                    }
                    IconButton(onClick = { exitSelection() }) {
                        Icon(Icons.Filled.Close, str("key:cancelSelection"), tint = tokens.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(tokens.spaceS))
            }
            Spacer(Modifier.height(tokens.spaceM))

            if (list.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(top = 64.dp), contentAlignment = Alignment.Center) {
                    Text(
                        str("key:emptyTotp"),
                        color = tokens.onSurfaceVariant,
                        fontFamily = tokens.fontFamily,
                        fontSize = 14.sp,
                    )
                }
            } else {
                Text(
                    str("key:totpDoubleTapHint"),
                    color = tokens.onSurfaceVariant,
                    fontFamily = tokens.fontFamily,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(bottom = tokens.spaceS),
                )
                LazyColumn(verticalArrangement = Arrangement.spacedBy(tokens.spaceS)) {
                    items(list, key = { it.id }) { e ->
                        TotpCard(
                            entry = e,
                            now = now,
                            tokens = tokens,
                            selecting = selecting,
                            selected = selected.contains(e.id),
                            onCopy = {
                                // 回调发生在非组合上下文，用 LocaleManager 直接取文案
                                copySensitive(ctx, LocaleManager.t("key:totpTool"), e.code(now))
                            },
                            onSingleTap = {
                                Toast.makeText(ctx, LocaleManager.t("key:totpDoubleTapHint"),
                                    Toast.LENGTH_SHORT).show()
                            },
                            onEdit = { onOpenEditor(e) },
                            onDelete = { vm.delete(e.id) },
                            onLongPress = {
                                selecting = true
                                selected = selected + e.id
                            },
                            onToggle = {
                                selected = if (selected.contains(e.id)) selected - e.id else selected + e.id
                            },
                        )
                    }
                    item {
                        Text(
                            str("key:longPressSelect"),
                            color = tokens.outline,
                            fontFamily = tokens.fontFamily,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(top = tokens.spaceS, start = 4.dp),
                        )
                    }
                    item { Spacer(Modifier.height(88.dp)) }
                }
            }
        }

        FloatingActionButton(
            onClick = onScan,
            containerColor = tokens.primary,
            contentColor = tokens.onPrimary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(tokens.spaceL),
        ) { Icon(Icons.Filled.QrCodeScanner, str("key:totpScan")) }
    }

    // 导入/导出对话框由 AppRoot 统一托管（避免 StateFlow 在组合中直接解引用）

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(fmt("key:deleteSelectedTotpTitle", selected.size), fontFamily = tokens.fontFamily) },
            text = { Text(str("key:deleteSelectedTotpBody"), fontFamily = tokens.fontFamily) },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteMany(selected)
                    confirmDelete = false
                    exitSelection()
                }) {
                    Text(str("key:deleteForever"), color = tokens.error, fontFamily = tokens.fontFamily)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(str("key:cancel"), fontFamily = tokens.fontFamily)
                }
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TotpCard(
    entry: TotpEntry,
    now: Long,
    tokens: DesignTokens,
    selecting: Boolean,
    selected: Boolean,
    onCopy: () -> Unit,
    onSingleTap: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onLongPress: () -> Unit,
    onToggle: () -> Unit,
) {
    observeLocale()   // 服务名为空时要回落显示文案
    var confirmDelete by remember { mutableStateOf(false) }
    val period = entry.period.coerceAtLeast(1)
    val remainingMs = Totp.remainingMillis(now, period)
    val progress = Totp.progress(now, period)
    val secondsLeft = ((remainingMs + 999) / 1000).toInt().coerceIn(1, period)

    // 只在跨周期时重算验证码：以 时间/周期 作为 key
    val code = remember(entry.id, entry.secret, entry.digits, entry.algorithm, now / (period * 1000L)) {
        entry.code(now)
    }
    val nextCode = remember(entry.id, now / (period * 1000L)) {
        entry.code((now / (period * 1000L) + 1) * period * 1000L)
    }
    val urgent = remainingMs <= 5000

    Row(
        Modifier
            .fillMaxWidth()
            .background(
                if (selecting && selected) tokens.surfaceVariant else tokens.surface,
                RoundedCornerShape(tokens.cornerMedium),
            )
            // 多选模式：单击=勾选/取消，双击不复制；普通模式：双击复制、长按进多选
            .combinedClickable(
                onClick = { if (selecting) onToggle() else onSingleTap() },
                onDoubleClick = { if (!selecting) onCopy() },
                onLongClick = { if (selecting) onToggle() else onLongPress() },
            )
            .padding(start = tokens.spaceM, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selecting) {
            Checkbox(checked = selected, onCheckedChange = { onToggle() }, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(tokens.spaceS))
        }
        Column(Modifier.weight(1f)) {
            Text(
                entry.issuer.ifBlank { entry.account.ifBlank { str("key:totpTitle") } },
                color = tokens.onSurface,
                fontFamily = tokens.fontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
            if (entry.account.isNotBlank() && entry.issuer.isNotBlank()) {
                Text(
                    entry.account,
                    color = tokens.onSurfaceVariant,
                    fontFamily = tokens.fontFamily,
                    fontSize = 11.sp,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                val formatted = formatCode(code)
                Text(
                    formatted,
                    color = if (urgent) tokens.error else tokens.primary,
                    fontFamily = tokens.fontFamily,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp,
                )
            }
            Text(
                fmt("key:totpNextCode", formatCode(nextCode)),
                color = tokens.outline,
                fontFamily = tokens.fontFamily,
                fontSize = 10.sp,
            )
        }

        // 倒计时环
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            val track = tokens.surfaceVariant
            val arc = if (urgent) tokens.error else tokens.primary
            Canvas(Modifier.size(44.dp)) {
                val stroke = 3.dp.toPx()
                drawArc(
                    color = track,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                drawArc(
                    color = arc,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                    size = Size(size.width, size.height),
                )
            }
            Text(
                secondsLeft.toString(),
                color = if (urgent) tokens.error else tokens.onSurface,
                fontFamily = tokens.fontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (period != 30) {
            Text(
                "${period}s",
                color = tokens.outline,
                fontFamily = tokens.fontFamily,
                fontSize = 9.sp,
            )
        }
        if (!selecting) {
            IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.Edit, str("key:edit"), tint = tokens.onSurfaceVariant, modifier = Modifier.size(17.dp))
            }
            IconButton(onClick = { confirmDelete = true }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.Delete, str("key:delete"), tint = tokens.error, modifier = Modifier.size(17.dp))
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(str("key:totpDeleteTitle"), fontFamily = tokens.fontFamily) },
            text = {
                Text(
                    fmt("key:totpDeleteBody", entry.displayTitle()),
                    fontFamily = tokens.fontFamily,
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) {
                    Text(str("key:delete"), color = tokens.error, fontFamily = tokens.fontFamily)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(str("key:cancel"), fontFamily = tokens.fontFamily)
                }
            },
        )
    }
}

/** 123456 → "123 456"；8 位 → "1234 5678"。 */
internal fun formatCode(code: String): String =
    if (code.length <= 4) code else code.chunked(code.length / 2).joinToString(" ")

/** 通过系统分享面板导出文本（用户自选保存位置）。 */
internal fun shareText(ctx: android.content.Context, text: String, fileName: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
        putExtra(Intent.EXTRA_SUBJECT, fileName)
    }
    ctx.startActivity(Intent.createChooser(intent, fileName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
