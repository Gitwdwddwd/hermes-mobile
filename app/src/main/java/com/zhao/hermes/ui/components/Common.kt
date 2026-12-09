package com.zhao.hermes.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zhao.hermes.ui.theme.Palette

/** 主题色集合，随深浅色切换 */
data class C(
    val bg: Color,
    val card: Color,
    val text: Color,
    val text2: Color,
    val text3: Color,
    val line: Color,
    val seg: Color,
    val accent: Color,
    val accentSoft: Color,
    val warnBg: Color,
    val warnTx: Color,
    val okBg: Color,
    val okTx: Color,
    val unread: Color,
    val live: Color
)

fun colorsOf(dark: Boolean): C = if (dark) C(
    bg = Palette.DarkBg, card = Palette.DarkCard,
    text = Palette.DarkText, text2 = Palette.DarkText2, text3 = Palette.DarkText3,
    line = Palette.DarkLine, seg = Palette.DarkSeg,
    accent = Palette.DarkAccent, accentSoft = Palette.DarkAccentSoft,
    warnBg = Palette.DarkWarnBg, warnTx = Palette.DarkWarnTx,
    okBg = Color(0xFF16301F), okTx = Color(0xFF5FD39A),
    unread = Palette.Unread, live = Palette.Live
) else C(
    bg = Palette.Bg, card = Palette.Card,
    text = Palette.Text, text2 = Palette.Text2, text3 = Palette.Text3,
    line = Palette.Line, seg = Palette.Seg,
    accent = Palette.Accent, accentSoft = Palette.AccentSoft,
    warnBg = Palette.WarnBg, warnTx = Palette.WarnTx,
    okBg = Palette.OkBg, okTx = Palette.OkTx,
    unread = Palette.Unread, live = Palette.Live
)

/** 顶部圆形按钮 */
@Composable
fun RoundBtn(
    icon: ImageVector,
    c: C,
    filled: Boolean = false,
    size: Int = 36,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(if (filled) c.accent else c.card)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon, null,
            tint = if (filled) Color.White else c.text,
            modifier = Modifier.size((size * 0.5).dp)
        )
    }
}

/** 透明背景的返回/更多按钮 */
@Composable
fun GhostBtn(icon: ImageVector, c: C, size: Int = 36, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = c.text2, modifier = Modifier.size((size * 0.55).dp))
    }
}

/** 20dp 圆角白卡，无边框，靠背景色分层 */
@Composable
fun SoftCard(
    c: C,
    modifier: Modifier = Modifier,
    radius: Int = 20,
    padding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val base = modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(radius.dp))
        .background(c.card)
    val clickable = if (onClick != null) base.clickable(onClick = onClick) else base
    Column(modifier = clickable.padding(padding), content = content)
}

/** 胶囊分段控件 */
@Composable
fun SegmentControl(
    items: List<String>,
    selected: Int,
    c: C,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(100))
            .background(c.seg)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(100))
                    .background(if (on) c.card else Color.Transparent)
                    .clickable { onSelect(i) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    fontSize = 14.sp,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (on) c.text else c.text2
                )
            }
        }
    }
}

/** 小标签 */
@Composable
fun Pill(text: String, bg: Color, fg: Color) {
    Text(
        text,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = fg,
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

/** 自定义开关（Material3 的太细，照 WorkBuddy 的粗圆条） */
@Composable
fun ToggleSwitch(checked: Boolean, c: C, onChange: (Boolean) -> Unit) {
    Box(
        modifier = Modifier
            .size(width = 46.dp, height = 27.dp)
            .clip(CircleShape)
            .background(if (checked) c.live else if (c.bg == Palette.Bg) Color(0xFFDCDCE0) else Color(0xFF333338))
            .clickable { onChange(!checked) }
    ) {
        Box(
            modifier = Modifier
                .padding(top = 2.5.dp)
                .offset(x = if (checked) 21.5.dp else 2.5.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}
