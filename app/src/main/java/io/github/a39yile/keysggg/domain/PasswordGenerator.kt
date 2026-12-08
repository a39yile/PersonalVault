package io.github.a39yile.keysggg.domain

import java.security.SecureRandom

/**
 * 密码生成器与强度评估。
 * 使用 SecureRandom（加密安全随机源），绝不使用 kotlin.random 默认实现。
 */
object PasswordGenerator {

    private const val LOWER = "abcdefghijklmnopqrstuvwxyz"
    private const val UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    private const val DIGITS = "0123456789"
    private const val SYMBOLS = "!@#$%^&*()-_=+[]{};:,.<>?"

    private val random = SecureRandom()

    /**
     * 生成密码。保证每个勾选的字符集至少出现一次（长度足够时）。
     */
    fun generate(
        length: Int = 16,
        lower: Boolean = true,
        upper: Boolean = true,
        digits: Boolean = true,
        symbols: Boolean = true,
    ): String {
        val pools = buildList {
            if (lower) add(LOWER)
            if (upper) add(UPPER)
            if (digits) add(DIGITS)
            if (symbols) add(SYMBOLS)
        }.ifEmpty { listOf(LOWER) }

        val all = pools.joinToString("")
        val chars = mutableListOf<Char>()
        // 每个池先保底一个
        pools.forEach { pool -> chars += pool[random.nextInt(pool.length)] }
        // 其余随机填充
        while (chars.size < length) chars += all[random.nextInt(all.length)]
        // 洗牌（Fisher-Yates，SecureRandom）
        for (i in chars.indices.reversed()) {
            val j = random.nextInt(i + 1)
            val t = chars[i]; chars[i] = chars[j]; chars[j] = t
        }
        return chars.take(length).joinToString("")
    }

    /** 强度等级 0..4（很弱/弱/中/强/很强）。 */
    fun strength(pw: String): Int {
        if (pw.isEmpty()) return 0
        var score = 0
        if (pw.length >= 8) score++
        if (pw.length >= 12) score++
        if (pw.length >= 16) score++
        val kinds = listOf(
            pw.any { it.isLowerCase() },
            pw.any { it.isUpperCase() },
            pw.any { it.isDigit() },
            pw.any { !it.isLetterOrDigit() },
        ).count { it }
        if (kinds >= 3) score++
        if (kinds >= 4 && pw.length >= 12) score++
        return score.coerceIn(0, 4)
    }

    /** 强度等级 0..4 的显示文案（走语言包，key:strength0..4）。 */
    fun strengthLabel(score: Int): String =
        io.github.a39yile.keysggg.i18n.LocaleManager.t("key:strength${score.coerceIn(0, 4)}")
}