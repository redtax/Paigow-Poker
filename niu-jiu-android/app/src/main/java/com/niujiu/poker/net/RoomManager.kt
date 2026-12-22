package com.niujiu.poker.net

import com.niujiu.poker.core.ConfigSnapshot
import com.niujiu.poker.core.GameConfigManager
import com.niujiu.poker.core.LimitOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.Serializable
import java.security.SecureRandom

/**
 * 房间管理单例：创建房间、生成房间码、加入/离开、预览、配置快照与开局锁定。
 */
object RoomManager {

    @Serializable
    data class PlayerInfo(
        val playerId: Int,
        val playerName: String,
        val seatIndex: Int,
        val isReady: Boolean,
        val isHost: Boolean
    )

    private const val ROOM_CODE_LENGTH = 8
    // 去掉容易混淆的 I/O/0/1
    private const val ROOM_CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private const val DEFAULT_MAX_PLAYERS = 3
    private const val DEFAULT_HOST_NAME = "房主"
    private const val HOST_PLAYER_ID = 0
    private const val LOCAL_GUEST_PLAYER_ID = 1

    private val random = SecureRandom()

    var roomCode: String? = null
    var isHost: Boolean = false

    val players = MutableStateFlow<List<PlayerInfo>>(emptyList())

    private var hostName: String = ""
    private var roomMaxPlayers: Int = DEFAULT_MAX_PLAYERS
    private var roomCreatedAt: Long = 0L

    /** 生成 8 位大写字母数字房间码（已去除 I/O/0/1）。 */
    fun generateRoomCode(): String {
        val chars = ROOM_CODE_CHARS
        val builder = StringBuilder(ROOM_CODE_LENGTH)
        repeat(ROOM_CODE_LENGTH) {
            builder.append(chars[random.nextInt(chars.length)])
        }
        return builder.toString()
    }

    /** 创建房间并成为房主，返回 8 位房间码。 */
    fun createRoom(hostName: String, maxPlayers: Int = 3): String {
        val code = generateRoomCode()
        val safeMax = if (maxPlayers > 0) maxPlayers else DEFAULT_MAX_PLAYERS
        val safeName = hostName.ifBlank { DEFAULT_HOST_NAME }
        roomCode = code
        isHost = true
        this.hostName = safeName
        roomMaxPlayers = safeMax
        roomCreatedAt = System.currentTimeMillis()
        players.value = listOf(
            PlayerInfo(
                playerId = HOST_PLAYER_ID,
                playerName = safeName,
                seatIndex = 0,
                isReady = true,
                isHost = true
            )
        )
        return code
    }

    /**
     * 加入房间（本地模拟入座）。
     * 真实场景下由 P2P 信令与房主 ROOM_STATE/SYNC_STATE 广播补齐其他玩家信息。
     */
    fun joinRoom(code: String, playerName: String) {
        val normalized = normalizeCode(code)
        val safeName = playerName.ifBlank { "玩家" }
        roomCode = normalized
        isHost = false
        hostName = ""
        roomMaxPlayers = DEFAULT_MAX_PLAYERS
        roomCreatedAt = System.currentTimeMillis()
        players.value = listOf(
            PlayerInfo(
                playerId = LOCAL_GUEST_PLAYER_ID,
                playerName = safeName,
                seatIndex = 1,
                isReady = true,
                isHost = false
            )
        )
    }

    /** 离开房间，清理房间状态并断开 P2P 连接。 */
    fun leaveRoom() {
        roomCode = null
        isHost = false
        hostName = ""
        roomMaxPlayers = DEFAULT_MAX_PLAYERS
        roomCreatedAt = 0L
        players.value = emptyList()
        try {
            P2PManager.close()
        } catch (_: Throwable) {
            // 网络层未初始化时忽略
        }
    }

    /** 读取当前规则配置快照（开局前房主可调）。 */
    fun updateConfig(): ConfigSnapshot = GameConfigManager.snapshot()

    /** 开始游戏：冻结规则配置快照，整局不可修改。 */
    fun startGame() {
        GameConfigManager.freeze()
    }

    /**
     * 房间预览：校验房间码后返回本地模拟快照。
     * 若预览的是当前所在房间，则返回真实房主/人数/等待时长；否则返回模拟默认值。
     * 房间码格式非法返回 null。
     */
    fun preview(code: String): RoomStateSnapshot? {
        val normalized = normalizeCode(code)
        if (!isValidRoomCode(normalized)) return null
        val isCurrentRoom = roomCode == normalized
        val waitingSeconds = if (isCurrentRoom && roomCreatedAt > 0L) {
            ((System.currentTimeMillis() - roomCreatedAt) / 1000L).coerceAtLeast(0L).toInt()
        } else {
            0
        }
        return RoomStateSnapshot(
            roomCode = normalized,
            hostName = if (isCurrentRoom && hostName.isNotBlank()) hostName else DEFAULT_HOST_NAME,
            currentPlayers = if (isCurrentRoom) players.value.size.coerceAtLeast(1) else 1,
            maxPlayers = if (isCurrentRoom) roomMaxPlayers else DEFAULT_MAX_PLAYERS,
            waitingSeconds = waitingSeconds,
            configSummary = buildConfigSummary()
        )
    }

    // ---------------- 内部实现 ----------------

    private fun normalizeCode(code: String): String = code.trim().uppercase()

    private fun isValidRoomCode(code: String): Boolean {
        if (code.length != ROOM_CODE_LENGTH) return false
        return code.all { ROOM_CODE_CHARS.contains(it) }
    }

    private fun buildConfigSummary(): List<String> {
        val summary = ArrayList<String>(9)
        summary.add(if (GameConfigManager.enableShenFishBai) "神鱼神摆：开启" else "神鱼神摆：关闭")
        summary.add(
            if (GameConfigManager.enableFishBaiLiangzi) "鱼亮子/摆亮子：开启" else "鱼亮子/摆亮子：关闭"
        )
        summary.add("鱼亮子限制：${limitLabel(GameConfigManager.fishLiangziLimit)}")
        summary.add("摆亮子限制：${limitLabel(GameConfigManager.baiLiangziLimit)}")
        summary.add(if (GameConfigManager.enableSiDaoSan) "四道三：启用" else "四道三：禁用")
        summary.add(if (GameConfigManager.enableSanDaoSi) "三道四：启用" else "三道四：禁用")
        summary.add(if (GameConfigManager.enableShuangLongBaoZhu) "双龙保珠：启用" else "双龙保珠：禁用")
        summary.add(if (GameConfigManager.enableBaDuiShiLiuCi) "八对十六朿：启用" else "八对十六朿：禁用")
        summary.add("八对十六朿限制：${limitLabel(GameConfigManager.baDuiShiLiuCiLimit)}")
        return summary
    }

    private fun limitLabel(option: LimitOption): String = when (option) {
        LimitOption.OPTION_A -> "选项A"
        LimitOption.OPTION_B -> "选项B"
        else -> option.toString()
    }
}
