package com.niujiu.poker.core

/** 吃牌验证结果 */
data class EatResult(val canEat: Boolean, val eatType: String = "", val reason: String = "")

/**
 * 吃牌验证器（A3）。
 * attacker 为准备吃牌的牌型，target 为桌面/被吃牌型。
 */
class EatValidator(private val config: GameConfigManager = GameConfigManager) {

    private enum class PairClass { NORMAL, MOTHER_XI, MOTHER_NIU, GONG_XI, GONG_NIU, TIAN }

    fun validate(attacker: CardTypeDetail, target: CardTypeDetail): EatResult {
        val at = attacker.type
        val tt = target.type

        // 抢头牌型与神牌不参与吃牌
        if (at.isQiangtouOrShen() || tt.isQiangtouOrShen()) {
            return EatResult(false, "", "该牌型不参与吃牌")
        }

        // 跨类型特殊规则
        if (at == CardType.BAI && tt == CardType.FISH) {
            return EatResult(true, "摆吃鱼", "摆可以吃鱼")
        }
        if (at == CardType.DOUBLE_BAI && tt == CardType.DOUBLE_FISH) {
            return EatResult(true, "双摆吃双鱼", "双摆可以吃双鱼")
        }
        if (at == CardType.BAI_LIANGZI && tt == CardType.FISH_LIANGZI) {
            return EatResult(true, "摆亮子吃鱼亮子", "摆亮子可以吃鱼亮子")
        }
        if (at == CardType.PAIR && tt == CardType.SINGLE &&
            classifyPair(attacker) == PairClass.GONG_NIU && rankOf(target) == 12
        ) {
            return EatResult(true, "公牛对吃虎", "公牛对可以吃虎")
        }
        if (at == CardType.TRIPLE && tt == CardType.SINGLE &&
            rankOf(attacker) == 9 && rankOf(target) == 12
        ) {
            return EatResult(true, "三牛吃虎", "三牛可以吃虎")
        }

        if (at != tt) {
            return EatResult(false, "", "牌型不同，不可吃")
        }

        return when (at) {
            CardType.SINGLE -> validateSingle(attacker, target)
            CardType.PAIR -> validatePair(attacker, target)
            CardType.TRIPLE -> validateTriple(attacker, target)
            CardType.LIANGZI -> validateLiangzi(attacker, target)
            CardType.FISH_LIANGZI -> EatResult(false, "", "鱼亮子不能吃牌")
            CardType.FISH, CardType.DOUBLE_FISH, CardType.TRIPLE_FISH ->
                EatResult(false, "", "鱼牌型同点不可互吃")
            CardType.BAI -> EatResult(false, "", "同为摆，不可互吃")
            CardType.DOUBLE_BAI -> EatResult(false, "", "同为双摆，不可互吃")
            CardType.BAI_LIANGZI -> EatResult(false, "", "同为摆亮子，不可互吃")
            else -> EatResult(false, "", "该牌型不可吃牌")
        }
    }

    private fun validateSingle(attacker: CardTypeDetail, target: CardTypeDetail): EatResult {
        val a = strengthOf(attacker)
        val t = strengthOf(target)
        return if (a > t) {
            EatResult(true, "单牌点数更大", "点数大于对方")
        } else {
            EatResult(false, "", "点数不大于对方，不可吃")
        }
    }

    private fun validatePair(attacker: CardTypeDetail, target: CardTypeDetail): EatResult {
        val a = classifyPair(attacker)
        val t = classifyPair(target)

        if (t == PairClass.GONG_XI) return EatResult(false, "", "公喜对不可被吃")
        if (a == PairClass.GONG_XI) return EatResult(false, "", "公喜对不吃其他对子")

        // 公牛对、天对：只吃不挨吃
        if (t == PairClass.GONG_NIU || t == PairClass.TIAN) {
            return EatResult(false, "", "公牛对/天对只吃不挨吃")
        }
        if (a == PairClass.GONG_NIU || a == PairClass.TIAN) {
            return EatResult(true, "公牛/天对吃小对子", "公牛对/天对可以吃普通对子")
        }

        val aTier = if (a == PairClass.MOTHER_XI || a == PairClass.MOTHER_NIU) 1 else 0
        val tTier = if (t == PairClass.MOTHER_XI || t == PairClass.MOTHER_NIU) 1 else 0

        if (aTier > tTier) return EatResult(true, "母喜/母牛吃普通对子", "母喜对/母牛对大于普通对子")
        if (aTier < tTier) return EatResult(false, "", "普通对子不可吃母喜对/母牛对")

        return if (strengthOf(attacker) > strengthOf(target)) {
            EatResult(true, "对子点数更大", "点数大于对方")
        } else {
            EatResult(false, "", "点数不大于对方，不可吃")
        }
    }

    private fun validateTriple(attacker: CardTypeDetail, target: CardTypeDetail): EatResult {
        val aRank = rankOf(attacker)
        val tRank = rankOf(target)

        if (aRank == 5) return EatResult(false, "", "三喜不吃牌")
        if (tRank == 5) return EatResult(false, "", "三喜不可被吃")

        val aTop = aRank == 9 || aRank == 13
        val tTop = tRank == 9 || tRank == 13
        if (tTop) return EatResult(false, "", "三牛/三天只吃不挨吃")
        if (aTop) return EatResult(true, "三牛/三天吃普通三张", "三牛/三天大于普通三张")

        return if (strengthOf(attacker) > strengthOf(target)) {
            EatResult(true, "三张点数更大", "点数大于对方")
        } else {
            EatResult(false, "", "点数不大于对方，不可吃")
        }
    }

    private fun validateLiangzi(attacker: CardTypeDetail, target: CardTypeDetail): EatResult {
        return if (strengthOf(attacker) > strengthOf(target)) {
            EatResult(true, "亮子点数更大", "大亮子吃小亮子")
        } else {
            EatResult(false, "", "亮子点数不大于对方，不可吃")
        }
    }

    private fun classifyPair(detail: CardTypeDetail): PairClass {
        return when (rankOf(detail)) {
            5 -> if (isMalePair(detail)) PairClass.GONG_XI else PairClass.MOTHER_XI
            9 -> if (isMalePair(detail)) PairClass.GONG_NIU else PairClass.MOTHER_NIU
            13 -> PairClass.TIAN
            else -> PairClass.NORMAL
        }
    }

    private fun isMalePair(detail: CardTypeDetail): Boolean {
        detail.isMale?.let { return it }
        val cards = detail.cards
        if (cards.size >= 2) return cards[0].isRed != cards[1].isRed
        return false
    }

    private fun rankOf(detail: CardTypeDetail): Int {
        detail.cards.firstOrNull()?.let { return it.rank }
        // 手动构造无牌面时按点数反推牌种
        return when (detail.pointValue) {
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
            else -> 0
        }
    }

    private fun strengthOf(detail: CardTypeDetail): Int {
        val rank = rankOf(detail)
        val level = niuJiuStrengthLevel(rank)
        if (level >= 0) return level
        return when (detail.pointValue) {
            2 -> 0
            4 -> 1
            5 -> 3
            6 -> 2
            7 -> 4
            8 -> 5
            9 -> 6
            10 -> 7
            11 -> 8
            12 -> 9
            else -> -1
        }
    }

    private fun CardType.isQiangtouOrShen(): Boolean = when (this) {
        CardType.SHEN_FISH, CardType.SHEN_BAI,
        CardType.SI_DAO_SAN, CardType.SAN_DAO_SI,
        CardType.SHUANG_LONG_BAO_ZHU, CardType.BA_DUI_SHI_LIU_CI -> true
        else -> false
    }
}
