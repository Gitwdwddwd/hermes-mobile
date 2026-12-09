package com.zhao.hermes.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.ds by preferencesDataStore("hermes_prefs")

/**
 * 本地配置持久化：服务器列表、当前服务器、密码、深色模式。
 * 密码用 Android 的 DataStore 明文保存 —— 只在应用私有目录，其他 App 读不到。
 */
class Prefs(private val ctx: Context) {

    private val json = Json { ignoreUnknownKeys = true; prettyPrint = false }

    companion object {
        val SERVERS = stringPreferencesKey("servers")
        val CUR_SERVER = stringPreferencesKey("cur_server")
        val PASSWORDS = stringPreferencesKey("passwords")
        val DARK = stringPreferencesKey("dark")
        val VOICE_MODE = stringPreferencesKey("voice_mode")
    }

    suspend fun loadServers(): List<Server> = runCatching {
        val raw = ctx.ds.data.first()[SERVERS] ?: return@runCatching defaultServers()
        json.decodeFromString(ListSerializer(Server.serializer()), raw)
    }.getOrElse { defaultServers() }

    suspend fun saveServers(list: List<Server>) {
        ctx.ds.edit {
            it[SERVERS] = json.encodeToString(ListSerializer(Server.serializer()), list)
        }
    }

    suspend fun curServerId(): String =
        ctx.ds.data.first()[CUR_SERVER] ?: "home"

    suspend fun setCurServer(id: String) {
        ctx.ds.edit { it[CUR_SERVER] = id }
    }

    suspend fun passwordOf(serverId: String): String = runCatching {
        val raw = ctx.ds.data.first()[PASSWORDS].orEmpty()
        if (raw.isBlank()) return@runCatching ""
        val m = json.decodeFromString<Map<String, String>>(raw)
        m[serverId] ?: ""
    }.getOrElse { "" }

    suspend fun setPassword(serverId: String, pwd: String) {
        val cur = runCatching {
            json.decodeFromString<Map<String, String>>(
                ctx.ds.data.first()[PASSWORDS].orEmpty().ifBlank { "{}" }
            )
        }.getOrElse { emptyMap() }.toMutableMap()
        cur[serverId] = pwd
        ctx.ds.edit { it[PASSWORDS] = json.encodeToString(cur) }
    }

    suspend fun dark(): Boolean = ctx.ds.data.first()[DARK] == "1"
    suspend fun setDark(v: Boolean) { ctx.ds.edit { it[DARK] = if (v) "1" else "0" } }

    suspend fun voiceMode(): Boolean = ctx.ds.data.first()[VOICE_MODE] == "1"
    suspend fun setVoiceMode(v: Boolean) { ctx.ds.edit { it[VOICE_MODE] = if (v) "1" else "0" } }

    private fun defaultServers() = listOf(
        Server(
            id = "home",
            name = "家里电脑",
            // 预置当前隧道地址；地址会变，变了在 App 里改
            baseUrl = "https://printed-cursor-causes-issues.trycloudflare.com",
            note = "笔记本 · 关机就断"
        ),
        Server(
            id = "cloud",
            name = "云端香港",
            baseUrl = "https://hermes.ccdweixiu.fun",
            note = "阿里云 · 7×24"
        )
    )
}
