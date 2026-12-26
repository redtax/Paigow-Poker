package com.niujiu.poker.core

import java.security.SecureRandom

/** 座位身份：头家 / 二家 / 三家 / 缓家（4人局轮空） */
enum class SeatRole { HEAD, SECOND, THIRD, REST }

/** 扳点结果 */
data class JiaoDianResult(
    val draws: Map<Int, Card>,  // playerId -> 翻出的牌
    val headPlayerId: Int,      // 点数最大者；平点时为 -1
    val isTie: Boolean          // 平点 → 全体重翻
)

/** 一手内桌面上的最新有效出牌 */
data class TablePlay(val playerId: Int, val detail: CardTypeDetail)

/** 一局（48张打完或朿牌）的结算结果 */
data class DealResult(
    val dealIndex: Int,
    val scores: Map<Int, Int>,      // 本局各玩家得分（叶数+信子）
    val leaves: Map<Int, Int>,      // 本局各玩家占叶数
    val cumulative: Map<Int, Int>,  // 开桌以来累计分
    val hasCiWinner: Boolean,       // 是否朿牌结束
    val ciWinnerId: Int?            // 朿牌者（无则 null）
)

/** 一次出牌/扣牌操作的结果 */
data class FlowOutcome(
    val ok: Boolean,
    val reason: String = "",
    val trickEnded: Boolean = false,   // 本手结束（两家都不吃，出牌方获得下一手起手权）
    val trickWinnerId: Int = -1,       // 本手最后出牌方
    val dealEnded: Boolean = false,    // 本局结束
    val dealResult: DealResult? = null
)

/**
 * 一桌的座位表。
 * - 扳点只定头家，其余座位按玩家进房顺序依次为 二家、三家、缓家（4人局）
 * - 每局打完固定轮转：二家→头家，三家→二家，缓家→三家，头家→缓家（3人局 头家→三家）
 * - 缓家整局轮空：无牌、不出牌
 */
class SeatTable(joinOrder: List<Int>, headPlayerId: Int) {

    /** [头, 二, 三] 或 [头, 二, 三, 缓] */
    private val order: MutableList<Int>

    init {
        require(joinOrder.size in 3..4) { "牛九牌支持3-4人局" }
        require(headPlayerId in joinOrder) { "头家必须是同桌玩家" }
        order = ArrayList(joinOrder.size)
        order.add(headPlayerId)
        for (p in joinOrder) if (p != headPlayerId) order.add(p)
    }

    val headId: Int get() = order[0]
    val restId: Int? get() = if (order.size == 4) order[3] else null

    /** 在座玩家（不含缓家），顺序：头家、二家、三家 */
    val activeIds: List<Int>
        get() = if (order.size == 4) order.subList(0, 3).toList() else order.toList()

    fun roleOf(playerId: Int): SeatRole? = when (order.indexOf(playerId)) {
        0 -> SeatRole.HEAD
        1 -> SeatRole.SECOND
        2 -> SeatRole.THIRD
        3 -> SeatRole.REST
        else -> null
    }

    /** 局间固定轮转（一局打完结算后调用） */
    fun rotateForNextDeal() {
        val head = order.removeAt(0)
        order.add(head)
    }

    /** 在座玩家中的下一位（头→二→三→头，跳过缓家） */
    fun nextActive(playerId: Int): Int {
        val active = activeIds
        val idx = active.indexOf(playerId)
        require(idx >= 0) { "玩家 $playerId 不在座" }
        return active[(idx + 1) % active.size]
    }
}

/**
 * 开桌扳点：每人随机翻一张比点（按牛九单牌强弱），点数最大者为头家。
 * 平点（任意两人同点）→ 全体重翻，直到分出唯一头家。
 */
object JiaoDian {
    private val random = SecureRandom()

    /** 随机翻牌扳点（洗一副48张，各取顶牌） */
    fun draw(playerIds: List<Int>): JiaoDianResult {
        val deck = createDeck().toMutableList()
        for (i in deck.indices.reversed()) {
            val j = random.nextInt(i + 1)
            val tmp = deck[i]
            deck[i] = deck[j]
            deck[j] = tmp
        }
        val draws = LinkedHashMap<Int, Card>(playerIds.size)
        for ((i, p) in playerIds.withIndex()) draws[p] = deck[i]
        return resolve(draws)
    }

    /** 纯比点判定（可测）：按牛九单牌强弱，平点返回 headPlayerId = -1 */
    fun resolve(draws: Map<Int, Card>): JiaoDianResult {
        var bestLevel = -1
        var bestPlayer = -1
        var bestCount = 0
        for ((p, c) in draws) {
            val level = niuJiuStrengthLevel(c.rank)
            when {
                level > bestLevel -> {
                    bestLevel = level
                    bestPlayer = p
                    bestCount = 1
                }
                level == bestLevel -> bestCount++
            }
        }
        val tie = bestCount > 1
        return JiaoDianResult(draws, if (tie) -1 else bestPlayer, tie)
    }

    /** 反复扳点直到分出唯一头家（平点全体重翻） */
    fun drawUntilHead(playerIds: List<Int>): JiaoDianResult {
        var result = draw(playerIds)
        while (result.isTie) result = draw(playerIds)
        return result
    }
}

/**
 * 对局流程引擎：扳点定头家 → 发牌 → 局内循环出牌/扣牌 → 局结算 → 固定轮换。
 *
 * 术语：一手＝一次出牌到另两家不吃之间；一局＝发完48张牌打完（或朿牌提前结束）。
 * - 头家起手先出；头家可以直接扣牌；第一手没有任何牌型限制
 * - 顺序固定 头家→二家→三家→头家…… 循环
 * - 某家出牌后其余两家都不吃 → 本手结束，出牌方获得下一手起手权
 * - 三家全扣 → 顺延开下一手，按座位循环回到头家起手
 * - 累计分从开桌持续累加；局间头家固定轮换（二家接头家），无“得分最高当头家”
 */
class GameFlow(
    joinOrder: List<Int>,
    firstDealHeadId: Int,
    private val config: GameConfigManager = GameConfigManager,
    private val random: SecureRandom = SecureRandom(),
    /** 测试用：注入固定牌序（48张，按座位顺序依次发16张/人） */
    private val deckProvider: (() -> List<Card>)? = null
) {

    enum class Phase { IDLE, PLAYING, DEAL_END }

    val seats: SeatTable = SeatTable(joinOrder, firstDealHeadId)

    private val detector = CardTypeDetector(config)
    private val eatValidator = EatValidator(config)
    private val zhangsi = ZhangsiChecker()
    private val xinziCalc = XinziCalculator(config)
    private val winChecker = WinConditionChecker()

    val hands = HashMap<Int, MutableList<Card>>()
    val playedDetails = HashMap<Int, MutableList<CardTypeDetail>>()
    val leaves = HashMap<Int, Int>()
    val cumulativeScores = HashMap<Int, Int>()

    var dealIndex: Int = 0; private set
    var phase: Phase = Phase.IDLE; private set
    var tableCardCount: Int = 0; private set      // 局内累计桌面牌数（胀死判定）
    var leaderId: Int = -1; private set           // 当前起手方
    var turnPlayerId: Int = -1; private set       // 当前轮到的玩家
    var lastPlay: TablePlay? = null; private set  // 本手最新有效出牌（null=本手尚无人出牌）
    var consecutivePasses: Int = 0; private set
    var ciWinnerId: Int? = null; private set

    /** 开始一局：洗牌发牌（在座3人各16张，缓家不发），头家起手 */
    fun startDeal(): Boolean {
        if (phase == Phase.PLAYING) return false
        dealIndex++
        phase = Phase.PLAYING
        ciWinnerId = null
        tableCardCount = 0
        lastPlay = null
        consecutivePasses = 0
        hands.clear()
        playedDetails.clear()
        leaves.clear()

        val active = seats.activeIds
        val deck = deckProvider?.invoke() ?: createDeck().toMutableList().also { d ->
            for (i in d.indices.reversed()) {
                val j = random.nextInt(i + 1)
                val tmp = d[i]
                d[i] = d[j]
                d[j] = tmp
            }
        }
        val handSize = deck.size / active.size
        for ((i, p) in active.withIndex()) {
            hands[p] = ArrayList(deck.subList(i * handSize, (i + 1) * handSize))
            playedDetails[p] = ArrayList()
            leaves[p] = 0
        }
        leaderId = seats.headId
        turnPlayerId = seats.headId
        return true
    }

    /** 出牌：起手阶段可出任意合法牌型；之后必须能吃上一手 */
    fun play(playerId: Int, cards: List<Card>): FlowOutcome {
        if (phase != Phase.PLAYING) return FlowOutcome(false, "当前不在对局中")
        if (playerId != turnPlayerId) return FlowOutcome(false, "还没轮到你")
        if (cards.isEmpty()) return FlowOutcome(false, "未选择牌")
        val hand = hands[playerId] ?: return FlowOutcome(false, "你不在座")
        if (!hand.containsAll(cards)) return FlowOutcome(false, "手牌里没有这些牌")
        if (!zhangsi.canPlay(tableCardCount, cards.size)) {
            return FlowOutcome(false, "胀死：桌面${tableCardCount}张+出牌${cards.size}张超过16张")
        }
        val detail = detector.detect(cards) ?: return FlowOutcome(false, "这不是合法牌型")
        val target = lastPlay
        if (target != null) {
            val result = eatValidator.validate(detail, target.detail)
            if (!result.canEat) return FlowOutcome(false, "吃不了：${result.reason}")
        }
        // TODO 集成点：抢头出牌权（QiangtouDetector）获得起手权、前不吃后不打（MissedEatTracker）禁打校验

        hand.removeAll(cards)
        tableCardCount += cards.size
        leaves[playerId] = (leaves[playerId] ?: 0) + cards.size
        playedDetails.getOrPut(playerId) { ArrayList() }.add(detail)
        lastPlay = TablePlay(playerId, detail)
        consecutivePasses = 0

        // 朿牌（≥11叶）直接结束本局
        if (winChecker.winType(leaves[playerId] ?: 0) == WinType.CI_WIN) {
            ciWinnerId = playerId
            return FlowOutcome(true, dealEnded = true, dealResult = endDeal())
        }
        // 48张牌打完（全部手牌出尽）
        if (hands.values.all { it.isEmpty() }) {
            return FlowOutcome(true, dealEnded = true, dealResult = endDeal())
        }
        turnPlayerId = seats.nextActive(playerId)
        return FlowOutcome(true)
    }

    /** 扣牌（不要牌） */
    fun pass(playerId: Int): FlowOutcome {
        if (phase != Phase.PLAYING) return FlowOutcome(false, "当前不在对局中")
        if (playerId != turnPlayerId) return FlowOutcome(false, "还没轮到你")
        if (lastPlay == null) {
            // 起手阶段扣牌：顺延下一位；三家全扣自然循环回头家开新一手
            turnPlayerId = seats.nextActive(playerId)
            return FlowOutcome(true)
        }
        consecutivePasses++
        val opponents = seats.activeIds.count { it != lastPlay!!.playerId }
        if (consecutivePasses >= opponents) {
            // 其余两家都不吃 → 本手结束，出牌方获得下一手起手权
            val winner = lastPlay!!.playerId
            lastPlay = null
            consecutivePasses = 0
            leaderId = winner
            turnPlayerId = winner
            return FlowOutcome(true, trickEnded = true, trickWinnerId = winner)
        }
        turnPlayerId = seats.nextActive(playerId)
        return FlowOutcome(true)
    }

    /** 当前轮到的玩家 */
    fun currentTurn(): Int = turnPlayerId

    /**
     * 一局打完结算完毕后调用：按固定轮转换座，准备下一局。
     * 3人局 [头,二,三]→[二,三,头]；4人局 [头,二,三,缓]→[二,三,缓,头]
     */
    fun rotateForNextDeal(): Boolean {
        if (phase != Phase.DEAL_END) return false
        seats.rotateForNextDeal()
        return true
    }

    private fun endDeal(): DealResult {
        phase = Phase.DEAL_END
        val scores = LinkedHashMap<Int, Int>()
        for (p in seats.activeIds) {
            val leaf = leaves[p] ?: 0
            val xinzi = playedDetails[p]?.sumOf { xinziCalc.calcXinzi(it) } ?: 0
            val sc = xinziCalc.calcScore(leaf, xinzi)
            scores[p] = sc
            cumulativeScores[p] = (cumulativeScores[p] ?: 0) + sc
        }
        return DealResult(
            dealIndex = dealIndex,
            scores = scores,
            leaves = HashMap(leaves),
            cumulative = HashMap(cumulativeScores),
            hasCiWinner = ciWinnerId != null,
            ciWinnerId = ciWinnerId
        )
    }
}
