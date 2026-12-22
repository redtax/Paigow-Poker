package com.niujiu.poker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class DemoRecord(
    val id: String,
    val date: String,
    val duration: String,
    val players: String,
    val scoreSummary: String
)

private fun demoRecords(): List<DemoRecord> = listOf(
    DemoRecord(
        id = "rec-001",
        date = "2026-12-22 14:36",
        duration = "12分18秒",
        players = "张三丰、李逍遥、赵灵儿",
        scoreSummary = "张三丰 +480 · 李逍遥 -120 · 赵灵儿 -360"
    ),
    DemoRecord(
        id = "rec-002",
        date = "2026-12-22 13:58",
        duration = "09分45秒",
        players = "张三丰、李逍遥、赵灵儿",
        scoreSummary = "李逍遥 +260 · 张三丰 -60 · 赵灵儿 -200"
    ),
    DemoRecord(
        id = "rec-003",
        date = "2026-12-21 22:10",
        duration = "15分02秒",
        players = "张三丰、李逍遥、赵灵儿",
        scoreSummary = "张三丰 +520 · 李逍遥 -180 · 赵灵儿 -340"
    ),
    DemoRecord(
        id = "rec-004",
        date = "2026-12-21 21:30",
        duration = "08分36秒",
        players = "张三丰、李逍遥、赵灵儿",
        scoreSummary = "赵灵儿 +300 · 张三丰 -100 · 李逍遥 -200"
    ),
    DemoRecord(
        id = "rec-005",
        date = "2026-12-20 20:15",
        duration = "11分27秒",
        players = "张三丰、李逍遥、赵灵儿",
        scoreSummary = "张三丰 +140 · 李逍遥 -40 · 赵灵儿 -100"
    )
)

@Composable
fun RecordsScreen(
    onBack: () -> Unit,
    onOpenRecord: (recordId: String) -> Unit
) {
    NiuJiuTheme {
        val records = remember { demoRecords() }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(NiuJiuColors.Background)
                .systemBarsPadding()
        ) {
            RecordsTopBar(title = "战局记录", onBack = onBack)

            if (records.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "暂无对局记录",
                        fontSize = 15.sp,
                        color = NiuJiuColors.TextMuted
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(records, key = { it.id }) { record ->
                        RecordCard(
                            record = record,
                            onClick = { onOpenRecord(record.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecordsTopBar(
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
private fun RecordCard(
    record: DemoRecord,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(NiuJiuColors.Surface)
            .border(1.dp, NiuJiuColors.Border.copy(alpha = 0.5f), shape)
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = record.date,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = NiuJiuColors.TextPrimary
            )
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(NiuJiuColors.Elevated)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "时长 ${record.duration}",
                    fontSize = 11.sp,
                    color = NiuJiuColors.TextSecondary
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = record.players,
            fontSize = 13.sp,
            color = NiuJiuColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = record.scoreSummary,
                modifier = Modifier.weight(1f),
                fontSize = 12.sp,
                color = NiuJiuColors.TextGold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "查看 ›",
                fontSize = 12.sp,
                color = NiuJiuColors.GoldLight
            )
        }
    }
}
