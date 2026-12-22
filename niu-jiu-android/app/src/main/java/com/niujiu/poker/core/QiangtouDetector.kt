package com.niujiu.poker.core

/** 抢头出牌权检测器（A5） */
class QiangtouDetector(private val config: GameConfigManager = GameConfigManager) {

    private val detector = CardTypeDetector(config)

    /**
     * 抢头条件：轮到自己或为头家，桌面牌数+出牌数≤16，且牌型为已启用的抢头牌型。
     */
    fun canQiangtou(
        isMyTurn: Boolean,
        isHeadPlayer: Boolean,
        tableCardCount: Int,
        cardsToPlay: Int,
        cardType: CardType
    ): Boolean {
        if (!isMyTurn && !isHeadPlayer) return false
        if (tableCardCount < 0 || cardsToPlay < 0) return false
        if (tableCardCount + cardsToPlay > 16) return false
        return when (cardType) {
            CardType.SI_DAO_SAN -> config.enableSiDaoSan
            CardType.SAN_DAO_SI -> config.enableSanDaoSi
            CardType.SHUANG_LONG_BAO_ZHU -> config.enableShuangLongBaoZhu
            CardType.BA_DUI_SHI_LIU_CI -> config.enableBaDuiShiLiuCi
            else -> false
        }
    }

    /** 从手牌中查找可抢头的牌型（取子集） */
    fun detectFromHand(hand: List<Card>): CardTypeDetail? {
        if (hand.size < 12) return null
        val byRank = hand.groupBy { it.rank }.toSortedMap()

        if (config.enableSiDaoSan) {
            val ranks = byRank.filterValues { it.size >= 3 }.keys.take(4)
            if (ranks.size == 4) {
                val cards = ranks.flatMap { byRank.getValue(it).take(3) }
                detector.detect(cards)?.takeIf { it.type == CardType.SI_DAO_SAN }?.let { return it }
            }
        }

        if (config.enableSanDaoSi) {
            val ranks = byRank.filterValues { it.size >= 4 }.keys.take(3)
            if (ranks.size == 3) {
                val cards = ranks.flatMap { byRank.getValue(it).take(4) }
                detector.detect(cards)?.takeIf { it.type == CardType.SAN_DAO_SI }?.let { return it }
            }
        }

        if (config.enableShuangLongBaoZhu) {
            val needed = listOf(2 to 2, 3 to 2, 4 to 2, 8 to 2, 10 to 2, 13 to 2, 12 to 1)
            if (needed.all { (rank, n) -> (byRank[rank]?.size ?: 0) >= n }) {
                val cards = ArrayList<Card>(13)
                for ((rank, n) in needed) {
                    cards.addAll(byRank.getValue(rank).take(n))
                }
                detector.detect(cards)?.takeIf { it.type == CardType.SHUANG_LONG_BAO_ZHU }?.let { return it }
            }
        }

        if (config.enableBaDuiShiLiuCi) {
            val cards = pickEightPairs(hand)
            if (cards != null) {
                detector.detect(cards)?.takeIf { it.type == CardType.BA_DUI_SHI_LIU_CI }?.let { return it }
            }
        }

        return null
    }

    private fun pickEightPairs(hand: List<Card>): List<Card>? {
        val byRank = hand.groupBy { it.rank }.toSortedMap()
        val picked = ArrayList<Card>(16)
        var pairCount = 0

        for ((rank, list) in byRank) {
            if (pairCount >= 8) break
            if (config.baDuiShiLiuCiLimit == LimitOption.OPTION_B && (rank == 5 || rank == 9)) {
                // 仅母喜对/母牛对：同色成对
                val reds = list.filter { it.isRed }
                val blacks = list.filter { !it.isRed }
                for (group in listOf(reds, blacks)) {
                    val pairs = group.size / 2
                    val takePairs = minOf(pairs, 8 - pairCount)
                    if (takePairs > 0) {
                        picked.addAll(group.take(takePairs * 2))
                        pairCount += takePairs
                    }
                    if (pairCount >= 8) break
                }
            } else {
                val pairs = list.size / 2
                val takePairs = minOf(pairs, 8 - pairCount)
                if (takePairs > 0) {
                    picked.addAll(list.take(takePairs * 2))
                    pairCount += takePairs
                }
            }
        }
        return if (pairCount == 8) picked else null
    }
}
