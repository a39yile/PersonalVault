package com.personalvault.vault.ui.password

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import com.personalvault.vault.data.model.PasswordEntry
import com.personalvault.vault.data.model.categoryDisplayName
import com.personalvault.vault.i18n.observeLocale
import com.personalvault.vault.i18n.str
import com.personalvault.vault.ui.theme.LocalTokens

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
                    list.forEach { e -> EntryCard(e, tokens, vm, onOpen) }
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

    if (showVaults) {
        VaultSwitcherDialog(vm = vm, onDismiss = { showVaults = false })
    }
}

@Composable
private fun CategoryChip(
    label: String,
    selected: Boolean,
    tokens: com.personalvault.vault.ui.theme.DesignTokens,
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

@Composable
private fun EntryCard(
    e: PasswordEntry,
    tokens: com.personalvault.vault.ui.theme.DesignTokens,
    vm: PasswordViewModel,
    onOpen: (PasswordEntry) -> Unit,
) {
    observeLocale()   // 分类名/占位名派生自数据，需显式订阅语言变化
    Row(
        Modifier
            .fillMaxWidth()
            .background(tokens.surface, RoundedCornerShape(tokens.cornerMedium))
            .clickable { onOpen(e) }
            .padding(horizontal = tokens.spaceM, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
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