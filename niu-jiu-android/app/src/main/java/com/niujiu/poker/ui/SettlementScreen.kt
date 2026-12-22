package com.niujiu.poker.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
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

private data class SettlementPlayer(
    val name: String,
    val rank: Int,
    val score: Int,
    val detail: String
)

@Composable
fun SettlementScreen(
    onPlayAgain: () -> Unit,
    onBackToLobby: () -> Unit
) {
    NiuJiuTheme {
        val results = remember {
            listOf(
                SettlementPlayer(
                    name = "张三丰",
                    rank = 1,
                    score = 480,
                    detail = "信子×3 · 叶数 11"
                ),
                SettlementPlayer(
                    name = "李逍遥",
                    rank = 2,
                    score = -120,
                    detail = "信子×1 · 叶数 7"
                ),
                SettlementPlayer(
                    name = "赵灵儿",
                    rank = 3,
                    score = -360,
                    detail = "信子×0 · 叶数 4"
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(NiuJiuColors.Background)
                .systemBarsPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(24.dp))
            Text(
                text = "对局结算",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif,
                color = NiuJiuColors.TextGold,
                letterSpacing = 4.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "本局结束 · 经典牛九",
                fontSize = 13.sp,
                color = NiuJiuColors.TextSecondary,
                letterSpacing = 1.sp
            )
            Spacer(Modifier.height(28.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                results.forEach { player ->
                    SettlementCard(
                        player = player,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            Button(
                onClick = onPlayAgain,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NiuJiuColors.Gold,
                    contentColor = NiuJiuColors.Background
                )
            ) {
                Text(
                    text = "再来一局",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 2.sp
                )
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onBackToLobby,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, NiuJiuColors.Gold),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = NiuJiuColors.Surface,
                    contentColor = NiuJiuColors.TextGold
                )
            ) {
                Text(
                    text = "返回大厅",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 2.sp
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SettlementCard(
    player: SettlementPlayer,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    val isWinner = player.rank == 1

    Column(
        modifier = modifier
            .clip(shape)
            .background(NiuJiuColors.Surface)
            .border(
                width = if (isWinner) 2.dp else 1.dp,
                color = if (isWinner) NiuJiuColors.GoldLight else NiuJiuColors.Border.copy(alpha = 0.5f),
                shape = shape
            )
            .padding(horizontal = 6.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.height(20.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isWinner) {
                Text(
                    text = "♛",
                    fontSize = 16.sp,
                    color = NiuJiuColors.TextGold
                )
            }
        }
        Text(
            text = "第${player.rank}名",
            fontSize = 12.sp,
            fontWeight = if (isWinner) FontWeight.Bold else FontWeight.Normal,
            color = if (isWinner) NiuJiuColors.TextGold else NiuJiuColors.TextSecondary
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = player.name,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = NiuJiuColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = if (player.score > 0) "+${player.score}" else player.score.toString(),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Serif,
            color = NiuJiuColors.TextGold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = player.detail,
            fontSize = 10.sp,
            lineHeight = 14.sp,
            color = NiuJiuColors.TextSecondary,
            textAlign = TextAlign.Center
        )
    }
}
