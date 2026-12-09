package com.zhao.hermes.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zhao.hermes.data.CronJob
import com.zhao.hermes.data.HermesApi
import com.zhao.hermes.data.Message
import com.zhao.hermes.data.Prefs
import com.zhao.hermes.data.Server
import com.zhao.hermes.data.Session
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 全局 UI 状态 */
data class UiState(
    val ready: Boolean = false,
    val dark: Boolean = false,
    val voiceMode: Boolean = false,

    val servers: List<Server> = emptyList(),
    val curServerId: String = "home",

    val sessions: List<Session> = emptyList(),
    val agents: List<String> = emptyList(),

    val query: String = "",
    val filterAgent: String = "all",
    val sortByName: Boolean = false,
    val showAgentFilter: Boolean = false,

    val curSession: Session? = null,
    val messages: List<Message> = emptyList(),

    val loading: Boolean = false,
    val sending: Boolean = false,
    val error: String? = null,
    val toast: String? = null,

    val cronJobs: List<CronJob> = emptyList(),

    /** 当前服务器已保存的密码长度，用于界面上核对（不显示明文） */
    val savedPwdLen: Int = 0
) {
    val curServer: Server?
        get() = servers.firstOrNull { it.id == curServerId }

    /** 过滤后的会话 */
    val visibleSessions: List<Session>
        get() {
            var out = sessions
            if (query.isNotBlank()) {
                val q = query.trim().lowercase()
                out = out.filter {
                    it.title.lowercase().contains(q) || it.agentName.lowercase().contains(q)
                }
            }
            if (filterAgent != "all") out = out.filter { it.agentName == filterAgent }
            if (sortByName) out = out.sortedBy { it.title }
            return out
        }
}

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = Prefs(app)
    private val _s = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _s.asStateFlow()

    private var api: HermesApi? = null
    private val apiCache = mutableMapOf<String, HermesApi>()

    init {
        viewModelScope.launch {
            val servers = prefs.loadServers()
            val curId = prefs.curServerId()
            val dark = prefs.dark()
            val voice = prefs.voiceMode()
            _s.update {
                it.copy(
                    ready = true, servers = servers, curServerId = curId,
                    dark = dark, voiceMode = voice,
                    cronJobs = demoCron()
                )
            }
            apiOf(servers.firstOrNull { s -> s.id == curId })
            refresh()
        }
    }

    private fun apiOf(server: Server?): HermesApi? {
        if (server == null || server.baseUrl.isBlank()) {
            api = null
            return null
        }
        return apiCache.getOrPut(server.id) { HermesApi(server) }.also { api = it }
    }

    // ---------- 基础 ----------
    fun toast(msg: String?) = _s.update { it.copy(toast = msg) }
    fun clearToast() = _s.update { it.copy(toast = null) }
    fun setDark(v: Boolean) {
        _s.update { it.copy(dark = v) }
        viewModelScope.launch { prefs.setDark(v) }
    }
    fun setVoiceMode(v: Boolean) {
        _s.update { it.copy(voiceMode = v) }
        viewModelScope.launch { prefs.setVoiceMode(v) }
    }

    // ---------- 服务器 ----------
    fun selectServer(id: String) {
        if (id == _s.value.curServerId) return
        _s.update {
            it.copy(
                curServerId = id,
                sessions = emptyList(),
                agents = emptyList(),
                curSession = null,
                messages = emptyList(),
                filterAgent = "all",
                query = ""
            )
        }
        viewModelScope.launch {
            prefs.setCurServer(id)
            apiOf(_s.value.servers.firstOrNull { it.id == id })
            refresh()
            toast("已切到 " + (_s.value.servers.firstOrNull { it.id == id }?.name ?: id))
        }
    }

    fun saveServer(server: Server, password: String?) {
        viewModelScope.launch {
            val list = _s.value.servers.toMutableList()
            val idx = list.indexOfFirst { it.id == server.id }
            if (idx >= 0) list[idx] = server else list.add(server)
            prefs.saveServers(list)
            if (!password.isNullOrBlank()) {
                prefs.setPassword(server.id, password)
            }
            _s.update { it.copy(savedPwdLen = prefs.passwordOf(server.id).length) }
            _s.update { it.copy(servers = list) }
            apiCache.remove(server.id)
            if (server.id == _s.value.curServerId) {
                apiOf(server)
                refresh()
            }
            toast("已保存")
        }
    }

    // ---------- 拉数据 ----------
    fun refresh() {
        val st = _s.value
        val srv = st.curServer
        if (srv == null) {
            _s.update { it.copy(error = "还没选服务器，点此去设置", loading = false) }
            return
        }
        if (srv.baseUrl.isBlank()) {
            _s.update { it.copy(error = "还没填服务器地址，点此去填", loading = false) }
            return
        }
        viewModelScope.launch {
            _s.update { it.copy(loading = true, error = null) }
            val a = api ?: apiOf(srv) ?: return@launch
            val pwd = prefs.passwordOf(srv.id)
            _s.update { it.copy(savedPwdLen = pwd.length) }

            // 先测可达
            val ping = a.ping()
            if (ping.isFailure) {
                _s.update {
                    it.copy(
                        loading = false,
                        error = "连不上 ${srv.name}\n${ping.exceptionOrNull()?.message ?: ""}"
                    )
                }
                return@launch
            }
            // 没密码时直接提示，避免后续请求全部失败
            if (pwd.isBlank()) {
                _s.update {
                    it.copy(
                        loading = false,
                        error = "还没填密码，点此去填（默认 hermes2026）"
                    )
                }
                return@launch
            }
            // 登录
            if (pwd.isNotBlank()) {
                val lg = a.login(pwd)
                if (lg.isFailure) {
                    _s.update {
                        it.copy(
                            loading = false,
                            error = "登录失败：${lg.exceptionOrNull()?.message ?: ""}"
                        )
                    }
                    return@launch
                }
            }
            // 会话
            val res = a.fetchSessions()
            res.onSuccess { list ->
                val agents = list.map { it.agentName }.distinct().sorted()
                _s.update {
                    it.copy(
                        sessions = list, agents = agents,
                        loading = false,
                        error = if (list.isEmpty()) "连上了，但这台机器上没有未归档的会话" else null
                    )
                }
            }.onFailure { e ->
                _s.update {
                    it.copy(loading = false, error = "读取会话失败：${e.message ?: ""}")
                }
            }
        }
    }

    // ---------- 筛选 ----------
    fun setQuery(q: String) = _s.update { it.copy(query = q) }
    fun toggleAgentFilter() = _s.update { it.copy(showAgentFilter = !it.showAgentFilter) }
    fun setFilterAgent(a: String) =
        _s.update { it.copy(filterAgent = if (it.filterAgent == a) "all" else a) }
    fun toggleSort() = _s.update { it.copy(sortByName = !it.sortByName) }
    fun clearFilter() = _s.update { it.copy(filterAgent = "all", sortByName = false) }

    // ---------- 会话 ----------
    fun openSession(s: Session) {
        _s.update { it.copy(curSession = s, messages = emptyList(), loading = true) }
        viewModelScope.launch {
            val a = api ?: return@launch
            a.fetchMessages(s.id)
                .onSuccess { m -> _s.update { it.copy(messages = m, loading = false) } }
                .onFailure { e ->
                    _s.update { it.copy(loading = false, error = "读取消息失败：${e.message}") }
                }
        }
    }

    fun closeSession() = _s.update { it.copy(curSession = null, messages = emptyList()) }

    fun send(text: String, voiceSec: Int = 0) {
        val st = _s.value
        val sess = st.curSession ?: return
        if (text.isBlank()) return

        // 先本地回显
        val local = Message(role = "me", text = text, voiceSec = voiceSec)
        _s.update {
            it.copy(messages = it.messages + local, sending = true)
        }

        viewModelScope.launch {
            val a = api
            if (a == null) {
                _s.update { it.copy(sending = false, toast = "还没连上服务器") }
                return@launch
            }
            val r = a.send(sess.id, text)
            if (r.isFailure) {
                _s.update {
                    it.copy(
                        sending = false,
                        toast = "发送失败：" + (r.exceptionOrNull()?.message ?: "")
                    )
                }
                return@launch
            }

            // 发出去了，开始轮询等 agent 回复（最多 90 秒）
            val before = st.messages.size
            var waited = 0
            while (waited < 90_000) {
                kotlinx.coroutines.delay(2000)
                waited += 2000
                val got = a.fetchMessages(sess.id)
                if (got.isSuccess) {
                    val m = got.getOrNull().orEmpty()
                    if (m.isNotEmpty()) _s.update { it.copy(messages = m) }
                    // 消息数比刚发出时多，说明已经在回
                    if (m.size > before + 1) {
                        // 再给它 4 秒把这一段说完
                        kotlinx.coroutines.delay(4000)
                        a.fetchMessages(sess.id).onSuccess { last ->
                            if (last.isNotEmpty()) _s.update { it.copy(messages = last) }
                        }
                        break
                    }
                }
            }
            _s.update { it.copy(sending = false) }
        }
    }

    /** 手动刷新当前会话的消息 */
    fun refreshMessages() {
        val sess = _s.value.curSession ?: return
        viewModelScope.launch {
            api?.fetchMessages(sess.id)?.onSuccess { m ->
                if (m.isNotEmpty()) _s.update { it.copy(messages = m) }
            }
        }
    }

    // ---------- 演示数据（无服务器时用来验证界面） ----------
    private fun demoCron() = listOf(
        CronJob(
            "1", "闲鱼新帖巡检",
            "每 2 小时扫一次 Nikon S2500/S3100 新帖，价格低于 ¥150 的挑出来",
            "每 2 小时", "今天跑了 6 次", "running", "运行中"
        ),
        CronJob(
            "2", "CCD 行情抓取",
            "每天 09:00 抓一次闲鱼成交价，生成当日行情简报",
            "每天 09:00", "3 小时前", "done", "已完成"
        ),
        CronJob(
            "3", "TikTok 墨西哥注册-验证码重试",
            "自动化记忆文件不存在（首次运行此任务），先读脚本确认用法",
            "单次", "78 天前", "paused", "已暂停"
        ),
        CronJob(
            "4", "Avito 佳能配件机监控",
            "请求太频繁，系统重试后仍未恢复，请稍后重试",
            "每天 09:00", "21 天前", "paused", "已暂停"
        )
    )
}
