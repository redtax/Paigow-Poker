package com.niujiu.poker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.niujiu.poker.core.GameConfigManager
import com.niujiu.poker.core.LimitOption

private data class LimitOptionSpec(
    val option: LimitOption,
    val title: String,
    val description: String
)

private val FISH_LIANGZI_OPTIONS = listOf(
    LimitOptionSpec(LimitOption.OPTION_A, "选项A", "任意组成牌满 4 张亮子即可"),
    LimitOptionSpec(LimitOption.OPTION_B, "选项B", "仅地眼(2)满 4 张亮子才承认")
)

private val BAI_LIANGZI_OPTIONS = listOf(
    LimitOptionSpec(LimitOption.OPTION_A, "选项A", "任意组成牌满 4 张亮子即可"),
    LimitOptionSpec(LimitOption.OPTION_B, "选项B", "仅天(K)满 4 张亮子才承认")
)

private val BA_DUI_LIMIT_OPTIONS = listOf(
    LimitOptionSpec(LimitOption.OPTION_A, "选项A", "所有对子均可参与"),
    LimitOptionSpec(LimitOption.OPTION_B, "选项B", "仅母喜、母牛对子参与")
)

@Composable
fun RuleConfigScreen(
    onBack: () -> Unit,
    onConfirm: () -> Unit
) {
    NiuJiuTheme {
        var c1ShenFish by remember { mutableStateOf(GameConfigManager.enableShenFishBai) }
        var c2Liangzi by remember { mutableStateOf(GameConfigManager.enableFishBaiLiangzi) }
        var fishLimit by remember { mutableStateOf(GameConfigManager.fishLiangziLimit) }
        var baiLimit by remember { mutableStateOf(GameConfigManager.baiLiangziLimit) }
        var c5SiDaoSan by remember { mutableStateOf(GameConfigManager.enableSiDaoSan) }
        var c6SanDaoSi by remember { mutableStateOf(GameConfigManager.enableSanDaoSi) }
        var c7ShuangLong by remember { mutableStateOf(GameConfigManager.enableShuangLongBaoZhu) }
        var c8BaDui by remember { mutableStateOf(GameConfigManager.enableBaDuiShiLiuCi) }
        var baDuiLimit by remember { mutableStateOf(GameConfigManager.baDuiShiLiuCiLimit) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(NiuJiuColors.Background)
                .systemBarsPadding()
        ) {
            RuleTopBar(title = "规则配置", onBack = onBack)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = "配置将在确认后冻结为规则快照，整局不可修改",
                    fontSize = 12.sp,
                    color = NiuJiuColors.TextSecondary,
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                RuleGroupCard(title = "特殊牌型") {
                    RuleSwitchRow(
                        title = "神鱼神摆",
                        description = "开局头三张牌若组成鱼或摆，自动出牌并占叶数，但不获得出牌权。",
                        checked = c1ShenFish,
                        onCheckedChange = { checked ->
                            c1ShenFish = checked
                            GameConfigManager.enableShenFishBai = checked
                            if (!checked) {
                                c2Liangzi = false
                                GameConfigManager.enableFishBaiLiangzi = false
                            }
                        }
                    )
                    RuleDivider()
                    RuleSwitchRow(
                        title = "鱼亮子与摆亮子",
                        description = "启用由鱼/摆组成的亮子牌型，按亮子计信子；摆亮子可吃鱼亮子。",
                        checked = c2Liangzi,
                        enabled = c1ShenFish,
                        onCheckedChange = { checked ->
                            c2Liangzi = checked
                            GameConfigManager.enableFishBaiLiangzi = checked
                        }
                    )
                    RuleDivider()
                    LimitDropdownRow(
                        label = "鱼亮子二级限制",
                        selected = fishLimit,
                        options = FISH_LIANGZI_OPTIONS,
                        enabled = c1ShenFish && c2Liangzi,
                        onSelect = {
                            fishLimit = it
                            GameConfigManager.fishLiangziLimit = it
                        }
                    )
                    LimitDropdownRow(
                        label = "摆亮子二级限制",
                        selected = baiLimit,
                        options = BAI_LIANGZI_OPTIONS,
                        enabled = c1ShenFish && c2Liangzi,
                        onSelect = {
                            baiLimit = it
                            GameConfigManager.baiLiangziLimit = it
                        }
                    )
                }

                Spacer(Modifier.height(16.dp))

                RuleGroupCard(title = "抢头出牌权") {
                    RuleSwitchRow(
                        title = "四道三",
                        description = "四套三张同点数牌（共 12 张），满足条件可抢头出牌权。",
                        checked = c5SiDaoSan,
                        onCheckedChange = { checked ->
                            c5SiDaoSan = checked
                            GameConfigManager.enableSiDaoSan = checked
                        }
                    )
                    RuleDivider()
                    RuleSwitchRow(
                        title = "三道四",
                        description = "三套四张同点数牌（共 12 张），满足条件可抢头出牌权。",
                        checked = c6SanDaoSi,
                        onCheckedChange = { checked ->
                            c6SanDaoSi = checked
                            GameConfigManager.enableSanDaoSi = checked
                        }
                    )
                    RuleDivider()
                    RuleSwitchRow(
                        title = "双龙保珠",
                        description = "两副鱼 + 两副摆 + 一张虎（共 12 张），满足条件可抢头出牌权。",
                        checked = c7ShuangLong,
                        onCheckedChange = { checked ->
                            c7ShuangLong = checked
                            GameConfigManager.enableShuangLongBaoZhu = checked
                        }
                    )
                    RuleDivider()
                    RuleSwitchRow(
                        title = "八对十六朿",
                        description = "八组对子（共 16 张），满足条件可抢头出牌权。",
                        checked = c8BaDui,
                        onCheckedChange = { checked ->
                            c8BaDui = checked
                            GameConfigManager.enableBaDuiShiLiuCi = checked
                        }
                    )
                    LimitDropdownRow(
                        label = "八对十六朿二级限制",
                        selected = baDuiLimit,
                        options = BA_DUI_LIMIT_OPTIONS,
                        enabled = c8BaDui,
                        onSelect = {
                            baDuiLimit = it
                            GameConfigManager.baDuiShiLiuCiLimit = it
                        }
                    )
                }

                Spacer(Modifier.height(16.dp))
            }

            RuleDivider()

            Button(
                onClick = {
                    // 先解冻并重置，确保上一局冻结的配置不会吞掉本次写入
                    GameConfigManager.reset()
                    GameConfigManager.enableShenFishBai = c1ShenFish
                    GameConfigManager.enableFishBaiLiangzi = c2Liangzi
                    GameConfigManager.fishLiangziLimit = fishLimit
                    GameConfigManager.baiLiangziLimit = baiLimit
                    GameConfigManager.enableSiDaoSan = c5SiDaoSan
                    GameConfigManager.enableSanDaoSi = c6SanDaoSi
                    GameConfigManager.enableShuangLongBaoZhu = c7ShuangLong
                    GameConfigManager.enableBaDuiShiLiuCi = c8BaDui
                    GameConfigManager.baDuiShiLiuCiLimit = baDuiLimit
                    GameConfigManager.freeze()
                    onConfirm()
                },
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NiuJiuColors.Gold,
                    contentColor = NiuJiuColors.Background
                )
            ) {
                Text(
                    text = "确认配置",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 2.sp
                )
            }
        }
    }
}

@Composable
private fun RuleTopBar(
    title: String,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "←",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = NiuJiuColors.TextPrimary
            )
        }
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Serif,
            color = NiuJiuColors.TextPrimary,
            textAlign = TextAlign.Center,
            letterSpacing = 2.sp
        )
        Spacer(Modifier.width(40.dp))
    }
}

@Composable
private fun RuleGroupCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(NiuJiuColors.Surface)
            .border(1.dp, NiuJiuColors.Border.copy(alpha = 0.5f), shape)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(width = 3.dp, height = 14.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(NiuJiuColors.GoldLight)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif,
                color = NiuJiuColors.TextGold,
                letterSpacing = 1.sp
            )
        }
        Spacer(Modifier.height(6.dp))
        content()
    }
}

@Composable
private fun RuleSwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = if (enabled) NiuJiuColors.TextPrimary else NiuJiuColors.TextMuted
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = description,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = if (enabled) NiuJiuColors.TextSecondary else NiuJiuColors.TextMuted.copy(alpha = 0.7f)
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = NiuJiuColors.Background,
                checkedTrackColor = NiuJiuColors.Gold,
                uncheckedThumbColor = NiuJiuColors.TextSecondary,
                uncheckedTrackColor = NiuJiuColors.Background,
                uncheckedBorderColor = NiuJiuColors.Border
            )
        )
    }
}

@Composable
private fun LimitDropdownRow(
    label: String,
    selected: LimitOption,
    options: List<LimitOptionSpec>,
    enabled: Boolean,
    onSelect: (LimitOption) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val current = options.firstOrNull { it.option == selected } ?: options.first()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            fontSize = 14.sp,
            color = if (enabled) NiuJiuColors.TextPrimary else NiuJiuColors.TextMuted
        )
        Box {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (enabled) NiuJiuColors.Elevated else NiuJiuColors.Surface)
                    .border(
                        width = 1.dp,
                        color = if (enabled) NiuJiuColors.Border else NiuJiuColors.Border.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .clickable(enabled = enabled) { expanded = true }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = current.title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (enabled) NiuJiuColors.GoldLight else NiuJiuColors.TextMuted
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "▾",
                    fontSize = 12.sp,
                    color = if (enabled) NiuJiuColors.TextSecondary else NiuJiuColors.TextMuted
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.width(260.dp)
            ) {
                options.forEach { spec ->
                    val isSelected = spec.option == selected
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(
                                    text = spec.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) NiuJiuColors.GoldLight else NiuJiuColors.TextPrimary
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = spec.description,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    color = NiuJiuColors.TextSecondary
                                )
                            }
                        },
                        onClick = {
                            expanded = false
                            onSelect(spec.option)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun RuleDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(NiuJiuColors.Border.copy(alpha = 0.4f))
    )
}
