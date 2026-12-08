package io.github.a39yile.keysggg.data

import android.content.Context
import io.github.a39yile.keysggg.i18n.LocaleManager
import io.github.a39yile.keysggg.security.CryptoManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** 一个档案（独立密码库）的元数据。名称等非凭据信息，明文存索引。 */
@Serializable
data class VaultMeta(
    val id: String,
    val name: String,
    val fileName: String,
    val keyAlias: String,
    val createdAt: Long = System.currentTimeMillis(),
) {
    /**
     * 显示名：空名或历史写入的默认名常量都解析为当前语言的「默认档案」，
     * 这样切换语言时内置档案名跟着变，用户自起的名字原样保留。
     */
    fun displayName(): String =
        if (name.isBlank() || name in LEGACY_DEFAULT_NAMES) LocaleManager.t("key:defaultVault") else name

    companion object {
        /** 历史版本把默认档案名写死成中文，遇到这些值改为跟随当前语言显示。 */
        private val LEGACY_DEFAULT_NAMES = setOf("默认档案", "Default vault")
        const val AUTO_NAME = ""
    }
}

/**
 * 多档案管理器。
 *
 * 每个档案 = 独立加密文件（vault_<id>.enc）+ 独立 Keystore AES 密钥，
 * 档案之间数据与密钥完全隔离；删除档案会同时销毁其密钥（不可恢复）。
 *
 * 兼容迁移：阶段2初版的单库 vault.enc（密钥 personalvault_master_key）
 * 自动成为「默认档案」。
 */
object VaultManager {

    private lateinit var filesDir: File
    private val json = Json { ignoreUnknownKeys = true }
    private val indexFile get() = File(filesDir, "vaults.json")
    private val repos = ConcurrentHashMap<String, FileVaultRepository>()
    private lateinit var appContext: Context

    private val _vaults = MutableStateFlow<List<VaultMeta>>(emptyList())
    val vaults: StateFlow<List<VaultMeta>> = _vaults.asStateFlow()

    private val _activeId = MutableStateFlow(DEFAULT_ID)
    val activeId: StateFlow<String> = _activeId.asStateFlow()

    private val _activeRepo = MutableStateFlow<VaultRepository?>(null)
    val activeRepo: StateFlow<VaultRepository?> = _activeRepo.asStateFlow()

    const val DEFAULT_ID = "default"

    fun init(context: Context) {
        appContext = context.applicationContext
        filesDir = appContext.filesDir
        val list = loadIndexOrMigrate()
        _vaults.value = list
        val active = list.firstOrNull()?.id ?: DEFAULT_ID
        _activeId.value = active
        _activeRepo.value = repoFor(active)
    }

    private fun loadIndexOrMigrate(): List<VaultMeta> {
        if (indexFile.exists()) {
            return runCatching { json.decodeFromString<List<VaultMeta>>(indexFile.readText()) }
                .getOrDefault(emptyList())
                .ifEmpty { listOf(defaultMeta()) }
        }
        // 迁移：老单库 → 默认档案（沿用原文件与原密钥别名，数据无缝保留）
        val list = listOf(defaultMeta())
        saveIndex(list)
        return list
    }

    private fun defaultMeta() = VaultMeta(
        id = DEFAULT_ID,
        name = VaultMeta.AUTO_NAME,
        fileName = "vault.enc",
        keyAlias = CryptoManager.DEFAULT_ALIAS,
    )

    private fun saveIndex(list: List<VaultMeta>) {
        val tmp = File(filesDir, "vaults.json.tmp")
        tmp.writeText(json.encodeToString(list))
        tmp.renameTo(indexFile)
    }

    private fun repoFor(id: String): FileVaultRepository {
        val meta = _vaults.value.firstOrNull { it.id == id } ?: defaultMeta()
        return repos.getOrPut(id) { FileVaultRepository(appContext, meta.fileName, meta.keyAlias) }
    }

    fun repo(): VaultRepository = requireNotNull(_activeRepo.value) { "VaultManager not initialized" }

    fun activeMeta(): VaultMeta? = _vaults.value.firstOrNull { it.id == _activeId.value }

    fun switch(id: String) {
        if (_vaults.value.none { it.id == id }) return
        _activeId.value = id
        _activeRepo.value = repoFor(id)
    }

    /** 新建档案并立即切换过去。 */
    fun create(name: String): VaultMeta {
        val id = UUID.randomUUID().toString().take(8)
        val meta = VaultMeta(
            id = id,
            name = name.trim(),
            fileName = "vault_$id.enc",
            keyAlias = "pv_vault_$id",
        )
        val list = _vaults.value + meta
        _vaults.value = list
        saveIndex(list)
        switch(id)
        return meta
    }

    fun rename(id: String, name: String) {
        val list = _vaults.value.map {
            if (it.id == id) it.copy(name = name.trim().ifBlank { it.name }) else it
        }
        _vaults.value = list
        saveIndex(list)
    }

    /** 删除档案：文件 + 备份 + Keystore 密钥一并销毁。至少保留一个档案。 */
    fun delete(id: String): Boolean {
        val list = _vaults.value
        if (list.size <= 1) return false
        val meta = list.firstOrNull { it.id == id } ?: return false
        File(filesDir, meta.fileName).delete()
        File(filesDir, "${meta.fileName}.bak").delete()
        CryptoManager.deleteKey(meta.keyAlias)
        repos.remove(id)
        val rest = list.filter { it.id != id }
        _vaults.value = rest
        saveIndex(rest)
        if (_activeId.value == id) switch(rest.first().id)
        return true
    }
}