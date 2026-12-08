package io.github.a39yile.keysggg.ui.theme

import android.widget.Toast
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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInBrowser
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.a39yile.keysggg.diag.CrashReporter
import io.github.a39yile.keysggg.i18n.LanguageMeta
import io.github.a39yile.keysggg.i18n.LocaleManager
import io.github.a39yile.keysggg.i18n.fmt
import io.github.a39yile.keysggg.i18n.str
import io.github.a39yile.keysggg.ui.about.ProjectLinks
import io.github.a39yile.keysggg.ui.totp.exportAndShare
import io.github.a39yile.keysggg.ui.totp.rememberTextFilePicker

/**
 * 设置页：外观（皮肤 / 亮度）、语言（内置中英 + 导入 JSON 语言包）、安全、关于、项目与开源。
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
                ProjectLinks.SELF_NAME,
                color = tokens.onSurface, fontFamily = tokens.fontFamily, fontSize = 15.sp, fontWeight = FontWeight.Medium,
            )
            Text(
                fmt("key:aboutVersion", io.github.a39yile.keysggg.BuildInfo.VERSION),
                color = tokens.onSurfaceVariant, fontFamily = tokens.fontFamily, fontSize = 12.sp,
            )
            Text(
                fmt("key:applicationId", ProjectLinks.APPLICATION_ID),
                color = tokens.onSurfaceVariant, fontFamily = tokens.fontFamily, fontSize = 11.sp,
            )
            Text(
                fmt("key:testedDevice", ProjectLinks.TESTED_DEVICE),
                color = tokens.onSurfaceVariant, fontFamily = tokens.fontFamily, fontSize = 11.sp,
            )
            Text(
                "lang: ${LocaleManager.effectiveId}",
                color = tokens.onSurfaceVariant, fontFamily = tokens.fontFamily, fontSize = 11.sp,
            )
        }

        Spacer(Modifier.height(tokens.spaceM))

        // ---------- 项目与开源 ----------
        // 本项目地址 + 全部引用项目地址。点击整行或右侧图标交给系统浏览器打开，
        // 复制图标把 URL 放进剪贴板。应用本身没有 INTERNET 权限，不发任何网络请求。
        SectionTitle(str("key:projectSection"), tokens)
        Card(tokens) {
            SubHead(str("key:projectSelf"), tokens)
            LinkRow(tokens, ProjectLinks.SELF_NAME, ProjectLinks.SELF_URL, str(ProjectLinks.SELF_DESC_KEY))

            Spacer(Modifier.height(tokens.spaceM))
            SubHead(str("key:projectRefs"), tokens)
            Text(
                str("key:projectRefsDesc"),
                color = tokens.onSurfaceVariant, fontFamily = tokens.fontFamily, fontSize = 11.sp,
            )
            Spacer(Modifier.height(tokens.spaceS))
            // 只展开前 3 条，其余折叠，避免设置页被长列表撑满
            val collapsedCount = 3
            var showAllRefs by remember { mutableStateOf(false) }
            val visibleRefs = if (showAllRefs) ProjectLinks.refs else ProjectLinks.refs.take(collapsedCount)
            visibleRefs.forEach { ref ->
                LinkRow(tokens, ref.name, ref.url, str(ref.descKey))
                Spacer(Modifier.height(6.dp))
            }
            if (ProjectLinks.refs.size > collapsedCount) {
                TextButton(onClick = { showAllRefs = !showAllRefs }) {
                    Text(
                        if (showAllRefs) str("key:refsLess")
                        else fmt("key:refsMore", ProjectLinks.refs.size - collapsedCount),
                        color = tokens.primary, fontFamily = tokens.fontFamily, fontSize = 12.sp,
                    )
                }
            }
        }

        Spacer(Modifier.height(tokens.spaceM))

        // ---------- 诊断 ----------
        // 崩溃日志：闪退时由 CrashReporter 落盘，这里导出/清除。
        SectionTitle(str("key:diagSection"), tokens)
        Card(tokens) {
            val crashFiles = CrashReporter.files()
            Text(
                fmt("key:diagCrashCount", crashFiles.size),
                color = tokens.onSurface, fontFamily = tokens.fontFamily, fontSize = 13.sp,
            )
            crashFiles.firstOrNull()?.let {
                Text(
                    fmt("key:diagLastCrash", it.name),
                    color = tokens.onSurfaceVariant, fontFamily = tokens.fontFamily, fontSize = 11.sp,
                )
            }
            Spacer(Modifier.height(tokens.spaceS))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = {
                    runCatching {
                        exportAndShare(ctx, "crash-log.txt", CrashReporter.exportText())
                        Toast.makeText(ctx, LocaleManager.t("key:diagExported"), Toast.LENGTH_SHORT).show()
                    }.onFailure { langError = it.message ?: it.toString() }
                }) {
                    Icon(Icons.Filled.Upload, null, modifier = Modifier.size(16.dp), tint = tokens.primary)
                    Spacer(Modifier.width(4.dp))
                    Text(str("key:diagExport"), color = tokens.primary, fontFamily = tokens.fontFamily, fontSize = 13.sp)
                }
                TextButton(
                    onClick = {
                        CrashReporter.clear()
                        Toast.makeText(ctx, LocaleManager.t("key:diagCleared"), Toast.LENGTH_SHORT).show()
                    },
                    enabled = crashFiles.isNotEmpty(),
                ) {
                    Icon(Icons.Filled.Delete, null, modifier = Modifier.size(16.dp), tint = tokens.error)
                    Spacer(Modifier.width(4.dp))
                    Text(str("key:diagClear"), color = tokens.error, fontFamily = tokens.fontFamily, fontSize = 13.sp)
                }
            }
            Text(
                str("key:diagHint"),
                color = tokens.outline, fontFamily = tokens.fontFamily, fontSize = 10.sp,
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

/** 卡片内的小标题（「本项目」/「引用项目」）。 */
@Composable
private fun SubHead(text: String, tokens: DesignTokens) {
    Text(
        text,
        color = tokens.onSurface,
        fontFamily = tokens.fontFamily,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
    )
}

/**
 * 一条项目地址：名称 + URL + 用途说明。
 * 整行可点开（系统浏览器），右侧两个图标分别是「复制链接」和「在浏览器打开」。
 */
@Composable
private fun LinkRow(tokens: DesignTokens, name: String, url: String, desc: String) {
    val ctx = LocalContext.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(tokens.surfaceVariant, RoundedCornerShape(tokens.cornerSmall))
            .clickable { ProjectLinks.openOrToast(ctx, url) }
            .padding(start = 10.dp, end = 2.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                name,
                color = tokens.onSurface, fontFamily = tokens.fontFamily,
                fontSize = 13.sp, fontWeight = FontWeight.Medium,
            )
            Text(
                url,
                color = tokens.primary, fontFamily = FontFamily.Monospace, fontSize = 10.sp,
            )
            if (desc.isNotEmpty()) {
                Text(
                    desc,
                    color = tokens.onSurfaceVariant, fontFamily = tokens.fontFamily, fontSize = 11.sp,
                )
            }
        }
        IconButton(onClick = { ProjectLinks.copyUrl(ctx, url) }, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Filled.ContentCopy, str("key:copyLink"),
                tint = tokens.onSurfaceVariant, modifier = Modifier.size(15.dp),
            )
        }
        IconButton(onClick = { ProjectLinks.openOrToast(ctx, url) }, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Filled.OpenInBrowser, str("key:openInBrowser"),
                tint = tokens.primary, modifier = Modifier.size(17.dp),
            )
        }
    }
}
