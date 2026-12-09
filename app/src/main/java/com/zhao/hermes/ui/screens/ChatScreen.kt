package com.zhao.hermes.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zhao.hermes.data.Message
import com.zhao.hermes.data.Session
import com.zhao.hermes.ui.components.C
import com.zhao.hermes.ui.components.GhostBtn
import kotlinx.coroutines.delay

@Composable
fun ChatScreen(
    session: Session,
    messages: List<Message>,
    sending: Boolean,
    serverName: String,
    voiceMode: Boolean,
    c: C,
    onBack: () -> Unit,
    onSend: (String, Int) -> Unit,
    onRefresh: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    var recording by remember { mutableStateOf(false) }
    var recSec by remember { mutableStateOf(0) }
    val listState = rememberLazyListState()

    // 新消息滚动到底
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    // 录音计时
    LaunchedEffect(recording) {
        if (recording) {
            recSec = 0
            while (recording) {
                delay(1000)
                recSec++
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            // ---------- 顶栏 ----------
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GhostBtn(Icons.AutoMirrored.Outlined.ArrowBack, c, onClick = onBack)

                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        session.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.text,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(c.live)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(serverName, fontSize = 10.5.sp, color = c.text2)
                    }
                }

                GhostBtn(Icons.Outlined.Refresh, c, onClick = onRefresh)
            }

            // ---------- 消息 ----------
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(messages) { m -> MessageItem(m, c) }

                if (sending) {
                    item { TypingIndicator(c) }
                }
                item { Spacer(Modifier.height(4.dp)) }
            }

            // ---------- 输入区 ----------
            if (voiceMode) {
                VoiceBar(
                    recording = recording,
                    c = c,
                    onStart = { recording = true },
                    onEnd = { cancel ->
                        val sec = recSec.coerceAtLeast(1)
                        recording = false
                        if (!cancel && sec >= 1) {
                            // 真实项目这里接语音识别；现在先提示
                            onSend("（语音 ${sec} 秒，尚未接入识别）", sec)
                        }
                    }
                )
            } else {
                TextBar(
                    input = input,
                    c = c,
                    onInput = { input = it },
                    onSend = {
                        if (input.isNotBlank()) {
                            onSend(input.trim(), 0)
                            input = ""
                        }
                    }
                )
            }
        }

        // ---------- 录音浮层 ----------
        if (recording) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f))
                    .clickable(enabled = false) { },
                contentAlignment = Alignment.Center
            ) {
                RecordingOverlay(recSec, c)
            }
        }
    }
}

@Composable
private fun MessageItem(m: Message, c: C) {
    when (m.role) {
        "me" -> Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Box(
                Modifier
                    .widthIn(max = 280.dp)
                    .clip(RoundedCornerShape(19.dp))
                    .background(c.accent)
                    .padding(horizontal = 15.dp, vertical = 11.dp)
            ) {
                Column {
                    if (m.voiceSec > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.Mic, null,
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text("${m.voiceSec}\"", fontSize = 13.sp, color = Color.White)
                        }
                        if (m.text.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(m.text, fontSize = 13.sp, color = Color.White.copy(alpha = 0.9f))
                        }
                    } else {
                        Text(m.text, fontSize = 14.5.sp, color = Color.White, lineHeight = 22.sp)
                    }
                }
            }
        }

        "tool" -> Row(Modifier.fillMaxWidth()) {
            Row(
                Modifier
                    .widthIn(max = 300.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.card)
                    .padding(horizontal = 13.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Outlined.List, null,
                    tint = c.text2, modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        m.toolName.ifBlank { "工具调用" },
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.text2
                    )
                    if (m.toolDetail.isNotBlank()) {
                        Text(m.toolDetail, fontSize = 11.sp, color = c.text3)
                    }
                }
            }
        }

        else -> Row(Modifier.fillMaxWidth()) {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(c.accentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.Bolt, null,
                    tint = c.accent, modifier = Modifier.size(15.dp)
                )
            }
            Spacer(Modifier.width(9.dp))
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(19.dp))
                    .background(c.card)
                    .padding(horizontal = 15.dp, vertical = 12.dp)
            ) {
                Text(m.text, fontSize = 14.5.sp, color = c.text, lineHeight = 23.sp)
            }
        }
    }
}

@Composable
private fun TypingIndicator(c: C) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(c.accentSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.Bolt, null, tint = c.accent, modifier = Modifier.size(15.dp))
        }
        Spacer(Modifier.width(9.dp))
        Row(
            Modifier
                .clip(RoundedCornerShape(19.dp))
                .background(c.card)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val t = rememberInfiniteTransition(label = "dot")
            repeat(3) { i ->
                val a by t.animateFloat(
                    initialValue = 0.3f, targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(600, delayMillis = i * 160),
                        repeatMode = RepeatMode.Reverse
                    ), label = "a$i"
                )
                Box(
                    Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(c.text3.copy(alpha = a))
                )
            }
        }
    }
}

@Composable
private fun TextBar(
    input: String,
    c: C,
    onInput: (String) -> Unit,
    onSend: () -> Unit
) {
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
        Icon(Icons.Outlined.Mic, null, tint = c.text2, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (input.isEmpty()) {
                Text("发消息…", fontSize = 14.sp, color = c.text3)
            }
            BasicTextField(
                value = input,
                onValueChange = onInput,
                textStyle = TextStyle(fontSize = 14.sp, color = c.text),
                cursorBrush = SolidColor(c.accent),
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.width(6.dp))
        Box(
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (input.isBlank()) Color.Transparent else c.accent)
                .clickable(enabled = input.isNotBlank(), onClick = onSend),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (input.isBlank()) Icons.Outlined.Add else Icons.AutoMirrored.Outlined.Send,
                null,
                tint = if (input.isBlank()) c.text else Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun VoiceBar(
    recording: Boolean,
    c: C,
    onStart: () -> Unit,
    onEnd: (cancel: Boolean) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp)
            .height(52.dp)
            .clip(RoundedCornerShape(100))
            .background(c.card)
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.Keyboard, null, tint = c.text2, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(10.dp))

        Box(
            Modifier
                .weight(1f)
                .height(38.dp)
                .clip(RoundedCornerShape(100))
                .background(if (recording) c.accent else c.seg)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            onStart()
                            val released = tryAwaitRelease()
                            onEnd(!released)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (recording) "松开 发送" else "按住 说话",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                color = if (recording) Color.White else c.text
            )
        }

        Spacer(Modifier.width(6.dp))
        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Add, null, tint = c.text, modifier = Modifier.size(19.dp))
        }
    }
}

@Composable
private fun RecordingOverlay(sec: Int, c: C) {
    Column(
        Modifier
            .width(230.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(c.card)
            .padding(horizontal = 20.dp, vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 波形
        val t = rememberInfiniteTransition(label = "wave")
        Row(
            Modifier.height(44.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.5.dp)
        ) {
            repeat(16) { i ->
                val h by t.animateFloat(
                    initialValue = 8f, targetValue = 30f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(900, delayMillis = i * 55, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ), label = "h$i"
                )
                Box(
                    Modifier
                        .width(3.5.dp)
                        .height(h.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(c.accent)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "${sec / 60}:${(sec % 60).toString().padStart(2, '0')}",
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = c.text
        )
        Spacer(Modifier.height(12.dp))
        Text("松开发送，上滑取消", fontSize = 11.5.sp, color = c.text2)
    }
}
