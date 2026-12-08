package com.personalvault.vault.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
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
import com.personalvault.vault.i18n.LanguageMeta
import com.personalvault.vault.i18n.LocaleManager
import com.personalvault.vault.i18n.fmt
import com.personalvault.vault.i18n.str
import com.personalvault.vault.ui.totp.exportAndShare
import com.personalvault.vault.ui.totp.rememberTextFilePicker

/**
 * 设置页：外观（皮肤 / 亮度）、语言（内置中英 + 导入 JSON 语言包）、安全、关于。
 */
@Composable
fun ThemeSelfCheckScreen(onBack: () -> Unit) {
    val tokens = LocalTokens.current
    val style = LocalUiStyle.current
    val safe = LocalSafeAreaInsets.current
    val ctx = LocalContext.current

    // 语言状态
    val languages = LocaleManager.available
    var langError by remember { mutableStateOf<String?>(null) }
    var langImported by remember { mutableStateOf<String?>(null) }
    var langTemplate by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf<LanguageMeta?>(null) }

    val picker = rememberTextFilePicker(
        onPicked = { _, text ->
            runCatching { LocaleManager.importPack(text) }
                .onSuccess { langImported = it.name; langError = null }
                .onFailure { langError = it.message ?: it.toString() }
        },
        onError = { langError = it },
    )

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
                str("key:themeSettings"),
                color = tokens.onBackground,
                fontFamily = tokens.fontFamily,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(tokens.spaceM))

        // ---------- 外观 ----------
        SectionTitle(str("key:appearance"), tokens)
        Card(tokens) {
            Text(str("key:currentSkin"), color = tokens.onSurfaceVariant, fontFamily = tokens.fontFamily, fontSize = 12.sp)
            Text(
                style.displayName,
                color = tokens.primary,
                fontFamily = tokens.fontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(tokens.spaceS))
            Text(
                fmt("key:fontLabel", if (style == UiStyle.COUI) "OPPO OPlusSans 3.0" else "Roboto"),
                color = tokens.onSurfaceVariant,
                fontFamily = tokens.fontFamily,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(tokens.spaceM))
            Text(str("key:chooseSkin"), color = tokens.onSurfaceVariant, fontFamily = tokens.fontFamily, fontSize = 13.sp)
            Spacer(Modifier.height(tokens.spaceS))
            Row(horizontalArrangement = Arrangement.spacedBy(tokens.spaceS)) {
                Pill(UiStyle.Material.displayName, style == UiStyle.Material, tokens) {
                    ThemeStateHolder.setStyle(UiStyle.Material)
                }
                Pill(UiStyle.COUI.displayName, style == UiStyle.COUI, tokens) {
                    ThemeStateHolder.setStyle(UiStyle.COUI)
                }
            }
            Spacer(Modifier.height(tokens.spaceM))
            Text(str("key:chooseBrightness"), color = tokens.onSurfaceVariant, fontFamily = tokens.fontFamily, fontSize = 13.sp)
            Spacer(Modifier.height(tokens.spaceS))
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(tokens.spaceS),
            ) {
                ThemeMode.entries.forEach { m ->
                    Pill(themeModeLabel(m), ThemeStateHolder.state.mode == m, tokens) {
                        ThemeStateHolder.setMode(m)
                    }
                }
            }
        }

        Spacer(Modifier.height(tokens.spaceM))

        // ---------- 语言 ----------
        SectionTitle(str("key:languageTitle"), tokens)
        Card(tokens) {
            Text(
                str("key:languageHint"),
                color = tokens.onSurfaceVariant, fontFamily = tokens.fontFamily, fontSize = 12.sp,
            )
            Spacer(Modifier.height(tokens.spaceS))
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(tokens.spaceS),
            ) {
                Pill(str("key:languageFollowSystem"), LocaleManager.selectedId == LocaleManager.SYSTEM, tokens) {
                    LocaleManager.setLanguage(LocaleManager.SYSTEM)
                }
                languages.forEach { lang ->
                    Pill(lang.name, LocaleManager.selectedId == lang.id, tokens) {
                        LocaleManager.setLanguage(lang.id)
                    }
                }
            }
            Spacer(Modifier.height(tokens.spaceS))
            if (languages.any { !it.builtin }) {
                Text(
                    str("key:importedLanguages"),
                    color = tokens.onSurfaceVariant, fontFamily = tokens.fontFamily, fontSize = 11.sp,
                )
                languages.filter { !it.builtin }.forEach { lang ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Check,
                            null,
                            tint = if (lang.id == LocaleManager.effectiveId) tokens.primary
                            else androidx.compose.ui.graphics.Color.Transparent,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (lang.author.isBlank()) lang.name else "${lang.name} · ${lang.author}",
                            color = tokens.onSurface, fontFamily = tokens.fontFamily, fontSize = 13.sp,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { removing = lang }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Filled.Delete, str("key:delete"), tint = tokens.error, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(tokens.spaceS))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { picker() }) {
                    Icon(Icons.Filled.Download, null, modifier = Modifier.size(16.dp), tint = tokens.primary)
                    Spacer(Modifier.width(4.dp))
                    Text(str("key:importLanguage"), color = tokens.primary, fontFamily = tokens.fontFamily, fontSize = 13.sp)
                }
                // 导出英文模板：用户改 strings 后作为新语言导入
                TextButton(onClick = {
                    runCatching {
                        exportAndShare(ctx, "language-template.json", LocaleManager.templateJson())
                        langTemplate = true
                    }.onFailure { langError = it.message ?: it.toString() }
                }) {
                    Icon(Icons.Filled.Upload, null, modifier = Modifier.size(16.dp), tint = tokens.primary)
                    Spacer(Modifier.width(4.dp))
                    Text(str("key:exportTemplate"), color = tokens.primary, fontFamily = tokens.fontFamily, fontSize = 13.sp)
                }
            }
            Text(
                str("key:languagePackExample"),
                color = tokens.outline, fontFamily = tokens.fontFamily, fontSize = 10.sp,
            )
            langError?.let {
                Spacer(Modifier.height(4.dp))
                Text(fmt("key:languageImportFailed", it), color = tokens.error, fontFamily = tokens.fontFamily, fontSize = 11.sp)
            }
        }

        Spacer(Modifier.height(tokens.spaceM))

        // ---------- 安全 ----------
        SectionTitle(str("key:securitySection"), tokens)
        Card(tokens) {
            Text(
                str("key:aboutEncryption"),
                color = tokens.onSurface, fontFamily = tokens.fontFamily, fontSize = 13.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                str("key:vaultManageHint"),
                color = tokens.onSurfaceVariant, fontFamily = tokens.fontFamily, fontSize = 11.sp,
            )
        }

        Spacer(Modifier.height(tokens.spaceM))

        // ---------- 关于 ----------
        SectionTitle(str("key:aboutSection"), tokens)
        Card(tokens) {
            Text(
                "Personal Vault",
                color = tokens.onSurface, fontFamily = tokens.fontFamily, fontSize = 15.sp, fontWeight = FontWeight.Medium,
            )
            Text(
                fmt("key:aboutVersion", com.personalvault.vault.BuildInfo.VERSION),
                color = tokens.onSurfaceVariant, fontFamily = tokens.fontFamily, fontSize = 12.sp,
            )
            Text(
                "lang: ${LocaleManager.effectiveId}",
                color = tokens.onSurfaceVariant, fontFamily = tokens.fontFamily, fontSize = 11.sp,
            )
        }

        Spacer(Modifier.height(tokens.spaceL))
        Text(
            "inset top ${safe.top.value.toInt()}dp · bottom ${safe.bottom.value.toInt()}dp",
            color = tokens.outline,
            fontFamily = tokens.fontFamily,
            fontSize = 10.sp,
        )
        Spacer(Modifier.height(tokens.spaceL))
    }

    if (langTemplate) {
        AlertDialog(
            onDismissRequest = { langTemplate = false },
            title = { Text(str("key:exportTemplate"), fontFamily = tokens.fontFamily) },
            text = { Text(str("key:templateShared"), fontFamily = tokens.fontFamily) },
            confirmButton = {
                TextButton(onClick = { langTemplate = false }) { Text("OK", fontFamily = tokens.fontFamily) }
            },
        )
    }

    langImported?.let { name ->
        AlertDialog(
            onDismissRequest = { langImported = null },
            title = { Text(str("key:languageTitle"), fontFamily = tokens.fontFamily) },
            text = { Text(fmt("key:languageImported", name), fontFamily = tokens.fontFamily) },
            confirmButton = {
                TextButton(onClick = { langImported = null }) { Text("OK", fontFamily = tokens.fontFamily) }
            },
        )
    }

    removing?.let { lang ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text(str("key:languageRemoved"), fontFamily = tokens.fontFamily) },
            text = { Text(lang.name, fontFamily = tokens.fontFamily) },
            confirmButton = {
                TextButton(onClick = {
                    LocaleManager.removePack(lang.id)
                    removing = null
                }) { Text(str("key:delete"), color = tokens.error, fontFamily = tokens.fontFamily) }
            },
            dismissButton = {
                TextButton(onClick = { removing = null }) {
                    Text(str("key:cancel"), fontFamily = tokens.fontFamily)
                }
            },
        )
    }
}

@Composable
private fun themeModeLabel(m: ThemeMode): String = str(m.labelKey)

@Composable
private fun SectionTitle(text: String, tokens: DesignTokens) {
    Text(
        text,
        color = tokens.onSurfaceVariant,
        fontFamily = tokens.fontFamily,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(bottom = 6.dp),
    )
}

@Composable
private fun Card(tokens: DesignTokens, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(tokens.surface, RoundedCornerShape(tokens.cornerMedium))
            .padding(tokens.spaceM),
    ) { content() }
}

@Composable
private fun Pill(label: String, selected: Boolean, tokens: DesignTokens, onClick: () -> Unit) {
    Text(
        label,
        color = if (selected) tokens.onPrimary else tokens.onSurface,
        fontFamily = tokens.fontFamily,
        fontSize = 13.sp,
        modifier = Modifier
            .background(if (selected) tokens.primary else tokens.surfaceVariant, RoundedCornerShape(tokens.cornerLarge))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    )
}
