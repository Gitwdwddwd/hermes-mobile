package com.zhao.hermes.data

import kotlinx.serialization.Serializable

/** 一台服务器 */
@Serializable
data class Server(
    val id: String,
    val name: String,
    val baseUrl: String,
    val username: String = "boss",
    val note: String = "",
    val lastOk: Boolean = true,
    val latencyMs: Int = 0
)

/** 一个智能体（来自 /api/profiles） */
@Serializable
data class Agent(
    val id: String,
    val name: String,
    val title: String = "",
    val desc: String = "",
    val count: Int = 0
)

/**
 * 一条会话。
 *
 * 字段对应 Hermes 的 /api/sessions 真实返回：
 *  - id / title / message_count / last_activity_at / unread / archived / hidden / session_key
 */
@Serializable
data class Session(
    val id: String,
    val serverId: String,
    val title: String,
    /** 智能体名，从 session_key 的 agent:XXX: 里提取 */
    val agentName: String = "",
    /** 原始 session_key，调试用 */
    val sessionKey: String = "",
    /** 最后活动时间（Unix 秒） */
    val lastActivity: Double = 0.0,
    /** 已格式化的相对时间，如「3 小时前」 */
    val day: String = "",
    val messageCount: Int = 0,
    val unread: Boolean = false,
    val cwd: String = "",
    /** preview 字段，Hermes 给的摘要 */
    val preview: String = ""
)

/** 消息角色 */
enum class Role { Me, Ai, Tool }

/** 一条消息，对应 /api/sessions/{id}/messages 的真实返回 */
@Serializable
data class Message(
    val id: String = "",
    /** me / ai / tool */
    val role: String = "ai",
    val text: String = "",
    val toolName: String = "",
    val toolDetail: String = "",
    /** 语音时长（秒），0 表示文字消息 */
    val voiceSec: Int = 0,
    val ts: Double = 0.0
)

/** 定时任务 */
@Serializable
data class CronJob(
    val id: String,
    val title: String,
    val desc: String,
    val schedule: String,
    val lastRun: String,
    val status: String,      // running / done / paused / fail
    val statusText: String
)

/** 看板统计 */
data class BoardStat(val value: String, val label: String, val delta: String, val warn: Boolean = false)
