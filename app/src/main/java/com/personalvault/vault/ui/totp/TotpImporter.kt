package com.personalvault.vault.ui.totp

import com.personalvault.vault.data.model.TotpEntry
import com.personalvault.vault.domain.Totp
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * 验证码导入/导出。全部在本地完成，密钥不出设备。
 *
 * 支持：
 * 1. 本应用导出的 JSON（{"type":"personalvault-totp","entries":[...]}）
 * 2. Aegis 明文导出 JSON（type=object 或 array，字段 info.secret / issuer / account / algo / digits / period）
 * 3. 任意包含 otpauth://totp/... 链接的文本（Google Authenticator「导出账号」生成的二维码集合文本）
 * 4. 本应用的 otpauth 链接清单（每行一个）
 */
object TotpImporter {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun parse(text: String): List<TotpEntry> {
        val t = text.trim()
        if (t.isEmpty()) return emptyList()
        val out = ArrayList<TotpEntry>()
        if (t.startsWith("{") || t.startsWith("[")) {
            runCatching { parseJson(t, out) }
            if (out.isEmpty()) {
                // JSON 里可能嵌套了 otpauth 文本（少见的导出格式），兜底扫一遍
                out += parseUris(t)
            }
        } else {
            out += parseUris(t)
        }
        return out.distinctBy { it.issuer.lowercase() + "|" + it.account.lowercase() + "|" + it.secret }
    }

    private fun parseUris(text: String): List<TotpEntry> {
        val re = Regex("otpauth://[^\\s\"'<>]+", RegexOption.IGNORE_CASE)
        return re.findAll(text).mapNotNull { m ->
            val raw = m.value
            val auth = Totp.parseUri(raw) ?: return@mapNotNull null
            if (auth.type != "totp") return@mapNotNull null
            TotpEntry(
                issuer = auth.issuer,
                account = auth.account,
                secret = auth.secret.replace(" ", "").uppercase(),
                algorithm = auth.algorithm.name,
                digits = auth.digits,
                period = auth.period,
            )
        }.toList()
    }

    private fun parseJson(text: String, out: MutableList<TotpEntry>) {
        val root = json.parseToJsonElement(text)
        when (root) {
            is JsonArray -> root.forEach { el -> parseEntryObject(el, out) }
            is JsonObject -> {
                // 本应用格式
                val entries = root["entries"] as? JsonArray
                if (entries != null) {
                    entries.forEach { el -> parseEntryObject(el, out) }
                    return
                }
                // Aegis：db.entries[*].info
                val db = root["db"] as? JsonObject ?: root
                val aegisEntries = db["entries"] as? JsonArray
                if (aegisEntries != null) {
                    aegisEntries.forEach { el ->
                        val obj = el as? JsonObject ?: return@forEach
                        val info = obj["info"] as? JsonObject ?: obj
                        // Aegis 用 type 字段，TOTP 是 "totp"
                        val type = info["type"]?.jsonPrimitive?.contentOrNull
                        if (type != null && type != "totp") return@forEach
                        val secret = info["secret"]?.let { str(it) } ?: return@forEach
                        val digits = info["digits"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 6
                        out += TotpEntry(
                            issuer = info["issuer"]?.let { str(it) }.orEmpty(),
                            account = (info["account"] ?: info["name"])?.let { str(it) }.orEmpty(),
                            secret = secret.uppercase(),
                            algorithm = info["algo"]?.let { str(it) }?.replace("-", "") ?: "SHA1",
                            digits = digits,
                            period = info["period"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 30,
                        )
                    }
                    return
                }
                // 单条目本应用格式
                parseEntryObject(root, out)
            }
            else -> Unit
        }
    }

    private fun parseEntryObject(el: kotlinx.serialization.json.JsonElement, out: MutableList<TotpEntry>) {
        val obj = el as? JsonObject ?: run {
            // 数组里也可能直接是 otpauth 字符串
            val s = (el as? JsonPrimitive)?.contentOrNull
            if (s != null) out += parseUris(s)
            return
        }
        val keys = obj.keys
        // 本应用导出的条目字段
        if ("secret" in keys) {
            val secret = str(obj["secret"]!!).uppercase()
            if (secret.isBlank()) return
            out += TotpEntry(
                issuer = obj["issuer"]?.let { str(it) }.orEmpty(),
                account = obj["account"]?.let { str(it) }.orEmpty(),
                secret = secret,
                algorithm = (obj["algorithm"]?.let { str(it) } ?: "SHA1").replace("-", ""),
                digits = obj["digits"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 6,
                period = obj["period"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 30,
            )
            return
        }
        // Aegis 单条结构 {type, uuid, name, issuer, info:{secret,...}}
        val info = obj["info"] as? JsonObject ?: return
        val secret = info["secret"]?.let { str(it) } ?: return
        val type = obj["type"]?.jsonPrimitive?.contentOrNull ?: info["type"]?.jsonPrimitive?.contentOrNull
        if (type != null && type != "totp") return
        out += TotpEntry(
            issuer = obj["issuer"]?.let { str(it) } ?: info["issuer"]?.let { str(it) }.orEmpty(),
            account = obj["name"]?.let { str(it) } ?: info["account"]?.let { str(it) }.orEmpty(),
            secret = secret.uppercase(),
            algorithm = (info["algo"]?.let { str(it) } ?: "SHA1").replace("-", ""),
            digits = info["digits"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 6,
            period = info["period"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 30,
        )
    }

    private fun str(el: kotlinx.serialization.json.JsonElement): String =
        if (el is JsonPrimitive) el.contentOrNull.orEmpty() else el.toString()

    // ---------------- 导出 ----------------

    fun exportJson(entries: List<TotpEntry>): String {
        val arr = JsonArray(entries.map { e ->
            JsonObject(
                linkedMapOf(
                    "issuer" to JsonPrimitive(e.issuer),
                    "account" to JsonPrimitive(e.account),
                    "secret" to JsonPrimitive(e.secret),
                    "algorithm" to JsonPrimitive(e.algorithm),
                    "digits" to JsonPrimitive(e.digits),
                    "period" to JsonPrimitive(e.period),
                    "note" to JsonPrimitive(e.note),
                )
            )
        })
        val root = JsonObject(
            linkedMapOf(
                "type" to JsonPrimitive("personalvault-totp"),
                "version" to JsonPrimitive(1),
                "exportedAt" to JsonPrimitive(System.currentTimeMillis()),
                "warning" to JsonPrimitive("Plaintext secrets. Keep this file private."),
                "entries" to arr,
            )
        )
        return Json { prettyPrint = true }.encodeToString(JsonObject.serializer(), root)
    }

    fun exportUriText(entries: List<TotpEntry>): String = entries.joinToString("\n") { e ->
        Totp.buildUri(e.issuer, e.account, e.secret, e.algo, e.digits, e.period)
    }
}
