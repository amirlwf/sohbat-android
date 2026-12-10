package ir.sohbat.app

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class User(
    val id: String, val username: String, val displayName: String, val role: String,
    val hasAvatar: Boolean = false, val avatarVersion: Int = 0,
) {
    val isAdmin get() = role == "admin"
}
data class Community(val id: String, val name: String, val memberCount: Int)
data class Channel(val id: String, val communityId: String, val name: String, val type: String)
data class VoiceToken(val url: String, val token: String, val room: String)

class ApiException(val status: Int, message: String) : Exception(message)

class Prefs(context: Context) {
    private val p = context.getSharedPreferences("sohbat", Context.MODE_PRIVATE)
    var server: String
        get() = p.getString("server", DEFAULT_SERVER) ?: DEFAULT_SERVER
        set(v) = p.edit().putString("server", normalizeServer(v)).apply()
    var token: String?
        get() = p.getString("token", null)
        set(v) = p.edit().apply { if (v == null) remove("token") else putString("token", v) }.apply()
    var darkIcon: Boolean
        get() = p.getBoolean("darkIcon", false)
        set(v) = p.edit().putBoolean("darkIcon", v).apply()
    var pushToTalk: Boolean
        get() = p.getBoolean("pushToTalk", false)
        set(v) = p.edit().putBoolean("pushToTalk", v).apply()
    var joinMuted: Boolean
        get() = p.getBoolean("joinMuted", false)
        set(v) = p.edit().putBoolean("joinMuted", v).apply()
    var feedback: Boolean
        get() = p.getBoolean("feedback", true)
        set(v) = p.edit().putBoolean("feedback", v).apply()
    var noiseCancellation: Boolean
        get() = p.getBoolean("noiseCancellation", true)
        set(v) = p.edit().putBoolean("noiseCancellation", v).apply()
    var micSensitivity: MicSensitivity
        get() = MicSensitivity.fromName(p.getString("micSensitivity", null))
        set(v) = p.edit().putString("micSensitivity", v.name).apply()
    val micSettings: MicSettings
        get() = MicSettings(noiseCancellation, micSensitivity)
    /** Servers the user typed themselves, newest first. No bundled default. */
    var recentServers: List<String>
        get() = p.getString("recentServers", "")?.split('\n')?.filter { it.isNotBlank() } ?: emptyList()
        set(v) = p.edit().putString("recentServers", v.joinToString("\n")).apply()
    fun rememberServer(raw: String) {
        recentServers = RecentServers.add(recentServers, normalizeServer(raw))
    }
    fun forgetServer(server: String) {
        recentServers = RecentServers.remove(recentServers, server)
    }
    companion object {
        // No bundled server: each user enters their own server address.
        const val DEFAULT_SERVER = ""
        fun normalizeServer(raw: String): String {
            var s = raw.trim().trimEnd('/')
            if (s.isNotEmpty() && !s.contains("://")) s = "https://$s"
            return s
        }
    }
}

/** Pure recent-server list logic: newest first, deduplicated, capped. */
object RecentServers {
    const val MAX = 5
    fun add(list: List<String>, server: String): List<String> {
        val clean = Prefs.normalizeServer(server)
        if (clean.isBlank()) return list
        return (listOf(clean) + list.filter { it != clean }).take(MAX)
    }
    fun remove(list: List<String>, server: String): List<String> = list.filter { it != server }
}

/** Real call duration label, Persian digits, mm:ss or h:mm:ss. */
fun formatCallDuration(elapsedMillis: Long): String {
    val totalSeconds = (elapsedMillis.coerceAtLeast(0L)) / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    val raw = if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds)
        else "%02d:%02d".format(minutes, seconds)
    return raw.map { c -> if (c.isDigit()) '۰' + (c - '0') else c }.joinToString("")
}

class Api(private val prefs: Prefs) {
    private suspend fun request(method: String, path: String, body: JSONObject? = null): JSONObject =
        withContext(Dispatchers.IO) {
            val conn = URL(prefs.server + path).openConnection() as HttpURLConnection
            try {
                conn.requestMethod = method
                conn.connectTimeout = 12000
                conn.readTimeout = 20000
                conn.setRequestProperty("Accept", "application/json")
                prefs.token?.let { conn.setRequestProperty("Authorization", "Bearer $it") }
                if (body != null) {
                    conn.doOutput = true
                    conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                }
                val code = conn.responseCode
                val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.readText().orEmpty()
                val json = if (text.isBlank()) JSONObject() else runCatching { JSONObject(text) }.getOrElse { JSONObject() }
                if (code !in 200..299) {
                    val msg = json.optString("message").ifBlank {
                        when (json.optString("error")) {
                            "admin_required" -> "این کار فقط برای ادمین است."
                            "voice_not_configured" -> "سرویس صدا روی سرور فعال نیست."
                            "invalid_credentials" -> "نام کاربری یا رمز اشتباه است."
                            "username_taken" -> "این نام کاربری گرفته شده است."
                            else -> "خطای سرور ($code)"
                        }
                    }
                    SohBatLog.log("api_error", "path=$path status=$code")
                    throw ApiException(code, msg)
                }
                json
            } catch (e: ApiException) { throw e }
            catch (e: Exception) {
                SohBatLog.log("api_network_error", "path=$path type=${e.javaClass.simpleName}")
                throw ApiException(0, "اتصال به سرور برقرار نشد. آدرس سرور و اینترنت را بررسی کن.")
            } finally { conn.disconnect() }
        }

    private fun user(o: JSONObject) = User(
        o.optString("id"), o.optString("username"), o.optString("displayName"), o.optString("role", "user"),
        o.optBoolean("hasAvatar"), o.optInt("avatarVersion"),
    )

    suspend fun register(username: String, displayName: String, password: String): User {
        val r = request("POST", "/api/auth/register", JSONObject()
            .put("username", username).put("displayName", displayName).put("password", password))
        prefs.token = r.getString("token"); return user(r.getJSONObject("user"))
    }
    suspend fun login(username: String, password: String): User {
        val r = request("POST", "/api/auth/login", JSONObject()
            .put("username", username).put("password", password))
        prefs.token = r.getString("token"); return user(r.getJSONObject("user"))
    }
    suspend fun me(): User = user(request("GET", "/api/me").getJSONObject("user"))

    suspend fun communities(): List<Community> {
        val arr = request("GET", "/api/communities").optJSONArray("communities") ?: return emptyList()
        return List(arr.length()) { i -> arr.getJSONObject(i).let {
            Community(it.optString("id"), it.optString("name"), it.optInt("memberCount")) } }
    }
    suspend fun createCommunity(name: String): Community {
        val c = request("POST", "/api/communities", JSONObject().put("name", name)).getJSONObject("community")
        return Community(c.optString("id"), c.optString("name"), c.optInt("memberCount"))
    }
    suspend fun channels(communityId: String): List<Channel> {
        val arr = request("GET", "/api/communities/$communityId/channels").optJSONArray("channels") ?: return emptyList()
        return List(arr.length()) { i -> arr.getJSONObject(i).let {
            Channel(it.optString("id"), it.optString("communityId", communityId), it.optString("name"), it.optString("type")) } }
    }
    suspend fun createChannel(communityId: String, name: String, type: String): Channel {
        val c = request("POST", "/api/communities/$communityId/channels",
            JSONObject().put("name", name).put("type", type)).getJSONObject("channel")
        return Channel(c.optString("id"), communityId, c.optString("name"), c.optString("type"))
    }
    suspend fun createInvite(communityId: String): String =
        request("POST", "/api/communities/$communityId/invites", JSONObject())
            .getJSONObject("invite").getString("code")
    suspend fun joinInvite(code: String): Community {
        val clean = code.trim().substringAfterLast('/').substringBefore('?')
        val encoded = URLEncoder.encode(clean, "UTF-8")
        val c = request("POST", "/api/invites/$encoded/join", JSONObject()).getJSONObject("community")
        return Community(c.optString("id"), c.optString("name"), c.optInt("memberCount"))
    }
    suspend fun voiceToken(channelId: String): VoiceToken {
        val r = request("POST", "/api/voice/$channelId/token", JSONObject())
        return VoiceToken(r.getString("url"), r.getString("token"), r.optString("room"))
    }

    /** Avatar contract with the chosen server: binary image body up,
     *  binary image down. Only the phone-compressed JPEG is ever sent. */
    /** Returns the new avatarVersion from the server response. */
    suspend fun uploadAvatar(jpeg: ByteArray): Int = withContext(Dispatchers.IO) {
        val conn = URL(prefs.server + "/api/me/avatar").openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "PUT"
            conn.connectTimeout = 12000
            conn.readTimeout = 20000
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "image/jpeg")
            prefs.token?.let { conn.setRequestProperty("Authorization", "Bearer $it") }
            conn.outputStream.use { it.write(jpeg) }
            val code = conn.responseCode
            if (code !in 200..299) {
                SohBatLog.log("avatar_upload_error", "status=$code bytes=${jpeg.size}")
                throw ApiException(code, "عکس پروفایل ذخیره نشد. دوباره تلاش کن.")
            }
            SohBatLog.log("avatar_uploaded", "bytes=${jpeg.size}")
            val body = runCatching {
                JSONObject(conn.inputStream.bufferedReader().readText())
            }.getOrNull()
            body?.optJSONObject("avatar")?.optInt("avatarVersion")
                ?: body?.optJSONObject("user")?.optInt("avatarVersion") ?: 0
        } catch (e: ApiException) { throw e }
        catch (e: Exception) {
            SohBatLog.log("avatar_upload_error", "type=${e.javaClass.simpleName}")
            throw ApiException(0, "اتصال به سرور برقرار نشد. عکس ذخیره نشد.")
        } finally { conn.disconnect() }
    }

    suspend fun deleteAvatar(): Int = withContext(Dispatchers.IO) {
        val conn = URL(prefs.server + "/api/me/avatar").openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "DELETE"
            conn.connectTimeout = 12000
            conn.readTimeout = 20000
            prefs.token?.let { conn.setRequestProperty("Authorization", "Bearer $it") }
            val code = conn.responseCode
            if (code !in 200..299 && code != 404) {
                SohBatLog.log("avatar_delete_error", "status=$code")
                throw ApiException(code, "عکس پروفایل حذف نشد.")
            }
            SohBatLog.log("avatar_deleted")
            val body = runCatching {
                JSONObject(conn.inputStream.bufferedReader().readText())
            }.getOrNull()
            body?.optJSONObject("avatar")?.optInt("avatarVersion")
                ?: body?.optJSONObject("user")?.optInt("avatarVersion") ?: 0
        } finally { conn.disconnect() }
    }

    suspend fun avatarBytes(userId: String): ByteArray? = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(userId, "UTF-8")
        val conn = URL(prefs.server + "/api/users/$encoded/avatar").openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 8000
            conn.readTimeout = 12000
            prefs.token?.let { conn.setRequestProperty("Authorization", "Bearer $it") }
            if (conn.responseCode != 200) return@withContext null
            val bytes = conn.inputStream.use { it.readBytes() }
            if (bytes.size > 512 * 1024) null else bytes
        } catch (e: Exception) {
            SohBatLog.log("avatar_load_error", "type=${e.javaClass.simpleName}")
            null
        } finally { conn.disconnect() }
    }
}
