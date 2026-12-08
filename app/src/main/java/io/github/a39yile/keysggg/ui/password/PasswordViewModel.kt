package io.github.a39yile.keysggg.ui.password

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.a39yile.keysggg.data.VaultManager
import io.github.a39yile.keysggg.data.VaultMeta
import io.github.a39yile.keysggg.data.VaultRepository
import io.github.a39yile.keysggg.data.model.PasswordEntry
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

/**
 * 密码列表的状态与业务入口。
 * 多档案：数据流跟随 VaultManager 当前激活档案，切换档案列表自动刷新。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PasswordViewModel : ViewModel() {

    private val entriesFlow = VaultManager.activeRepo
        .filterNotNull()
        .flatMapLatest { it.entries }

    /** 档案列表与当前档案（供切换 UI）。 */
    val vaults: StateFlow<List<VaultMeta>> = VaultManager.vaults
    val activeVaultId: StateFlow<String> = VaultManager.activeId

    val query = MutableStateFlow("")
    val category = MutableStateFlow<String?>(null)
    val favoritesOnly = MutableStateFlow(false)

    val filtered: StateFlow<List<PasswordEntry>> =
        combine(entriesFlow, query, category, favoritesOnly) { list, q, cat, fav ->
            list.asSequence()
                .filter { e ->
                    (cat == null || e.normalizedCategory == cat) &&
                    (!fav || e.favorite) &&
                    (q.isBlank() || listOf(e.title, e.username, e.url, e.notes, e.categoryLabel())
                        .any { it.contains(q.trim(), ignoreCase = true) })
                }
                .sortedWith(compareByDescending<PasswordEntry> { it.favorite }
                    .thenByDescending { it.updatedAt })
                .toList()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** 可选分类（内置 + 数据里出现过的），已归一去重。 */
    val categories: StateFlow<List<String>> =
        combine(entriesFlow, VaultManager.activeId) { list, _ ->
            (PasswordEntry.BUILTIN_CATEGORIES + list.map { it.normalizedCategory }).distinct()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000),
            PasswordEntry.BUILTIN_CATEGORIES)

    private fun repo(): VaultRepository = VaultManager.repo()

    fun add(entry: PasswordEntry) = repo().add(entry)
    fun update(entry: PasswordEntry) = repo().update(entry)
    fun delete(id: String) = repo().delete(id)
    fun deleteMany(ids: Set<String>) = repo().deleteMany(ids)
    fun toggleFavorite(id: String) = repo().toggleFavorite(id)
    fun get(id: String): PasswordEntry? = repo().get(id)

    // ---- 档案管理 ----
    fun switchVault(id: String) {
        // 切档案时清掉筛选，避免"看起来条目消失"
        query.value = ""; category.value = null; favoritesOnly.value = false
        VaultManager.switch(id)
    }
    fun createVault(name: String) {
        query.value = ""; category.value = null; favoritesOnly.value = false
        VaultManager.create(name)
    }
    fun renameVault(id: String, name: String) = VaultManager.rename(id, name)
    fun deleteVault(id: String) = VaultManager.delete(id)
}