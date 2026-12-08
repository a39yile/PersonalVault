package io.github.a39yile.keysggg.ui.totp

import io.github.a39yile.keysggg.data.model.TotpEntry
import io.github.a39yile.keysggg.domain.Totp
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.net.URLDecoder

/**
 * 验证码导入/导出。全部在本地完成，密钥不出设备。
 *
 * 支持（导入）：
 * 1. 本应用导出的 JSON（{"type":"personalvault-totp","entries":[...]}）
 * 2. Aegis 明文导出 JSON（entries[*] 顶层 name/issuer + info.secret）
 * 3. 2FAS 导出 JSON（services[*]，名称在 name、服务商/账号在 otp.issuer / otp.account）
 * 4. andOTP / FreeOTP+ 导出 JSON（label + issuer + secret）
 * 5. Bitwarden 导出 JSON（items[*].login.totp 内嵌 otpauth 链接）
 * 6. Google Authenticator「转移账号」迁移二维码（otpauth-migration:// 的 protobuf）
 * 7. 任意包含 otpauth://totp/... 链接的文本（每行一个或混在 JSON 里）
 *
 * 名称规则：服务商(issuer)与账号(account)「有就导」——按
 * issuer/service/provider/site、account/name/label/username/title/email 等键名依次取；
 * label 形如 "GitHub:user@mail" 的会再拆一次。取不到才留空。
 */
object TotpImporter {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun parse(text: String): List<TotpEntry> {
        val t = text.trim()
        if (t.isEmpty()) return emptyList()
        val out = ArrayList<TotpEntry>()
        out += parseMigration(t)
        if (t.startsWith("{") || t.startsWith("[")) {
            runCatching { walk(json.parseToJsonElement(t), out) }
        }
        // 任何文本（含 JSON 字符串值）里的 otpauth 链接都扫一遍
        out += parseUris(t)
        return dedupe(out)
    }

    /** 同一密钥保留名称信息最全的一条，避免 walker 与 URI 扫描产生重复条目。 */
    private fun dedupe(list: List<TotpEntry>): List<TotpEntry> =
        list.groupBy { it.secret.replace(" ", "").uppercase() }
            .values
            .map { group ->
                group.maxByOrNull {
                    (if (it.issuer.isNotBlank()) 2 else 0) + (if (it.account.isNotBlank()) 1 else 0)
                }!!
            }

    // ---------------- otpauth:// 文本 ----------------

    private fun parseUris(text: String): List<TotpEntry> {
        val re = Regex("otpauth://[^\\s\"'<>]+", RegexOption.IGNORE_CASE)
        return re.findAll(text).mapNotNull { m ->
            val auth = Totp.parseUri(m.value) ?: return@mapNotNull null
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

    // ---------------- Google Authenticator 迁移二维码 ----------------

    /** otpauth-migration://offline?data=<base64 protobuf> */
    private fun parseMigration(text: String): List<TotpEntry> {
        val re = Regex("otpauth-migration://[^\\s\"'<>]+", RegexOption.IGNORE_CASE)
        return re.findAll(text)
            .flatMap { m -> runCatching { decodeMigration(m.value) }.getOrDefault(emptyList()) }
            .toList()
    }

    private fun decodeMigration(uri: String): List<TotpEntry> {
        val query = uri.substringAfter('?', "")
        val data = query.split('&')
            .firstOrNull { it.substringBefore('=') == "data" }
            ?.substringAfter('=', "")
            ?.let { URLDecoder.decode(it, "UTF-8") }
            ?: return emptyList()
        val bytes = android.util.Base64.decode(data, android.util.Base64.DEFAULT or android.util.Base64.URL_SAFE)
        val out = ArrayList<TotpEntry>()
        var i = 0
        while (i < bytes.size) {
            val (tag, n1) = readVarint(bytes, i) ?: break
            i = n1
            val field = tag ushr 3
            val wire = tag and 0x7
            if (field == 1 && wire == 2) {
                val (len, n2) = readVarint(bytes, i) ?: break
                i = n2
                val end = (i + len).coerceAtMost(bytes.size)
                decodeOtpParameter(bytes, i, end)?.let { out += it }
                i = end
            } else {
                i = skipField(bytes, i, wire) ?: break
            }
        }
        return out
    }

    /** OtpParameters{ 1:secret 2:name 3:issuer 4:algorithm 5:digits 6:type } */
    private fun decodeOtpParameter(b: ByteArray, from: Int, to: Int): TotpEntry? {
        var secret: String? = null
        var name = ""
        var issuer = ""
        var algoIdx = 0
        var digitsIdx = 0
        var typeIdx = 0
        var i = from
        while (i < to) {
            val (tag, n1) = readVarint(b, i) ?: break
            i = n1
            val field = tag ushr 3
            when (tag and 0x7) {
                2 -> { // length-delimited
                    val (len, n2) = readVarint(b, i) ?: break
                    i = n2
                    val end = (i + len).coerceAtMost(to)
                    val s = String(b, i, end - i, Charsets.UTF_8)
                    when (field) {
                        1 -> secret = s
                        2 -> name = s
                        3 -> issuer = s
                    }
                    i = end
                }
                0 -> { // varint
                    val (v, n2) = readVarint(b, i) ?: break
                    i = n2
                    when (field) {
                        4 -> algoIdx = v
                        5 -> digitsIdx = v
                        6 -> typeIdx = v
                    }
                }
                else -> { i = skipField(b, i, tag and 0x7) ?: break }
            }
        }
        val raw = secret?.replace(" ", "")?.uppercase() ?: return null
        if (!Totp.isValidSecret(raw)) return null
        if (typeIdx == 2) return null // HOTP 不支持
        // label 可能是 "Issuer:account"
        var acc = name
        var iss = issuer
        if (iss.isBlank() && acc.contains(':')) {
            iss = acc.substringBefore(':').trim()
            acc = acc.substringAfter(':').trim()
        }
        return TotpEntry(
            issuer = iss,
            account = acc,
            secret = raw,
            algorithm = when (algoIdx) { 1 -> "SHA1"; 2 -> "SHA256"; 3 -> "SHA512"; else -> "SHA1" },
            digits = when (digitsIdx) { 2 -> 8; else -> 6 },
            period = 30,
        )
    }

    private fun readVarint(b: ByteArray, from: Int): Pair<Int, Int>? {
        var result = 0
        var shift = 0
        var i = from
        while (i < b.size) {
            val byte = b[i].toInt() and 0xFF
            i++
            result = result or ((byte and 0x7F) shl shift)
            if (byte and 0x80 == 0) return result to i
            shift += 7
            if (shift > 31) return null
        }
        return null
    }

    private fun skipField(b: ByteArray, i: Int, wire: Int): Int? = when (wire) {
        0 -> readVarint(b, i)?.second
        1 -> i + 8
        2 -> {
            val (len, n) = readVarint(b, i) ?: return null
            n + len.toInt()
        }
        5 -> i + 4
        else -> null
    }

    // ---------------- JSON 递归扫描 ----------------

    private fun walk(el: JsonElement, out: MutableList<TotpEntry>) {
        when (el) {
            is JsonObject -> {
                entryFromObject(el)?.let { out += it }
                el.forEach { (k, v) ->
                    // info / otp 的字段已合并进父对象，不再单独成条
                    if (k != "info" && k != "otp") walk(v, out)
                }
            }
            is JsonArray -> el.forEach { walk(it, out) }
            else -> Unit
        }
    }

    private fun entryFromObject(obj: JsonObject): TotpEntry? {
        val m = LinkedHashMap<String, String>()
        fun putAll(o: JsonObject) {
            o.forEach { (k, v) ->
                val s = (v as? JsonPrimitive)?.contentOrNull
                if (s != null) m[k.lowercase()] = s
            }
        }
        putAll(obj)
        (obj["info"] as? JsonObject)?.let { putAll(it) }
        (obj["otp"] as? JsonObject)?.let { putAll(it) }

        val secret = (m["secret"] ?: m["otp_secret"] ?: m["key"])
            ?.replace(" ", "")?.uppercase() ?: return null
        if (!Totp.isValidSecret(secret)) return null
        val type = m["type"]?.lowercase()
        if (type != null && type != "totp" && type != "otp") return null

        var issuer = pick(m, "issuer", "service_name", "provider", "site", "server")
        var account = pick(
            m, "account", "account_name", "name", "label", "username", "title", "email", "user", "login",
        )
        if (issuer.isBlank()) {
            issuer = (obj["service"] as? JsonObject)?.get("name")
                ?.let { (it as? JsonPrimitive)?.contentOrNull }.orEmpty()
        }
        if (issuer.isBlank() && account.contains(':')) {
            issuer = account.substringBefore(':').trim()
            account = account.substringAfter(':').trim()
        }
        return TotpEntry(
            issuer = issuer,
            account = account,
            secret = secret,
            algorithm = (pick(m, "algo", "algorithm") ?: "SHA1").replace("-", "").uppercase(),
            digits = m["digits"]?.toIntOrNull()?.takeIf { it in 4..10 } ?: 6,
            period = m["period"]?.toIntOrNull()?.takeIf { it in 1..600 } ?: 30,
        )
    }

    private fun pick(m: Map<String, String>, vararg keys: String): String {
        keys.forEach { k -> m[k]?.takeIf { it.isNotBlank() }?.let { return it } }
        return ""
    }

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
