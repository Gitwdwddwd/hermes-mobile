package com.zhao.hermes.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.zhao.hermes.ui.UiState
import com.zhao.hermes.ui.components.C
import com.zhao.hermes.ui.components.RoundBtn
import com.zhao.hermes.ui.components.ToggleSwitch

@Composable
fun SettingsScreen(
    st: UiState,
    c: C,
    onMenu: () -> Unit,
    onServer: () -> Unit,
    onDark: (Boolean) -> Unit,
    onToast: (String) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoundBtn(Icons.Outlined.Menu, c, onClick = onMenu)
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text("设置", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = c.text)
            }
            Spacer(Modifier.width(36.dp))
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            // 第一组：智能体 / 自建服务器
            Group(c) {
                RowItem(Icons.Outlined.People, "智能体", "${st.sessions.map { it.agentName }.distinct().size}", c) {
                    onToast("智能体列表（待接）")
                }
                Divider(c)
                RowItem(Icons.Outlined.Dns, "自建服务器", "${st.servers.size}", c, onClick = onServer)
            }

            Spacer(Modifier.height(14.dp))

            // 第二组
            Group(c) {
                RowItem(Icons.Outlined.Notifications, "通知", "", c) { onToast("通知设置（待接）") }
                Divider(c)
                SwitchItem(Icons.Outlined.WifiOff, "断开自动重连", true, c) { }
            }

            Spacer(Modifier.height(14.dp))

            // 第三组：外观
            Group(c) {
                RowItem(Icons.Outlined.Palette, "外观", if (st.dark) "深色" else "跟随系统", c) { }
                Divider(c)
                RowItem(Icons.Outlined.Chat, "对话显示", "标准", c) { }
                Divider(c)
                SwitchItem(Icons.Outlined.DarkMode, "深色模式", st.dark, c) { onDark(it) }
            }

            Spacer(Modifier.height(14.dp))

            // 第四组
            Group(c) {
                RowItem(Icons.Outlined.AutoAwesome, "默认模型", "DeepSeek · Flash", c) { onToast("模型选择（待接）") }
                Divider(c)
                RowItem(Icons.Outlined.Tune, "高级", "", c) { onToast("高级设置（待接）") }
            }

            Spacer(Modifier.height(14.dp))

            Group(c) {
                RowItem(Icons.Outlined.Info, "关于", "1.0.0 自建版", c) { onToast("Hermes Mobile 自建版 1.0.0") }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun Group(c: C, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(c.card),
        content = content
    )
}

@Composable
private fun Divider(c: C) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = 47.dp)
            .height(1.dp)
            .background(c.line)
    )
}

@Composable
private fun RowItem(
    icon: ImageVector,
    title: String,
    value: String,
    c: C,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = c.text2, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(12.dp))
        Text(title, fontSize = 14.5.sp, color = c.text, modifier = Modifier.weight(1f))
        if (value.isNotBlank()) {
            Text(value, fontSize = 13.sp, color = c.text2)
            Spacer(Modifier.width(6.dp))
        }
        Icon(
            Icons.AutoMirrored.Outlined.KeyboardArrowRight, null,
            tint = c.text3, modifier = Modifier.size(15.dp)
        )
    }
}

@Composable
private fun SwitchItem(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    c: C,
    onChange: (Boolean) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = c.text2, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(12.dp))
        Text(title, fontSize = 14.5.sp, color = c.text, modifier = Modifier.weight(1f))
        ToggleSwitch(checked, c, onChange)
    }
}
