package io.github.a39yile.keysggg.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * 加密管理器：负责生成/读取 Android Keystore 中的 AES-256-GCM 密钥，
 * 并提供加解密能力。
 *
 * 安全模型（阶段2 · 多档案）：
 * - 每个档案（密码库）拥有独立的 Keystore 密钥（alias 区分），互相隔离；
 *   默认档案沿用初版别名，保证老数据无缝可解。
 * - 密钥保存在 Android Keystore（硬件/系统隔离），绝不以明文导出。
 * - 每次加密生成 96-bit 随机 IV（GCM 标准推荐），与密文一起 Base64 存储。
 * - GCM 自带认证标签（128-bit），密文被篡改会在解密时抛 AEADBadTagException。
 * - 任何敏感字段（密码、TOTP 密钥等）都通过本类加密后再落盘。
 *
 * 注意：这只是设备侧密钥保护的第一环。完整的主密码 + Argon2id 派生密钥
 * 体系（用于云端同步的密钥、多设备恢复）在后续阶段引入。
 */
object CryptoManager {

    private const val KEYSTORE = "AndroidKeyStore"
    /** 默认档案的 Keystore 密钥别名（v0.3.0 起随包名重命名改为 Istaroth）。 */
    const val DEFAULT_ALIAS = "Istaroth_master_key"
    private const val ALGORITHM = KeyProperties.KEY_ALGORITHM_AES
    private const val BLOCK_MODE = KeyProperties.BLOCK_MODE_GCM
    private const val PADDING = KeyProperties.ENCRYPTION_PADDING_NONE
    private const val TAG_BITS = 128  // GCM 认证标签长度

    /** 获取或创建指定别名的 AES-256 密钥（不可导出）。 */
    private fun getOrCreateKey(alias: String): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (ks.getKey(alias, null) as? SecretKey)?.let { return it }

        val kg = KeyGenerator.getInstance(ALGORITHM, KEYSTORE)
        kg.init(
            KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(BLOCK_MODE)
                .setEncryptionPaddings(PADDING)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true) // 强制随机 IV
                .build()
        )
        return kg.generateKey()
    }

    /** 删除某个档案的密钥（删除档案时调用，数据将不可恢复）。 */
    fun deleteKey(alias: String) {
        val ks = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        if (ks.containsAlias(alias)) ks.deleteEntry(alias)
    }

    /** 加密明文，返回 "Base64(ciphertext):Base64(iv)" 的字符串（易于存储）。 */
    fun encrypt(plaintext: String, alias: String = DEFAULT_ALIAS): String {
        val key = getOrCreateKey(alias)
        val cipher = Cipher.getInstance("$ALGORITHM/$BLOCK_MODE/$PADDING")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val dataB64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
        return "$dataB64:$ivB64"
    }

    /**
     * 解密 [encrypted]（形如 "ciphertextB64:ivB64"）。
     * 密文被篡改、或不是本密钥加密时会抛异常（AEADBadTagException / IllegalArgumentException）。
     */
    fun decrypt(encrypted: String, alias: String = DEFAULT_ALIAS): String {
        val parts = encrypted.split(":")
        require(parts.size == 2) { "格式非法：密文和 IV 不完整" }
        val dataB64 = parts[0]
        val ivB64 = parts[1]
        val key = getOrCreateKey(alias)
        val cipher = Cipher.getInstance("$ALGORITHM/$BLOCK_MODE/$PADDING")
        cipher.init(
            Cipher.DECRYPT_MODE,
            key,
            GCMParameterSpec(TAG_BITS, Base64.decode(ivB64, Base64.NO_WRAP))
        )
        val plain = cipher.doFinal(Base64.decode(dataB64, Base64.NO_WRAP))
        return String(plain, Charsets.UTF_8)
    }
}