package com.niujiu.poker.core

/**
 * 漏吃追踪器（A7）：前不吃后不打。
 * 记录错过吃牌机会的牌型组合，本局内禁打；不跨局，新一局开始时调用 clear() 重置。
 */
class MissedEatTracker {
    private val bannedKeys = HashSet<String>()
    private val bannedTypes = HashSet<CardType>()
    private val detector = CardTypeDetector()

    fun recordMissedEat(cards: List<Card>) {
        bannedKeys.add(keyOf(cards))
    }

    fun recordMissedEat(detail: CardTypeDetail) {
        recordMissedEat(detail.cards)
    }

    fun recordMissedEat(type: CardType) {
        bannedTypes.add(type)
    }

    fun recordMissedEat(cards: List<Card>, type: CardType) {
        bannedKeys.add(keyOf(cards))
    }

    fun recordMissedEat(type: CardType, cards: List<Card>) {
        bannedKeys.add(keyOf(cards))
    }

    fun recordMissedEat(attacker: CardTypeDetail, target: CardTypeDetail) {
        recordMissedEat(attacker)
    }

    fun recordMissedEat(cards: List<Card>, target: CardTypeDetail) {
        recordMissedEat(cards)
    }

    fun recordMissedEat(target: CardTypeDetail, cards: List<Card>) {
        recordMissedEat(cards)
    }

    fun recordMissedEat(playerId: Int, cards: List<Card>) {
        recordMissedEat(cards)
    }

    fun recordMissedEat(attackerCards: List<Card>, targetCards: List<Card>) {
        recordMissedEat(attackerCards)
    }

    fun isBanned(cards: List<Card>): Boolean {
        if (keyOf(cards) in bannedKeys) return true
        if (bannedTypes.isNotEmpty()) {
            val type = detector.detect(cards)?.type
            if (type != null && type in bannedTypes) return true
        }
        return false
    }

    fun isBanned(detail: CardTypeDetail): Boolean = isBanned(detail.cards)

    fun isBanned(type: CardType): Boolean = type in bannedTypes

    fun bannedCount(): Int = bannedKeys.size + bannedTypes.size

    fun clear() {
        bannedKeys.clear()
        bannedTypes.clear()
    }

    private fun keyOf(cards: List<Card>): String =
        cards.sortedWith(compareBy({ it.suit.ordinal }, { it.rank }))
            .joinToString("|") { "${it.suit.ordinal}-${it.rank}" }
}

/** 四天不破亮追踪器（A8）：累计天牌 ≥4 即算亮子 */
class SitianTracker {
    private var skyCount = 0

    fun record(type: Card) {
        if (type.rank == 13) {
            skyCount++
        }
    }

    fun record(cards: List<Card>) {
        for (card in cards) record(card)
    }

    fun isSitianLiangzi(): Boolean = skyCount >= 4

    fun skyCount(): Int = skyCount

    fun clear() {
        skyCount = 0
    }
}

/** 掀牌验证器（A9）：上家/上上家扣牌且桌面≤11张可掀 */
class XianpaiValidator {
    fun canXianpai(prevFolded: Boolean, tableCardCount: Int): Boolean =
        prevFolded && tableCardCount in 0..11

    /**
     * 返回可掀牌玩家座位列表：依次为扣牌者的下家、下下家。
     * currentIdx 为当前行动玩家，foldedIdx 为扣牌玩家（无效时回退 currentIdx）。
     */
    fun candidates(currentIdx: Int, foldedIdx: Int, total: Int): List<Int> {
        if (total <= 1) return emptyList()
        val anchor = when {
            foldedIdx in 0 until total -> foldedIdx
            currentIdx in 0 until total -> currentIdx
            else -> return emptyList()
        }
        val first = (anchor + 1) % total
        if (total == 2) return listOf(first)
        val second = (anchor + 2) % total
        return listOf(first, second)
    }
}

/** 上下八贴牌计算器（A10） */
class TiepaiCalculator {
    /** 后续轮次最多保留牌数：≤ 16 - 桌面牌数 */
    fun maxKeep(tableCardCount: Int): Int {
        if (tableCardCount < 0) return 16
        return (16 - tableCardCount).coerceAtLeast(0)
    }

    /** 第一轮贴牌（掀牌时）：桌面≥8触发；贴牌数=手中牌数+桌面牌数-16 */
    fun firstRoundPaste(handCount: Int, tableCardCount: Int): Int {
        if (tableCardCount < 8) return 0
        return (handCount + tableCardCount - 16).coerceAtLeast(0)
    }

    /** 贴牌数：手牌超过可保留上限的部分 */
    fun pasteCount(handCount: Int, tableCardCount: Int): Int {
        return (handCount - maxKeep(tableCardCount)).coerceAtLeast(0)
    }

    fun needsTiepai(handCount: Int, tableCardCount: Int): Boolean {
        if (tableCardCount < 8) return false
        return pasteCount(handCount, tableCardCount) > 0
    }
}

/**
 * 掀牌信子预算结算器（A11）。
 * 每掀一次 +1 预算；够6张免除；不够6张全部结算；掀朿承包两个输家输信子分。
 */
class XianziBudgetSettler {
    private var budget = 0

    fun recordXianpai() {
        budget++
    }

    /** 掀牌方够6张：预算全部免除 */
    fun settleEnoughSix(): Int {
        budget = 0
        return 0
    }

    /** 掀牌方不够6张：全部预算结算 */
    fun settleNotEnoughSix(): Int {
        val settled = budget
        budget = 0
        return settled
    }

    /** 掀朿包朿：掀牌方承包两个输家的全部输信子分 */
    fun settleXianCiBaoCi(loser1: Int, loser2: Int): Int {
        return loser1.coerceAtLeast(0) + loser2.coerceAtLeast(0)
    }

    fun currentBudget(): Int = budget

    fun clear() {
        budget = 0
    }
}
