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
data class MemberPermissions(
    val sendMessages: Boolean = true,
    val joinVoice: Boolean = true,
    val speak: Boolean = true,
    val createInvites: Boolean = false,
    val deleteOthersMessages: Boolean = false,
    val manageChannels: Boolean = false,
) {
    companion object {
        val ALL = MemberPermissions(true, true, true, true, true, true)
    }
}

data class Community(
    val id: String, val name: String, val memberCount: Int,
    val myPermissions: MemberPermissions = MemberPermissions(),
)
data class CommunityMember(
    val user: User, val membershipRole: String,
    val permissions: MemberPermissions?,
)
data class InviteStatus(
    val id: String, val createdAt: String, val expiresAt: String, val active: Boolean,
)
data class Channel(val id: String, val communityId: String, val name: String, val type: String)
data class VoiceToken(val url: String, val token: String, val room: String, val canSpeak: Boolean = true)

data class ChatMessage(
    val id: String, val seq: Long, val channelId: String,
    val authorId: String, val authorName: String,
    val authorHasAvatar: Boolean, val authorAvatarVersion: Int,
    val body: String, val createdAt: String,
    val editedAt: String? = null,
)

/** Pure chat list logic: dedupe by id (polling can repeat the send
 *  response), chronological by seq, capped so a long session stays light. */
object ChatMessages {
    const val MAX_KEPT = 300
    const val MAX_CHARS = 2000
    fun merge(existing: List<ChatMessage>, incoming: List<ChatMessage>): List<ChatMessage> {
        if (incoming.isEmpty()) return existing
        val byId = LinkedHashMap<String, ChatMessage>(existing.size + incoming.size)
        for (message in existing) byId[message.id] = message
        for (message in incoming) byId[message.id] = message
        val sorted = byId.values.sortedBy { it.seq }
        return if (sorted.size > MAX_KEPT) sorted.takeLast(MAX_KEPT) else sorted
    }
    fun remove(existing: List<ChatMessage>, messageId: String): List<ChatMessage> =
        existing.filter { it.id != messageId }
    fun isSendable(draft: String): Boolean =
        draft.trim().isNotEmpty() && draft.trim().length <= MAX_CHARS
}

/** Message clock label in Persian digits, e.g. ۱۴:۰۵. The server sends
 *  ISO-8601 UTC; unparseable values show nothing instead of a fake time. */
fun formatChatTime(iso: String, zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): String {
    val instant = runCatching { java.time.Instant.parse(iso) }.getOrNull() ?: return ""
    val time = instant.atZone(zone).toLocalTime()
    val raw = "%02d:%02d".format(time.hour, time.minute)
    return raw.map { c -> if (c.isDigit()) '۰' + (c - '0') else c }.joinToString("")
}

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
    /**
     * Last known signed-in profile, cached so a cold start can paint the
     * home screen in the first frame instead of waiting on /api/me. The
     * server still validates the session in the background; only a real
     * 401 clears it, a network failure keeps the user signed in.
     */
    var cachedUser: User?
        get() = runCatching {
            val raw = p.getString("cachedUser", null) ?: return null
            val o = JSONObject(raw)
            User(
                o.optString("id"), o.optString("username"),
                o.optString("displayName"), o.optString("role", "user"),
                o.optBoolean("hasAvatar"), o.optInt("avatarVersion"),
            ).takeIf { it.id.isNotBlank() }
        }.getOrNull()
        set(v) = p.edit().apply {
            if (v == null) remove("cachedUser") else putString(
                "cachedUser",
                JSONObject()
                    .put("id", v.id).put("username", v.username)
                    .put("displayName", v.displayName).put("role", v.role)
                    .put("hasAvatar", v.hasAvatar).put("avatarVersion", v.avatarVersion)
                    .toString(),
            )
        }.apply()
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
                            "not_text_channel" -> "این کانال متنی نیست."
                            "forbidden" -> "عضو این جمع نیستی."
                            "channel_not_found" -> "کانال پیدا نشد."
                            "rate_limited" -> "درخواست‌های زیادی پشت سر هم آمد؛ کمی صبر کن."
                            "permission_denied" -> "مجوز این کار را نداری."
                            "admin_protected" -> "ادمین سرور قابل محدود کردن نیست."
                            "last_member" -> "تنها عضو این جمع هستی."
                            "message_not_found" -> "پیام پیدا نشد."
                            "member_not_found" -> "این کاربر عضو این جمع نیست."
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
        prefs.token = r.getString("token")
        return user(r.getJSONObject("user")).also { prefs.cachedUser = it }
    }
    suspend fun login(username: String, password: String): User {
        val r = request("POST", "/api/auth/login", JSONObject()
            .put("username", username).put("password", password))
        prefs.token = r.getString("token")
        return user(r.getJSONObject("user")).also { prefs.cachedUser = it }
    }
    suspend fun me(): User =
        user(request("GET", "/api/me").getJSONObject("user")).also { prefs.cachedUser = it }

    suspend fun communities(): List<Community> {
        val arr = request("GET", "/api/communities").optJSONArray("communities") ?: return emptyList()
        return List(arr.length()) { i -> community(arr.getJSONObject(i)) }
    }
    suspend fun createCommunity(name: String): Community {
        return community(request("POST", "/api/communities",
            JSONObject().put("name", name)).getJSONObject("community"))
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
        return community(request("POST", "/api/invites/$encoded/join", JSONObject())
            .getJSONObject("community"))
    }
    private fun permissions(o: JSONObject?): MemberPermissions {
        if (o == null) return MemberPermissions()
        return MemberPermissions(
            sendMessages = o.optBoolean("sendMessages", true),
            joinVoice = o.optBoolean("joinVoice", true),
            speak = o.optBoolean("speak", true),
            createInvites = o.optBoolean("createInvites"),
            deleteOthersMessages = o.optBoolean("deleteOthersMessages"),
            manageChannels = o.optBoolean("manageChannels"),
        )
    }
    private fun community(o: JSONObject) = Community(
        o.optString("id"), o.optString("name"), o.optInt("memberCount"),
        permissions(o.optJSONObject("myPermissions")),
    )
    private fun enc(value: String) = URLEncoder.encode(value, "UTF-8")

    suspend fun renameCommunity(id: String, name: String): Community =
        community(request("PATCH", "/api/communities/${enc(id)}",
            JSONObject().put("name", name)).getJSONObject("community"))
    suspend fun deleteCommunity(id: String) {
        request("DELETE", "/api/communities/${enc(id)}")
    }
    suspend fun renameChannel(id: String, name: String): Channel {
        val c = request("PATCH", "/api/channels/${enc(id)}",
            JSONObject().put("name", name)).getJSONObject("channel")
        return Channel(c.optString("id"), c.optString("communityId"), c.optString("name"), c.optString("type"))
    }
    suspend fun deleteChannel(id: String) {
        request("DELETE", "/api/channels/${enc(id)}")
    }
    suspend fun members(communityId: String): List<CommunityMember> {
        val arr = request("GET", "/api/communities/${enc(communityId)}/members")
            .optJSONArray("members") ?: return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            CommunityMember(
                user = user(o.getJSONObject("user")),
                membershipRole = o.optString("membershipRole", "member"),
                permissions = o.optJSONObject("permissions")?.let { permissions(it) },
            )
        }
    }
    suspend fun setPermissions(communityId: String, userId: String, p: MemberPermissions) {
        request(
            "PATCH",
            "/api/communities/${enc(communityId)}/members/${enc(userId)}/permissions",
            JSONObject()
                .put("sendMessages", p.sendMessages).put("joinVoice", p.joinVoice)
                .put("speak", p.speak).put("createInvites", p.createInvites)
                .put("deleteOthersMessages", p.deleteOthersMessages)
                .put("manageChannels", p.manageChannels),
        )
    }
    suspend fun removeMember(communityId: String, userId: String) {
        request("DELETE", "/api/communities/${enc(communityId)}/members/${enc(userId)}")
    }
    suspend fun leaveCommunity(communityId: String) {
        request("POST", "/api/communities/${enc(communityId)}/leave", JSONObject())
    }
    suspend fun invites(communityId: String): List<InviteStatus> {
        val arr = request("GET", "/api/communities/${enc(communityId)}/invites")
            .optJSONArray("invites") ?: return emptyList()
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            InviteStatus(o.optString("id"), o.optString("createdAt"),
                o.optString("expiresAt"), o.optBoolean("active"))
        }
    }
    suspend fun deleteInvite(communityId: String, inviteId: String) {
        request("DELETE", "/api/communities/${enc(communityId)}/invites/${enc(inviteId)}")
    }
    suspend fun editMessage(channelId: String, messageId: String, body: String): ChatMessage =
        chatMessage(request(
            "PATCH", "/api/channels/${enc(channelId)}/messages/${enc(messageId)}",
            JSONObject().put("body", body.trim()),
        ).getJSONObject("message"))
    suspend fun deleteMessage(channelId: String, messageId: String) {
        request("DELETE", "/api/channels/${enc(channelId)}/messages/${enc(messageId)}")
    }
    suspend fun updateDisplayName(displayName: String): User =
        user(request("PATCH", "/api/me",
            JSONObject().put("displayName", displayName.trim())).getJSONObject("user"))
            .also { prefs.cachedUser = it }
    suspend fun changePassword(currentPassword: String, newPassword: String) {
        request("POST", "/api/me/password", JSONObject()
            .put("currentPassword", currentPassword).put("newPassword", newPassword))
    }

    private fun chatMessage(o: JSONObject): ChatMessage {
        val author = o.optJSONObject("author") ?: JSONObject()
        return ChatMessage(
            id = o.optString("id"), seq = o.optLong("seq"),
            channelId = o.optString("channelId"),
            authorId = author.optString("id"),
            authorName = author.optString("displayName").ifBlank { author.optString("username") },
            authorHasAvatar = author.optBoolean("hasAvatar"),
            authorAvatarVersion = author.optInt("avatarVersion"),
            body = o.optString("body"), createdAt = o.optString("createdAt"),
            editedAt = o.optString("editedAt").ifBlank { null },
        )
    }

    /** Latest page, or only messages after/before a seq cursor. Polling
     *  with `afterSeq` is how the open chat stays live without a socket. */
    suspend fun messages(
        channelId: String, limit: Int = 50, afterSeq: Long? = null, beforeSeq: Long? = null,
    ): List<ChatMessage> {
        val encoded = URLEncoder.encode(channelId, "UTF-8")
        val query = StringBuilder("?limit=$limit")
        if (afterSeq != null) query.append("&after=$afterSeq")
        if (beforeSeq != null) query.append("&before=$beforeSeq")
        val arr = request("GET", "/api/channels/$encoded/messages$query")
            .optJSONArray("messages") ?: return emptyList()
        return List(arr.length()) { i -> chatMessage(arr.getJSONObject(i)) }
    }

    suspend fun sendMessage(channelId: String, body: String): ChatMessage {
        val encoded = URLEncoder.encode(channelId, "UTF-8")
        val r = request(
            "POST", "/api/channels/$encoded/messages",
            JSONObject().put("body", body.trim()),
        )
        return chatMessage(r.getJSONObject("message"))
    }

    suspend fun voiceToken(channelId: String): VoiceToken {
        val r = request("POST", "/api/voice/$channelId/token", JSONObject())
        return VoiceToken(r.getString("url"), r.getString("token"), r.optString("room"),
            r.optBoolean("canSpeak", true))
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
