package ir.sohbat.app

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class User(val id: String, val username: String, val displayName: String, val role: String) {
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
    companion object {
        const val DEFAULT_SERVER = "https://sohbat.dpdns.org"
        fun normalizeServer(raw: String): String {
            var s = raw.trim().trimEnd('/')
            if (s.isNotEmpty() && !s.contains("://")) s = "https://$s"
            return s.ifEmpty { DEFAULT_SERVER }
        }
    }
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
        o.optString("id"), o.optString("username"), o.optString("displayName"), o.optString("role", "user")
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
}
