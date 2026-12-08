package com.personalvault.vault.data

import android.content.Context
import com.personalvault.vault.data.model.PasswordEntry
import com.personalvault.vault.security.CryptoManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.concurrent.Executors

/**
 * Vault 数据仓库接口。
 *
 * UI/ViewModel 只依赖本接口，不关心底层是加密文件还是 Room——
 * 后续可无缝替换实现（需求文档：UI 与数据层彻底分离）。
 */
interface VaultRepository {
    val entries: StateFlow<List<PasswordEntry>>

    fun add(entry: PasswordEntry)
    fun update(entry: PasswordEntry)
    fun delete(id: String)
    fun toggleFavorite(id: String)
    fun get(id: String): PasswordEntry?
}

/**
 * 加密文件实现（阶段2）。
 *
 * 存储格式：整个列表 → kotlinx.serialization JSON → AES-256-GCM（Keystore 主密钥）
 * → Base64 密文 → filesDir/vault.enc。磁盘上没有任何明文凭据。
 *
 * 写入策略：先写临时文件再原子 rename，避免写入中断导致 Vault 损坏；
 * 每次变更保留上一份为 vault.enc.bak（简单的一代备份）。
 *
 * 已知限制（开发阶段）：
 * - 密钥仅受设备 Keystore 保护，尚无主密码/Argon2id 层（后续阶段引入）。
 * - 列表整体读写，条目极多时应迁移 Room（接口已预留）。
 */
class FileVaultRepository(
    context: Context,
    fileName: String,
    private val keyAlias: String,
) : VaultRepository {

    private val file = File(context.filesDir, fileName)
    private val backup = File(context.filesDir, "$fileName.bak")
    private val json = Json { ignoreUnknownKeys = true }
    private val io = Executors.newSingleThreadExecutor()

    private val _entries = MutableStateFlow<List<PasswordEntry>>(emptyList())
    override val entries: StateFlow<List<PasswordEntry>> = _entries.asStateFlow()

    /** 加载失败原因（如密钥被系统清除/数据损坏）。UI 可提示，不静默吞掉。 */
    var loadError: String? = null
        private set

    init {
        // 启动时解密加载（小文件，同步读取可接受；失败不崩溃，保留空库并报告）
        runCatching { loadFromDisk() }
            .onSuccess { _entries.value = it }
            .onFailure { loadError = it.message ?: "解密失败" }
    }

    private fun loadFromDisk(): List<PasswordEntry> {
        val target = if (file.exists()) file else backup
        if (!target.exists()) return emptyList()
        val plain = CryptoManager.decrypt(target.readText(), keyAlias)
        return json.decodeFromString<List<PasswordEntry>>(plain)
    }

    private fun persist(list: List<PasswordEntry>) {
        val cipher = CryptoManager.encrypt(json.encodeToString(list), keyAlias)
        io.execute {
            runCatching {
                val tmp = File(file.parentFile, "vault.enc.tmp")
                tmp.writeText(cipher)
                if (file.exists()) file.copyTo(backup, overwrite = true)
                tmp.renameTo(file)
            }
        }
    }

    private fun mutate(block: (MutableList<PasswordEntry>) -> Unit) {
        val list = _entries.value.toMutableList()
        block(list)
        _entries.value = list
        persist(list)
    }

    override fun add(entry: PasswordEntry) = mutate { it.add(0, entry) }

    override fun update(entry: PasswordEntry) = mutate { list ->
        val i = list.indexOfFirst { it.id == entry.id }
        if (i >= 0) list[i] = entry.copy(updatedAt = System.currentTimeMillis())
    }

    override fun delete(id: String) = mutate { it.removeAll { e -> e.id == id } }

    override fun toggleFavorite(id: String) = mutate { list ->
        val i = list.indexOfFirst { it.id == id }
        if (i >= 0) list[i] = list[i].copy(favorite = !list[i].favorite)
    }

    override fun get(id: String): PasswordEntry? = _entries.value.firstOrNull { it.id == id }
}