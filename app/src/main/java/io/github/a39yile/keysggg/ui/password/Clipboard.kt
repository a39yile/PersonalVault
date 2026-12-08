package io.github.a39yile.keysggg.ui.password

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import android.widget.Toast
import io.github.a39yile.keysggg.i18n.LocaleManager

/**
 * 敏感内容复制：标记 EXTRA_IS_SENSITIVE（API 33+），
 * 系统剪贴板预览会隐藏内容，部分输入法/云剪贴板也会跳过同步。
 */
fun copySensitive(context: Context, label: String, value: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText(label, value)
    if (Build.VERSION.SDK_INT >= 33) {
        clip.description.extras = PersistableBundle().apply {
            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
        }
    }
    cm.setPrimaryClip(clip)
    Toast.makeText(context, LocaleManager.t("key:copied", label), Toast.LENGTH_SHORT).show()
}