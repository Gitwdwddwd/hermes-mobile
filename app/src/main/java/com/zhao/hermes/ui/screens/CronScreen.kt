package com.zhao.hermes.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zhao.hermes.data.CronJob
import com.zhao.hermes.ui.components.*

@Composable
fun CronScreen(
    jobs: List<CronJob>,
    c: C,
    onToast: (String) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoundBtn(Icons.Outlined.Search, c) { onToast("搜索任务（待接）") }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text("定时任务", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = c.text)
            }
            RoundBtn(Icons.Outlined.Add, c, filled = true) { onToast("新建任务（待接）") }
        }

        SegmentControl(
            listOf("任务", "结果"), 0, c,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) { }

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(jobs) { j -> CronCard(j, c) }
        }
    }
}

@Composable
private fun CronCard(j: CronJob, c: C) {
    SoftCard(c, padding = PaddingValues(17.dp, 16.dp, 15.dp, 16.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Text(
                j.title,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.text,
                modifier = Modifier.weight(1f),
                lineHeight = 21.sp
            )
            Icon(
                Icons.Outlined.MoreVert, null,
                tint = c.text3, modifier = Modifier.size(16.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            j.desc,
            fontSize = 13.5.sp,
            color = c.text2,
            lineHeight = 20.sp,
            maxLines = 2
        )
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Outlined.Schedule, null,
                tint = c.text3, modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "${j.schedule} · ${j.lastRun}",
                fontSize = 12.sp,
                color = c.text3,
                modifier = Modifier.weight(1f)
            )
            val (bg, fg) = when (j.status) {
                "running" -> c.accentSoft to c.accent
                "done" -> c.okBg to c.okTx
                else -> c.warnBg to c.warnTx
            }
            Pill(j.statusText, bg, fg)
        }
    }
}
