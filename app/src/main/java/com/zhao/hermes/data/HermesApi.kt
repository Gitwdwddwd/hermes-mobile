package com.zhao.hermes.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

/**
 * Hermes dashboard / webapp 客户端。
 *
 * 认证流程（实测）：
 *  1. POST /auth/password-login  {username, password}  -> Set-Cookie 会话
 *  2. GET  /api/auth/ws-ticket                          -> 拿 ws 票据（暂不用）
 *
 * 会话列表：GET /api/sessions
 */
class HermesApi(private val server: Server) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Volatile
    private var cookie: String? = null

    private fun base(): String = server.baseUrl.trimEnd('/')

    /** 探测是否可达 */
    suspend fun ping(): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val t0 = System.currentTimeMillis()
            val req = Request.Builder().url("${base()}/api/auth/providers").get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                System.currentTimeMillis() - t0
            }
        }
    }

    /** 登录，成功后保存 cookie */
    suspend fun login(password: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            cookie?.let { if (it.isNotBlank()) return@runCatching Unit }
            val body = buildJsonObject {
                put("username", server.username)
                put("password", password)
            }.toString().toRequestBody("application/json".toMediaType())

            val req = Request.Builder()
                .url("${base()}/auth/password-login")
                .post(body)
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("登录失败 HTTP ${resp.code}")
                val cookies = resp.headers("Set-Cookie")
                if (cookies.isEmpty()) error("未拿到会话 cookie")
                cookie = cookies.joinToString("; ") { it.substringBefore(";") }
            }
        }
    }

    private fun authGet(path: String): Request.Builder {
        val b = Request.Builder().url("${base()}$path").get()
        cookie?.let { b.header("Cookie", it) }
        return b
    }

    /** 拉会话列表。不同版本端点略有差异，做多端点回退 */
    suspend fun fetchSessions(): Result<List<Session>> = withContext(Dispatchers.IO) {
        runCatching {
            val candidates = listOf("/api/sessions", "/api/chat/sessions", "/api/threads")
            var lastErr: String = "无可用端点"
            for (p in candidates) {
                try {
                    client.newCall(authGet(p).build()).execute().use { resp ->
                        if (!resp.isSuccessful) { lastErr = "HTTP ${resp.code} @$p"; return@use }
                        val text = resp.body?.string().orEmpty()
                        val parsed = parseSessions(text)
                        if (parsed.isNotEmpty()) return@runCatching parsed
                        lastErr = "空结果 @$p"
                    }
                } catch (e: Exception) {
                    lastErr = "${e.message} @$p"
                }
            }
            error(lastErr)
        }
    }

    /** 尽力解析：不依赖固定 schema，找数组里的 id/title/updated 之类字段 */
    private fun parseSessions(raw: String): List<Session> {
        val out = mutableListOf<Session>()
        val root = runCatching { json.parseToJsonElement(raw) }.getOrNull() ?: return out
        val arr = when (root) {
            is kotlinx.serialization.json.JsonArray -> root
            is JsonObject -> {
                val keys = listOf("sessions", "data", "items", "results")
                keys.firstNotNullOfOrNull { k ->
                    (root[k] as? kotlinx.serialization.json.JsonArray)
                } ?: return out
            }
            else -> return out
        }
        arr.forEach { el ->
            val o = el as? JsonObject ?: return@forEach
            fun s(vararg names: String): String {
                for (n in names) {
                    val v = (o[n] as? kotlinx.serialization.json.JsonPrimitive)?.content
                    if (!v.isNullOrBlank()) return v
                }
                return ""
            }
            val id = s("id", "session_id", "sessionId", "uuid", "key")
            if (id.isBlank()) return@forEach
            val title = s("title", "name", "summary").ifBlank { "无标题对话" }
            val agent = s("agent", "agent_name", "agentName", "profile", "bot").ifBlank { "主号" }
            val cnt = s("message_count", "messageCount", "messages").toIntOrNull() ?: 0
            out += Session(
                id = id,
                serverId = server.id,
                title = title,
                agentName = agent,
                day = s("updated_at", "updatedAt", "mtime", "time").ifBlank { "" },
                messageCount = cnt,
                unread = s("unread").equals("true", true)
            )
        }
        return out
    }

    /** 拉某个会话的消息 */
    suspend fun fetchMessages(sessionId: String): Result<List<Message>> = withContext(Dispatchers.IO) {
        runCatching {
            val paths = listOf(
                "/api/sessions/$sessionId/messages",
                "/api/chat/sessions/$sessionId/messages",
                "/api/sessions/$sessionId"
            )
            var lastErr = "无可用端点"
            for (p in paths) {
                try {
                    client.newCall(authGet(p).build()).execute().use { resp ->
                        if (!resp.isSuccessful) { lastErr = "HTTP ${resp.code} @$p"; return@use }
                        val text = resp.body?.string().orEmpty()
                        val msgs = parseMessages(text)
                        if (msgs.isNotEmpty()) return@runCatching msgs
                        lastErr = "空结果 @$p"
                    }
                } catch (e: Exception) { lastErr = "${e.message} @$p" }
            }
            error(lastErr)
        }
    }

    private fun parseMessages(raw: String): List<Message> {
        val out = mutableListOf<Message>()
        val root = runCatching { json.parseToJsonElement(raw) }.getOrNull() ?: return out
        val arr = when (root) {
            is kotlinx.serialization.json.JsonArray -> root
            is JsonObject -> listOf("messages", "data", "items", "history")
                .firstNotNullOfOrNull { k -> root[k] as? kotlinx.serialization.json.JsonArray }
                ?: return out
            else -> return out
        }
        arr.forEach { el ->
            val o = el as? JsonObject ?: return@forEach
            fun s(vararg n: String): String {
                for (k in n) {
                    val v = (o[k] as? kotlinx.serialization.json.JsonPrimitive)?.content
                    if (!v.isNullOrBlank()) return v
                }
                return ""
            }
            val role = s("role", "from", "sender").lowercase()
            val text = s("content", "text", "body", "message")
            if (text.isBlank()) return@forEach
            out += Message(
                role = when {
                    role.contains("user") || role.contains("me") || role.contains("human") -> "me"
                    role.contains("tool") -> "tool"
                    else -> "ai"
                },
                text = text,
                toolName = s("tool", "tool_name"),
                toolDetail = s("tool_detail", "detail")
            )
        }
        return out
    }

    /** 发消息 */
    suspend fun send(sessionId: String, text: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val body = buildJsonObject { put("message", text) }
                .toString().toRequestBody("application/json".toMediaType())
            val paths = listOf(
                "/api/sessions/$sessionId/message",
                "/api/chat/sessions/$sessionId/message",
                "/api/sessions/$sessionId/send"
            )
            var lastErr = "无可用端点"
            for (p in paths) {
                try {
                    val req = authGet(p).post(body).build()
                    client.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) return@runCatching Unit
                        lastErr = "HTTP ${resp.code} @$p"
                    }
                } catch (e: Exception) { lastErr = "${e.message} @$p" }
            }
            error(lastErr)
        }
    }
}
