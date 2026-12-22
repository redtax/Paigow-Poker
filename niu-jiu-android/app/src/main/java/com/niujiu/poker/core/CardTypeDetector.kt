package com.niujiu.poker.core

/** 牛九牌型枚举 */
enum class CardType {
    SINGLE, PAIR, TRIPLE, FISH, BAI, LIANGZI, FISH_LIANGZI, BAI_LIANGZI,
    DOUBLE_FISH, DOUBLE_BAI, TRIPLE_FISH, SHEN_FISH, SHEN_BAI,
    SI_DAO_SAN, SAN_DAO_SI, SHUANG_LONG_BAO_ZHU, BA_DUI_SHI_LIU_CI
}

/** 牌型识别详情 */
data class CardTypeDetail(
    val type: CardType,
    val typeName: String,
    val cards: List<Card>,
    val pointValue: Int = 0,
    val isMale: Boolean? = null,
    val xinziValue: Int = 0,
    val description: String = ""
)

/**
 * 牌型识别器（A1）。
 * 支持单牌/对子/三张/鱼/摆/亮子/鱼亮子/摆亮子/双鱼/双摆/三鱼/神鱼/神摆/抢头牌型。
 */
class CardTypeDetector(private val config: GameConfigManager = GameConfigManager) {

    private val fishRanks = setOf(2, 3, 4)
    private val baiRanks = setOf(8, 10, 13)

    fun detect(cards: List<Card>): CardTypeDetail? {
        if (cards.isEmpty()) return null
        return when (cards.size) {
            1 -> detectSingle(cards)
            2 -> detectPair(cards)
            3 -> detectTripleOrFishOrBai(cards)
            4 -> detectFour(cards)
            6 -> detectDoubleFishOrBai(cards)
            9 -> detectTripleFish(cards)
            12 -> detectQiangtou12(cards)
            13 -> detectShuangLongBaoZhu(cards)
            16 -> detectBaDuiShiLiuCi(cards)
            else -> null
        }
    }

    /** 神鱼/神摆检测：C1 开启且头三张恰为鱼或摆 */
    fun detectShenFishOrBai(firstThree: List<Card>): CardTypeDetail? {
        if (!config.enableShenFishBai) return null
        if (firstThree.size != 3) return null
        val ranks = firstThree.map { it.rank }.sorted()
        return when (ranks) {
            listOf(2, 3, 4) -> shenDetail(CardType.SHEN_FISH, "神鱼", firstThree, "头三张组成鱼，自动出牌不获得出牌权")
            listOf(8, 10, 13) -> shenDetail(CardType.SHEN_BAI, "神摆", firstThree, "头三张组成摆，自动出牌不获得出牌权")
            else -> null
        }
    }

    // ---------------- 各牌型识别 ----------------

    private fun detectSingle(cards: List<Card>): CardTypeDetail {
        val card = cards[0]
        return CardTypeDetail(
            type = CardType.SINGLE,
            typeName = "单牌",
            cards = cards,
            pointValue = card.niuJiuPoint(),
            isMale = null,
            xinziValue = 0,
            description = "${card.niuJiuName()}（${card.niuJiuPoint()}点）"
        )
    }

    private fun detectPair(cards: List<Card>): CardTypeDetail? {
        if (cards[0].rank != cards[1].rank) return null
        val rank = cards[0].rank
        val point = cards[0].niuJiuPoint()
        val male: Boolean? = when (rank) {
            5, 9 -> cards[0].isRed != cards[1].isRed
            else -> null
        }
        val name = when {
            rank == 5 && male == true -> "公喜对"
            rank == 5 -> "母喜对"
            rank == 9 && male == true -> "公牛对"
            rank == 9 -> "母牛对"
            rank == 13 -> "天对"
            else -> "对子"
        }
        val xinzi = when {
            rank == 5 -> 2          // 公喜对 / 对喜
            rank == 9 && male == true -> 2 // 公牛对
            else -> 0
        }
        val desc = buildString {
            append(cards[0].niuJiuName())
            append("对")
            when (rank) {
                5 -> append(if (male == true) "（公/混色）" else "（母/同色）")
                9 -> append(if (male == true) "（公/混色）" else "（母/同色）")
            }
        }
        return CardTypeDetail(
            type = CardType.PAIR,
            typeName = name,
            cards = cards,
            pointValue = point,
            isMale = male,
            xinziValue = xinzi,
            description = desc
        )
    }

    private fun detectTripleOrFishOrBai(cards: List<Card>): CardTypeDetail? {
        val ranks = cards.map { it.rank }.sorted()
        if (ranks[0] == ranks[1] && ranks[1] == ranks[2]) {
            return detectTriple(cards, ranks[0])
        }
        return when (ranks) {
            listOf(2, 3, 4) -> CardTypeDetail(
                type = CardType.FISH,
                typeName = "鱼",
                cards = cards,
                pointValue = 0,
                isMale = null,
                xinziValue = 0,
                description = "地眼+板凳+长三"
            )
            listOf(8, 10, 13) -> CardTypeDetail(
                type = CardType.BAI,
                typeName = "摆",
                cards = cards,
                pointValue = 0,
                isMale = null,
                xinziValue = 0,
                description = "红八+梅十+天"
            )
            else -> null
        }
    }

    private fun detectTriple(cards: List<Card>, rank: Int): CardTypeDetail {
        val name = when (rank) {
            5 -> "三喜"
            9 -> "三牛"
            13 -> "三天"
            else -> "三张"
        }
        val xinzi = when (rank) {
            5, 9 -> 3
            else -> 0
        }
        val desc = when (rank) {
            5 -> "三喜独立，不吃不挨吃"
            9 -> "三牛与三天同大，只吃不被吃，可吃虎"
            13 -> "三天与三牛同大，只吃不被吃"
            else -> "三张${cards[0].niuJiuName()}"
        }
        return CardTypeDetail(
            type = CardType.TRIPLE,
            typeName = name,
            cards = cards,
            pointValue = cards[0].niuJiuPoint(),
            isMale = null,
            xinziValue = xinzi,
            description = desc
        )
    }

    private fun detectFour(cards: List<Card>): CardTypeDetail? {
        val rank = cards[0].rank
        if (cards.any { it.rank != rank }) return null
        val point = cards[0].niuJiuPoint()

        if (config.enableFishBaiLiangzi) {
            if (rank in fishRanks && isFishLiangziAllowed(rank)) {
                return CardTypeDetail(
                    type = CardType.FISH_LIANGZI,
                    typeName = "鱼亮子",
                    cards = cards,
                    pointValue = point,
                    isMale = null,
                    xinziValue = 2,
                    description = "${cards[0].niuJiuName()}四张组成鱼亮子，不能吃牌"
                )
            }
            if (rank in baiRanks && isBaiLiangziAllowed(rank)) {
                return CardTypeDetail(
                    type = CardType.BAI_LIANGZI,
                    typeName = "摆亮子",
                    cards = cards,
                    pointValue = point,
                    isMale = null,
                    xinziValue = 2,
                    description = "${cards[0].niuJiuName()}四张组成摆亮子，可吃鱼亮子"
                )
            }
        }

        val name = if (rank == 13) "四天" else "亮子"
        return CardTypeDetail(
            type = CardType.LIANGZI,
            typeName = name,
            cards = cards,
            pointValue = point,
            isMale = null,
            xinziValue = 2,
            description = "四张${cards[0].niuJiuName()}亮子" + if (rank == 13) "（最大亮子）" else ""
        )
    }

    private fun isFishLiangziAllowed(rank: Int): Boolean = when (config.fishLiangziLimit) {
        LimitOption.OPTION_A -> rank in fishRanks
        LimitOption.OPTION_B -> rank == 2
    }

    private fun isBaiLiangziAllowed(rank: Int): Boolean = when (config.baiLiangziLimit) {
        LimitOption.OPTION_A -> rank in baiRanks
        LimitOption.OPTION_B -> rank == 13
    }

    private fun detectDoubleFishOrBai(cards: List<Card>): CardTypeDetail? {
        val counts = countByRank(cards)
        if (counts == mapOf(2 to 2, 3 to 2, 4 to 2)) {
            return CardTypeDetail(
                type = CardType.DOUBLE_FISH,
                typeName = "双鱼",
                cards = cards,
                pointValue = 0,
                isMale = null,
                xinziValue = 0,
                description = "两组鱼"
            )
        }
        if (counts == mapOf(8 to 2, 10 to 2, 13 to 2)) {
            return CardTypeDetail(
                type = CardType.DOUBLE_BAI,
                typeName = "双摆",
                cards = cards,
                pointValue = 0,
                isMale = null,
                xinziValue = 0,
                description = "两组摆，可吃双鱼"
            )
        }
        return null
    }

    private fun detectTripleFish(cards: List<Card>): CardTypeDetail? {
        val counts = countByRank(cards)
        if (counts != mapOf(2 to 3, 3 to 3, 4 to 3)) return null
        return CardTypeDetail(
            type = CardType.TRIPLE_FISH,
            typeName = "三鱼",
            cards = cards,
            pointValue = 0,
            isMale = null,
            xinziValue = 0,
            description = "三组鱼"
        )
    }

    private fun detectQiangtou12(cards: List<Card>): CardTypeDetail? {
        val counts = countByRank(cards)
        if (config.enableSiDaoSan && counts.size == 4 && counts.values.all { it == 3 }) {
            return CardTypeDetail(
                type = CardType.SI_DAO_SAN,
                typeName = "四道三",
                cards = cards,
                pointValue = 0,
                isMale = null,
                xinziValue = 0,
                description = "四套三张同点数牌（12张）"
            )
        }
        if (config.enableSanDaoSi && counts.size == 3 && counts.values.all { it == 4 }) {
            return CardTypeDetail(
                type = CardType.SAN_DAO_SI,
                typeName = "三道四",
                cards = cards,
                pointValue = 0,
                isMale = null,
                xinziValue = 0,
                description = "三套四张同点数牌（12张）"
            )
        }
        return null
    }

    private fun detectShuangLongBaoZhu(cards: List<Card>): CardTypeDetail? {
        if (!config.enableShuangLongBaoZhu) return null
        val counts = countByRank(cards)
        val required = mapOf(2 to 2, 3 to 2, 4 to 2, 8 to 2, 10 to 2, 13 to 2, 12 to 1)
        if (counts != required) return null
        return CardTypeDetail(
            type = CardType.SHUANG_LONG_BAO_ZHU,
            typeName = "双龙保珠",
            cards = cards,
            pointValue = 0,
            isMale = null,
            xinziValue = 0,
            description = "两副鱼+两副摆+一张虎（13张）"
        )
    }

    private fun detectBaDuiShiLiuCi(cards: List<Card>): CardTypeDetail? {
        if (!config.enableBaDuiShiLiuCi) return null
        if (cards.size != 16) return null
        if (eligiblePairCount(cards) < 8) return null
        return CardTypeDetail(
            type = CardType.BA_DUI_SHI_LIU_CI,
            typeName = "八对十六朿",
            cards = cards,
            pointValue = 0,
            isMale = null,
            xinziValue = 0,
            description = if (config.baDuiShiLiuCiLimit == LimitOption.OPTION_A) {
                "八组对子（所有对子可参与）"
            } else {
                "八组对子（仅母喜对/母牛对可参与）"
            }
        )
    }

    private fun eligiblePairCount(cards: List<Card>): Int {
        val byRank = cards.groupBy { it.rank }
        var pairs = 0
        for ((rank, list) in byRank) {
            pairs += if (config.baDuiShiLiuCiLimit == LimitOption.OPTION_B && (rank == 5 || rank == 9)) {
                val red = list.count { it.isRed }
                val black = list.size - red
                red / 2 + black / 2
            } else {
                list.size / 2
            }
        }
        return pairs
    }

    private fun shenDetail(type: CardType, name: String, cards: List<Card>, desc: String): CardTypeDetail =
        CardTypeDetail(
            type = type,
            typeName = name,
            cards = cards,
            pointValue = 0,
            isMale = null,
            xinziValue = 0,
            description = desc
        )

    internal fun countByRank(cards: List<Card>): Map<Int, Int> {
        val counts = HashMap<Int, Int>()
        for (card in cards) {
            counts[card.rank] = (counts[card.rank] ?: 0) + 1
        }
        return counts
    }
}
