package com.niujiu.poker.core

/** 单条出牌/事件记录 */
data class EventRecord(
    val round: Int = 0,
    val playerId: Int = -1,
    val action: String = "",
    val detail: String = "",
    val timestamp: Long = System.currentTimeMillis()
) {
    /** 兼容别名 */
    val type: String get() = action
    val description: String get() = detail.ifEmpty { action }
}

/** 单轮对局记录 */
data class RoundRecord(
    val round: Int,
    val startTime: Long,
    val endTime: Long = 0L,
    val events: List<EventRecord> = emptyList(),
    val config: ConfigSnapshot? = null,
    val scores: Map<Int, Int> = emptyMap()
) {
    val roundNumber: Int get() = round
    val duration: Long get() = if (endTime > startTime) endTime - startTime else 0L
}

/** 对局历史记录（内存维护出牌序列，可导出 JSON） */
class GameHistory {
    private val _rounds = ArrayList<RoundRecord>()
    private val currentEvents = ArrayList<EventRecord>()
    private var currentRoundNumber = 0
    private var currentStartTime = 0L
    private var currentConfig: ConfigSnapshot? = null
    private var active = false
    private var roundCounter = 0

    val rounds: List<RoundRecord> get() = _rounds.toList()
    val roundRecords: List<RoundRecord> get() = rounds
    val records: List<RoundRecord> get() = rounds
    val events: List<EventRecord> get() = currentEvents.toList()

    @Synchronized
    fun addEvent(event: EventRecord): EventRecord {
        ensureActive()
        val stamped = if (event.round == 0 || event.round == currentRoundNumber) {
            event.copy(round = currentRoundNumber, timestamp = nextTimestamp(event.timestamp))
        } else {
            event.copy(timestamp = nextTimestamp(event.timestamp))
        }
        currentEvents.add(stamped)
        return stamped
    }

    fun addEvent(description: String): EventRecord =
        addEvent(playerId = -1, action = description)

    fun addEvent(action: String, detail: String): EventRecord =
        addEvent(playerId = -1, action = action, detail = detail)

    fun addEvent(action: String, player: Int, detail: String = "", timestamp: Long = System.currentTimeMillis()): EventRecord =
        addEvent(playerId = player, action = action, detail = detail, timestamp = timestamp)

    @Synchronized
    fun addEvent(
        playerId: Int,
        action: String,
        detail: String = "",
        timestamp: Long = System.currentTimeMillis()
    ): EventRecord {
        ensureActive()
        val event = EventRecord(
            round = currentRoundNumber,
            playerId = playerId,
            action = action,
            detail = detail,
            timestamp = nextTimestamp(timestamp)
        )
        currentEvents.add(event)
        return event
    }

    @Synchronized
    fun startNewRound(config: ConfigSnapshot? = GameConfigManager.snapshot()): Int {
        if (active) {
            endCurrentRound()
        }
        roundCounter++
        currentRoundNumber = roundCounter
        currentStartTime = System.currentTimeMillis()
        currentConfig = config
        currentEvents.clear()
        active = true
        return currentRoundNumber
    }

    @Synchronized
    fun endCurrentRound(scores: Map<Int, Int> = emptyMap()): RoundRecord? {
        if (!active) return null
        val record = RoundRecord(
            round = currentRoundNumber,
            startTime = currentStartTime,
            endTime = System.currentTimeMillis(),
            events = currentEvents.toList(),
            config = currentConfig,
            scores = scores.toMap()
        )
        _rounds.add(record)
        currentEvents.clear()
        active = false
        return record
    }

    /** 导出全部记录为 JSON 文本（含当前未结束轮次） */
    @Synchronized
    fun export(): String {
        val all = ArrayList<RoundRecord>(_rounds.size + 1)
        all.addAll(_rounds)
        if (active) {
            all.add(
                RoundRecord(
                    round = currentRoundNumber,
                    startTime = currentStartTime,
                    endTime = 0L,
                    events = currentEvents.toList(),
                    config = currentConfig,
                    scores = emptyMap()
                )
            )
        }
        return toJson(all)
    }

    fun export(records: List<RoundRecord>): String = toJson(records)

    fun toJson(): String = export()

    @Synchronized
    fun clear() {
        _rounds.clear()
        currentEvents.clear()
        currentRoundNumber = 0
        currentStartTime = 0L
        currentConfig = null
        active = false
        roundCounter = 0
    }

    private fun ensureActive() {
        if (!active) {
            // 未显式开局时自动开始第 1 轮
            startNewRound()
        }
    }

    private fun nextTimestamp(candidate: Long): Long {
        return if (candidate > 0) candidate else System.currentTimeMillis()
    }

    private fun toJson(records: List<RoundRecord>): String {
        val sb = StringBuilder()
        sb.append("{\"rounds\":[")
        for ((ri, round) in records.withIndex()) {
            if (ri > 0) sb.append(',')
            sb.append("{\"round\":").append(round.round)
            sb.append(",\"startTime\":").append(round.startTime)
            sb.append(",\"endTime\":").append(round.endTime)
            sb.append(",\"events\":[")
            for ((ei, event) in round.events.withIndex()) {
                if (ei > 0) sb.append(',')
                sb.append("{\"timestamp\":").append(event.timestamp)
                sb.append(",\"round\":").append(event.round)
                sb.append(",\"playerId\":").append(event.playerId)
                sb.append(",\"action\":\"").append(escape(event.action)).append('"')
                sb.append(",\"detail\":\"").append(escape(event.detail)).append("\"}")
            }
            sb.append("],\"config\":")
            appendConfig(sb, round.config)
            sb.append(",\"scores\":{")
            var si = 0
            for ((pid, score) in round.scores) {
                if (si++ > 0) sb.append(',')
                sb.append('"').append(pid).append("\":").append(score)
            }
            sb.append("}}")
        }
        sb.append("]}")
        return sb.toString()
    }

    private fun appendConfig(sb: StringBuilder, config: ConfigSnapshot?) {
        if (config == null) {
            sb.append("null")
            return
        }
        sb.append("{\"enableShenFishBai\":").append(config.enableShenFishBai)
        sb.append(",\"enableFishBaiLiangzi\":").append(config.enableFishBaiLiangzi)
        sb.append(",\"fishLiangziLimit\":\"").append(config.fishLiangziLimit.name).append('"')
        sb.append(",\"baiLiangziLimit\":\"").append(config.baiLiangziLimit.name).append('"')
        sb.append(",\"enableSiDaoSan\":").append(config.enableSiDaoSan)
        sb.append(",\"enableSanDaoSi\":").append(config.enableSanDaoSi)
        sb.append(",\"enableShuangLongBaoZhu\":").append(config.enableShuangLongBaoZhu)
        sb.append(",\"enableBaDuiShiLiuCi\":").append(config.enableBaDuiShiLiuCi)
        sb.append(",\"baDuiShiLiuCiLimit\":\"").append(config.baDuiShiLiuCiLimit.name).append('"')
        sb.append('}')
    }

    private fun escape(text: String): String {
        val sb = StringBuilder(text.length + 8)
        for (ch in text) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (ch < ' ') {
                    sb.append("\\u").append(String.format("%04x", ch.code))
                } else {
                    sb.append(ch)
                }
            }
        }
        return sb.toString()
    }
}
