package io.github.a39yile.keysggg.data.model

import io.github.a39yile.keysggg.domain.Totp
import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * 一条 TOTP / 2FA 凭据。
 *
 * [secret] 是 Base32 原始密钥，只存在于内存；落盘时整个列表由
 * VaultRepository 统一 AES-256-GCM 加密，磁盘上没有明文密钥。
 */
@Serializable
data class TotpEntry(
    val id: String = UUID.randomUUID().toString(),
    val issuer: String = "",             // 服务名（Google、GitHub…）
    val account: String = "",            // 账号/邮箱
    val secret: String = "",             // Base32
    val algorithm: String = "SHA1",      // SHA1 / SHA256 / SHA512
    val digits: Int = 6,
    val period: Int = 30,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val algo: Totp.Algorithm get() = Totp.Algorithm.from(algorithm)

    /** 当前验证码。 */
    fun code(now: Long = System.currentTimeMillis()): String =
        Totp.generate(secret, now, period, digits, algo)

    /** 展示用标题：服务名 · 账号。 */
    fun displayTitle(): String = when {
        issuer.isNotBlank() && account.isNotBlank() -> "$issuer · $account"
        issuer.isNotBlank() -> issuer
        account.isNotBlank() -> account
        else -> io.github.a39yile.keysggg.i18n.LocaleManager.t("key:unnamed")
    }
}
