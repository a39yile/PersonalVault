package io.github.a39yile.keysggg.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.a39yile.keysggg.domain.PasswordGenerator
import io.github.a39yile.keysggg.i18n.LocaleManager
import io.github.a39yile.keysggg.i18n.fmt
import io.github.a39yile.keysggg.i18n.str
import io.github.a39yile.keysggg.ui.password.copySensitive
import io.github.a39yile.keysggg.ui.theme.DesignTokens
import io.github.a39yile.keysggg.ui.theme.LocalTokens

/**
 * 工具页：独立随机密码生成器 + 各功能入口（含设置）。
 * 密码生成器与编辑页内嵌的那一份共用 PasswordGenerator（SecureRandom）。
 */
@Composable
fun ToolsScreen(
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTotpImport: () -> Unit,
    onOpenTotpExport: () -> Unit,
) {
    val tokens = LocalTokens.current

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
                str("key:toolsTitle"),
                color = tokens.onBackground,
                fontFamily = tokens.fontFamily,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Filled.Settings, str("key:settings"), tint = tokens.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(tokens.spaceM))

        PasswordToolCard(tokens)

        Spacer(Modifier.height(tokens.spaceM))
        EntryRow(tokens, Icons.Filled.VerifiedUser, str("key:importTitle"), str("key:toolsTotpDesc"), onOpenTotpImport)
        Spacer(Modifier.height(tokens.spaceS))
        EntryRow(tokens, Icons.Filled.VerifiedUser, str("key:exportTitle"), str("key:exportHint"), onOpenTotpExport)
    }
}

@Composable
private fun PasswordToolCard(tokens: DesignTokens) {
    val ctx = LocalContext.current
    var length by remember { mutableStateOf(16f) }
    var lower by remember { mutableStateOf(true) }
    var upper by remember { mutableStateOf(true) }
    var digits by remember { mutableStateOf(true) }
    var symbols by remember { mutableStateOf(true) }
    var result by remember { mutableStateOf(PasswordGenerator.generate()) }

    fun regen() {
        result = PasswordGenerator.generate(length.toInt(), lower, upper, digits, symbols)
    }

    Column(
        Modifier
            .fillMaxWidth()
            .background(tokens.surface, RoundedCornerShape(tokens.cornerMedium))
            .padding(tokens.spaceM),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Casino, null, tint = tokens.primary)
            Spacer(Modifier.width(tokens.spaceS))
            Text(
                str("key:toolsPasswordTitle"),
                color = tokens.onSurface, fontFamily = tokens.fontFamily,
                fontSize = 16.sp, fontWeight = FontWeight.Medium,
            )
        }
        Spacer(Modifier.height(tokens.spaceS))
        Text(
            str("key:toolsPasswordDesc"),
            color = tokens.onSurfaceVariant, fontFamily = tokens.fontFamily, fontSize = 12.sp,
        )
        Spacer(Modifier.height(tokens.spaceM))

        Text(
            result,
            fontFamily = FontFamily.Monospace,
            fontSize = 16.sp,
            color = tokens.onSurface,
            modifier = Modifier
                .fillMaxWidth()
                .background(tokens.surfaceVariant, RoundedCornerShape(tokens.cornerSmall))
                .padding(12.dp),
        )
        Spacer(Modifier.height(4.dp))
        val strength = PasswordGenerator.strength(result)
        Text(
            "strength: " + str("key:strength$strength"),
            color = tokens.onSurfaceVariant, fontFamily = tokens.fontFamily, fontSize = 11.sp,
        )

        Text(
            fmt("key:passwordLength", length.toInt()),
            fontFamily = tokens.fontFamily, fontSize = 13.sp, color = tokens.onSurface,
            modifier = Modifier.padding(top = 8.dp),
        )
        Slider(
            value = length,
            onValueChange = { length = it; regen() },
            valueRange = 8f..40f,
            steps = 31,
        )
        OptionCheck(str("key:lowerAZ"), lower, tokens) { lower = it; regen() }
        OptionCheck(str("key:upperAZ"), upper, tokens) { upper = it; regen() }
        OptionCheck(str("key:digits09"), digits, tokens) { digits = it; regen() }
        OptionCheck(str("key:symbols"), symbols, tokens) { symbols = it; regen() }

        Spacer(Modifier.height(tokens.spaceS))
        Row(horizontalArrangement = Arrangement.spacedBy(tokens.spaceS)) {
            Button(onClick = { regen() }) {
                Icon(Icons.Filled.Refresh, null)
                Spacer(Modifier.width(6.dp))
                Text(str("key:regenerate"), fontFamily = tokens.fontFamily)
            }
            Button(onClick = { copySensitive(ctx, LocaleManager.t("key:passwordResult"), result) }) {
                Text(str("key:passwordCopy"), fontFamily = tokens.fontFamily)
            }
        }
    }
}

@Composable
private fun OptionCheck(label: String, checked: Boolean, tokens: DesignTokens, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label, fontFamily = tokens.fontFamily, fontSize = 14.sp, color = tokens.onSurface)
    }
}

@Composable
private fun EntryRow(
    tokens: DesignTokens,
    icon: ImageVector,
    title: String,
    desc: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(tokens.surface, RoundedCornerShape(tokens.cornerMedium))
            .clickable(onClick = onClick)
            .padding(tokens.spaceM),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tokens.primary)
        Spacer(Modifier.width(tokens.spaceM))
        Column {
            Text(title, color = tokens.onSurface, fontFamily = tokens.fontFamily, fontSize = 15.sp)
            Text(desc, color = tokens.onSurfaceVariant, fontFamily = tokens.fontFamily, fontSize = 11.sp)
        }
    }
}
