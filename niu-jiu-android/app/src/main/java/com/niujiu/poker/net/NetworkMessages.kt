package com.niujiu.poker.net

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * P2P 网络消息协议（kotlinx.serialization JSON）。
 * 房主为权威节点，客机只发送操作指令，房主验证后广播结果。
 */
@Serializable
enum class MessageType {
    HEARTBEAT,
    ROOM_STATE,
    PLAYER_JOIN,
    PLAYER_LEAVE,
    GAME_START,
    CHU_PAI,
    CHI_PAI,
    KOU_PAI,
    XIAN_PAI,
    TIE_PAI,
    ROUND_END,
    GAME_END,
    SYNC_STATE
}

/** 房间状态快照，用于房间预览与大厅展示（房主低频广播）。 */
@Serializable
data class RoomStateSnapshot(
    val roomCode: String,
    val hostName: String,
    val currentPlayers: Int,
    val maxPlayers: Int,
    val waitingSeconds: Int,
    val configSummary: List<String>
)

/** 出牌指令。 */
@Serializable
data class ChuPaiMessage(
    val playerId: Int,
    val cardIds: List<Int>,
    val cardType: String
)

/** 吃牌指令。 */
@Serializable
data class ChiPaiMessage(
    val attackerId: Int,
    val targetId: Int,
    val attackerCardIds: List<Int>,
    val targetCardIds: List<Int>,
    val cardType: String
)

/** 统一消息信封，业务负载以 JSON 字符串放在 payloadJson 中。 */
@Serializable
data class NetMessage(
    val type: MessageType,
    val payloadJson: String = ""
)

private val netJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    isLenient = true
}

/** 消息编码为 JSON 字符串。 */
fun encode(msg: NetMessage): String = netJson.encodeToString(msg)

/** 消息解码，任何异常（格式错误/未知类型等）返回 null，绝不抛出。 */
fun decode(s: String): NetMessage? = try {
    netJson.decodeFromString<NetMessage>(s)
} catch (_: Throwable) {
    null
}
