package io.github.a39yile.keysggg.ui.totp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.a39yile.keysggg.data.VaultManager
import io.github.a39yile.keysggg.data.model.TotpEntry
import io.github.a39yile.keysggg.domain.Totp
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

/** 导入/导出对话框的状态（由 UI 驱动打开）。 */
sealed interface ImportState {
    data object Picking : ImportState
    data class Paste(val text: String = "") : ImportState
    data class Done(val added: Int, val skipped: Int) : ImportState
    data class Failed(val message: String) : ImportState
}

sealed interface ExportState {
    data object Menu : ExportState
    data class Ready(val json: String, val uriText: String) : ExportState
}

/**
 * 验证码页状态。
 * 数据跟随当前激活档案（多档案隔离）；增删改委托给 TotpStore。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TotpViewModel : ViewModel() {

    private val entriesFlow = VaultManager.activeRepo.filterNotNull().flatMapLatest { it.totpEntries }

    val entries: StateFlow<List<TotpEntry>> = entriesFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList(),
    )

    val importState = MutableStateFlow<ImportState?>(null)
    val exportState = MutableStateFlow<ExportState?>(null)

    fun get(id: String): TotpEntry? = TotpStore.get(id)

    fun add(entry: TotpEntry) = TotpStore.add(entry)
    fun update(entry: TotpEntry) = TotpStore.update(entry)
    fun delete(id: String) = TotpStore.delete(id)
    fun deleteMany(ids: Set<String>) = TotpStore.deleteMany(ids)

    // ---- 导入 ----

    fun requestImport() { importState.value = ImportState.Picking }
    fun dismissImport() { importState.value = null }
    fun pasteImport(text: String) { importState.value = ImportState.Paste(text) }
    fun importBack() { importState.value = ImportState.Picking }
    fun setImportResult(added: Int, skipped: Int) { importState.value = ImportState.Done(added, skipped) }
    fun setImportError(msg: String) { importState.value = ImportState.Failed(msg) }

    /** 解析文本并导入；返回 (新增, 跳过)。 */
    fun importText(text: String): Pair<Int, Int> {
        val parsed = TotpImporter.parse(text)
        var added = 0
        var skipped = 0
        parsed.forEach { e ->
            val dup = entries.value.any {
                it.issuer.equals(e.issuer, ignoreCase = true) &&
                    it.account.equals(e.account, ignoreCase = true) &&
                    it.secret == e.secret
            }
            if (dup || !Totp.isValidSecret(e.secret)) skipped++ else { add(e); added++ }
        }
        setImportResult(added, skipped)
        return added to skipped
    }

    // ---- 导出 ----

    fun requestExport() { exportState.value = ExportState.Menu }
    fun dismissExport() { exportState.value = null }
    fun prepareExport() {
        val list = entries.value
        exportState.value = ExportState.Ready(TotpImporter.exportJson(list), TotpImporter.exportUriText(list))
    }
}
