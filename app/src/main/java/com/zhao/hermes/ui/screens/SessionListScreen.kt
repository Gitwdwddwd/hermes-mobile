package com.zhao.hermes.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zhao.hermes.data.Session
import com.zhao.hermes.ui.UiState
import com.zhao.hermes.ui.components.*
import com.zhao.hermes.ui.theme.avatarColorOf

@Composable
fun SessionListScreen(
    st: UiState,
    c: C,
    onMenu: () -> Unit,
    onServer: () -> Unit,
    onFilter: () -> Unit,
    onNewChat: () -> Unit,
    onQuery: (String) -> Unit,
    onOpen: (Session) -> Unit,
    onRetry: () -> Unit,
    onConfig: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        // ---------- 顶栏 ----------
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoundBtn(Icons.Outlined.Menu, c, onClick = onMenu)

            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Hermes",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.text
                )
                Spacer(Modifier.height(2.dp))
                // 服务器入口
                Row(
                    Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onServer)
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(if (st.error == null) c.live else c.warnTx)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        st.curServer?.name ?: "未配置",
                        fontSize = 11.sp,
                        color = c.text2,
                        maxLines = 1
                    )
                    Icon(
                        Icons.Outlined.KeyboardArrowDown, null,
                        tint = c.text2,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RoundBtn(Icons.Outlined.Tune, c, onClick = onFilter)
                RoundBtn(Icons.Outlined.Add, c, filled = true, onClick = onNewChat)
            }
        }

        // ---------- 搜索 ----------
        Row(
            Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .height(42.dp)
                .clip(RoundedCornerShape(100))
                .background(c.card)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.Search, null, tint = c.text3, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (st.query.isEmpty()) {
                    Text("搜索会话或智能体", fontSize = 13.5.sp, color = c.text3)
                }
                BasicTextField(
                    value = st.query,
                    onValueChange = onQuery,
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 13.5.sp, color = c.text),
                    cursorBrush = SolidColor(c.accent),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // ---------- 分段 ----------
        SegmentControl(
            listOf("对话", "结果"),
            selected = 0,
            c = c,
            modifier = Modifier.padding(horizontal = 16.dp),
            onSelect = { }
        )

        Spacer(Modifier.height(12.dp))

        // ---------- 错误提示 ----------
        if (st.error != null) {
            Column(
                Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.warnBg)
                    .padding(14.dp)
            ) {
                Text(
                    st.error,
                    fontSize = 12.5.sp,
                    color = c.warnTx,
                    lineHeight = 19.sp
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // 需要填地址/密码时，直接进设置
                    val needConfig = st.error.contains("去填") || st.error.contains("去设置")
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(100))
                            .background(c.warnTx)
                            .clickable { if (needConfig) onConfig() else onRetry() }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            if (needConfig) "去设置" else "重试",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = androidx.compose.ui.graphics.Color.White
                        )
                    }
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(100))
                            .clickable(onClick = onConfig)
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text("服务器设置", fontSize = 12.5.sp, color = c.warnTx)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        // ---------- 列表 ----------
        val list = st.visibleSessions
        if (st.loading && st.sessions.isEmpty()) {
            // 首次加载：转圈
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    color = c.accent,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(28.dp)
                )
            }
        } else if (list.isEmpty()) {
            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    when {
                        st.query.isNotBlank() -> "没有匹配的会话"
                        st.error != null -> ""
                        else -> "这台机器上还没有会话"
                    },
                    fontSize = 13.5.sp,
                    color = c.text3
                )
                if (st.error == null) {
                    Spacer(Modifier.height(12.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(100))
                            .background(c.card)
                            .clickable(onClick = onRetry)
                            .padding(horizontal = 18.dp, vertical = 9.dp)
                    ) {
                        Text("刷新", fontSize = 13.sp, color = c.text)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    // 顶部一行：会话数 + 刷新
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${list.size} 个会话",
                            fontSize = 11.5.sp,
                            color = c.text3,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "刷新",
                            fontSize = 12.sp,
                            color = c.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onRetry)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                items(list, key = { it.id }) { s ->
                    SessionCard(s, c) { onOpen(s) }
                }
            }
        }

        // ---------- 底部输入（首页快捷发起） ----------
        HomeComposer(c, st.voiceMode)
    }
}

@Composable
private fun SessionCard(s: Session, c: C, onClick: () -> Unit) {
    val av = avatarColorOf(s.agentName)
    SoftCard(c = c, onClick = onClick, padding = PaddingValues(13.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // 圆角处方头像
            Box(
                Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(av.bg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "···",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = av.fg
                )
            }
            Spacer(Modifier.width(12.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    s.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    s.agentName,
                    fontSize = 12.sp,
                    color = c.text2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(10.dp))

            Column(horizontalAlignment = Alignment.End) {
                if (s.day.isNotBlank()) {
                    Text(s.day, fontSize = 11.5.sp, color = c.text3)
                }
                if (s.messageCount > 0) {
                    Spacer(Modifier.height(3.dp))
                    Text("${s.messageCount} 条", fontSize = 11.sp, color = c.text3)
                }
                if (s.unread) {
                    Spacer(Modifier.height(5.dp))
                    Box(
                        Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(c.unread)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeComposer(c: C, voiceMode: Boolean) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp)
            .height(52.dp)
            .clip(RoundedCornerShape(100))
            .background(c.card)
            .padding(start = 16.dp, end = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            if (voiceMode) Icons.Outlined.Keyboard else Icons.Outlined.Mic,
            null, tint = c.text2, modifier = Modifier.size(19.dp)
        )
        Spacer(Modifier.width(10.dp))
        if (voiceMode) {
            Box(
                Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(RoundedCornerShape(100))
                    .background(c.seg),
                contentAlignment = Alignment.Center
            ) {
                Text("按住 说话", fontSize = 13.5.sp, color = c.text)
            }
        } else {
            Text("发消息…", fontSize = 14.sp, color = c.text3, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.width(6.dp))
        Box(
            Modifier
                .size(36.dp)
                .clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.Add, null, tint = c.text, modifier = Modifier.size(19.dp))
        }
    }
}
