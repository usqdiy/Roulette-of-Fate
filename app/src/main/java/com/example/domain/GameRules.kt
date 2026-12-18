package com.example.domain

import com.example.domain.model.ActiveRound
import com.example.domain.model.AppSettings
import com.example.domain.model.Player
import com.example.domain.model.SliceType

object GameRules {
    /** 라운드 결과를 점수와 코인에 반영한 새 참가자 목록을 돌려준다. */
    fun applyRound(players: List<Player>, round: ActiveRound): List<Player> {
        val winners = round.paidWinnerIds.toSet()
        val victim = round.victimId.takeIf { round.slice.type == SliceType.STEAL }
        return players.map { p ->
            when {
                p.id in winners -> {
                    // 뺏을 상대가 없으면 점수도 얻지 못한다.
                    val gained = if (round.slice.type == SliceType.STEAL && victim == null) 0 else round.finalScore
                    p.copy(score = p.score + gained, coins = (p.coins + round.finalCoins).coerceAtLeast(0))
                }
                p.id == victim && winners.isNotEmpty() -> p.copy(score = p.score - round.finalScore)
                else -> p
            }
        }
    }

    fun isEndReached(settings: AppSettings, players: List<Player>, rounds: Int): Boolean {
        if (!settings.endEnabled || rounds <= 0) return false
        val byScore = settings.endByScore && players.any { it.score >= settings.endScore }
        val byRounds = settings.endByRounds && rounds >= settings.endRounds
        return byScore || byRounds
    }

    /** 점수가 같으면 같은 순위. (1위, 2위, 2위, 4위 …) */
    fun ranked(players: List<Player>): List<Pair<Int, Player>> {
        val sorted = players.sortedWith(
            compareByDescending<Player> { it.score }.thenByDescending { it.coins }.thenBy { it.seatIndex }
        )
        return sorted.map { p -> (sorted.indexOfFirst { it.score == p.score } + 1) to p }
    }
}
