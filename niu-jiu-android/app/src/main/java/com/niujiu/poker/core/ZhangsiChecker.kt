package com.niujiu.poker.core

/** 胀死检查器（A4）：桌面牌数 + 出牌数 ≤ 16 */
class ZhangsiChecker {
    fun canPlay(tableCardCount: Int, cardsToPlay: Int): Boolean {
        if (tableCardCount < 0 || cardsToPlay < 0) return false
        return tableCardCount + cardsToPlay <= 16
    }

    fun maxPlayable(tableCardCount: Int): Int {
        if (tableCardCount < 0) return 0
        return (16 - tableCardCount).coerceAtLeast(0)
    }
}
