package com.zhao.hermes.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * Hermes dashboard 客户端。
 *
 * 所有端点与字段都来自实际抓包（2026-12-09 实测）：
 *
 *   POST /auth/password-login   {"provider":"basic","username":...,"password":...}
 *        -> 200 {"ok":true} + Set-Cookie: __Host-hermes_session_at=...
 *        注意：必须带 provider，否则 422
 *
 *   GET  /api/sessions          -> {"sessions":[{id,title,message_count,last_activity_at,session_key,unread,...}]}
 *   GET  /api/sessions/{id}/messages -> {"messages":[{role,content,tool_name,timestamp,...}]}
 *   GET  /api/profiles          -> {"profiles":[{name,display_name,bot_title,description,...}]}
 *
 *   发消息走 WebSocket：POST /api/webapp/socket-ticket -> ticket，再连 /api/ws
 *   这里暂未实现，发送会返回明确提示。
 */
class HermesApi(private val server: Server) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Volatile
    private var cookie: String? = null

    /** 供 WebSocket 层复用登录态 */
    fun cookieForSocket(): String? = cookie

    /**
     * 清洗用户输入。
     * 实测：密码尾部多一个空格 -> 401 Invalid credentials。
     * 中文输入法还容易混入全角空格和零宽字符，一并去掉。
     */
    private fun clean(raw: String): String =
        raw.replace("\u3000", "")      // 全角空格
           .replace("\u200B", "")      // 零宽空格
           .replace("\uFEFF", "")      // BOM
           .trim()

    private fun base(): String = server.baseUrl.trimEnd('/')

    private fun str(o: JsonObject, vararg names: String): String {
        for (n in names) {
            val v = (o[n] as? JsonPrimitive)?.content
            if (!v.isNullOrBlank() && v != "null") return v
        }
        return ""
    }

    private fun num(o: JsonObject, vararg names: String): Double {
        for (n in names) {
            val p = o[n] as? JsonPrimitive ?: continue
            p.content.toDoubleOrNull()?.let { return it }
        }
        return 0.0
    }

    private fun bool(o: JsonObject, name: String): Boolean {
        val p = o[name] as? JsonPrimitive ?: return false
        return p.content.equals("true", true) || p.content == "1"
    }

    /** 测速 */
    suspend fun ping(): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val t0 = System.currentTimeMillis()
            client.newCall(Request.Builder().url("${base()}/api/auth/providers").get().build())
                .execute().use { r ->
                    if (!r.isSuccessful) error("HTTP ${r.code}")
                    System.currentTimeMillis() - t0
                }
        }
    }

    /**
     * 登录。实测必须带 provider 字段，否则 422。
     * provider 名从 /api/auth/providers 动态取，避免写死。
     */
    suspend fun login(password: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (!cookie.isNullOrBlank()) return@runCatching Unit

            val provider = runCatching {
                client.newCall(
                    Request.Builder().url("${base()}/api/auth/providers").get().build()
                ).execute().use { r ->
                    val body = r.body?.string().orEmpty()
                    val root = json.parseToJsonElement(body) as? JsonObject
                    val arr = root?.get("providers") as? JsonArray
                    ((arr?.firstOrNull() as? JsonObject)?.let { str(it, "name") }) ?: "basic"
                }
            }.getOrDefault("basic")

            val user2 = clean(server.username).ifBlank { "boss" }
            val pass2 = clean(password)

            val payload = buildJsonObject {
                put("provider", provider)
                put("username", user2)
                put("password", pass2)
            }.toString().toRequestBody("application/json".toMediaType())

            client.newCall(
                Request.Builder()
                    .url("${base()}/auth/password-login")
                    .post(payload)
                    .build()
            ).execute().use { r ->
                val body = r.body?.string().orEmpty()
                if (!r.isSuccessful) {
                    error("HTTP ${r.code} ${body.take(160)}")
                }
                val cookies = r.headers("Set-Cookie")
                if (cookies.isEmpty()) error("登录成功但没拿到 cookie")
                cookie = cookies.joinToString("; ") { it.substringBefore(";").trim() }
            }
        }
    }

    private fun authGet(path: String): Request.Builder {
        val b = Request.Builder().url("${base()}$path").get()
        cookie?.let { b.header("Cookie", it) }
        return b
    }

    // ---------------- 会话 ----------------

    suspend fun fetchSessions(): Result<List<Session>> = withContext(Dispatchers.IO) {
        runCatching {
            client.newCall(authGet("/api/sessions").build()).execute().use { r ->
                val body = r.body?.string().orEmpty()
                if (!r.isSuccessful) error("HTTP ${r.code} ${body.take(120)}")
                parseSessions(body)
            }
        }
    }

    private fun parseSessions(raw: String): List<Session> {
        val out = mutableListOf<Session>()
        val root = runCatching { json.parseToJsonElement(raw) as? JsonObject }.getOrNull()
            ?: return out
        val arr = root["sessions"] as? JsonArray ?: return out

        val now = System.currentTimeMillis() / 1000.0
        arr.forEach { el ->
            val o = el as? JsonObject ?: return@forEach
            if (bool(o, "archived") || bool(o, "hidden")) return@forEach

            val id = str(o, "id")
            if (id.isBlank()) return@forEach

            val key = str(o, "session_key")
            // session_key 形如 agent:main:local:dm:local-xxx，第二段是智能体
            val agentFromKey = key.split(":").getOrNull(1).orEmpty()
            val profile = str(o, "profile_name", "profile")
            val agentName = when {
                agentFromKey.isNotBlank() && agentFromKey != "main" -> agentFromKey
                profile.isNotBlank() -> profile
                else -> "主号"
            }

            val ts = num(o, "last_activity_at", "last_active", "started_at")
            out += Session(
                id = id,
                serverId = server.id,
                title = str(o, "title").ifBlank { "无标题" },
                agentName = agentName,
                sessionKey = key,
                lastActivity = ts,
                day = relTime(now - ts),
                messageCount = num(o, "message_count").toInt(),
                unread = bool(o, "unread"),
                cwd = str(o, "cwd"),
                preview = str(o, "preview")
            )
        }
        return out.sortedByDescending { it.lastActivity }
    }

    // ---------------- 消息 ----------------

    suspend fun fetchMessages(sessionId: String): Result<List<Message>> = withContext(Dispatchers.IO) {
        runCatching {
            client.newCall(authGet("/api/sessions/$sessionId/messages?limit=500").build())
                .execute().use { r ->
                    val body = r.body?.string().orEmpty()
                    if (!r.isSuccessful) error("HTTP ${r.code} ${body.take(120)}")
                    parseMessages(body)
                }
        }
    }

    private fun parseMessages(raw: String): List<Message> {
        val out = mutableListOf<Message>()
        val root = runCatching { json.parseToJsonElement(raw) as? JsonObject }.getOrNull()
            ?: return out
        val arr = root["messages"] as? JsonArray ?: return out

        arr.forEach { el ->
            val o = el as? JsonObject ?: return@forEach
            val roleRaw = str(o, "role").lowercase()
            val content = str(o, "content")
            val toolName = str(o, "tool_name")
            val ts = num(o, "timestamp")

            when {
                roleRaw == "tool" -> {
                    out += Message(
                        role = "tool",
                        toolName = toolName.ifBlank { "工具" },
                        toolDetail = summarizeTool(content),
                        ts = ts
                    )
                }

                roleRaw == "user" -> {
                    if (content.isBlank()) return@forEach
                    out += Message(role = "me", text = cleanUserText(content), ts = ts)
                }

                roleRaw == "assistant" -> {
                    if (content.isBlank()) return@forEach
                    out += Message(role = "ai", text = content, ts = ts)
                }

                else -> {
                    if (content.isNotBlank()) {
                        out += Message(role = "ai", text = content, ts = ts)
                    }
                }
            }
        }
        return out
    }

    /** tool 的 content 是 JSON，压成一行摘要 */
    private fun summarizeTool(content: String): String {
        if (content.isBlank()) return ""
        val flat = content.replace(Regex("\\s+"), " ").trim()
        return if (flat.length <= 90) flat else flat.take(90) + "…"
    }

    /** 用户消息里可能混入系统注入的 skill 提示，去掉头部方括号段 */
    private fun cleanUserText(t: String): String {
        val s = t.trim()
        if (s.startsWith("[IMPORTANT") || s.startsWith("[System")) {
            val idx = s.indexOf("]\n")
            if (idx in 1..600) return s.substring(idx + 2).trim().ifBlank { s.take(200) }
            val idx2 = s.indexOf(']')
            if (idx2 in 1..600) return s.substring(idx2 + 1).trim().ifBlank { s.take(200) }
        }
        return s
    }

    // ---------------- 智能体 ----------------

    suspend fun fetchProfiles(): Result<List<Agent>> = withContext(Dispatchers.IO) {
        runCatching {
            client.newCall(authGet("/api/profiles").build()).execute().use { r ->
                val body = r.body?.string().orEmpty()
                if (!r.isSuccessful) error("HTTP ${r.code}")
                val root = json.parseToJsonElement(body) as? JsonObject ?: return@runCatching emptyList()
                val arr = root["profiles"] as? JsonArray ?: return@runCatching emptyList()
                arr.mapNotNull { el ->
                    val o = el as? JsonObject ?: return@mapNotNull null
                    val name = str(o, "name")
                    if (name.isBlank()) return@mapNotNull null
                    Agent(
                        id = name,
                        name = str(o, "bot_title").ifBlank {
                            str(o, "display_name").ifBlank { name }
                        },
                        title = str(o, "display_name"),
                        desc = str(o, "description")
                    )
                }
            }
        }
    }

    // ---------------- 发送 ----------------

    /** 懒建的 WebSocket 连接，用于发消息 */
    private var socket: GatewaySocket? = null

    private fun socketOf(): GatewaySocket =
        socket ?: GatewaySocket(server, { cookie }).also { socket = it }

    /**
     * 发消息。走 WebSocket 的 prompt.submit（实测唯一路径）。
     */
    suspend fun send(sessionId: String, text: String): Result<Unit> {
        if (cookie.isNullOrBlank()) {
            return Result.failure(IllegalStateException("还没登录，先填密码"))
        }
        return socketOf().submitPrompt(sessionId, text)
    }

    fun closeSocket() {
        runCatching { socket?.close() }
        socket = null
    }
}

/** Unix 秒差 -> 「刚刚 / 5 分 / 3 小时 / 2 天 / 12/03」 */
fun relTime(diffSec: Double): String {
    if (diffSec <= 0) return "刚刚"
    val s = diffSec.toLong()
    return when {
        s < 60 -> "刚刚"
        s < 3600 -> "${s / 60} 分"
        s < 86400 -> "${s / 3600} 小时"
        s < 86400 * 30 -> "${s / 86400} 天"
        else -> {
            val d = java.util.Date((System.currentTimeMillis() / 1000 - s) * 1000)
            java.text.SimpleDateFormat("MM/dd", java.util.Locale.CHINA).format(d)
        }
    }
}
