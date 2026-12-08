package com.personalvault.vault.data.model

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
        const val DEFAULT_CATEGORY = "未分类"
        /** 内置分类（用户输入新分类也会自动出现在筛选里）。 */
        val BUILTIN_CATEGORIES = listOf(DEFAULT_CATEGORY, "社交", "购物", "金融", "工作", "娱乐")
    }
}

/** 自定义字段（如安全问题、PIN 等）。值同样只存在于加密 Vault 内。 */
@Serializable
data class CustomField(
    val label: String,
    val value: String,
    val sensitive: Boolean = false,  // sensitive=true 的字段在详情页默认隐藏
)