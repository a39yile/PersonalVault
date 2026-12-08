package io.github.a39yile.keysggg.ui.totp

import io.github.a39yile.keysggg.data.VaultManager
import io.github.a39yile.keysggg.data.model.TotpEntry

/** TOTP 数据入口：始终作用于当前激活档案（切换档案后自动跟随）。 */
object TotpStore {
    private fun repo() = VaultManager.repo()

    fun get(id: String): TotpEntry? = repo().getTotp(id)
    fun add(entry: TotpEntry) = repo().addTotp(entry)
    fun update(entry: TotpEntry) = repo().updateTotp(entry)
    fun delete(id: String) = repo().deleteTotp(id)
    fun deleteMany(ids: Set<String>) = repo().deleteManyTotp(ids)

    /** 按 id 查不到时的兜底导入（导入流程不在 UI 线程持有条目列表）。 */
    fun all(): List<TotpEntry> = VaultManager.repo().totpEntries.value
}
