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
import com.zhao.hermes.ui.UiState
import com.zhao.hermes.ui.components.C

/** 筛选浮层，对齐官方那个 View / Sort / Agents / Include 面板 */
@Composable
fun FilterPanel(
    st: UiState,
    c: C,
    modifier: Modifier = Modifier,
    onToggleAgents: () -> Unit
) {
    Column(
        modifier
            .padding(top = 92.dp, end = 16.dp)
            .width(258.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(c.card)
            .padding(6.dp)
    ) {
        Item(Icons.Outlined.ChatBubbleOutline, "视图", "仅会话", c, false) { }
        Item(
            Icons.Outlined.SwapVert, "排序",
            if (st.sortByName) "名称" else "最近", c, true
        ) { }
        Sep(c)
        Item(
            Icons.Outlined.People, "智能体",
            if (st.filterAgent == "all") "全部 (${st.agents.size})" else st.filterAgent,
            c, true, onClick = onToggleAgents
        )

        if (st.showAgentFilter) {
            st.agents.forEach { a ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { }
                        .padding(start = 46.dp, end = 11.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        a, fontSize = 13.5.sp,
                        color = if (st.filterAgent == a) c.accent else c.text,
                        modifier = Modifier.weight(1f)
                    )
                    if (st.filterAgent == a) {
                        Icon(
                            Icons.Outlined.Check, null,
                            tint = c.accent, modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }

        Sep(c)
        Item(Icons.Outlined.Layers, "包含", "群聊", c, true) { }
    }
}

@Composable
private fun Sep(c: C) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 11.dp, vertical = 4.dp)
            .height(1.dp)
            .background(c.line)
    )
}

@Composable
private fun Item(
    icon: ImageVector,
    label: String,
    value: String,
    c: C,
    chevron: Boolean,
    onClick: () -> Unit = {}
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = c.text2, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = c.text)
            Spacer(Modifier.height(1.dp))
            Text(value, fontSize = 11.5.sp, color = c.text3)
        }
        if (chevron) {
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight, null,
                tint = c.text3, modifier = Modifier.size(13.dp)
            )
        }
    }
}
