package com.zhao.hermes.data

import kotlinx.serialization.SerialName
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

/** 一个智能体 */
@Serializable
data class Agent(
    val id: String,
    val name: String,
    val count: Int = 0
)

/** 一条会话 */
@Serializable
data class Session(
    val id: String,
    val serverId: String,
    val title: String,
    val agentName: String,
    val day: String = "",
    val messageCount: Int = 0,
    val unread: Boolean = false,
    val cwd: String = ""
)

/** 消息角色 */
enum class Role { Me, Ai, Tool }

/** 一条消息 */
@Serializable
data class Message(
    val id: String = "",
    val role: String = "ai",
    val text: String = "",
    val toolName: String = "",
    val toolDetail: String = "",
    /** 语音时长（秒），0 表示文字消息 */
    val voiceSec: Int = 0,
    val ts: Long = 0L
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
