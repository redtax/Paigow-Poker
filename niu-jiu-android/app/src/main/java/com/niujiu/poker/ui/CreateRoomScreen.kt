package com.niujiu.poker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random

private const val ROOM_CODE_LENGTH = 8
private const val ROOM_CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

private fun generateRoomCode(): String =
    (1..ROOM_CODE_LENGTH)
        .map { ROOM_CODE_ALPHABET[Random.nextInt(ROOM_CODE_ALPHABET.length)] }
        .joinToString("")

@Composable
fun CreateRoomScreen(
    onBack: () -> Unit,
    onRoomCreated: (roomCode: String) -> Unit
) {
    NiuJiuTheme {
        val clipboard = LocalClipboardManager.current
        var roomCode by remember { mutableStateOf(generateRoomCode()) }
        var playerCount by remember { mutableStateOf(3) }
        var copied by remember { mutableStateOf(false) }

        LaunchedEffect(copied) {
            if (copied) {
                delay(1500)
                copied = false
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(NiuJiuColors.Background)
                .systemBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            ScreenTopBar(title = "创建房间", onBack = onBack)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp)
            ) {
                RoomSectionCard(title = "玩家人数") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        listOf(3, 4).forEach { count ->
                            val selected = playerCount == count
                            val shape = RoundedCornerShape(12.dp)
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .clip(shape)
                                    .background(
                                        if (selected) NiuJiuColors.Gold.copy(alpha = 0.18f)
                                        else NiuJiuColors.Elevated
                                    )
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) NiuJiuColors.GoldLight else NiuJiuColors.Border,
                                        shape = shape
                                    )
                                    .clickable { playerCount = count },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = null,
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = NiuJiuColors.GoldLight,
                                        unselectedColor = NiuJiuColors.TextMuted
                                    )
                                )
                                Text(
                                    text = "${count}人局",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) NiuJiuColors.TextGold else NiuJiuColors.TextSecondary
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                RoomSectionCard(title = "房间码") {
                    val codeShape = RoundedCornerShape(12.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .clip(codeShape)
                            .background(NiuJiuColors.Background)
                            .border(1.dp, NiuJiuColors.Gold.copy(alpha = 0.6f), codeShape)
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = roomCode,
                            modifier = Modifier.weight(1f),
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = NiuJiuColors.GoldLight,
                            letterSpacing = 3.sp,
                            maxLines = 1
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (copied) NiuJiuColors.Success.copy(alpha = 0.2f)
                                    else NiuJiuColors.Elevated
                                )
                                .clickable {
                                    clipboard.setText(AnnotatedString(roomCode))
                                    copied = true
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (copied) "已复制" else "复制",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (copied) NiuJiuColors.Success else NiuJiuColors.GoldLight
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "8 位大写字母/数字组合，已剔除易混淆的 I、O、0、1",
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = NiuJiuColors.TextSecondary
                    )
                }

                Spacer(Modifier.height(16.dp))

                RoomSectionCard(title = "对局说明") {
                    RoomHintRow("开局后由房主统一配置 8 项规则并冻结快照")
                    Spacer(Modifier.height(8.dp))
                    RoomHintRow("每位玩家获得 16 张手牌，依次出牌/吃牌/扣牌/掀牌/贴牌")
                    Spacer(Modifier.height(8.dp))
                    RoomHintRow("率先出够 11 叶朿牌，或出够 6 叶够牌即获胜")
                }
            }

            Text(
                text = "房主即主机，客机通过房间码加入",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                fontSize = 12.sp,
                color = NiuJiuColors.TextMuted,
                textAlign = TextAlign.Center
            )

            Button(
                onClick = { onRoomCreated(roomCode) },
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
                    text = "下一步：配置规则",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 1.sp
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ScreenTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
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
private fun RoomSectionCard(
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
            .padding(16.dp)
    ) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = NiuJiuColors.TextSecondary,
            letterSpacing = 1.sp
        )
        Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun RoomHintRow(text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .padding(top = 5.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(NiuJiuColors.GoldLight)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = NiuJiuColors.TextSecondary
        )
    }
}
