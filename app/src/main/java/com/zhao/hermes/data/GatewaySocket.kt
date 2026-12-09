package com.zhao.hermes.data

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * Hermes 的 WebSocket JSON-RPC 客户端。
 *
 * 实测协议（2026-12-09 抓包确认）：
 *
 *   1. POST /api/auth/ws-ticket  (带登录 cookie)  -> {"ticket":"...","ttl_seconds":30}
 *   2. 连 wss://host/api/ws?native_dial=browser
 *        Header  Cookie: <登录 cookie>
 *        子协议  "hermes-gateway-v1", "hermes-gateway-ticket.<ticket>"
 *   3. 帧格式 JSON-RPC 2.0：
 *        {"jsonrpc":"2.0","id":1,"method":"prompt.submit",
 *         "params":{"session_id":"local-...","text":"内容",
 *                   "submission_id":"<uuid4>","clarify_batch":true}}
 *
 * 发消息就靠 prompt.submit 这一个方法。
 */
class GatewaySocket(
    private val server: Server,
    private val cookieProvider: () -> String?,
    private val onEvent: (method: String, params: JsonObject) -> Unit = { _, _ -> }
) {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS)   // WebSocket 不设读超时
        .pingInterval(25, TimeUnit.SECONDS)
        .build()

    private val idGen = AtomicInteger(1)
    private val pending = ConcurrentHashMap<Int, CompletableDeferred<JsonObject>>()

    @Volatile private var ws: WebSocket? = null
    @Volatile private var connected = false

    private fun httpBase(): String = server.baseUrl.trimEnd('/')

    private fun wsUrl(): String {
        val b = httpBase()
        return when {
            b.startsWith("https://") -> b.replaceFirst("https://", "wss://")
            b.startsWith("http://") -> b.replaceFirst("http://", "ws://")
            else -> "wss://$b"
        } + "/api/ws?native_dial=browser"
    }

    /** 拿一次性票据 */
    private suspend fun mintTicket(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cookie = cookieProvider() ?: error("未登录")
            val req = Request.Builder()
                .url("${httpBase()}/api/auth/ws-ticket")
                .post("".toRequestBody("application/json".toMediaType()))
                .header("Cookie", cookie)
                .build()
            client.newCall(req).execute().use { r ->
                val body = r.body?.string().orEmpty()
                if (!r.isSuccessful) error("取票据失败 HTTP ${r.code} ${body.take(120)}")
                val t = (json.parseToJsonElement(body) as? JsonObject)
                    ?.get("ticket")?.jsonPrimitive?.content
                if (t.isNullOrBlank()) error("票据为空")
                t
            }
        }
    }

    /** 建立连接（幂等，已连则直接返回） */
    suspend fun connect(): Result<Unit> = withContext(Dispatchers.IO) {
        if (connected && ws != null) return@withContext Result.success(Unit)
        runCatching {
            val cookie = cookieProvider() ?: error("未登录")
            val ticket = mintTicket().getOrThrow()

            val req = Request.Builder()
                .url(wsUrl())
                .header("Cookie", cookie)
                // OkHttp 会把这个头原样带到握手请求里
                .header("Sec-WebSocket-Protocol", "hermes-gateway-v1, hermes-gateway-ticket.$ticket")
                .build()

            val d = CompletableDeferred<Boolean>()
            val socket = client.newWebSocket(req, object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    connected = true
                    if (!d.isCompleted) d.complete(true)
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    handleFrame(text)
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    connected = false
                    ws = null
                    if (!d.isCompleted) d.complete(false)
                    // 让所有等待中的调用立即失败，避免卡住
                    pending.forEach { (_, def) ->
                        def.complete(buildJsonObject { put("error", t.message ?: "连接失败") })
                    }
                    pending.clear()
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    connected = false
                    ws = null
                }
            })
            ws = socket

            val ok = withTimeoutOrNull(15_000) { d.await() } ?: false
            if (!ok) error("WebSocket 连接失败（票据或子协议被拒）")
        }
    }

    private fun handleFrame(text: String) {
        val o = runCatching { json.parseToJsonElement(text) as? JsonObject }.getOrNull() ?: return
        // 有 id 的是我们发出的调用响应
        val id = (o["id"] as? JsonPrimitive)?.content?.toIntOrNull()
        if (id != null) {
            pending.remove(id)?.complete(o)
            return
        }
        // 无 id 的是服务端推送事件
        val method = (o["method"] as? JsonPrimitive)?.content ?: return
        val params = o["params"] as? JsonObject ?: buildJsonObject { }
        runCatching { onEvent(method, params) }
    }

    /** 调用一个 RPC 方法，等对应 id 的响应 */
    suspend fun call(method: String, params: JsonObject = buildJsonObject { }): Result<JsonObject> =
        withContext(Dispatchers.IO) {
            val c = connect()
            if (c.isFailure) return@withContext Result.failure(c.exceptionOrNull() ?: Exception("连接失败"))

            val id = idGen.getAndIncrement()
            val def = CompletableDeferred<JsonObject>()
            pending[id] = def

            val frame = buildJsonObject {
                put("jsonrpc", "2.0")
                put("id", id)
                put("method", method)
                put("params", params)
            }.toString()

            val socket = ws
            if (socket == null || !socket.send(frame)) {
                pending.remove(id)
                return@withContext Result.failure(IllegalStateException("发送失败，连接已断"))
            }

            val resp = withTimeoutOrNull(30_000) { def.await() }
            pending.remove(id)
            if (resp == null) Result.failure(IllegalStateException("调用 $method 超时"))
            else Result.success(resp)
        }

    /** 已 resume 过的会话，避免每次重复订阅 */
    private val resumed = ConcurrentHashMap<String, Boolean>()

    /**
     * 订阅/恢复一个会话。
     *
     * 实测：直接 prompt.submit 会被拒，返回
     *   {"error":{"code":4001,"message":"permission_denied",
     *             "data":{"field":"subscription","detail":"resume required"}}}
     * 必须先 session.resume 才能往这个会话发消息。
     */
    suspend fun resumeSession(sessionId: String): Result<Unit> {
        if (resumed[sessionId] == true) return Result.success(Unit)
        val params = buildJsonObject { put("session_id", sessionId) }
        return call("session.resume", params).map { resp ->
            val err = resp["error"]
            if (err != null) {
                val msg = (err as? JsonObject)?.get("message")?.jsonPrimitive?.content
                    ?: err.toString()
                throw IllegalStateException("恢复会话失败：$msg")
            }
            resumed[sessionId] = true
            Unit
        }
    }

    /**
     * 发消息：先 session.resume，再 prompt.submit。
     * 成功返回 admission_id（服务端已受理）。
     */
    suspend fun submitPrompt(sessionId: String, text: String): Result<Unit> {
        // 第一步：订阅
        resumeSession(sessionId).onFailure {
            return Result.failure(it)
        }

        // 第二步：提交
        val params = buildJsonObject {
            put("session_id", sessionId)
            put("text", text)
            put("submission_id", UUID.randomUUID().toString())
            put("clarify_batch", true)
        }
        return call("prompt.submit", params).map { resp ->
            val err = resp["error"]
            if (err != null) {
                val o = err as? JsonObject
                val msg = o?.get("message")?.jsonPrimitive?.content ?: err.toString()
                val detail = ((o?.get("data") as? JsonObject)
                    ?.get("detail"))?.jsonPrimitive?.content
                throw IllegalStateException(
                    if (detail != null) "$msg（$detail）" else msg
                )
            }
            Unit
        }
    }

    fun close() {
        runCatching { ws?.close(1000, "bye") }
        ws = null
        connected = false
    }
}
