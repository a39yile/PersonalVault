package io.github.a39yile.keysggg.data

import android.content.Context
import io.github.a39yile.keysggg.data.model.PasswordEntry
import io.github.a39yile.keysggg.data.model.TotpEntry
import io.github.a39yile.keysggg.security.CryptoManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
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

    /** 批量删除（多选删除用）；一次 mutate 只落盘一次。 */
    fun deleteMany(ids: Set<String>)
    fun toggleFavorite(id: String)
    fun get(id: String): PasswordEntry?

    /* ---------- 阶段3：TOTP 验证码（与密码同库、同一密钥加密） ---------- */
    val totpEntries: StateFlow<List<TotpEntry>>
    fun addTotp(entry: TotpEntry)
    fun updateTotp(entry: TotpEntry)
    fun deleteTotp(id: String)

    /** 批量删除验证码（多选删除用）；一次 mutate 只落盘一次。 */
    fun deleteManyTotp(ids: Set<String>)
    fun getTotp(id: String): TotpEntry?
}

/**
 * 加密文件实现（阶段2）。
 *
 * 存储格式：整个列表 → kotlinx.serialization JsonElement（{"passwords":[...],"totp":[...]}）
 * → AES-256-GCM（Keystore 主密钥）→ Base64 密文 → filesDir/vault.enc。磁盘上没有任何明文凭据。
 * 兼容：旧版本文件是「密码裸数组」，读取时自动识别并升级为新对象格式。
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

    private val _totp = MutableStateFlow<List<TotpEntry>>(emptyList())
    override val totpEntries: StateFlow<List<TotpEntry>> = _totp.asStateFlow()

    /** 加载失败原因（如密钥被系统清除/数据损坏）。UI 可提示，不静默吞掉。 */
    var loadError: String? = null
        private set

    init {
        // 启动时解密加载（小文件，同步读取可接受；失败不崩溃，保留空库并报告）
        runCatching { loadFromDisk() }
            .onSuccess { (pw, otp) ->
                _entries.value = pw
                _totp.value = otp
            }
            .onFailure { loadError = it.message ?: "解密失败" }
    }

    /** 读取磁盘并解出「密码 + 验证码」两个列表（兼容旧数组格式）。 */
    private fun loadFromDisk(): Pair<List<PasswordEntry>, List<TotpEntry>> {
        val target = if (file.exists()) file else backup
        if (!target.exists()) return emptyList<PasswordEntry>() to emptyList()
        val plain = CryptoManager.decrypt(target.readText(), keyAlias)
        val root = runCatching { json.parseToJsonElement(plain) }.getOrNull()
            ?: return emptyList<PasswordEntry>() to emptyList()
        if (root is kotlinx.serialization.json.JsonArray) {
            // 阶段2 旧格式：裸密码数组
            return json.decodeFromJsonElement(
                kotlinx.serialization.builtins.ListSerializer(PasswordEntry.serializer()), root,
            ) to emptyList()
        }
        val obj = root as kotlinx.serialization.json.JsonObject
        val pw = obj["passwords"]?.let {
            json.decodeFromJsonElement(
                kotlinx.serialization.builtins.ListSerializer(PasswordEntry.serializer()), it,
            )
        } ?: emptyList()
        val otp = obj["totp"]?.let {
            json.decodeFromJsonElement(
                kotlinx.serialization.builtins.ListSerializer(TotpEntry.serializer()), it,
            )
        } ?: emptyList()
        return pw to otp
    }

    private fun persist(list: List<PasswordEntry>, otp: List<TotpEntry>) {
        val payload = JsonObject(
            mapOf(
                "version" to JsonPrimitive(2),
                "passwords" to json.encodeToJsonElement(
                    kotlinx.serialization.builtins.ListSerializer(PasswordEntry.serializer()), list,
                ),
                "totp" to json.encodeToJsonElement(
                    kotlinx.serialization.builtins.ListSerializer(TotpEntry.serializer()), otp,
                ),
            )
        )
        val cipher = CryptoManager.encrypt(json.encodeToString(JsonElement.serializer(), payload), keyAlias)
        io.execute {
            runCatching {
                val tmp = File(file.parentFile, "${file.name}.tmp")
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
        persist(list, _totp.value)
    }

    private fun mutateTotp(block: (MutableList<TotpEntry>) -> Unit) {
        val list = _totp.value.toMutableList()
        block(list)
        _totp.value = list
        persist(_entries.value, list)
    }

    override fun add(entry: PasswordEntry) = mutate { it.add(0, entry) }

    override fun update(entry: PasswordEntry) = mutate { list ->
        val i = list.indexOfFirst { it.id == entry.id }
        if (i >= 0) list[i] = entry.copy(updatedAt = System.currentTimeMillis())
    }

    override fun delete(id: String) = mutate { it.removeAll { e -> e.id == id } }

    override fun deleteMany(ids: Set<String>) {
        if (ids.isEmpty()) return
        mutate { list -> list.removeAll { e -> e.id in ids } }
    }

    override fun toggleFavorite(id: String) = mutate { list ->
        val i = list.indexOfFirst { it.id == id }
        if (i >= 0) list[i] = list[i].copy(favorite = !list[i].favorite)
    }

    override fun get(id: String): PasswordEntry? = _entries.value.firstOrNull { it.id == id }

    // ---- TOTP ----

    override fun addTotp(entry: TotpEntry) = mutateTotp { it.add(0, entry) }

    override fun updateTotp(entry: TotpEntry) = mutateTotp { list ->
        val i = list.indexOfFirst { it.id == entry.id }
        if (i >= 0) list[i] = entry.copy(updatedAt = System.currentTimeMillis())
    }

    override fun deleteTotp(id: String) = mutateTotp { it.removeAll { e -> e.id == id } }

    override fun deleteManyTotp(ids: Set<String>) {
        if (ids.isEmpty()) return
        mutateTotp { list -> list.removeAll { e -> e.id in ids } }
    }

    override fun getTotp(id: String): TotpEntry? = _totp.value.firstOrNull { it.id == id }
}