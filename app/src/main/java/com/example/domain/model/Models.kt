package com.example.domain.model

/** 저장소가 한 번에 읽을 수 있는 크기를 넘지 않게 하는 안전선. 책 한 권 분량이라 평소에는 닿지 않는다. */
const val MAX_DETAIL = 200_000

enum class SpinMode { NORMAL, DEALER, TRICK }

enum class ItemType { PASS, TARGET, DOUBLE }

enum class SliceType {
    NORMAL, ALL, TWO, STEAL, BLANK, RESPIN;

    /** 당첨자 한 명이 정해지는 칸. 아이템은 이런 칸에서만 쓸 수 있다. */
    val hasSingleWinner: Boolean get() = this == NORMAL || this == STEAL
    val drawsPeople: Boolean get() = this == NORMAL || this == STEAL || this == TWO
    val usesScore: Boolean get() = this != BLANK && this != RESPIN
}

enum class ScreenCorner { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }

data class Player(
    val id: Long = 0L,
    val seatIndex: Int,
    val name: String,
    val colorHex: Long,
    val score: Int = 0,
    val coins: Int = 0,
    val passCount: Int = 0,
    val targetCount: Int = 0,
    val doubleCount: Int = 0,
    val resting: Boolean = false
) {
    fun ownedCount(itemType: ItemType): Int = when (itemType) {
        ItemType.PASS -> passCount
        ItemType.TARGET -> targetCount
        ItemType.DOUBLE -> doubleCount
    }

    fun withOwned(itemType: ItemType, delta: Int): Player = when (itemType) {
        ItemType.PASS -> copy(passCount = passCount + delta)
        ItemType.TARGET -> copy(targetCount = targetCount + delta)
        ItemType.DOUBLE -> copy(doubleCount = doubleCount + delta)
    }
}

data class RouletteSlice(
    val id: Long = 0L,
    val orderIndex: Int,
    val label: String,
    val score: Int,
    val coins: Int,
    val colorHex: Long,
    val type: SliceType = SliceType.NORMAL,
    /** 상세 설명. 길이 제한 없이 쓴다. */
    val detail: String = ""
)

/** 결과를 거부한 사람이 받는 벌칙 */
data class Penalty(val name: String, val detail: String = "", val id: Long = 0L)

data class RouletteSet(
    val id: Long,
    val name: String,
    val slices: List<RouletteSlice>,
    val builtIn: Boolean = false
)

data class RoundRecord(
    val id: Long = 0L,
    val roundNumber: Int,
    val winnerName: String?,
    val victimName: String?,
    val sliceLabel: String,
    val sliceType: SliceType,
    val finalScore: Int,
    val finalCoins: Int,
    val doubled: Boolean,
    val refusedNames: String? = null,
    val penaltyName: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * 진행 중인 라운드. 룰렛이 돌기 전에 저장되므로 전화가 오거나 앱이 꺼져도
 * 같은 결과로 이어지고, 지급이 끝나면 지워져 두 번 지급되지 않는다.
 */
data class ActiveRound(
    val slice: RouletteSlice,
    val winnerIds: List<Long>,
    val mode: SpinMode = SpinMode.NORMAL,
    val excludedIds: Set<Long> = emptySet(),
    val doubled: Boolean = false,
    val victimId: Long? = null,
    val stopAngle: Float = 0f,
    /** 결과를 거부한 당첨자. 점수와 코인 대신 [penalty]를 받는다. */
    val refusedIds: Set<Long> = emptySet(),
    val penalty: Penalty? = null
) {
    val paidWinnerIds: List<Long> get() = winnerIds.filter { it !in refusedIds }

    val singleWinnerId: Long?
        get() = if (slice.type.hasSingleWinner) winnerIds.firstOrNull() else null

    /** 뺏기 칸은 점수의 부호와 관계없이 그 크기만큼 뺏는다. */
    val finalScore: Int
        get() {
            val base = when {
                !slice.type.usesScore -> 0
                slice.type == SliceType.STEAL -> kotlin.math.abs(slice.score)
                else -> slice.score
            }
            return if (doubled) base * 2 else base
        }
    val finalCoins: Int get() = if (slice.type.usesScore) slice.coins else 0
}

data class AppSettings(
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val passPrice: Int = 30,
    val targetPrice: Int = 50,
    val doublePrice: Int = 20,
    val hasSavedGame: Boolean = false,
    /** 지운 기본 룰렛 세트의 id (쉼표로 구분) */
    val hiddenSets: String = "",
    // 게임 종료 조건
    val endEnabled: Boolean = false,
    val endByScore: Boolean = true,
    val endScore: Int = 300,
    val endByRounds: Boolean = false,
    val endRounds: Int = 20,
    /** 종료 조건을 채운 뒤 "계속하기"를 고른 상태 */
    val endDismissed: Boolean = false,
    // 시상식
    val awardTitle: String = "오늘의 시상식",
    val awardFirst: String = "운명의 주인공",
    val awardSecond: String = "아까운 2등",
    val awardThird: String = "그래도 3등",
    val awardLast: String = "다음엔 꼭",
    val awardShowLast: Boolean = true,
    val awardShowCoins: Boolean = true,
    /** 표시할 인원. 0이면 전원 */
    val awardCount: Int = 0,
    // 비밀 설정 (자리 번호 기준, 0부터)
    val dealerSeat: Int = 0,
    val trickSeat: Int? = null,
    val dealerCorner: ScreenCorner = ScreenCorner.BOTTOM_LEFT,
    val trickCorner: ScreenCorner = ScreenCorner.BOTTOM_RIGHT,
    val cornerSizeDp: Int = 72,
    val holdOnly: Boolean = false
) {
    val hiddenSetIds: Set<Long> get() = hiddenSets.split(",").mapNotNull { it.toLongOrNull() }.toSet()

    fun priceOf(itemType: ItemType): Int = when (itemType) {
        ItemType.PASS -> passPrice
        ItemType.TARGET -> targetPrice
        ItemType.DOUBLE -> doublePrice
    }
}
