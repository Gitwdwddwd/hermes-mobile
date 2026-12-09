package com.zhao.hermes.ui.theme

import androidx.compose.ui.graphics.Color

/** 照 WorkBuddy 手机端取色 */
object Palette {
    // 浅色
    val Bg = Color(0xFFF5F5F5)
    val Card = Color(0xFFFFFFFF)
    val Text = Color(0xFF1A1A1A)
    val Text2 = Color(0xFF8A8A8A)
    val Text3 = Color(0xFFB4B4B4)
    val Line = Color(0xFFEFEFEF)
    val Seg = Color(0xFFEDEDED)

    // 强调（紫，沿用电脑端 #6D28D9）
    val Accent = Color(0xFF6D28D9)
    val AccentSoft = Color(0xFFF3EEFE)

    val WarnBg = Color(0xFFFDF0E2)
    val WarnTx = Color(0xFFC2681F)
    val OkBg = Color(0xFFE6F7EE)
    val OkTx = Color(0xFF0F8A4F)
    val Unread = Color(0xFF4A9EF8)
    val Live = Color(0xFF29C46E)

    // 深色
    val DarkBg = Color(0xFF0E0E0F)
    val DarkCard = Color(0xFF1A1A1C)
    val DarkText = Color(0xFFEDEDEF)
    val DarkText2 = Color(0xFF8E8E93)
    val DarkText3 = Color(0xFF5E5E63)
    val DarkLine = Color(0xFF27272A)
    val DarkSeg = Color(0xFF232326)
    val DarkAccent = Color(0xFFA98AEE)
    val DarkAccentSoft = Color(0xFF241B38)
    val DarkWarnBg = Color(0xFF3B2A1B)
    val DarkWarnTx = Color(0xFFEFA969)
}

/** 头像配色：按智能体名固定映射，同色系浅底深字 */
data class AvatarColor(val bg: Color, val fg: Color)

private val avatarMap = mapOf(
    "主号" to AvatarColor(Color(0xFFEDE7FD), Color(0xFF7C4DDB)),
    "8产品审核专员" to AvatarColor(Color(0xFFEDE7FD), Color(0xFF7C4DDB)),
    "9号上架专员" to AvatarColor(Color(0xFFE3F0FD), Color(0xFF2E6BC7)),
    "泰国店" to AvatarColor(Color(0xFFE6F7EE), Color(0xFF0F8A4F)),
    "长期任务" to AvatarColor(Color(0xFFFDEDE6), Color(0xFFC2601F))
)

fun avatarColorOf(agent: String): AvatarColor =
    avatarMap[agent] ?: AvatarColor(Palette.AccentSoft, Palette.Accent)
