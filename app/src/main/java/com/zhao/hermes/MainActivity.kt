package com.zhao.hermes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zhao.hermes.data.Server
import com.zhao.hermes.ui.MainViewModel
import com.zhao.hermes.ui.components.C
import com.zhao.hermes.ui.components.colorsOf
import com.zhao.hermes.ui.screens.*
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { App() }
    }
}

private enum class Tab { Chat, Cron, Find, Me }

@Composable
private fun App(vm: MainViewModel = viewModel()) {
    val st by vm.state.collectAsStateWithLifecycle()
    val c = colorsOf(st.dark)

    var tab by remember { mutableStateOf(Tab.Chat) }
    var drawerOpen by remember { mutableStateOf(false) }
    var serverPanel by remember { mutableStateOf(false) }
    var filterOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Server?>(null) }

    // toast 自动消失
    LaunchedEffect(st.toast) {
        if (st.toast != null) {
            delay(1800)
            vm.clearToast()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // ---------- 主内容 ----------
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                when {
                    editing != null -> ServerEditScreen(
                        server = editing!!,
                        savedPwdLen = st.savedPwdLen,
                        c = c,
                        onBack = { editing = null },
                        onSave = { s, pwd ->
                            vm.saveServer(s, pwd)
                            editing = null
                        }
                    )

                    st.curSession != null -> ChatScreen(
                        session = st.curSession!!,
                        messages = st.messages,
                        sending = st.sending,
                        serverName = st.curServer?.name ?: "",
                        voiceMode = st.voiceMode,
                        c = c,
                        onBack = {
                            vm.closeSession()
                            vm.refresh()   // 返回列表时刷一次，标题/条数会更新
                        },
                        onSend = { t, sec -> vm.send(t, sec) },
                        onRefresh = { vm.refreshMessages() }
                    )

                    tab == Tab.Chat -> SessionListScreen(
                        st = st, c = c,
                        onMenu = { drawerOpen = true },
                        onServer = { serverPanel = true },
                        onFilter = { filterOpen = true },
                        onNewChat = { vm.toast("新建对话（点会话内的输入框可发消息）") },
                        onQuery = { vm.setQuery(it) },
                        onOpen = { vm.openSession(it) },
                        onRetry = { vm.refresh() },
                        // 「去设置」直接打开当前服务器的编辑页，省掉中间那层面板
                        onConfig = {
                            editing = st.servers.firstOrNull { it.id == st.curServerId }
                                ?: st.servers.firstOrNull()
                                ?: Server(id = "home", name = "家里电脑", baseUrl = "")
                        }
                    )

                    tab == Tab.Cron -> CronScreen(st.cronJobs, c) { vm.toast(it) }

                    tab == Tab.Find -> FindScreen(c) { vm.toast(it) }

                    else -> SettingsScreen(
                        st = st, c = c,
                        onMenu = { drawerOpen = true },
                        onServer = { serverPanel = true },
                        onDark = { vm.setDark(it) },
                        onToast = { vm.toast(it) }
                    )
                }
            }

            // 只在列表页显示底部 tab
            if (st.curSession == null && editing == null) {
                BottomTabs(tab, c) { tab = it }
            }
        }

        // ---------- 抽屉 ----------
        if (drawerOpen) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.3f))
                    .clickable { drawerOpen = false }
            )
            DrawerPanel(
                st = st, c = c,
                onClose = { drawerOpen = false },
                onNewChat = { vm.toast("新建任务（待接）") },
                onOpen = { vm.openSession(it); tab = Tab.Chat },
                onServer = { drawerOpen = false; serverPanel = true },
                onToast = { vm.toast(it) }
            )
        }

        // ---------- 服务器面板 ----------
        if (serverPanel) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f))
                    .clickable { serverPanel = false }
            )
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp, 24.dp, 0.dp, 0.dp))
                    .background(c.bg)
                    .padding(top = 10.dp, bottom = 8.dp)
            ) {
                ServerPanel(
                    st = st, c = c,
                    onPick = { id -> vm.selectServer(id); serverPanel = false },
                    onEdit = { id ->
                        serverPanel = false
                        editing = if (id == "new") {
                            Server(id = "s" + System.currentTimeMillis(), name = "", baseUrl = "")
                        } else {
                            st.servers.firstOrNull { it.id == id }
                                ?: Server(id = id, name = id, baseUrl = "")
                        }
                    }
                )
            }
        }

        // ---------- 筛选面板 ----------
        if (filterOpen) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.08f))
                    .clickable { filterOpen = false; vm.toggleAgentFilter() }
            )
            FilterPanel(st, c, Modifier.align(Alignment.TopEnd)) {
                filterOpen = false
                vm.toggleAgentFilter()
            }
        }

        // ---------- Toast ----------
        if (st.toast != null) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 120.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xEE1A1A1A))
                    .padding(horizontal = 16.dp, vertical = 9.dp)
            ) {
                Text(st.toast!!, fontSize = 12.5.sp, color = Color.White)
            }
        }
    }
}

@Composable
private fun BottomTabs(cur: Tab, c: C, onPick: (Tab) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(58.dp)
            .background(c.bg),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TabItem("对话", Icons.Outlined.ChatBubbleOutline, cur == Tab.Chat, c) { onPick(Tab.Chat) }
        TabItem("定时任务", Icons.Outlined.Schedule, cur == Tab.Cron, c) { onPick(Tab.Cron) }
        TabItem("发现", Icons.Outlined.Explore, cur == Tab.Find, c) { onPick(Tab.Find) }
        TabItem("我的", Icons.Outlined.PersonOutline, cur == Tab.Me, c) { onPick(Tab.Me) }
    }
}

@Composable
private fun RowScope.TabItem(label: String, icon: ImageVector, on: Boolean, c: C, onClick: () -> Unit) {
    Column(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            icon, null,
            tint = if (on) c.text else c.text3,
            modifier = Modifier.size(21.dp)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (on) c.text else c.text3
        )
    }
}

@Composable
fun FindScreen(c: C, onToast: (String) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("发现", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = c.text)
        }
        Column(Modifier.padding(horizontal = 16.dp)) {
            listOf(
                Triple(Icons.Outlined.AutoAwesome, "技能", "12 个已装"),
                Triple(Icons.Outlined.Extension, "插件", "4 个已连"),
                Triple(Icons.Outlined.Psychology, "记忆", "2.8 GB"),
                Triple(Icons.Outlined.Description, "运行日志", "")
            ).forEach { (ic, name, val_) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(c.card)
                        .clickable { onToast("$name（待接）") }
                        .padding(horizontal = 16.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(ic, null, tint = c.text2, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(name, fontSize = 14.5.sp, color = c.text, modifier = Modifier.weight(1f))
                    if (val_.isNotBlank()) Text(val_, fontSize = 13.sp, color = c.text2)
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}
