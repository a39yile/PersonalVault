package io.github.a39yile.keysggg.domain

import java.net.URLDecoder
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * TOTP / otpauth 协议核心（纯 Kotlin，无 Android 依赖）。
 *
 * - 生成：RFC 6238（HOTP RFC 4226 截断算法），支持 HmacSHA1 / SHA256 / SHA512，
 *   默认 30 秒步长、6 位，也支持 8 位与自定义步长。
 * - 解析：otpauth://totp/... URI（Google Authenticator 导出格式，Aegis 等导出的二维码同格式）。
 *
 * 密钥只在内存中出现，落盘由 VaultRepository 统一走 AES-256-GCM 加密。
 */
object Totp {

    /** 支持的摘要算法（RFC 6238 只定义这三种）。 */
    enum class Algorithm(val mac: String) {
        SHA1("HmacSHA1"), SHA256("HmacSHA256"), SHA512("HmacSHA512");

        companion object {
            fun from(value: String?): Algorithm = when (value?.uppercase()) {
                "SHA256" -> SHA256
                "SHA512" -> SHA512
                else -> SHA1
            }
        }
    }

    /**
     * 计算指定时间戳的验证码。
     * @param secret Base32 原始密钥（不含空格/连字符）
     * @param timestamp 毫秒时间戳
     * @param period 步长（秒）
     * @param digits 位数（通常 6 或 8）
     */
    fun generate(
        secret: String,
        timestamp: Long = System.currentTimeMillis(),
        period: Int = 30,
        digits: Int = 6,
        algorithm: Algorithm = Algorithm.SHA1,
    ): String {
        val key = decodeBase32(secret)
        require(key.isNotEmpty()) { "密钥为空" }
        val counter = timestamp / 1000L / period

        val data = ByteArray(8)
        var c = counter
        for (i in 7 downTo 0) {
            data[i] = (c and 0xFF).toByte()
            c = c ushr 8
        }
        val mac = Mac.getInstance(algorithm.mac)
        mac.init(SecretKeySpec(key, algorithm.mac))
        val hash = mac.doFinal(data)

        val offset = hash[hash.size - 1].toInt() and 0x0F
        val binary = ((hash[offset].toInt() and 0x7F) shl 24) or
            ((hash[offset + 1].toInt() and 0xFF) shl 16) or
            ((hash[offset + 2].toInt() and 0xFF) shl 8) or
            (hash[offset + 3].toInt() and 0xFF)
        val code = binary.toLong() % pow10(digits)
        return code.toString().padStart(digits, '0')
    }

    /** 当前周期剩余毫秒数（0..period*1000），用于倒计时环。 */
    fun remainingMillis(timestamp: Long = System.currentTimeMillis(), period: Int = 30): Long {
        val p = period * 1000L
        return p - (timestamp % p)
    }

    /** 当前周期进度 0f..1f（1f = 刚开始，0f = 即将过期）。 */
    fun progress(timestamp: Long = System.currentTimeMillis(), period: Int = 30): Float {
        return remainingMillis(timestamp, period) / (period * 1000f)
    }

    private fun pow10(n: Int): Long {
        var v = 1L
        repeat(n) { v *= 10 }
        return v
    }

    // ---------------- Base32 (RFC 4648, 无填充) ----------------

    private const val B32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"

    /** 解码 Base32；自动忽略空格、连字符、等号与大小写差异。 */
    fun decodeBase32(input: String): ByteArray {
        val s = input.uppercase().filter { B32.indexOf(it) >= 0 }
        if (s.isEmpty()) return ByteArray(0)
        var buffer = 0L
        var bits = 0
        val out = java.io.ByteArrayOutputStream(s.length * 5 / 8 + 1)
        for (ch in s) {
            val v = B32.indexOf(ch)
            if (v < 0) continue
            buffer = (buffer shl 5) or v.toLong()
            bits += 5
            if (bits >= 8) {
                bits -= 8
                out.write(((buffer ushr bits) and 0xFF).toInt())
            }
        }
        return out.toByteArray()
    }

    /** 编码为 Base32（手动录入补全 / 迁移导出时使用）。 */
    fun encodeBase32(data: ByteArray): String {
        val sb = StringBuilder()
        var buffer = 0L
        var bits = 0
        for (b in data) {
            buffer = (buffer shl 8) or (b.toInt() and 0xFF).toLong()
            bits += 8
            while (bits >= 5) {
                bits -= 5
                sb.append(B32[((buffer ushr bits) and 0x1F).toInt()])
            }
        }
        if (bits > 0) sb.append(B32[((buffer shl (5 - bits)) and 0x1F).toInt()])
        return sb.toString()
    }

    /** 生成新的随机密钥（默认 20 字节 = 160 bit，兼容性最好）。 */
    fun randomSecret(bytes: Int = 20): String {
        val buf = ByteArray(bytes)
        SecureRandom().nextBytes(buf)
        return encodeBase32(buf)
    }

    /** 校验一个字符串是不是合法 Base32 密钥（至少 16 个字符）。 */
    fun isValidSecret(secret: String): Boolean =
        decodeBase32(secret).isNotEmpty() && secret.uppercase().filter { B32.indexOf(it) >= 0 }.length >= 16

    // ---------------- otpauth:// 解析 ----------------

    data class OtpAuth(
        val issuer: String = "",
        val account: String = "",
        val secret: String,
        val algorithm: Algorithm = Algorithm.SHA1,
        val digits: Int = 6,
        val period: Int = 30,
        /** 原样保留的 URI 类型（totp / hotp），仅用于提示不支持的 hotp。 */
        val type: String = "totp",
    )

    /**
     * 解析 otpauth:// 链接。格式：
     * otpauth://totp/Issuer:account?secret=XXX&issuer=Issuer&algorithm=SHA1&digits=6&period=30
     * 解析失败返回 null（不抛异常，UI 直接提示"无法识别"）。
     */
    fun parseUri(uri: String): OtpAuth? = runCatching {
        val text = uri.trim()
        if (!text.startsWith("otpauth://", ignoreCase = true)) return null
        val rest = text.substring("otpauth://".length)
        val type = rest.substringBefore('/', "totp").lowercase()
        val pathAndQuery = rest.substringAfter('/', "")
        val rawPath = pathAndQuery.substringBefore('?')
        val query = pathAndQuery.substringAfter('?', "")

        val params = query.split('&').mapNotNull { part ->
            if (part.isBlank()) return@mapNotNull null
            val k = part.substringBefore('=')
            val v = part.substringAfter('=', "")
            URLDecoder.decode(k, "UTF-8").lowercase() to URLDecoder.decode(v.replace("+", "%2B"), "UTF-8")
        }.toMap()

        val secret = params["secret"] ?: return null
        val label = URLDecoder.decode(rawPath, "UTF-8").trim('/')
        val labelIssuer = if (label.contains(':')) label.substringBefore(':').trim() else ""
        val account = if (label.contains(':')) label.substringAfter(':').trim() else label
        if (secret.isBlank()) return null

        OtpAuth(
            issuer = params["issuer"]?.takeIf { it.isNotBlank() } ?: labelIssuer,
            account = account,
            secret = secret,
            algorithm = Algorithm.from(params["algorithm"]),
            digits = params["digits"]?.toIntOrNull()?.takeIf { it in 4..10 } ?: 6,
            period = params["period"]?.toIntOrNull()?.takeIf { it in 1..600 } ?: 30,
            type = type,
        )
    }.getOrNull()

    /** 反向生成 otpauth:// URI（迁移导出用）。 */
    fun buildUri(
        issuer: String,
        account: String,
        secret: String,
        algorithm: Algorithm = Algorithm.SHA1,
        digits: Int = 6,
        period: Int = 30,
    ): String {
        val label = if (issuer.isBlank()) account else "$issuer:$account"
        val enc = { s: String -> java.net.URLEncoder.encode(s, "UTF-8") }
        return buildString {
            append("otpauth://totp/").append(enc(label))
            append("?secret=").append(secret)
            if (issuer.isNotBlank()) append("&issuer=").append(enc(issuer))
            append("&algorithm=").append(algorithm.name)
            append("&digits=").append(digits)
            append("&period=").append(period)
        }
    }
}
