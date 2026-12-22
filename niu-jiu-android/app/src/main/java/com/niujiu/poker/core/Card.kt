package com.niujiu.poker.core

/** 花色：黑桃、红桃、梅花、方块 */
enum class Suit { SPADE, HEART, CLUB, DIAMOND }

/**
 * 牛九牌单张牌模型。
 * rank 范围 2..13（11=J，12=Q，13=K），不使用 A。
 */
data class Card(val suit: Suit, val rank: Int) {
    /** 红桃、方块为红色 */
    val isRed: Boolean
        get() = suit == Suit.HEART || suit == Suit.DIAMOND

    /** 牛九点数映射 */
    fun niuJiuPoint(): Int = when (rank) {
        2 -> 2
        3 -> 6
        4 -> 4
        5 -> 5
        6 -> 6
        7 -> 7
        8 -> 8
        9 -> 9
        10 -> 10
        11 -> 10
        12 -> 11
        13 -> 12
        else -> rank
    }

    /** 牛九牌名 */
    fun niuJiuName(): String = when (rank) {
        2 -> "地眼"
        3 -> "长三"
        4 -> "板凳"
        5 -> "喜儿"
        6 -> "锤六"
        7 -> "幺七"
        8 -> "红八"
        9 -> "牛儿"
        10 -> "梅十"
        11 -> "花十"
        12 -> "虎"
        13 -> "天"
        else -> rank.toString()
    }

    /** 展示文本，如 "K♥" */
    fun display(): String {
        val rankText = when (rank) {
            11 -> "J"
            12 -> "Q"
            13 -> "K"
            else -> rank.toString()
        }
        val suitText = when (suit) {
            Suit.SPADE -> "♠"
            Suit.HEART -> "♥"
            Suit.CLUB -> "♣"
            Suit.DIAMOND -> "♦"
        }
        return rankText + suitText
    }
}

/** 生成 48 张牌：4 花色 × rank 2..13 */
fun createDeck(): List<Card> {
    val deck = ArrayList<Card>(48)
    for (suit in Suit.values()) {
        for (rank in 2..13) {
            deck.add(Card(suit, rank))
        }
    }
    return deck
}

/**
 * 牛九单牌等级权重（0-9）。
 * 地眼 < 板凳 < 长三 < 喜儿 < 幺七 < 红八 < 牛儿 < 梅十/花十 < 虎 < 天
 */
internal fun niuJiuStrengthLevel(rank: Int): Int = when (rank) {
    2 -> 0
    4 -> 1
    3, 6 -> 2
    5 -> 3
    7 -> 4
    8 -> 5
    9 -> 6
    10, 11 -> 7
    12 -> 8
    13 -> 9
    else -> -1
}
