package ir.sohbat.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(val version: String, val downloadUrl: String)

/** Compares dotted numeric versions. A leading "v" and any suffix after
 *  "-" or "+" are ignored, missing parts count as zero: 0.1 < v0.2,
 *  0.1 == 0.1.0, 0.10 > 0.9. Non-numeric parts count as zero. */
fun isNewerVersion(current: String, candidate: String): Boolean {
    fun parts(v: String): List<Int> = v.trim().removePrefix("v").removePrefix("V")
        .substringBefore('-').substringBefore('+')
        .split('.').map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
    val a = parts(current)
    val b = parts(candidate)
    for (i in 0 until maxOf(a.size, b.size)) {
        val x = a.getOrElse(i) { 0 }
        val y = b.getOrElse(i) { 0 }
        if (y != x) return y > x
    }
    return false
}

/** Smart update check: once per app entry, in the background, against the
 *  public GitHub Releases of the Android repo. No update or any network
 *  error means silence in the UI and one log line. Never blocks the UI. */
object UpdateChecker {
    private const val LATEST_URL =
        "https://api.github.com/repos/amirlwf/sohbat-android/releases/latest"

    suspend fun check(currentVersion: String): UpdateInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = URL(LATEST_URL).openConnection() as HttpURLConnection
            try {
                conn.connectTimeout = 6_000
                conn.readTimeout = 8_000
                conn.setRequestProperty("Accept", "application/vnd.github+json")
                conn.setRequestProperty("User-Agent", "SohBat-Android")
                if (conn.responseCode != 200) {
                    SohBatLog.log("update_check", "status=${conn.responseCode}")
                    return@runCatching null
                }
                val json = JSONObject(conn.inputStream.bufferedReader().readText())
                val tag = json.optString("tag_name")
                if (tag.isBlank() || !isNewerVersion(currentVersion, tag)) {
                    SohBatLog.log("update_check", "current=$currentVersion latest=$tag result=none")
                    return@runCatching null
                }
                val assets = json.optJSONArray("assets")
                var apkUrl = ""
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val a = assets.optJSONObject(i) ?: continue
                        if (a.optString("name").endsWith(".apk", ignoreCase = true)) {
                            apkUrl = a.optString("browser_download_url")
                            break
                        }
                    }
                }
                val url = apkUrl.ifBlank { json.optString("html_url") }
                if (url.isBlank()) return@runCatching null
                SohBatLog.log("update_available", "current=$currentVersion latest=$tag")
                UpdateInfo(tag.removePrefix("v"), url)
            } finally {
                conn.disconnect()
            }
        }.onFailure {
            SohBatLog.log("update_check_error", "type=${it.javaClass.simpleName}")
        }.getOrNull()
    }
}
