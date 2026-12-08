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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.a39yile.keysggg.data.model.CustomField
import io.github.a39yile.keysggg.data.model.PasswordEntry
import io.github.a39yile.keysggg.data.model.categoryDisplayName
import io.github.a39yile.keysggg.domain.PasswordGenerator
import io.github.a39yile.keysggg.i18n.fmt
import io.github.a39yile.keysggg.i18n.str
import io.github.a39yile.keysggg.ui.theme.DesignTokens
import io.github.a39yile.keysggg.ui.theme.LocalTokens

/**
 * 新增 / 编辑密码页。
 * existing = null 时为新增。含密码生成器（长度/字符集可调）与强度提示。
 */
@Composable
fun PasswordEditScreen(
    existing: PasswordEntry?,
    vm: PasswordViewModel,
    onDone: () -> Unit,
) {
    val tokens = LocalTokens.current
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var username by remember { mutableStateOf(existing?.username ?: "") }
    var password by remember { mutableStateOf(existing?.password ?: "") }
    var url by remember { mutableStateOf(existing?.url ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: PasswordEntry.DEFAULT_CATEGORY) }
    var fields by remember { mutableStateOf(existing?.customFields ?: emptyList()) }
    var showPw by remember { mutableStateOf(false) }
    var showGen by remember { mutableStateOf(false) }

    fun tf() = TextStyle(fontFamily = tokens.fontFamily, fontSize = 15.sp)

    Column(
        Modifier
            .fillMaxSize()
            .background(tokens.background)
            .verticalScroll(rememberScrollState())
            .padding(tokens.spaceL),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDone) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, str("key:back"), tint = tokens.onBackground)
            }
            Text(
                if (existing == null) str("key:addPasswordTitle") else str("key:editPasswordTitle"),
                color = tokens.onBackground,
                fontFamily = tokens.fontFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(tokens.spaceM))

        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(),
            label = { Text(str("key:nameRequired"), fontFamily = tokens.fontFamily) },
            singleLine = true, textStyle = tf())
        Spacer(Modifier.height(tokens.spaceS))
        OutlinedTextField(username, { username = it }, Modifier.fillMaxWidth(),
            label = { Text(str("key:username"), fontFamily = tokens.fontFamily) },
            singleLine = true, textStyle = tf())
        Spacer(Modifier.height(tokens.spaceS))

        // 密码 + 显示 + 生成
        OutlinedTextField(
            password, { password = it }, Modifier.fillMaxWidth(),
            label = { Text(str("key:passwordLabel"), fontFamily = tokens.fontFamily) },
            singleLine = true, textStyle = tf(),
            visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                Row {
                    IconButton(onClick = { showPw = !showPw }) {
                        Icon(
                            if (showPw) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            str("key:show"), tint = tokens.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { showGen = true }) {
                        Icon(Icons.Filled.Casino, str("key:generatePassword"), tint = tokens.primary)
                    }
                }
            },
        )
        // 强度条
        val strength = PasswordGenerator.strength(password)
        Row(
            Modifier.fillMaxWidth().padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            repeat(4) { i ->
                Spacer(
                    Modifier
                        .weight(1f)
                        .height(4.dp)
                        .background(
                            if (i < strength) strengthColor(strength, tokens) else tokens.surfaceVariant,
                            RoundedCornerShape(2.dp),
                        )
                )
            }
            Text(
                PasswordGenerator.strengthLabel(strength),
                color = tokens.onSurfaceVariant,
                fontFamily = tokens.fontFamily,
                fontSize = 11.sp,
            )
        }
        Spacer(Modifier.height(tokens.spaceS))

        OutlinedTextField(url, { url = it }, Modifier.fillMaxWidth(),
            label = { Text(str("key:url"), fontFamily = tokens.fontFamily) },
            singleLine = true, textStyle = tf())
        Spacer(Modifier.height(tokens.spaceS))
        OutlinedTextField(category, { category = it }, Modifier.fillMaxWidth(),
            label = { Text(str("key:categoryField"), fontFamily = tokens.fontFamily) },
            singleLine = true, textStyle = tf())
        Spacer(Modifier.height(tokens.spaceS))
        OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(),
            label = { Text(str("key:notes"), fontFamily = tokens.fontFamily) },
            minLines = 2, textStyle = tf())
        Spacer(Modifier.height(tokens.spaceM))

        // 自定义字段
        Text(str("key:customFields"), color = tokens.onSurfaceVariant, fontFamily = tokens.fontFamily, fontSize = 13.sp)
        fields.forEachIndexed { i, f ->
            Spacer(Modifier.height(tokens.spaceS))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(f.label, { v -> fields = fields.toMutableList().also { it[i] = f.copy(label = v) } },
                    Modifier.weight(1f), label = { Text(str("key:fieldName"), fontFamily = tokens.fontFamily, fontSize = 12.sp) },
                    singleLine = true, textStyle = tf())
                Spacer(Modifier.width(tokens.spaceS))
                OutlinedTextField(f.value, { v -> fields = fields.toMutableList().also { it[i] = f.copy(value = v) } },
                    Modifier.weight(1.4f), label = { Text(str("key:fieldValue"), fontFamily = tokens.fontFamily, fontSize = 12.sp) },
                    singleLine = true, textStyle = tf())
                TextButton(onClick = { fields = fields.toMutableList().also { it.removeAt(i) } }) {
                    Text(str("key:deleteField"), color = tokens.error, fontFamily = tokens.fontFamily)
                }
            }
        }
        TextButton(onClick = { fields = fields + CustomField("", "") }) {
            Text(str("key:addField"), color = tokens.primary, fontFamily = tokens.fontFamily)
        }
        Spacer(Modifier.height(tokens.spaceL))

        Button(
            onClick = {
                val entry = (existing ?: PasswordEntry()).copy(
                    title = title.trim(),
                    username = username.trim(),
                    password = password,
                    url = url.trim(),
                    notes = notes.trim(),
                    category = category.trim().ifBlank { PasswordEntry.DEFAULT_CATEGORY },
                    customFields = fields.filter { it.label.isNotBlank() },
                )
                if (existing == null) vm.add(entry) else vm.update(entry)
                onDone()
            },
            enabled = title.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(str("key:saveEncrypted"), fontFamily = tokens.fontFamily)
        }
        Spacer(Modifier.height(tokens.spaceL))
    }

    if (showGen) {
        GeneratorDialog(tokens, onDismiss = { showGen = false }) { pw ->
            password = pw
            showPw = true
            showGen = false
        }
    }
}

private fun strengthColor(score: Int, tokens: DesignTokens) = when {
    score <= 1 -> tokens.error
    score == 2 -> androidx.compose.ui.graphics.Color(0xFFFF9800)
    else -> androidx.compose.ui.graphics.Color(0xFF4CAF50)
}

/** 密码生成器对话框：长度滑条 + 字符集勾选 + 预览。 */
@Composable
private fun GeneratorDialog(
    tokens: DesignTokens,
    onDismiss: () -> Unit,
    onUse: (String) -> Unit,
) {
    var length by remember { mutableStateOf(16f) }
    var lower by remember { mutableStateOf(true) }
    var upper by remember { mutableStateOf(true) }
    var digits by remember { mutableStateOf(true) }
    var symbols by remember { mutableStateOf(true) }
    var preview by remember {
        mutableStateOf(PasswordGenerator.generate())
    }

    fun regen() {
        preview = PasswordGenerator.generate(length.toInt(), lower, upper, digits, symbols)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(str("key:generatorTitle"), fontFamily = tokens.fontFamily) },
        text = {
            Column {
                Text(
                    preview,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    fontSize = 15.sp,
                    color = tokens.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.surfaceVariant, RoundedCornerShape(tokens.cornerSmall))
                        .padding(10.dp),
                )
                TextButton(onClick = { regen() }) {
                    Text(str("key:regenerate"), color = tokens.primary, fontFamily = tokens.fontFamily)
                }
                Text(fmt("key:passwordLength", length.toInt()), fontFamily = tokens.fontFamily, fontSize = 13.sp, color = tokens.onSurface)
                Slider(value = length, onValueChange = { length = it; regen() },
                    valueRange = 8f..32f, steps = 23)
                GenCheck(str("key:lowerAZ"), lower, tokens) { lower = it; regen() }
                GenCheck(str("key:upperAZ"), upper, tokens) { upper = it; regen() }
                GenCheck(str("key:digits09"), digits, tokens) { digits = it; regen() }
                GenCheck(str("key:symbols"), symbols, tokens) { symbols = it; regen() }
            }
        },
        confirmButton = {
            TextButton(onClick = { onUse(preview) }) {
                Text(str("key:use"), color = tokens.primary, fontFamily = tokens.fontFamily)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(str("key:cancel"), fontFamily = tokens.fontFamily) }
        },
    )
}

@Composable
private fun GenCheck(label: String, checked: Boolean, tokens: DesignTokens, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label, fontFamily = tokens.fontFamily, fontSize = 14.sp, color = tokens.onSurface)
    }
}