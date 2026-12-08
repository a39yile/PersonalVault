package io.github.a39yile.keysggg.data.model

import io.github.a39yile.keysggg.i18n.LocaleManager
import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * 一条密码凭据（明文模型，仅在内存中出现）。
 *
 * 落盘时整个列表会被序列化为 JSON 并经 AES-256-GCM 加密（见 VaultRepository），
 * 磁盘上不存在任何明文凭据。
 */
@Serializable
data class PasswordEntry(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",          // 网站或应用名称
    val username: String = "",
    val password: String = "",
    val url: String = "",
    val notes: String = "",
    val category: String = DEFAULT_CATEGORY,
    val favorite: Boolean = false,
    val customFields: List<CustomField> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    companion object {
        /**
         * 分类存的是稳定 ID 而不是文案，这样切换语言时已保存的数据不会失效，
         * 显示名由 i18n 解析（见 [displayName]）。用户自建分类按原样显示。
         */
        const val DEFAULT_CATEGORY = "uncategorized"
        const val LEGACY_DEFAULT_CATEGORY = "未分类"

        /** 内置分类 ID（用户输入新分类也会自动出现在筛选里）。 */
        val BUILTIN_CATEGORIES =
            listOf(DEFAULT_CATEGORY, "social", "shopping", "finance", "work", "entertainment")
    }

    /** 分类的显示名：内置走语言包，自定义原样返回。 */
    fun categoryLabel(): String = categoryDisplayName(category)

    /** 历史数据里可能存的是中文默认分类，归一到稳定 ID 以免筛选出现重复项。 */
    val normalizedCategory: String
        get() = if (category == LEGACY_DEFAULT_CATEGORY || category.isBlank()) DEFAULT_CATEGORY else category
}

/**
 * 分类 ID → 显示文案。内置 ID 查 `key:cat.<id>`，查不到就原样返回，
 * 保证用户自建分类（如「学校」）不被破坏。
 */
fun categoryDisplayName(id: String): String = when (id) {
    "", PasswordEntry.LEGACY_DEFAULT_CATEGORY -> LocaleManager.t("key:cat.uncategorized")
    // 内置 ID 走语言包；早期版本直接写入的中文分类值在上面兼容
    in PasswordEntry.BUILTIN_CATEGORIES -> LocaleManager.t("key:cat.$id")
    else -> id
}

/** 自定义字段（如安全问题、PIN 等）。值同样只存在于加密 Vault 内。 */
@Serializable
data class CustomField(
    val label: String,
    val value: String,
    val sensitive: Boolean = false,  // sensitive=true 的字段在详情页默认隐藏
)