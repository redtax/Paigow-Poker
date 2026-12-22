package com.niujiu.poker.ui

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val PREFS_NAME = "niujiu_prefs"
private const val KEY_NICKNAME = "player_nickname"
private const val NICKNAME_MAX_LENGTH = 12

@Composable
fun LobbyScreen(
    onCreateRoom: () -> Unit,
    onJoinRoom: (String) -> Unit,
    onRecords: () -> Unit,
    onSettings: () -> Unit
) {
    NiuJiuTheme {
        val context = LocalContext.current
        val prefs = remember {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
        var nickname by remember {
            mutableStateOf(prefs.getString(KEY_NICKNAME, "") ?: "")
        }
        var showJoinDialog by remember { mutableStateOf(false) }
        var showNicknameDialog by remember { mutableStateOf(false) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(NiuJiuColors.Background)
                .systemBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(0.8f))

            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(NiuJiuColors.Surface)
                    .border(1.dp, NiuJiuColors.Gold, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "牛",
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    color = NiuJiuColors.GoldLight
                )
            }

            Spacer(Modifier.height(24.dp))
            Text(
                text = "牛九牌",
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif,
                color = NiuJiuColors.TextGold,
                letterSpacing = 8.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "国风雅韵 · 以牌会友",
                fontSize = 14.sp,
                color = NiuJiuColors.TextSecondary,
                letterSpacing = 2.sp
            )

            Spacer(Modifier.weight(1f))

            LobbyPrimaryButton(text = "创建房间", onClick = onCreateRoom)
            Spacer(Modifier.height(12.dp))
            LobbyGoldOutlinedButton(text = "加入房间", onClick = { showJoinDialog = true })
            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LobbySecondaryButton(
                    text = "战局记录",
                    onClick = onRecords,
                    modifier = Modifier.weight(1f)
                )
                LobbySecondaryButton(
                    text = "设置",
                    onClick = onSettings,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.weight(0.6f))

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { showNicknameDialog = true }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "玩家：",
                    fontSize = 13.sp,
                    color = NiuJiuColors.TextMuted
                )
                Text(
                    text = nickname.ifBlank { "未设置昵称" },
                    fontSize = 14.sp,
                    color = if (nickname.isBlank()) NiuJiuColors.TextMuted else NiuJiuColors.TextPrimary,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "修改",
                    fontSize = 12.sp,
                    color = NiuJiuColors.GoldLight
                )
            }
            Spacer(Modifier.height(8.dp))
        }

        if (showJoinDialog) {
            JoinRoomDialog(
                onDismiss = { showJoinDialog = false },
                onConfirm = { code ->
                    showJoinDialog = false
                    onJoinRoom(code)
                }
            )
        }

        if (showNicknameDialog) {
            NicknameDialog(
                current = nickname,
                onDismiss = { showNicknameDialog = false },
                onConfirm = { input ->
                    val trimmed = input.trim().take(NICKNAME_MAX_LENGTH)
                    nickname = trimmed
                    prefs.edit().putString(KEY_NICKNAME, trimmed).apply()
                    showNicknameDialog = false
                }
            )
        }
    }
}

@Composable
private fun LobbyPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = NiuJiuColors.Gold,
            contentColor = NiuJiuColors.Background
        )
    ) {
        Text(
            text = text,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Serif,
            letterSpacing = 2.sp
        )
    }
}

@Composable
private fun LobbyGoldOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, NiuJiuColors.Gold),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = NiuJiuColors.Surface,
            contentColor = NiuJiuColors.TextGold
        )
    ) {
        Text(
            text = text,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Serif,
            letterSpacing = 2.sp
        )
    }
}

@Composable
private fun LobbySecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(46.dp),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, NiuJiuColors.Border),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = NiuJiuColors.Surface,
            contentColor = NiuJiuColors.TextSecondary
        )
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun JoinRoomDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var code by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NiuJiuColors.Elevated,
        shape = RoundedCornerShape(16.dp),
        title = {
            Text(
                text = "加入房间",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif,
                color = NiuJiuColors.TextPrimary
            )
        },
        text = {
            Column {
                Text(
                    text = "请输入 8 位房间码",
                    fontSize = 13.sp,
                    color = NiuJiuColors.TextSecondary
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = code,
                    onValueChange = { input ->
                        code = input
                            .filter { it in 'A'..'Z' || it in 'a'..'z' || it in '0'..'9' }
                            .uppercase()
                            .take(8)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "例如 AB23CD45",
                            color = NiuJiuColors.TextMuted,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    textStyle = TextStyle(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = NiuJiuColors.GoldLight,
                        letterSpacing = 3.sp,
                        textAlign = TextAlign.Center
                    ),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NiuJiuColors.GoldLight,
                        unfocusedBorderColor = NiuJiuColors.Border,
                        cursorColor = NiuJiuColors.GoldLight,
                        focusedContainerColor = NiuJiuColors.Background,
                        unfocusedContainerColor = NiuJiuColors.Background
                    )
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(code) },
                enabled = code.length == 8,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = NiuJiuColors.GoldLight,
                    disabledContentColor = NiuJiuColors.TextMuted
                )
            ) {
                Text("加入", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = NiuJiuColors.TextSecondary)
            ) {
                Text("取消", fontSize = 15.sp)
            }
        }
    )
}

@Composable
private fun NicknameDialog(
    current: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var input by remember { mutableStateOf(current) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NiuJiuColors.Elevated,
        shape = RoundedCornerShape(16.dp),
        title = {
            Text(
                text = "修改昵称",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif,
                color = NiuJiuColors.TextPrimary
            )
        },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it.take(NICKNAME_MAX_LENGTH) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = {
                    Text(text = "输入玩家昵称", color = NiuJiuColors.TextMuted, fontSize = 15.sp)
                },
                textStyle = TextStyle(
                    fontSize = 16.sp,
                    color = NiuJiuColors.TextPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NiuJiuColors.GoldLight,
                    unfocusedBorderColor = NiuJiuColors.Border,
                    cursorColor = NiuJiuColors.GoldLight,
                    focusedContainerColor = NiuJiuColors.Background,
                    unfocusedContainerColor = NiuJiuColors.Background
                )
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(input) },
                enabled = input.isNotBlank(),
                colors = ButtonDefaults.textButtonColors(
                    contentColor = NiuJiuColors.GoldLight,
                    disabledContentColor = NiuJiuColors.TextMuted
                )
            ) {
                Text("保存", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = NiuJiuColors.TextSecondary)
            ) {
                Text("取消", fontSize = 15.sp)
            }
        }
    )
}
