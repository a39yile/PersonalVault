package io.github.a39yile.keysggg.diag

import android.content.Context
import android.os.Build
import android.os.Process
import io.github.a39yile.keysggg.BuildInfo
import io.github.a39yile.keysggg.ui.about.ProjectLinks
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 崩溃日志记录与导出。
 *
 * - [install] 挂一个全局 UncaughtExceptionHandler：闪退前把堆栈 + 设备信息
 *   写进 `filesDir/crashlogs/crash_<毫秒>.txt`（最多保留 [MAX_FILES] 份），
 *   然后交回系统默认处理器，进程该死还是死，不改变原有行为。
 * - [exportText] 把所有崩溃日志 + 本进程 logcat 拼成一份文本，
 *   设置页里一键分享出去（配合 FileProvider，不需要任何权限）。
 *
 * logcat 说明：Android 4.1 起应用读不到别的进程的日志，但 `logcat --pid=自己`
 * 可以读到本进程的输出，而 FATAL EXCEPTION 正是以本进程身份打印的，
 * 所以导出内容里能带上系统打印的完整崩溃堆栈。
 */
object CrashReporter {

    private const val DIR = "crashlogs"
    private const val MAX_FILES = 8

    private var dir: File? = null
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        installed = true
        val app = context.applicationContext
        dir = File(app.filesDir, DIR).apply { runCatching { mkdirs() } }
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { write(thread, error) }
            if (previous != null) {
                previous.uncaughtException(thread, error)
            } else {
                Process.killProcess(Process.myPid())
                kotlin.system.exitProcess(1)
            }
        }
    }

    private fun write(thread: Thread, error: Throwable) {
        val d = dir ?: return
        val sw = StringWriter()
        error.printStackTrace(PrintWriter(sw))
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val text = buildString {
            appendLine("# ${ProjectLinks.SELF_NAME} crash log")
            appendLine("time    : $time")
            appendLine("version : ${BuildInfo.VERSION}")
            appendLine("package : ${ProjectLinks.APPLICATION_ID}")
            appendLine("thread  : ${thread.name}")
            appendLine("android : ${Build.VERSION.RELEASE} (sdk ${Build.VERSION.SDK_INT})")
            appendLine("device  : ${Build.MANUFACTURER} ${Build.MODEL} / ${Build.DISPLAY}")
            appendLine()
            append(sw.toString())
        }
        File(d, "crash_${System.currentTimeMillis()}.txt").writeText(text)
        trim()
    }

    /** 已记录的崩溃日志，新→旧。 */
    fun files(): List<File> =
        dir?.listFiles()?.sortedByDescending { it.lastModified() }?.toList().orEmpty()

    fun clear() {
        files().forEach { runCatching { it.delete() } }
    }

    /** 导出文本：全部崩溃日志 + 本进程 logcat 尾部。 */
    fun exportText(): String = buildString {
        val fs = files()
        if (fs.isEmpty()) appendLine("(no crash log recorded)")
        fs.forEach { f ->
            appendLine("========== ${f.name} ==========")
            appendLine(f.readText())
            appendLine()
        }
        appendLine("========== logcat (self pid ${Process.myPid()}) ==========")
        appendLine(selfLogcat())
    }

    private fun selfLogcat(): String = runCatching {
        val proc = Runtime.getRuntime()
            .exec(arrayOf("logcat", "-d", "-v", "time", "--pid", Process.myPid().toString()))
        val out = proc.inputStream.bufferedReader().readText()
        proc.destroy()
        // 只保留尾部，避免分享文本过大
        if (out.length <= 200_000) out else out.takeLast(200_000)
    }.getOrDefault("(logcat unavailable)")

    private fun trim() {
        val fs = files()
        if (fs.size > MAX_FILES) fs.drop(MAX_FILES).forEach { runCatching { it.delete() } }
    }
}
