package io.github.a39yile.keysggg.ui.totp

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.a39yile.keysggg.data.model.TotpEntry
import io.github.a39yile.keysggg.domain.Totp
import io.github.a39yile.keysggg.i18n.LocaleManager
import io.github.a39yile.keysggg.i18n.fmt
import io.github.a39yile.keysggg.i18n.str
import io.github.a39yile.keysggg.ui.theme.LocalTokens

/**
 * 添加/编辑验证码页。
 * 扫码或粘贴 otpauth:// 链接会自动填充服务名/账号/密钥/算法/位数/周期；
 * 手动录入时密钥自动去空格、转大写。保存前做一次实时验证码预览。
 */
@Composable
fun TotpEditScreen(
    existing: TotpEntry?,
    scannedUri: String?,
    vm: TotpViewModel,
    onDone: () -> Unit,
    onScan: () -> Unit,
) {
    val tokens = LocalTokens.current
    val ctx = LocalContext.current

    var issuer by remember { mutableStateOf(existing?.issuer ?: "") }
    var account by remember { mutableStateOf(existing?.account ?: "") }
    var secret by remember { mutableStateOf(existing?.secret ?: "") }
    var algorithm by remember { mutableStateOf(existing?.algorithm ?: "SHA1") }
    var digits by remember { mutableStateOf((existing?.digits ?: 6).toString()) }
    var period by remember { mutableStateOf((existing?.period ?: 30).toString()) }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var advanced by remember { mutableStateOf(existing != null) }
    var showSecret by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var now by remember { mutableStateOf(System.currentTimeMillis()) }

    // 扫码结果回填
    LaunchedEffect(scannedUri) {
        if (scannedUri.isNullOrBlank()) return@LaunchedEffect
        val parsed = Totp.parseUri(scannedUri)
        if (parsed == null) {
            error = LocaleManager.t("key:totpInvalidUri")
            return@LaunchedEffect
        }
        if (parsed.type != "totp") {
            error = LocaleManager.t("key:totpHotpUnsupported")
            return@LaunchedEffect
        }
        issuer = parsed.issuer
        account = parsed.account
        secret = parsed.secret.uppercase()
        algorithm = parsed.algorithm.name
        digits = parsed.digits.toString()
        period = parsed.period.toString()
    }

    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(500)
            now = System.currentTimeMillis()
        }
    }

    fun tf() = TextStyle(fontFamily = tokens.fontFamily, fontSize = 15.sp)
    val validSecret = secret.isNotBlank() && Totp.isValidSecret(secret)
    val d = digits.toIntOrNull() ?: 6
    val p = period.toIntOrNull() ?: 30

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
                if (existing == null) str("key:totpAddTitle") else str("key:totpEditTitle"),
                color = tokens.onBackground,
                fontFamily = tokens.fontFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(tokens.spaceS))

        Button(onClick = onScan, modifier = Modifier.fillMaxWidth()) {
            Text(str("key:totpScan"), fontFamily = tokens.fontFamily)
        }
        Spacer(Modifier.height(tokens.spaceM))

        OutlinedTextField(
            issuer, { issuer = it }, Modifier.fillMaxWidth(),
            label = { Text(str("key:totpIssuer"), fontFamily = tokens.fontFamily) },
            singleLine = true, textStyle = tf(),
        )
        Spacer(Modifier.height(tokens.spaceS))
        OutlinedTextField(
            account, { account = it }, Modifier.fillMaxWidth(),
            label = { Text(str("key:totpAccount"), fontFamily = tokens.fontFamily) },
            singleLine = true, textStyle = tf(),
        )
        Spacer(Modifier.height(tokens.spaceS))
        OutlinedTextField(
            secret, { secret = it.filter { c -> c.isLetterOrDigit() || c == ' ' }.uppercase() },
            Modifier.fillMaxWidth(),
            label = { Text(str("key:totpSecret"), fontFamily = tokens.fontFamily) },
            singleLine = true,
            textStyle = tf().copy(fontFamily = FontFamily.Monospace),
            isError = secret.isNotBlank() && !validSecret,
            visualTransformation = if (showSecret) androidx.compose.ui.text.input.VisualTransformation.None
            else androidx.compose.ui.text.input.PasswordVisualTransformation(),
            trailingIcon = {
                Row {
                    IconButton(onClick = { showSecret = !showSecret }) {
                        Icon(
                            if (showSecret) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            str("key:show"), tint = tokens.onSurfaceVariant,
                        )
                    }
                }
            },
            supportingText = {
                Text(
                    if (secret.isBlank()) str("key:totpInvalidSecret") else if (!validSecret) str("key:totpInvalidSecret") else " ",
                    fontFamily = tokens.fontFamily, fontSize = 11.sp,
                    color = if (secret.isNotBlank() && !validSecret) tokens.error else tokens.onSurfaceVariant,
                )
            },
        )
        TextButton(onClick = {
            secret = Totp.randomSecret()
            showSecret = true
        }) { Text(str("key:totpGeneratedSecret"), color = tokens.primary, fontFamily = tokens.fontFamily) }

        // 实时预览
        if (validSecret) {
            val code = runCatching { Totp.generate(secret, now, p, d, Totp.Algorithm.from(algorithm)) }.getOrNull()
            if (code != null) {
                Row(
                    Modifier.fillMaxWidth()
                        .background(tokens.surface, RoundedCornerShape(tokens.cornerMedium))
                        .padding(tokens.spaceM),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        formatCode(code),
                        color = tokens.primary, fontFamily = tokens.fontFamily,
                        fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        fmt("key:totpSecondsLeft", ((Totp.remainingMillis(now, p) + 999) / 1000).toInt()),
                        color = tokens.onSurfaceVariant, fontFamily = tokens.fontFamily, fontSize = 11.sp,
                    )
                }
            }
        }

        TextButton(onClick = { advanced = !advanced }) {
            Text(
                (if (advanced) "▾ " else "▸ ") + str("key:totpAdvanced"),
                color = tokens.primary, fontFamily = tokens.fontFamily,
            )
        }
        if (advanced) {
            Text(str("key:totpAlgorithm"), color = tokens.onSurfaceVariant, fontFamily = tokens.fontFamily, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(tokens.spaceS)) {
                listOf("SHA1", "SHA256", "SHA512").forEach { a ->
                    val sel = algorithm == a
                    Text(
                        a,
                        color = if (sel) tokens.onPrimary else tokens.onSurface,
                        fontFamily = tokens.fontFamily, fontSize = 13.sp,
                        modifier = Modifier
                            .background(
                                if (sel) tokens.primary else tokens.surface,
                                RoundedCornerShape(tokens.cornerLarge),
                            )
                            .clickable { algorithm = a }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }
            Spacer(Modifier.height(tokens.spaceS))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(tokens.spaceS)) {
                OutlinedTextField(
                    digits, { digits = it.filter { c -> c.isDigit() }.take(2) }, Modifier.weight(1f),
                    label = { Text(str("key:totpDigits"), fontFamily = tokens.fontFamily) },
                    singleLine = true, textStyle = tf(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                OutlinedTextField(
                    period, { period = it.filter { c -> c.isDigit() }.take(3) }, Modifier.weight(1f),
                    label = { Text(str("key:totpPeriod"), fontFamily = tokens.fontFamily) },
                    singleLine = true, textStyle = tf(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
        }
        Spacer(Modifier.height(tokens.spaceS))
        OutlinedTextField(
            note, { note = it }, Modifier.fillMaxWidth(),
            label = { Text(str("key:notes"), fontFamily = tokens.fontFamily) },
            minLines = 2, textStyle = tf(),
        )
        Spacer(Modifier.height(tokens.spaceL))

        Button(
            onClick = {
                val dInt = digits.toIntOrNull()?.coerceIn(4, 10) ?: 6
                val pInt = period.toIntOrNull()?.coerceIn(1, 600) ?: 30
                val entry = (existing ?: TotpEntry()).copy(
                    issuer = issuer.trim(),
                    account = account.trim(),
                    secret = secret.replace(" ", "").uppercase(),
                    algorithm = algorithm,
                    digits = dInt,
                    period = pInt,
                    note = note.trim(),
                )
                if (existing == null) vm.add(entry) else vm.update(entry)
                onDone()
            },
            enabled = validSecret,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(str("key:save"), fontFamily = tokens.fontFamily)
        }
        Spacer(Modifier.height(tokens.spaceL))
    }

    error?.let { msg ->
        AlertDialog(
            onDismissRequest = { error = null },
            title = { Text(str("key:totpTitle"), fontFamily = tokens.fontFamily) },
            text = { Text(msg, fontFamily = tokens.fontFamily) },
            confirmButton = {
                TextButton(onClick = { error = null }) {
                    Text("OK", fontFamily = tokens.fontFamily)
                }
            },
        )
    }
}

/** 选文件读文本（导入用）。返回 (文件名, 内容)。 */
@Composable
fun rememberTextFilePicker(onPicked: (String, String) -> Unit, onError: (String) -> Unit): () -> Unit {
    val ctx = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "file"
            val text = ctx.contentResolver.openInputStream(uri)?.use {
                it.readBytes().toString(Charsets.UTF_8)
            } ?: ""
            onPicked(name, text)
        }.onFailure { onError(it.message ?: "read error") }
    }
    return remember(launcher) {
        { launcher.launch(arrayOf("application/json", "text/plain", "application/octet-stream", "*/*")) }
    }
}

/** 导出：写进应用外部目录 export/ 后拉起系统分享，用户自选保存位置。 */
internal fun exportAndShare(ctx: android.content.Context, name: String, text: String): String {
    val dir = java.io.File(ctx.getExternalFilesDir(null), "export")
    dir.mkdirs()
    val f = java.io.File(dir, name)
    f.writeText(text)
    val uri = androidx.core.content.FileProvider.getUriForFile(
        ctx, ctx.packageName + ".fileprovider", f,
    )
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    ctx.startActivity(Intent.createChooser(send, name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    return f.absolutePath
}
