package com.niujiu.poker.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 游戏流程引擎测试：扳点定头家、固定座位轮换、局内循环出牌、全扣顺延、吃牌/不吃、朿牌与结算。
 */
class GameFlowTest {

    private fun freshDeck(): List<Card> =
        Suit.values().flatMap { s -> (2..13).map { r -> Card(s, r) } }

    /** 构造固定牌序：place = 牌堆下标 -> 指定牌（其余保持默认序） */
    private fun craftDeck(place: Map<Int, Card>): List<Card> {
        val deck = freshDeck().toMutableList()
        for ((idx, card) in place) {
            val cur = deck.indexOf(card)
            val tmp = deck[idx]
            deck[idx] = card
            deck[cur] = tmp
        }
        return deck
    }

    // ---------- 扳点 ----------

    @Test
    fun jiaodian_samePoint_isTie() {
        val r = JiaoDian.resolve(
            mapOf(
                1 to Card(Suit.SPADE, 5),
                2 to Card(Suit.HEART, 5),
                3 to Card(Suit.CLUB, 2)
            )
        )
        assertTrue(r.isTie)
        assertEquals(-1, r.headPlayerId)
    }

    @Test
    fun jiaodian_highestPoint_isHead() {
        val r = JiaoDian.resolve(
            mapOf(
                1 to Card(Suit.SPADE, 2),   // 地眼
                2 to Card(Suit.HEART, 13),  // 天 最大
                3 to Card(Suit.CLUB, 12)    // 虎
            )
        )
        assertFalse(r.isTie)
        assertEquals(2, r.headPlayerId)
    }

    // ---------- 座位与轮换 ----------

    @Test
    fun seat_threePlayers_rotate() {
        val seats = SeatTable(listOf(10, 20, 30), headPlayerId = 20)
        assertEquals(SeatRole.HEAD, seats.roleOf(20))
        assertEquals(SeatRole.SECOND, seats.roleOf(10))  // 其余按进房顺序
        assertEquals(SeatRole.THIRD, seats.roleOf(30))
        seats.rotateForNextDeal()
        assertEquals(10, seats.headId)                    // 二家→头家
        assertEquals(SeatRole.THIRD, seats.roleOf(20))    // 本局头家→三家
        assertEquals(SeatRole.SECOND, seats.roleOf(30))
    }

    @Test
    fun seat_fourPlayers_restRotates() {
        val seats = SeatTable(listOf(1, 2, 3, 4), headPlayerId = 3)
        assertEquals(SeatRole.HEAD, seats.roleOf(3))
        assertEquals(SeatRole.SECOND, seats.roleOf(1))
        assertEquals(SeatRole.THIRD, seats.roleOf(2))
        assertEquals(SeatRole.REST, seats.roleOf(4))      // 缓家按进房顺序排最后
        assertEquals(listOf(3, 1, 2), seats.activeIds)    // 在座不含缓家
        seats.rotateForNextDeal()
        assertEquals(1, seats.headId)                     // 二家→头家
        assertEquals(SeatRole.REST, seats.roleOf(3))      // 本局头家→缓家
        assertEquals(SeatRole.THIRD, seats.roleOf(4))     // 缓家→三家
        assertEquals(SeatRole.SECOND, seats.roleOf(2))
    }

    // ---------- 局内流程 ----------

    @Test
    fun allFold_cyclesBackToHead() {
        val flow = GameFlow(listOf(1, 2, 3), 1, deckProvider = { freshDeck() })
        flow.startDeal()
        assertEquals(1, flow.currentTurn())
        assertTrue(flow.pass(1).ok)
        assertEquals(2, flow.currentTurn())
        assertTrue(flow.pass(2).ok)
        assertEquals(3, flow.currentTurn())
        assertTrue(flow.pass(3).ok)
        assertEquals(1, flow.currentTurn())  // 三家全扣 → 顺延回头家起手
        assertNull(flow.lastPlay)
    }

    @Test
    fun headPass_thenSecondMayLeadAnyCard() {
        val flow = GameFlow(listOf(1, 2, 3), 1, deckProvider = { freshDeck() })
        flow.startDeal()
        flow.pass(1)  // 头家可以直接扣牌
        val c = flow.hands[2]!!.first()
        val out = flow.play(2, listOf(c))  // 起手无牌型限制
        assertTrue(out.ok)
        assertEquals(3, flow.currentTurn())
        // 已扣牌的头家不能抢出（还没轮到他）
        assertFalse(flow.play(1, listOf(flow.hands[1]!!.first())).ok)
    }

    @Test
    fun play_thenTwoPasses_winnerLeadsNext() {
        val flow = GameFlow(listOf(1, 2, 3), 1, deckProvider = { freshDeck() })
        flow.startDeal()
        val c = flow.hands[1]!!.first()
        assertTrue(flow.play(1, listOf(c)).ok)
        assertEquals(2, flow.currentTurn())
        assertTrue(flow.pass(2).ok)
        assertEquals(3, flow.currentTurn())
        val end = flow.pass(3)
        assertTrue(end.trickEnded)
        assertEquals(1, end.trickWinnerId)
        assertEquals(1, flow.currentTurn())  // 出牌方获得下一手起手权
        assertNull(flow.lastPlay)
        assertEquals(1, flow.leaves[1])
    }

    @Test
    fun eat_higherSingle_canEat_lowerCannot() {
        // 牌堆下标 0 进头家(1)手牌；下标 16 进二家(2)手牌
        val deck = craftDeck(
            mapOf(
                0 to Card(Suit.SPADE, 2),    // 头家持地眼
                16 to Card(Suit.HEART, 13),  // 二家持天
                31 to Card(Suit.CLUB, 2)     // 三家持地眼
            )
        )
        val flow = GameFlow(listOf(1, 2, 3), 1, deckProvider = { deck })
        flow.startDeal()
        assertTrue(flow.play(1, listOf(Card(Suit.SPADE, 2))).ok)  // 头家出地眼
        // 三家想用地眼吃地眼：同点不可互吃，且没轮到他
        val bad = flow.play(3, listOf(Card(Suit.CLUB, 2)))
        assertFalse(bad.ok)
        // 二家用天吃地眼
        assertTrue(flow.play(2, listOf(Card(Suit.HEART, 13))).ok)
        // 三家扣牌 → 头家扣牌 → 二家赢本手
        assertTrue(flow.pass(3).ok)
        val end = flow.pass(1)
        assertTrue(end.trickEnded)
        assertEquals(2, end.trickWinnerId)
        assertEquals(2, flow.currentTurn())
    }

    @Test
    fun lowerCard_cannotEatHigher() {
        val deck = craftDeck(
            mapOf(
                0 to Card(Suit.SPADE, 13),   // 头家持天
                16 to Card(Suit.HEART, 2)    // 二家持地眼
            )
        )
        val flow = GameFlow(listOf(1, 2, 3), 1, deckProvider = { deck })
        flow.startDeal()
        assertTrue(flow.play(1, listOf(Card(Suit.SPADE, 13))).ok)
        val out = flow.play(2, listOf(Card(Suit.HEART, 2)))
        assertFalse(out.ok)
        assertTrue(out.reason.isNotEmpty())
    }

    @Test
    fun elevenLeaves_ciWin_endsDeal() {
        val flow = GameFlow(listOf(1, 2, 3), 1, deckProvider = { freshDeck() })
        flow.startDeal()
        var last: FlowOutcome? = null
        for (i in 0 until 11) {
            val hand = flow.hands[1]!!
            last = flow.play(1, listOf(hand.first()))
            assertTrue(last.ok)
            if (i < 10) {
                assertFalse(last.dealEnded)
                assertTrue(flow.pass(2).ok)
                val end = flow.pass(3)
                assertTrue(end.trickEnded)
                assertEquals(1, flow.currentTurn())
            }
        }
        assertTrue(last!!.dealEnded)
        val result = last.dealResult!!
        assertTrue(result.hasCiWinner)
        assertEquals(1, result.ciWinnerId)
        assertEquals(11, result.leaves[1])
        assertEquals(4, result.scores[1])  // 11叶：4分+0信子
        assertEquals(4, flow.cumulativeScores[1])
    }

    // ---------- 局间轮换 ----------

    @Test
    fun rotateAfterDeal_secondBecomesHead_andNewDealStarts() {
        val flow = GameFlow(listOf(1, 2, 3), 1, deckProvider = { freshDeck() })
        flow.startDeal()
        for (i in 0 until 11) {
            val hand = flow.hands[1]!!
            flow.play(1, listOf(hand.first()))
            if (i < 10) {
                flow.pass(2)
                flow.pass(3)
            }
        }
        assertEquals(GameFlow.Phase.DEAL_END, flow.phase)
        assertTrue(flow.rotateForNextDeal())
        assertEquals(2, flow.seats.headId)          // 二家→头家（固定轮转，非得分最高）
        assertTrue(flow.startDeal())
        assertEquals(2, flow.currentTurn())          // 新局由新头家起手
        assertEquals(16, flow.hands[2]!!.size)
        assertEquals(0, flow.leaves[2])
    }

    // ---------- 4人局 ----------

    @Test
    fun fourPlayers_restGetsNoCards() {
        val flow = GameFlow(listOf(1, 2, 3, 4), 2, deckProvider = { freshDeck() })
        flow.startDeal()
        val restId = flow.seats.restId!!
        assertNull(flow.hands[restId])               // 缓家无牌
        assertEquals(3, flow.hands.size)             // 只有3人在座
        assertEquals(2, flow.currentTurn())          // 头家起手
        // 缓家不能操作
        assertFalse(flow.pass(restId).ok)
    }
}
