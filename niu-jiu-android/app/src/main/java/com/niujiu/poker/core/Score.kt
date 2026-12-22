package com.niujiu.poker.core

/** 玩家得分排名条目 */
data class PlayerScore(
    val playerId: Int,
    val playerName: String,
    val score: Int,
    val rank: Int,
    val leafCount: Int,
    val xinziCount: Int,
    val details: String
)

/** 得分汇总计算器（A12） */
class ScoreCalculator(
    private val xinzi: XinziCalculator,
    private val budget: XianziBudgetSettler
) {

    /** 基础分（叶数）+ 信子分 */
    fun calcPlayerScore(leafCount: Int, types: List<CardTypeDetail>): Int {
        val totalXinzi = types.sumOf { xinzi.calcXinzi(it) }
        return xinzi.calcScore(leafCount, totalXinzi)
    }

    /** 按总分降序排名；同分并列，后续名次跳过 */
    fun rankings(scores: Map<Int, Int>, names: Map<Int, String>): List<PlayerScore> {
        val sorted = scores.entries.sortedWith(
            compareByDescending<Map.Entry<Int, Int>> { it.value }.thenBy { it.key }
        )
        val result = ArrayList<PlayerScore>(sorted.size)
        var lastScore: Int? = null
        var lastRank = 0
        for ((index, entry) in sorted.withIndex()) {
            val rank = if (lastScore != null && entry.value == lastScore) lastRank else index + 1
            lastScore = entry.value
            lastRank = rank
            result.add(
                PlayerScore(
                    playerId = entry.key,
                    playerName = names[entry.key] ?: "玩家${entry.key}",
                    score = entry.value,
                    rank = rank,
                    leafCount = 0,
                    xinziCount = 0,
                    details = "得分=${entry.value}"
                )
            )
        }
        return result
    }
}

/** 胜利类型 */
enum class WinType { NONE, GOU_WIN, CI_WIN }

/** 胜利条件判定器（A13）：≥11叶朿牌，≥6叶够牌 */
class WinConditionChecker {
    fun winType(leafCount: Int): WinType = when {
        leafCount >= 11 -> WinType.CI_WIN
        leafCount >= 6 -> WinType.GOU_WIN
        else -> WinType.NONE
    }
}
