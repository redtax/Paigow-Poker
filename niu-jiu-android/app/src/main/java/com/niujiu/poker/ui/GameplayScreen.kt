package com.niujiu.poker.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.niujiu.poker.core.Card as PokerCard
import com.niujiu.poker.core.GameConfigManager
import com.niujiu.poker.core.Suit
import com.niujiu.poker.core.createDeck

private data class DemoPlayer(
    val name: String,
    val tag: String?,
    val handCount: Int,
    val xinziCount: Int
)

@Composable
fun GameplayScreen(onExit: () -> Unit) {
    NiuJiuTheme {
        val deck = remember { createDeck() }
        val lastPlay = remember {
            listOf(2, 4, 3).mapNotNull { rank -> deck.firstOrNull { it.rank == rank } }
        }
        val hand = remember {
            val used = lastPlay.toSet()
            deck.filterNot { it in used }.take(16)
        }
        val players = remember {
            listOf(
                DemoPlayer("张三丰", "我", 16, 2),
                DemoPlayer("李逍遥", null, 12, 1),
                DemoPlayer("赵灵儿", null, 10, 0)
            )
        }
        val ruleSummary = remember {
            val enabled = mutableListOf<String>()
            if (GameConfigManager.enableShenFishBai) enabled.add("神鱼神摆")
            if (GameConfigManager.enableFishBaiLiangzi) enabled.add("鱼亮子")
            if (GameConfigManager.enableSiDaoSan) enabled.add("四道三")
            if (GameConfigManager.enableSanDaoSi) enabled.add("三道四")
            if (GameConfigManager.enableShuangLongBaoZhu) enabled.add("双龙保珠")
            if (GameConfigManager.enableBaDuiShiLiuCi) enabled.add("八对十六朿")
            enabled.joinToString("·").ifEmpty { "基础规则" }
        }

        var selected by remember { mutableStateOf(setOf<Int>()) }
        var hint by remember { mutableStateOf("轮到你出牌，请先选择手牌") }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(NiuJiuColors.Background)
                .systemBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // 顶栏：退出 + 规则摘要
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onExit)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "←",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = NiuJiuColors.TextPrimary
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "退出",
                        fontSize = 14.sp,
                        color = NiuJiuColors.TextSecondary
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "当前规则",
                        fontSize = 10.sp,
                        color = NiuJiuColors.TextMuted
                    )
                    Text(
                        text = ruleSummary,
                        fontSize = 11.sp,
                        color = NiuJiuColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // 玩家信息条
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                players.forEachIndexed { index, player ->
                    PlayerInfoBar(
                        player = player,
                        active = index == 0,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // 桌面出牌区
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(NiuJiuColors.TableBg)
                    .border(
                        width = 1.dp,
                        color = NiuJiuColors.Border.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "上一手牌 · 上家 李逍遥",
                    fontSize = 12.sp,
                    color = NiuJiuColors.TextMuted,
                    letterSpacing = 1.sp
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    lastPlay.forEach { card ->
                        CardFace(
                            card = card,
                            modifier = Modifier.size(width = 60.dp, height = 86.dp)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(NiuJiuColors.Gold.copy(alpha = 0.2f))
                        .border(1.dp, NiuJiuColors.Gold, RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "牌型 · 鱼",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = NiuJiuColors.TextGold,
                        letterSpacing = 1.sp
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // 手牌区
            Text(
                text = "我的手牌 · ${hand.size} 张 · 已选 ${selected.size}",
                fontSize = 12.sp,
                color = NiuJiuColors.TextSecondary
            )
            Spacer(Modifier.height(4.dp))

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            ) {
                val cardWidth = 50.dp
                val cardHeight = 76.dp
                val steps = (hand.size - 1).coerceAtLeast(1)
                val step = ((maxWidth - cardWidth) / steps).coerceAtLeast(10.dp)
                hand.forEachIndexed { index, card ->
                    val isSelected = index in selected
                    CardFace(
                        card = card,
                        selected = isSelected,
                        onClick = {
                            selected = if (isSelected) selected - index else selected + index
                        },
                        modifier = Modifier
                            .offset(
                                x = step * index,
                                y = if (isSelected) 0.dp else 24.dp
                            )
                            .zIndex(if (isSelected) 100f else index.toFloat())
                            .size(width = cardWidth, height = cardHeight)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = hint,
                modifier = Modifier.fillMaxWidth(),
                fontSize = 12.sp,
                color = NiuJiuColors.TextSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(8.dp))

            // 操作按钮
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GameActionButton(
                    text = "出牌",
                    primary = true,
                    onClick = {
                        hint = if (selected.isEmpty()) {
                            "请先选择要出的手牌"
                        } else {
                            "已选择 ${selected.size} 张牌，演示出牌"
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                GameActionButton(
                    text = "扣牌",
                    muted = true,
                    onClick = {
                        hint = if (selected.isEmpty()) {
                            "请先选择要扣的手牌"
                        } else {
                            "已扣 ${selected.size} 张牌（演示）"
                        }
                        if (selected.isNotEmpty()) selected = emptySet()
                    },
                    modifier = Modifier.weight(1f)
                )
                GameActionButton(
                    text = "掀牌",
                    onClick = { hint = "掀牌：上家扣牌且桌面牌数 ≤ 11 时可掀（演示）" },
                    modifier = Modifier.weight(1f)
                )
                GameActionButton(
                    text = "贴牌",
                    onClick = { hint = "贴牌：按上下八贴牌规则计算（演示）" },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun PlayerInfoBar(
    player: DemoPlayer,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (active) NiuJiuColors.Elevated else NiuJiuColors.Surface)
            .border(
                width = if (active) 1.5.dp else 1.dp,
                color = if (active) NiuJiuColors.GoldLight else NiuJiuColors.Border.copy(alpha = 0.5f),
                shape = shape
            )
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = player.name,
                fontSize = 13.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) NiuJiuColors.TextGold else NiuJiuColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (player.tag != null) {
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(NiuJiuColors.Gold.copy(alpha = 0.25f))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = player.tag,
                        fontSize = 9.sp,
                        color = NiuJiuColors.GoldLight
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            InfoChip(label = "牌", value = player.handCount, highlight = false)
            Spacer(Modifier.width(6.dp))
            InfoChip(label = "信", value = player.xinziCount, highlight = true)
        }
        if (active) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "出牌中",
                fontSize = 10.sp,
                color = NiuJiuColors.GoldLight
            )
        }
    }
}

@Composable
private fun InfoChip(
    label: String,
    value: Int,
    highlight: Boolean
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(if (highlight) NiuJiuColors.TextGold else NiuJiuColors.TextSecondary)
        )
        Spacer(Modifier.width(3.dp))
        Text(
            text = "$label$value",
            fontSize = 11.sp,
            color = if (highlight) NiuJiuColors.TextGold else NiuJiuColors.TextSecondary
        )
    }
}

@Composable
private fun CardFace(
    card: PokerCard,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(8.dp)
    val suitColor = if (card.isRed) NiuJiuColors.CardSuitRed else NiuJiuColors.CardSuitBlack

    Box(
        modifier = modifier
            .clip(shape)
            .background(Color.White)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) NiuJiuColors.GoldLight else NiuJiuColors.Border,
                shape = shape
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(4.dp)
    ) {
        Column {
            Text(
                text = rankLabel(card.rank),
                fontSize = 14.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.Bold,
                color = suitColor
            )
            Text(
                text = suitSymbol(card.suit),
                fontSize = 12.sp,
                lineHeight = 13.sp,
                color = suitColor
            )
        }
    }
}

@Composable
private fun GameActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    muted: Boolean = false
) {
    val shape = RoundedCornerShape(12.dp)
    if (primary) {
        Button(
            onClick = onClick,
            modifier = modifier.height(48.dp),
            shape = shape,
            contentPadding = PaddingValues(0.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = NiuJiuColors.Gold,
                contentColor = NiuJiuColors.Background
            )
        ) {
            Text(
                text = text,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.height(48.dp),
            shape = shape,
            contentPadding = PaddingValues(0.dp),
            border = BorderStroke(
                width = 1.dp,
                color = if (muted) NiuJiuColors.TextMuted else NiuJiuColors.Gold
            ),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = NiuJiuColors.Surface,
                contentColor = if (muted) NiuJiuColors.TextSecondary else NiuJiuColors.TextPrimary
            )
        ) {
            Text(
                text = text,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

private fun rankLabel(rank: Int): String = when (rank) {
    1 -> "A"
    11 -> "J"
    12 -> "Q"
    13 -> "K"
    14 -> "A"
    else -> rank.toString()
}

private fun suitSymbol(suit: Suit): String = when (suit) {
    Suit.SPADE -> "♠"
    Suit.HEART -> "♥"
    Suit.CLUB -> "♣"
    Suit.DIAMOND -> "♦"
}
