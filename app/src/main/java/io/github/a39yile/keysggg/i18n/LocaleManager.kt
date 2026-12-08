package io.github.a39yile.keysggg.i18n

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/**
 * 一个语言包的元信息（列表展示用）。
 *
 * 内置语言：assets/locales/<id>.lang（UTF-8 properties，行首 key:xxx=文案）
 * 用户导入：filesDir/locales/<id>.json（UTF-8 JSON，字段见 [LanguagePackJson]）
 */
@Serializable
data class LanguageMeta(
    val id: String,
    /** 母语写法，如「简体中文」「English」「日本語」 */
    val name: String,
    val builtin: Boolean = false,
    val author: String = "",
    val version: String = "",
) {
    val prefix: String get() = id.substringBefore('-').lowercase()
}

/** 用户导入语言包的 JSON 结构：
 * {"id":"ja","name":"日本語","author":"你","strings":{"key:vaultTitle":"保管庫","key:addPassword":"追加"}}
 */
@Serializable
data class LanguagePackJson(
    val id: String,
    val name: String,
    val author: String = "",
    val version: String = "1.0",
    val strings: Map<String, String> = emptyMap(),
)

/**
 * 语言管理器（进程级单例）。
 *
 * - 内置语言来自 assets；用户导入的 JSON 语言包保存在 filesDir/locales，升级/重装前都在。
 * - 选中语言持久化到 filesDir/locale_pref.txt。
 * - [version] 是 Compose 可变状态：切换语言 → 整棵界面重组，无需重启；
 *   所有文案经由 [t] 读取，因此业务代码不必感知语言变化。
 * - 语言包是「增量」的：缺失的 key 依次回退 内置中文 → 内置英文 → key 本身，
 *   所以用户自制语言包可以只翻译一部分。
 */
object LocaleManager {

    private const val ASSET_DIR = "locales"
    const val BUILTIN_ZH = "zh-CN"
    const val BUILTIN_EN = "en"
    const val SYSTEM = "system"

    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    private lateinit var appContext: Context
    private val filesDir: File get() = appContext.filesDir
    private val localeDir: File get() = File(filesDir, "locales")
    private val prefFile: File get() = File(filesDir, "locale_pref.txt")

    /** 当前选中的语言 id（SYSTEM = 跟随系统）。 */
    var selectedId by mutableStateOf(SYSTEM)
        private set

    /** 实际生效的语言 id。 */
    var effectiveId by mutableStateOf(BUILTIN_ZH)
        private set

    /** 内置 + 已导入的全部语言。 */
    var available by mutableStateOf<List<LanguageMeta>>(emptyList())
        private set

    /** 状态版本号：每次语言变化 +1，读取 [t] 的 Composable 依赖它自动重组。 */
    var version by mutableStateOf(0)
        private set

    private var builtinStrings: Map<String, Map<String, String>> = emptyMap()
    private var importedStrings: Map<String, Map<String, String>> = emptyMap()

    fun init(context: Context) {
        appContext = context.applicationContext
        localeDir.mkdirs()
        builtinStrings = loadBuiltins()
        importedStrings = loadImported()
        rebuildAvailable()
        selectedId = runCatching { prefFile.takeIf { it.exists() }?.readText()?.trim() }
            .getOrNull()?.takeIf { it.isNotBlank() } ?: SYSTEM
        resolve()
    }

    private fun rebuildAvailable() {
        val builtin = builtinStrings
            .map { (id, table) ->
                LanguageMeta(
                    id = id,
                    name = table["meta:name"] ?: id,
                    builtin = true,
                    version = table["meta:version"] ?: "1",
                )
            }
        val imported = importedStrings.map { (id, table) ->
            LanguageMeta(
                id = id,
                name = table["meta:name"] ?: id,
                builtin = false,
                author = table["meta:author"] ?: "",
                version = table["meta:version"] ?: "",
            )
        }
        // 中文、英文排最前，其余按 id
        available = imported + builtin.sortedWith(compareBy({ it.id != BUILTIN_ZH }, { it.id != BUILTIN_EN }, { it.id }))
    }

    private fun resolve() {
        effectiveId = when (selectedId) {
            SYSTEM -> detectSystemLanguage()
            else -> if (available.any { it.id == selectedId }) selectedId else BUILTIN_ZH
        }
        version++
    }

    private fun detectSystemLanguage(): String {
        val tag = runCatching {
            val cfg = android.content.res.Resources.getSystem().configuration
            cfg.locales.get(0)?.toLanguageTag() ?: java.util.Locale.getDefault().toLanguageTag()
        }.getOrElse { java.util.Locale.getDefault().toLanguageTag() }
        val lower = tag.lowercase()
        return available.firstOrNull { it.id.equals(tag, ignoreCase = true) }?.id
            ?: available.firstOrNull { lower.startsWith(it.prefix) }?.id
            ?: available.firstOrNull { it.id == BUILTIN_ZH }?.id
            ?: BUILTIN_ZH
    }

    fun setLanguage(id: String) {
        selectedId = id
        runCatching { prefFile.writeText(id) }
        resolve()
    }

    /**
     * 读取文案；args 非空时按 String.format 处理 %s / %1$d。
     *
     * 语言包里写 \n 表示换行（properties 风格），这里统一还原，
     * 避免界面出现字面量 "\n"。
     */
    fun t(key: String, vararg args: Any?): String {
        val raw = lookup(key).replace("\\n", "\n")
        return if (args.isEmpty()) raw else runCatching {
            String.format(java.util.Locale.getDefault(), raw, *args)
        }.getOrDefault(raw)
    }

    private fun lookup(key: String): String {
        importedStrings[effectiveId]?.get(key)?.let { return it }
        builtinStrings[effectiveId]?.get(key)?.let { return it }
        if (effectiveId != BUILTIN_ZH) builtinStrings[BUILTIN_ZH]?.get(key)?.let { return it }
        if (effectiveId != BUILTIN_EN) builtinStrings[BUILTIN_EN]?.get(key)?.let { return it }
        return key.removePrefix("key:")
    }

    // ---------------- 内置语言 ----------------

    private fun loadBuiltins(): Map<String, Map<String, String>> {
        val out = LinkedHashMap<String, Map<String, String>>()
        val files = runCatching { appContext.assets.list(ASSET_DIR)?.toList().orEmpty() }.getOrDefault(emptyList())
            .filter { it.endsWith(".lang") }.sorted()
        files.forEach { file ->
            val id = file.removeSuffix(".lang")
            runCatching {
                val text = appContext.assets.open("$ASSET_DIR/$file").use {
                    it.readBytes().toString(Charsets.UTF_8)
                }
                val map = LinkedHashMap<String, String>()
                text.lineSequence().forEach { line ->
                    val l = line.trim()
                    if (l.isNotEmpty() && !l.startsWith("#")) {
                        val i = l.indexOf('=')
                        if (i > 0) {
                            map[l.substring(0, i).trim()] = l.substring(i + 1).trim()
                        }
                    }
                }
                if (map.isNotEmpty()) out[id] = map
            }
        }
        return out
    }

    // ---------------- 用户导入语言包 ----------------

    private fun loadImported(): Map<String, Map<String, String>> {
        val out = LinkedHashMap<String, Map<String, String>>()
        localeDir.listFiles { f -> f.isFile && f.name.endsWith(".json") }.orEmpty().sortedBy { it.name }
            .forEach { f ->
                runCatching {
                    val pack = json.decodeFromString<LanguagePackJson>(f.readText())
                    val table = pack.strings.toMutableMap()
                    table["meta:name"] = pack.name
                    table["meta:author"] = pack.author
                    table["meta:version"] = pack.version
                    out[pack.id] = table
                }
            }
        return out
    }

    /**
     * 导入语言包 JSON 文本，成功后自动切换到该语言。
     * @throws Exception 格式不合法（UI 捕获后提示具体原因）
     */
    fun importPack(text: String): LanguageMeta {
        val pack = json.decodeFromString<LanguagePackJson>(text)
        require(pack.id.matches(Regex("^[A-Za-z]{2,3}(-[A-Za-z0-9]{2,8})?$"))) {
            "id 必须是语言代码，如 ja、fr-CA"
        }
        require(pack.name.isNotBlank()) { "缺少 name 字段" }
        require(pack.strings.isNotEmpty()) { "strings 为空" }
        require(builtinStrings[pack.id] == null) { "「${pack.id}」是内置语言，无需导入" }

        localeDir.mkdirs()
        File(localeDir, "${pack.id}.json").writeText(
            json.encodeToString(LanguagePackJson.serializer(), pack),
        )
        importedStrings = loadImported()
        rebuildAvailable()
        setLanguage(pack.id)
        return LanguageMeta(pack.id, pack.name, false, pack.author, pack.version)
    }

    fun removePack(id: String) {
        File(localeDir, "$id.json").delete()
        importedStrings = loadImported()
        rebuildAvailable()
        if (selectedId == id) setLanguage(SYSTEM)
    }

    /** 用内置英文生成一份语言包模板（用户翻译后导入）。 */
    fun templateJson(): String = json.encodeToString(
        LanguagePackJson.serializer(),
        LanguagePackJson(id = "xx", name = "My language", strings = builtinStrings[BUILTIN_EN].orEmpty()),
    )

        /** 全部内置 key（用于统计翻译进度 / 生成模板）。 */
    fun allKeys(): List<String> = builtinStrings[BUILTIN_EN].orEmpty().keys
        .filter { !it.startsWith("meta:") }.sorted()
}
