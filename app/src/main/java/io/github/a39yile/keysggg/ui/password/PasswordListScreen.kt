package io.github.a39yile.keysggg.ui.password

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.a39yile.keysggg.data.model.PasswordEntry
import io.github.a39yile.keysggg.data.model.categoryDisplayName
import io.github.a39yile.keysggg.i18n.fmt
import io.github.a39yile.keysggg.i18n.observeLocale
import io.github.a39yile.keysggg.i18n.str
import io.github.a39yile.keysggg.ui.theme.LocalTokens

/**
 * 密码列表页：搜索、分类筛选、收藏、新增入口。
 * 颜色/字体全部走统一令牌，两套皮肤通用。
 */
@Composable
fun PasswordListScreen(
    vm: PasswordViewModel,
    onOpen: (PasswordEntry) -> Unit,
    onAdd: () -> Unit,
    onOpenTheme: () -> Unit,
) {
    val tokens = LocalTokens.current
    val list by vm.filtered.collectAsState()
    val cats by vm.categories.collectAsState()
    val query by vm.query.collectAsState()
    val cat by vm.category.collectAsState()
    val favOnly by vm.favoritesOnly.collectAsState()
    var showVaults by remember { mutableStateOf(false) }

    // ---- 多选删除 ----
    var selecting by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    var confirmDelete by remember { mutableStateOf(false) }
    fun exitSelection() {
        selecting = false
        selected = emptySet()
    }

    Box(Modifier.fillMaxSize().background(tokens.background)) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = tokens.spaceL)
                .padding(top = tokens.spaceM),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // 当前档案名（点击打开档案管理）
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showVaults = true },
                ) {
                    val vaults by vm.vaults.collectAsState()
                    val activeId by vm.activeVaultId.collectAsState()
                    Text(
                        vaults.firstOrNull { it.id == activeId }?.displayName() ?: str("key:vaultTitle"),
                        color = tokens.onBackground,
                        fontFamily = tokens.fontFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        Icons.Filled.ExpandMore,
                        contentDescription = str("key:switchVault"),
                        tint = tokens.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { vm.favoritesOnly.value = !favOnly }) {
                    Icon(
                        if (favOnly) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = str("key:favoritesOnly"),
                        tint = if (favOnly) tokens.primary else tokens.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onOpenTheme) {
                    Icon(Icons.Filled.Settings, str("key:themeSettings2"), tint = tokens.onSurfaceVariant)
                }
                // 多选入口之一：标题栏按钮（另一个是列表长按）
                if (!selecting && list.isNotEmpty()) {
                    IconButton(onClick = { selecting = true }) {
                        Icon(Icons.Filled.SelectAll, str("key:selectMode"), tint = tokens.onSurfaceVariant)
                    }
                }
            }

            // 多选模式工具条：已选数量 / 全选 / 删除所选 / 退出
            if (selecting) {
                Spacer(Modifier.height(tokens.spaceS))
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
                    // 多选模式目前只做删除这一种批量操作，用带文字的按钮避免误认
                    TextButton(onClick = { confirmDelete = true }, enabled = selected.isNotEmpty()) {
                        Icon(Icons.Filled.Delete, null, modifier = Modifier.size(16.dp), tint = tokens.error)
                        Spacer(Modifier.width(4.dp))
                        Text(str("key:deleteSelected"), color = tokens.error, fontFamily = tokens.fontFamily, fontSize = 13.sp)
                    }
                    IconButton(onClick = { exitSelection() }) {
                        Icon(Icons.Filled.Close, str("key:cancelSelection"), tint = tokens.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(tokens.spaceS))

            OutlinedTextField(
                value = query,
                onValueChange = { vm.query.value = it },
                placeholder = { Text(str("key:searchPlaceholder"), fontFamily = tokens.fontFamily, fontSize = 14.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                textStyle = androidx.compose.ui.text.TextStyle(fontFamily = tokens.fontFamily, fontSize = 15.sp),
            )
            Spacer(Modifier.height(tokens.spaceS))

            // 分类筛选
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(tokens.spaceS),
            ) {
                CategoryChip(str("key:all"), selected = cat == null, tokens = tokens) { vm.category.value = null }
                cats.forEach { c ->
                    CategoryChip(categoryDisplayName(c), selected = cat == c, tokens = tokens) { vm.category.value = c }
                }
            }
            Spacer(Modifier.height(tokens.spaceM))

            if (list.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(top = 64.dp), contentAlignment = Alignment.Center) {
                    Text(
                        str("key:emptyPasswords"),
                        color = tokens.onSurfaceVariant,
                        fontFamily = tokens.fontFamily,
                        fontSize = 14.sp,
                    )
                }
            } else {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(tokens.spaceS),
                ) {
                    list.forEach { e ->
                        EntryCard(
                            e = e,
                            tokens = tokens,
                            vm = vm,
                            selecting = selecting,
                            selected = selected.contains(e.id),
                            onOpen = onOpen,
                            onLongPress = {
                                selecting = true
                                selected = selected + e.id
                            },
                            onToggle = {
                                selected = if (selected.contains(e.id)) selected - e.id else selected + e.id
                            },
                        )
                    }
                    Text(
                        str("key:longPressSelect"),
                        color = tokens.outline,
                        fontFamily = tokens.fontFamily,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(top = tokens.spaceS, start = 4.dp),
                    )
                    Spacer(Modifier.height(88.dp)) // FAB 遮挡余量
                }
            }
        }

        FloatingActionButton(
            onClick = onAdd,
            containerColor = tokens.primary,
            contentColor = tokens.onPrimary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(tokens.spaceL),
        ) { Icon(Icons.Filled.Add, str("key:addPassword")) }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = {
                Text(fmt("key:deleteSelectedTitle", selected.size), fontFamily = tokens.fontFamily)
            },
            text = { Text(str("key:deleteSelectedBody"), fontFamily = tokens.fontFamily) },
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

    if (showVaults) {
        VaultSwitcherDialog(vm = vm, onDismiss = { showVaults = false })
    }
}

@Composable
private fun CategoryChip(
    label: String,
    selected: Boolean,
    tokens: io.github.a39yile.keysggg.ui.theme.DesignTokens,
    onClick: () -> Unit,
) {
    Text(
        text = label,
        color = if (selected) tokens.onPrimary else tokens.onSurfaceVariant,
        fontFamily = tokens.fontFamily,
        fontSize = 13.sp,
        modifier = Modifier
            .background(
                if (selected) tokens.primary else tokens.surface,
                RoundedCornerShape(tokens.cornerLarge),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EntryCard(
    e: PasswordEntry,
    tokens: io.github.a39yile.keysggg.ui.theme.DesignTokens,
    vm: PasswordViewModel,
    selecting: Boolean,
    selected: Boolean,
    onOpen: (PasswordEntry) -> Unit,
    onLongPress: () -> Unit,
    onToggle: () -> Unit,
) {
    observeLocale()   // 分类名/占位名派生自数据，需显式订阅语言变化
    Row(
        Modifier
            .fillMaxWidth()
            .background(
                if (selecting && selected) tokens.surfaceVariant else tokens.surface,
                RoundedCornerShape(tokens.cornerMedium),
            )
            // 多选模式下：单击=勾选/取消；普通模式下：单击=打开详情，长按=进入多选并勾选本条
            .combinedClickable(
                onClick = { if (selecting) onToggle() else onOpen(e) },
                onLongClick = { if (selecting) onToggle() else onLongPress() },
            )
            .padding(horizontal = tokens.spaceM, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selecting) {
            Checkbox(checked = selected, onCheckedChange = { onToggle() }, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(tokens.spaceS))
        }
        Column(Modifier.weight(1f)) {
            Text(
                e.title.ifBlank { str("key:unnamed") },
                color = tokens.onSurface,
                fontFamily = tokens.fontFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
            )
            Text(
                listOf(e.username, e.categoryLabel()).filter { it.isNotBlank() }.joinToString(" · "),
                color = tokens.onSurfaceVariant,
                fontFamily = tokens.fontFamily,
                fontSize = 12.sp,
            )
        }
        if (!selecting) {
            IconButton(onClick = { vm.toggleFavorite(e.id) }, modifier = Modifier.size(36.dp)) {
                Icon(
                    if (e.favorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = str("key:favorite"),
                    tint = if (e.favorite) tokens.primary else tokens.outline,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}