package com.zhao.hermes.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zhao.hermes.data.Server
import com.zhao.hermes.ui.components.C
import com.zhao.hermes.ui.components.GhostBtn

/**
 * 服务器编辑页 —— 这就是官方那个「Self-Hosted Instances」里填地址的地方。
 * 官方藏在 Settings → Self-Hosted Instances 第二层，这里直接放一级。
 */
@Composable
fun ServerEditScreen(
    server: Server,
    savedPwdLen: Int,
    c: C,
    onBack: () -> Unit,
    onSave: (Server, String) -> Unit
) {
    var name by remember { mutableStateOf(server.name) }
    var url by remember { mutableStateOf(server.baseUrl) }
    var user by remember { mutableStateOf(server.username) }
    var pwd by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GhostBtn(Icons.AutoMirrored.Outlined.ArrowBack, c, onClick = onBack)
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text(
                    if (server.baseUrl.isBlank()) "添加服务器" else "编辑服务器",
                    fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, color = c.text
                )
            }
            Spacer(Modifier.width(36.dp))
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Field("名称", name, c, "家里电脑") { name = it }
            Spacer(Modifier.height(12.dp))
            Field(
                "服务器地址", url, c, "https://xxx.trycloudflare.com",
                hint = "带 https:// 前缀。家里电脑填隧道地址或 Tailscale 的 100.x，云端填 hermes.ccdweixiu.fun",
                keyboard = KeyboardType.Uri
            ) { url = it }
            Spacer(Modifier.height(12.dp))
            Field("用户名", user, c, "boss") { user = it }
            Spacer(Modifier.height(12.dp))
            Field(
                "密码", pwd, c,
                if (savedPwdLen > 0) "已保存 ${savedPwdLen} 位，留空不改" else "填 hermes2026",
                hint = buildString {
                    append("电脑上 Hermes 的登录密码，默认 hermes2026。")
                    if (savedPwdLen > 0) {
                        append("\n当前已保存 ${savedPwdLen} 位。")
                        if (savedPwdLen != 10) {
                            append("正确密码是 10 位 —— 说明存的不对，请重新输一遍。")
                        }
                    }
                    append("\n输入时注意别带空格，中文输入法容易多打全角空格。")
                },
                password = true
            ) { pwd = it }

            Spacer(Modifier.height(20.dp))

            Row(
                Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(100))
                    .background(c.accent)
                    .clickable {
                        var fixed = url.trim()
                        if (fixed.isNotEmpty() && !fixed.startsWith("http")) fixed = "https://$fixed"
                        onSave(
                            server.copy(
                                name = name.ifBlank { "未命名" },
                                baseUrl = fixed.trimEnd('/'),
                                username = user.ifBlank { "boss" }
                            ),
                            pwd
                        )
                    },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("保存并连接", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = androidx.compose.ui.graphics.Color.White)
            }

            Spacer(Modifier.height(16.dp))
            Text(
                "提示：家里电脑这条如果用的是 Cloudflare 免费临时隧道，每次重启电脑域名都会变，" +
                    "需要回来改一次。装 Tailscale 可以永久固定成 100.x.x.x。",
                fontSize = 12.sp, color = c.text3, lineHeight = 19.sp
            )
            Spacer(Modifier.height(30.dp))
        }
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    c: C,
    placeholder: String,
    hint: String? = null,
    password: Boolean = false,
    keyboard: KeyboardType = KeyboardType.Text,
    onChange: (String) -> Unit
) {
    Column {
        Text(label, fontSize = 12.5.sp, color = c.text2, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(7.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(c.card)
                .padding(horizontal = 15.dp, vertical = 15.dp)
        ) {
            if (value.isEmpty()) {
                Text(placeholder, fontSize = 14.sp, color = c.text3)
            }
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(fontSize = 14.sp, color = c.text),
                cursorBrush = SolidColor(c.accent),
                visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
                keyboardOptions = KeyboardOptions(keyboardType = keyboard, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (hint != null) {
            Spacer(Modifier.height(6.dp))
            Text(hint, fontSize = 11.5.sp, color = c.text3, lineHeight = 17.sp)
        }
    }
}
