package ir.sohbat.app

import android.content.Context
import android.os.Build
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Smart local log: structured JSON lines, rotating at 256 KB, written on a
 * single background thread so logging never stalls the UI or a call.
 * Passwords, tokens, invite codes and bearer values are redacted before
 * anything touches disk. Never pass secrets here on purpose.
 */
object SohBatLog {
    private const val MAX_BYTES = 256 * 1024
    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "sohbat-log").apply { isDaemon = true }
    }
    @Volatile private var file: File? = null
    @Volatile private var appVersion: String = "0.1"

    fun init(context: Context) {
        // Cold-start cheap: no PackageManager binder call here. The app
        // version is 0.1 by product decision and lives in one constant.
        runCatching { file = File(context.filesDir, "sohbat.log") }
        installCrashHandler()
    }

    fun log(event: String, detail: String = "") {
        val f = file ?: return
        val safeEvent = event.take(64)
        val safeDetail = redact(detail).take(500)
        executor.execute {
            runCatching {
                if (f.length() > MAX_BYTES) {
                    val old = File(f.parent, "sohbat.log.1")
                    old.delete()
                    f.renameTo(old)
                }
                val line = JSONObject()
                    .put("ts", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date()))
                    .put("event", safeEvent)
                    .put("detail", safeDetail)
                    .put("version", appVersion)
                    .put("android", Build.VERSION.SDK_INT)
                    .toString()
                f.appendText(line + "\n")
            }
        }
    }

    /** Blocking read for the settings screen; call from a background thread. */
    fun read(): String = runCatching {
        val f = file ?: return ""
        if (!f.exists()) "" else f.readText().takeLast(20_000)
    }.getOrDefault("")

    fun clear() {
        val f = file ?: return
        executor.execute { runCatching { if (f.exists()) f.writeText("") } }
    }

    private fun redact(detail: String): String = detail
        .replace(Regex("(?i)(password|token|secret|authorization|invite|code)\\s*[:=]\\s*\\S+"), "$1=[redacted]")
        .replace(Regex("(?i)bearer\\s+\\S+"), "Bearer [redacted]")
        .replace(Regex("eyJ[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+"), "[redacted-jwt]")

    private fun installCrashHandler() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                // Synchronous best-effort write: the process is about to die.
                file?.appendText(
                    JSONObject()
                        .put("ts", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date()))
                        .put("event", "crash")
                        .put("detail", redact("${error.javaClass.simpleName}: ${error.message ?: ""}").take(500))
                        .put("version", appVersion)
                        .put("android", Build.VERSION.SDK_INT)
                        .toString() + "\n"
                )
            }
            previous?.uncaughtException(thread, error)
        }
    }
}
