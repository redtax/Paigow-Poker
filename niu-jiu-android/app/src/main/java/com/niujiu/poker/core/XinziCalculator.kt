package com.niujiu.poker.core

/**
 * 信子与得分计算器（A6）。
 * 信子：公牛对2、公喜对2、对喜2、三牛3、三喜3、亮子2、鱼亮子/摆亮子2。
 */
class XinziCalculator(private val config: GameConfigManager = GameConfigManager) {

    fun calcXinzi(detail: CardTypeDetail): Int {
        val rank = detail.cards.firstOrNull()?.rank ?: pointToRank(detail.pointValue)
        return when (detail.type) {
            CardType.PAIR -> when (rank) {
                5 -> 2 // 公喜对 / 对喜
                9 -> if (isMalePair(detail)) 2 else 0 // 公牛对
                else -> 0
            }
            CardType.TRIPLE -> when (rank) {
                5, 9 -> 3 // 三喜 / 三牛
                else -> 0
            }
            CardType.LIANGZI, CardType.FISH_LIANGZI, CardType.BAI_LIANGZI -> 2
            else -> 0
        }
    }

    /**
     * 得分计算：
     * <6叶 0分；6-10叶 1+信子；11叶 4+信子；12叶 5+信子；13叶及以上每多1叶+1点+信子。
     */
    fun calcScore(leafCount: Int, totalXinzi: Int): Int {
        if (leafCount < 6) return 0
        val xinzi = totalXinzi.coerceAtLeast(0)
        val base = if (leafCount >= 11) leafCount - 7 else 1
        return base + xinzi
    }

    private fun isMalePair(detail: CardTypeDetail): Boolean {
        detail.isMale?.let { return it }
        val cards = detail.cards
        if (cards.size >= 2) return cards[0].isRed != cards[1].isRed
        return false
    }

    private fun pointToRank(point: Int): Int? = when (point) {
        2 -> 2
        4 -> 4
        5 -> 5
        6 -> 3
        7 -> 7
        8 -> 8
        9 -> 9
        10 -> 10
        11 -> 12
        12 -> 13
        else -> null
    }
}
