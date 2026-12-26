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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.niujiu.poker.core.Card as PokerCard
import com.niujiu.poker.core.CardTypeDetector
import com.niujiu.poker.core.GameConfigManager
import com.niujiu.poker.core.Suit
import com.niujiu.poker.core.createDeck

/** 局内人数：3人局 / 4人局（含缓家） */
private enum class GameMode(val label: String) {
    THREE("3人局"),
    FOUR("4人局")
}

private enum class SeatStatus(val label: String) {
    PLAYING("出牌中"),
    WAITING("等待"),
    PASSED("扣牌"),
    REST("轮空")
}

/**
 * 某玩家本手在桌面上的牌：
 * hidden = true 表示只显示牌背（本轮次被吃的牌 / 贴掉的牌，第一时间仅见牌背）
 */
private data class PlayedZone(
    val cards: List<PokerCard>,
    val hidden: Boolean,
    val caption: String
)

private data class SeatUi(
    val name: String,
    val tags: List<String> = emptyList(),
    val handCount: Int,
    val xinziCount: Int,
    val status: SeatStatus = SeatStatus.WAITING,
    val played: PlayedZone? = null,
    val tiepaiCount: Int = 0
)

private data class TableDemo(
    val opponents: List<SeatUi>,
    val self: SeatUi,
    val tableCount: Int,
    val topTypeLabel: String,
    val hint: String
)

/** 构造 3人局 / 4人局演示牌面：出牌显示在各玩家名牌下方，被吃/贴牌只露牌背 */
private fun demoFor(mode: GameMode): Pair<TableDemo, List<PokerCard>> {
    val deck = createDeck()
    fun c(suit: Suit, rank: Int): PokerCard = deck.first { it.suit == suit && it.rank == rank }
    return when (mode) {
        GameMode.THREE -> {
            val diyan = c(Suit.SPADE, 2)   // 地眼
            val tiger = c(Suit.HEART, 12)  // 虎
            val tian = c(Suit.DIAMOND, 13) // 天
            val used = listOf(diyan, tiger, tian)
            val hand = deck.filterNot { it in used }.take(16)
            TableDemo(
                opponents = listOf(
                    SeatUi(
                        name = "李逍遥",
                        handCount = 12,
                        xinziCount = 1,
                        played = PlayedZone(listOf(diyan), hidden = true, caption = "地眼 ♠2 · 已被吃"),
                        tiepaiCount = 2
                    ),
                    SeatUi(
                        name = "赵灵儿",
                        handCount = 10,
                        xinziCount = 0,
                        played = PlayedZone(listOf(tiger), hidden = true, caption = "虎 ♥Q · 已被吃")
                    )
                ),
                self = SeatUi(
                    name = "张三丰",
                    tags = listOf("我", "头家"),
                    handCount = hand.size,
                    xinziCount = 2,
                    status = SeatStatus.PLAYING,
                    played = PlayedZone(listOf(tian), hidden = false, caption = "天 ♦K · 当前最大")
                ),
                tableCount = 3,
                topTypeLabel = "当前最大：天（单张）",
                hint = "演示：点击手牌选牌，选中的牌上移至托盘完全展示"
            ) to hand
        }
        GameMode.FOUR -> {
            val fish = listOf(c(Suit.SPADE, 2), c(Suit.DIAMOND, 4), c(Suit.CLUB, 3))   // 鱼
            val bai = listOf(c(Suit.HEART, 8), c(Suit.CLUB, 10), c(Suit.SPADE, 13))    // 摆
            val used = fish + bai
            val hand = deck.filterNot { it in used }.take(16)
            TableDemo(
                opponents = listOf(
                    SeatUi(
                        name = "李逍遥",
                        handCount = 11,
                        xinziCount = 1,
                        played = PlayedZone(fish, hidden = true, caption = "鱼 · 已被吃"),
                        tiepaiCount = 1
                    ),
                    SeatUi(
                        name = "赵灵儿",
                        handCount = 9,
                        xinziCount = 0,
                        played = PlayedZone(bai, hidden = true, caption = "摆 · 已被吃")
                    ),
                    SeatUi(
                        name = "张无忌",
                        tags = listOf("缓家"),
                        handCount = 0,
                        xinziCount = 0,
                        status = SeatStatus.REST
                    )
                ),
                self = SeatUi(
                    name = "张三丰",
                    tags = listOf("我", "头家"),
                    handCount = hand.size,
                    xinziCount = 2,
                    status = SeatStatus.PLAYING
                ),
                tableCount = 6,
                topTypeLabel = "当前最大：摆",
                hint = "轮到你出牌：需压过「摆」（演示）"
            ) to hand
        }
    }
}

@Composable
fun GameplayScreen(onExit: () -> Unit) {
    NiuJiuTheme {
        var mode by remember { mutableStateOf(GameMode.THREE) }
        val (demo, hand) = remember(mode) { demoFor(mode) }
        // 选中集合保存原始手牌下标；选中的牌移入手牌上方的托盘，完全露出不遮挡
        var selected by remember(mode) { mutableStateOf(setOf<Int>()) }
        var hint by remember(mode) { mutableStateOf(demo.hint) }
        val detector = remember { CardTypeDetector() }
        val selectedItems = hand.withIndex().filter { it.index in selected }.map { it.index to it.value }
        val selectedCards = selectedItems.map { it.second }
        val selectedTypeName = remember(selected, hand) {
            if (selectedCards.isEmpty()) null else detector.detect(selectedCards)?.typeName
        }
        val remaining = hand.withIndex().filter { it.index !in selected }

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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(NiuJiuColors.Background)
                .systemBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            // 顶栏：退出 + 3人/4人切换 + 规则摘要
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onExit)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("←", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = NiuJiuColors.TextPrimary)
                    Spacer(Modifier.width(3.dp))
                    Text("退出", fontSize = 13.sp, color = NiuJiuColors.TextSecondary)
                }
                Spacer(Modifier.weight(1f))
                ModeToggle(mode) { mode = it }
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.End) {
                    Text("当前规则", fontSize = 9.sp, color = NiuJiuColors.TextMuted)
                    Text(
                        text = ruleSummary,
                        fontSize = 10.sp,
                        color = NiuJiuColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // ===== 牌桌区：对手名牌 + 各玩家出牌（在各自名牌框架下）+ 当前最大牌型 =====
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(NiuJiuColors.TableBg)
                    .border(1.dp, NiuJiuColors.Border.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    demo.opponents.forEach { seat ->
                        SeatColumn(seat, Modifier.weight(1f))
                    }
                }

                Spacer(Modifier.weight(1f))

                // 当前最大牌型徽章 + 桌面牌数（胀死 16 张）
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(NiuJiuColors.Gold.copy(alpha = 0.2f))
                            .border(1.dp, NiuJiuColors.Gold, RoundedCornerShape(20.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = demo.topTypeLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = NiuJiuColors.TextGold,
                            letterSpacing = 1.sp
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "桌面 ${demo.tableCount}/16",
                        fontSize = 10.sp,
                        color = NiuJiuColors.TextMuted
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // ===== 我方：名牌 → 我本手出的牌 → 已选托盘 → 手牌 =====
            SelfBar(demo.self)

            Spacer(Modifier.height(4.dp))

            // 本手我方出的牌（被吃/贴牌只露牌背）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val myPlayed = demo.self.played
                if (myPlayed == null) {
                    Text("本手尚未出牌", fontSize = 10.sp, color = NiuJiuColors.TextMuted)
                } else {
                    PlayedRow(myPlayed, cardW = 32.dp, cardH = 44.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(myPlayed.caption, fontSize = 10.sp, color = NiuJiuColors.TextSecondary)
                }
            }

            Spacer(Modifier.height(2.dp))

            // 已选托盘：选中的牌上移到这里，全部透出、不再遮挡手牌；点托盘内牌可取消选择
            SelectedTray(
                items = selectedItems,
                typeName = selectedTypeName,
                onDeselect = { origIdx -> selected = selected - origIdx }
            )

            Spacer(Modifier.height(4.dp))

            // 手牌区：只渲染未选中的牌，选中的已移至托盘
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
            ) {
                val cardWidth = 50.dp
                val cardHeight = 76.dp
                val steps = (remaining.size - 1).coerceAtLeast(1)
                val step = ((maxWidth - cardWidth) / steps).coerceAtLeast(10.dp)
                remaining.forEachIndexed { pos, indexed ->
                    val (origIdx, card) = indexed
                    CardFace(
                        card = card,
                        onClick = { selected = selected + origIdx },
                        modifier = Modifier
                            .offset(x = step * pos)
                            .zIndex(pos.toFloat())
                            .size(width = cardWidth, height = cardHeight)
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Text(
                text = hint,
                modifier = Modifier.fillMaxWidth(),
                fontSize = 11.sp,
                color = NiuJiuColors.TextSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(6.dp))

            // 操作按钮
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GameActionButton(
                    text = "出牌",
                    primary = true,
                    onClick = {
                        hint = when {
                            selected.isEmpty() -> "请先选择要出的手牌"
                            selectedTypeName == null -> "已选 ${selected.size} 张：不构成合法牌型"
                            else -> "出牌（演示）：${selectedTypeName} · ${selected.size} 张"
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                GameActionButton(
                    text = "扣牌",
                    muted = true,
                    onClick = {
                        hint = if (selected.isEmpty()) "请先选择要扣的手牌" else "已扣 ${selected.size} 张（演示）"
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
                    onClick = { hint = "贴牌：贴掉的牌仅露牌背（演示）" },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ModeToggle(mode: GameMode, onChange: (GameMode) -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(NiuJiuColors.Surface)
            .border(1.dp, NiuJiuColors.Border, shape)
            .padding(2.dp)
    ) {
        GameMode.values().forEach { m ->
            val active = m == mode
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (active) NiuJiuColors.Gold else Color.Transparent)
                    .clickable { onChange(m) }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = m.label,
                    fontSize = 11.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    color = if (active) NiuJiuColors.Background else NiuJiuColors.TextSecondary
                )
            }
        }
    }
}

/** 对手座位列：名牌框 + 其下方该玩家本手的出牌（被吃/贴牌仅牌背） */
@Composable
private fun SeatColumn(seat: SeatUi, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        NamePlate(seat)
        Spacer(Modifier.height(4.dp))
        when {
            seat.status == SeatStatus.REST -> {
                Text(
                    text = "缓家 · 轮空无牌",
                    fontSize = 9.sp,
                    color = NiuJiuColors.TextMuted
                )
            }
            seat.played != null -> {
                PlayedRow(seat.played, cardW = 30.dp, cardH = 42.dp)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = seat.played.caption,
                    fontSize = 9.sp,
                    color = NiuJiuColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            else -> {
                Box(Modifier.height(42.dp), contentAlignment = Alignment.Center) {
                    Text("—", fontSize = 10.sp, color = NiuJiuColors.TextMuted)
                }
            }
        }
        if (seat.tiepaiCount > 0) {
            Spacer(Modifier.height(3.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                repeat(seat.tiepaiCount) {
                    CardBack(Modifier.size(18.dp, 25.dp))
                }
            }
            Text(
                text = "贴牌 ${seat.tiepaiCount} 张",
                fontSize = 8.sp,
                color = NiuJiuColors.TextMuted
            )
        }
    }
}

@Composable
private fun PlayedRow(zone: PlayedZone, cardW: Dp, cardH: Dp) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        zone.cards.forEach { card ->
            if (zone.hidden) {
                CardBack(Modifier.size(cardW, cardH))
            } else {
                CardFace(card = card, compact = true, modifier = Modifier.size(cardW, cardH))
            }
        }
    }
}

@Composable
private fun NamePlate(seat: SeatUi) {
    val active = seat.status == SeatStatus.PLAYING
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (active) NiuJiuColors.Elevated else NiuJiuColors.Surface)
            .border(
                width = if (active) 1.5.dp else 1.dp,
                color = if (active) NiuJiuColors.GoldLight else NiuJiuColors.Border.copy(alpha = 0.5f),
                shape = shape
            )
            .padding(horizontal = 6.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = seat.name,
                fontSize = 12.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) NiuJiuColors.TextGold else NiuJiuColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            seat.tags.forEach { tag ->
                Spacer(Modifier.width(3.dp))
                TagChip(tag)
            }
        }
        Spacer(Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            InfoChip(label = "牌", value = seat.handCount, highlight = false)
            Spacer(Modifier.width(5.dp))
            InfoChip(label = "信", value = seat.xinziCount, highlight = true)
        }
        if (seat.status != SeatStatus.WAITING) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = seat.status.label,
                fontSize = 9.sp,
                color = when (seat.status) {
                    SeatStatus.PLAYING -> NiuJiuColors.GoldLight
                    SeatStatus.PASSED -> NiuJiuColors.TextMuted
                    SeatStatus.REST -> NiuJiuColors.Warning
                    SeatStatus.WAITING -> NiuJiuColors.TextMuted
                }
            )
        }
    }
}

/** 我方名牌条：名称+标签 | 牌/信 | 状态 */
@Composable
private fun SelfBar(seat: SeatUi) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(NiuJiuColors.Surface)
            .border(1.dp, NiuJiuColors.Gold.copy(alpha = 0.6f), shape)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = seat.name,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = NiuJiuColors.TextGold
        )
        seat.tags.forEach { tag ->
            Spacer(Modifier.width(4.dp))
            TagChip(tag)
        }
        Spacer(Modifier.weight(1f))
        InfoChip(label = "牌", value = seat.handCount, highlight = false)
        Spacer(Modifier.width(8.dp))
        InfoChip(label = "信", value = seat.xinziCount, highlight = true)
        if (seat.status == SeatStatus.PLAYING) {
            Spacer(Modifier.width(8.dp))
            Text(seat.status.label, fontSize = 10.sp, color = NiuJiuColors.GoldLight)
        }
    }
}

@Composable
private fun TagChip(tag: String) {
    val rest = tag == "缓家"
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(
                if (rest) NiuJiuColors.Border.copy(alpha = 0.5f)
                else NiuJiuColors.Gold.copy(alpha = 0.25f)
            )
            .padding(horizontal = 4.dp, vertical = 1.dp)
    ) {
        Text(
            text = tag,
            fontSize = 8.sp,
            color = if (rest) NiuJiuColors.TextSecondary else NiuJiuColors.GoldLight
        )
    }
}

@Composable
private fun InfoChip(label: String, value: Int, highlight: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(if (highlight) NiuJiuColors.TextGold else NiuJiuColors.TextSecondary)
        )
        Spacer(Modifier.width(2.dp))
        Text(
            text = "$label$value",
            fontSize = 10.sp,
            color = if (highlight) NiuJiuColors.TextGold else NiuJiuColors.TextSecondary
        )
    }
}

/**
 * 已选托盘：选中的牌上移到这里完全展示（不遮挡底层手牌），
 * 右侧徽章显示实时牌型识别结果，点牌可放回手牌。
 */
@Composable
private fun SelectedTray(
    items: List<Pair<Int, PokerCard>>,
    typeName: String?,
    onDeselect: (Int) -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(NiuJiuColors.Surface.copy(alpha = 0.7f))
            .border(1.dp, NiuJiuColors.Border.copy(alpha = 0.6f), shape)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (items.isEmpty()) "已选 0 张" else "已选 ${items.size} 张",
                fontSize = 10.sp,
                color = NiuJiuColors.TextSecondary
            )
            if (items.isNotEmpty()) {
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (typeName != null) NiuJiuColors.Gold.copy(alpha = 0.25f)
                            else NiuJiuColors.Red.copy(alpha = 0.2f)
                        )
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = typeName ?: "不构成合法牌型",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (typeName != null) NiuJiuColors.TextGold else NiuJiuColors.RedLight
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            if (items.isNotEmpty()) {
                Text("点牌可放回手牌", fontSize = 8.sp, color = NiuJiuColors.TextMuted)
            }
        }
        Spacer(Modifier.height(2.dp))
        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "选中的牌会显示在这里，完全露出不遮挡手牌",
                    fontSize = 9.sp,
                    color = NiuJiuColors.TextMuted
                )
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(70.dp)
            ) {
                val cardW = 44.dp
                val cardH = 66.dp
                val n = items.size
                val step = if (n <= 1) cardW else ((maxWidth - cardW) / (n - 1)).coerceAtMost(cardW + 2.dp)
                items.forEachIndexed { i, (origIdx, card) ->
                    CardFace(
                        card = card,
                        onClick = { onDeselect(origIdx) },
                        modifier = Modifier
                            .offset(x = step * i)
                            .zIndex(i.toFloat())
                            .size(cardW, cardH)
                    )
                }
            }
        }
    }
}

/** 牌背：被吃 / 贴牌只能看到背面 */
@Composable
private fun CardBack(modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(5.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(NiuJiuColors.CardBack)
            .border(1.dp, NiuJiuColors.GoldDark, shape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "牛",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = NiuJiuColors.GoldLight.copy(alpha = 0.85f)
        )
    }
}

@Composable
private fun CardFace(
    card: PokerCard,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(if (compact) 5.dp else 8.dp)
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
            .padding(if (compact) 2.dp else 4.dp)
    ) {
        Column {
            Text(
                text = rankLabel(card.rank),
                fontSize = if (compact) 10.sp else 14.sp,
                lineHeight = if (compact) 11.sp else 15.sp,
                fontWeight = FontWeight.Bold,
                color = suitColor
            )
            Text(
                text = suitSymbol(card.suit),
                fontSize = if (compact) 9.sp else 12.sp,
                lineHeight = if (compact) 10.sp else 13.sp,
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
            modifier = modifier.height(44.dp),
            shape = shape,
            contentPadding = PaddingValues(0.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = NiuJiuColors.Gold,
                contentColor = NiuJiuColors.Background
            )
        ) {
            Text(text = text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.height(44.dp),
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
            Text(text = text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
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
