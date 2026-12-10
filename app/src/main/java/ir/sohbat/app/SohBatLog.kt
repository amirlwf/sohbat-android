package ir.sohbat.app

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Local smart log. Never pass tokens, passwords or invite codes here. */
object SohBatLog {
    private var file: File? = null
    fun init(context: Context) {
        file = File(context.filesDir, "sohbat.log")
    }
    @Synchronized
    fun log(event: String, detail: String = "") {
        val f = file ?: return
        runCatching {
            if (f.length() > 256 * 1024) {
                val old = File(f.parent, "sohbat.log.1")
                old.delete(); f.renameTo(old)
            }
            val ts = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
            val safe = detail.replace(Regex("(?i)(token|password|authorization|bearer)\\S*"), "[redacted]")
            f.appendText("$ts $event $safe\n")
        }
    }
    fun read(): String = runCatching { file?.readText()?.takeLast(20000) ?: "" }.getOrDefault("")
    fun clear() { runCatching { file?.writeText("") } }
}
