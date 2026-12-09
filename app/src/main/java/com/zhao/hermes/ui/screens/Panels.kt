package com.zhao.hermes.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zhao.hermes.data.Session
import com.zhao.hermes.ui.UiState
import com.zhao.hermes.ui.components.C
import com.zhao.hermes.ui.theme.avatarColorOf

/** 侧边抽屉 */
@Composable
fun DrawerPanel(
    st: UiState,
    c: C,
    onClose: () -> Unit,
    onNewChat: () -> Unit,
    onOpen: (Session) -> Unit,
    onServer: () -> Unit,
    onToast: (String) -> Unit
) {
    Column(
        Modifier
            .width(300.dp)
            .fillMaxHeight()
            .background(c.bg)
            .padding(horizontal = 18.dp)
    ) {
        Spacer(Modifier.height(52.dp))

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.Dns, null, tint = c.text, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                st.curServer?.name ?: "未配置",
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.text
            )
            Spacer(Modifier.width(4.dp))
            Icon(
                Icons.Outlined.KeyboardArrowDown, null,
                tint = c.text2, modifier = Modifier.size(14.dp)
            )
        }

        Spacer(Modifier.height(16.dp))

        // 新建任务
        Row(
            Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(100))
                .background(c.card)
                .clickable { onNewChat(); onClose() },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.AddCircleOutline, null, tint = c.text, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(7.dp))
            Text("新建任务", fontSize = 14.sp, color = c.text)
        }

        Spacer(Modifier.height(22.dp))
        Text("最近", fontSize = 12.sp, color = c.text3)
        Spacer(Modifier.height(8.dp))

        st.sessions.take(6).forEach { s ->
            val av = avatarColorOf(s.agentName)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onOpen(s); onClose() }
                    .padding(vertical = 11.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(av.bg),
                    contentAlignment = Alignment.Center
                ) {
                    Text("·", fontSize = 12.sp, color = av.fg, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(9.dp))
                Text(
                    s.title, fontSize = 14.sp, color = c.text,
                    modifier = Modifier.weight(1f),
                    maxLines = 1
                )
                if (s.unread) {
                    Box(
                        Modifier
                            .size(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(c.unread)
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(
            "查看更多",
            fontSize = 13.sp,
            color = c.text2,
            modifier = Modifier
                .clickable { onToast("全部会话（待接）") }
                .padding(vertical = 11.dp, horizontal = 4.dp)
        )

        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
        Spacer(Modifier.height(14.dp))

        DItem(Icons.Outlined.Person, "助理", c) { onToast("助理（待接）") }
        DItem(Icons.Outlined.Dns, "自建服务器", c) { onServer() }

        Spacer(Modifier.weight(1f))
        Row(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("客户端 v1.0.0", fontSize = 11.sp, color = c.text3)
            Text("后端 v1.0.0", fontSize = 11.sp, color = c.text3)
        }
    }
}

@Composable
private fun DItem(icon: ImageVector, label: String, c: C, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = c.text2, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(9.dp))
        Text(label, fontSize = 14.sp, color = c.text)
    }
}

/** 服务器选择面板（底部弹出） */
@Composable
fun ServerPanel(
    st: UiState,
    c: C,
    onPick: (String) -> Unit,
    onEdit: (String) -> Unit
) {
    Column(Modifier.padding(horizontal = 16.dp)) {
        Box(
            Modifier
                .width(36.dp)
                .height(4.dp)
                .align(Alignment.CenterHorizontally)
                .clip(RoundedCornerShape(6.dp))
                .background(c.text3.copy(alpha = 0.4f))
        )
        Spacer(Modifier.height(16.dp))
        Text("选择服务器", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = c.text)
        Spacer(Modifier.height(3.dp))
        Text(
            "点一行填地址和密码。已选中的那台点一下就是进去编辑。",
            fontSize = 12.5.sp, color = c.text2, lineHeight = 18.sp
        )
        Spacer(Modifier.height(14.dp))

        st.servers.forEach { s ->
            val on = s.id == st.curServerId
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 9.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(c.card)
                    // 已选中的行 -> 进编辑；未选中 -> 切换
                    .clickable { if (on) onEdit(s.id) else onPick(s.id) }
                    .padding(13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (s.id == "home") c.accentSoft else c.card),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (s.id == "home") Icons.Outlined.Computer else Icons.Outlined.Dns,
                        null,
                        tint = if (s.id == "home") c.accent else c.text2,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.name, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = c.text)
                    Text(
                        s.baseUrl.ifBlank { "未填地址 · 点此设置" },
                        fontSize = 11.5.sp, color = c.text3, maxLines = 1
                    )
                    Text(
                        if (on) "● 当前使用 · 点此编辑" else "○ 点此切换",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (on) c.okTx else c.text3
                    )
                }
                if (on) {
                    Box(
                        Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(c.accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.Check, null,
                            tint = androidx.compose.ui.graphics.Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }
                // 一直显示铅笔，点它直接进编辑
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.seg)
                        .clickable { onEdit(s.id) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.Edit, null,
                        tint = c.text2, modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(2.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(c.card)
                .clickable { onEdit("new") }
                .padding(15.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.Add, null, tint = c.text2, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(7.dp))
            Text("添加服务器", fontSize = 13.5.sp, color = c.text2)
        }
        Spacer(Modifier.height(20.dp))
    }
}
