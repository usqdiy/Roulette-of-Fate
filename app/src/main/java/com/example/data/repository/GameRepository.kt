package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.ActiveRoundEntity
import com.example.data.local.AppSettingsEntity
import com.example.data.local.FateRouletteDatabase
import com.example.data.local.PenaltyEntity
import com.example.data.local.PlayerEntity
import com.example.data.local.RouletteSetEntity
import com.example.data.local.RouletteSliceEntity
import com.example.data.local.RoundRecordEntity
import com.example.domain.GameRules
import com.example.domain.model.ActiveRound
import com.example.domain.model.AppSettings
import com.example.domain.model.ItemType
import com.example.domain.model.Penalty
import com.example.domain.model.Player
import com.example.domain.model.RouletteSet
import com.example.domain.model.RouletteSlice
import com.example.domain.model.RoundRecord
import com.example.domain.model.SliceType
import com.example.util.DefaultData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private const val CURRENT = 0L

class GameRepository(private val db: FateRouletteDatabase) {
    private val dao = db.dao()

    val players: Flow<List<Player>> = dao.observePlayers().map { list -> list.map { it.toDomain() } }
    val slices: Flow<List<RouletteSlice>> = dao.observeAllSlices()
        .map { list -> list.filter { it.setId == CURRENT }.toWheel() }
        .distinctUntilChanged()
    val savedSets: Flow<List<RouletteSet>> = combine(dao.observeSets(), dao.observeAllSlices()) { sets, all ->
        val bySet = all.groupBy { it.setId }
        sets.map { set -> RouletteSet(set.id, set.name, bySet[set.id].orEmpty().toWheel()) }
    }
    /** 아직 정한 벌칙이 없으면 기본 벌칙을 쓴다. */
    val penalties: Flow<List<Penalty>> = dao.observePenalties().map { it.toPenalties() }
    val roundRecords: Flow<List<RoundRecord>> =
        dao.observeRoundRecords().map { list -> list.map { it.toDomain() } }
    val settings: Flow<AppSettings> = dao.observeSettings().map { it?.value ?: AppSettings() }

    suspend fun playersOnce(): List<Player> = dao.getPlayers().map { it.toDomain() }
    suspend fun slicesOnce(): List<RouletteSlice> = dao.getSlices(CURRENT).toWheel()
    suspend fun roundCount(): Int = dao.getMaxRoundNumber()
    suspend fun settingsOnce(): AppSettings = dao.getSettings()?.value ?: AppSettings()

    suspend fun updateSettings(change: (AppSettings) -> AppSettings) = db.withTransaction {
        dao.putSettings(AppSettingsEntity(value = change(settingsOnce())))
    }

    // ---- 게임 준비 ----

    /** [players]의 id는 지난 게임에 있던 사람이면 그때의 id, 새로 넣은 사람이면 0이다. */
    suspend fun startNewGame(players: List<Player>, slices: List<RouletteSlice>) = db.withTransaction {
        followSeats(players)
        dao.clearPlayers()
        dao.insertPlayers(players.mapIndexed { i, p -> Player(seatIndex = i, name = p.name, colorHex = p.colorHex).toEntity() })
        writeSlices(CURRENT, slices)
        dao.clearRoundRecords()
        dao.clearActiveRound()
        updateSettings { it.copy(hasSavedGame = true, endDismissed = false) }
    }

    /** 같은 인원과 룰렛으로 점수, 코인, 아이템, 기록만 처음으로 돌린다. */
    suspend fun restartWithSamePlayers() = db.withTransaction {
        startNewGame(playersOnce(), slicesOnce())
    }

    /** 중간에 있던 사람을 빼도 남은 사람의 점수와 아이템은 그 사람을 따라간다. */
    suspend fun updatePlayersKeepProgress(drafts: List<Player>) = db.withTransaction {
        followSeats(drafts)
        val byId = playersOnce().associateBy { it.id }
        var merged = drafts.mapIndexed { i, d ->
            byId[d.id]?.copy(name = d.name, seatIndex = i) ?: Player(seatIndex = i, name = d.name, colorHex = d.colorHex)
        }
        if (merged.count { !it.resting } < 2) merged = merged.map { it.copy(resting = false) }
        dao.clearPlayers()
        dao.insertPlayers(merged.map { it.toEntity() })
    }

    /** 자리 번호로 저장한 설정이 자리가 당겨진 뒤에도 같은 사람을 가리키게 한다. */
    private suspend fun followSeats(next: List<Player>) {
        val before = playersOnce()
        if (next.none { n -> before.any { it.id == n.id } }) return
        fun follow(seat: Int?): Int? {
            val id = before.firstOrNull { it.seatIndex == seat }?.id ?: return seat
            return next.indexOfFirst { it.id == id }.takeIf { it >= 0 }
        }
        updateSettings { it.copy(dealerSeat = follow(it.dealerSeat) ?: 0, trickSeat = follow(it.trickSeat)) }
    }

    suspend fun updateSlices(slices: List<RouletteSlice>) = db.withTransaction { writeSlices(CURRENT, slices) }

    suspend fun updatePenalties(penalties: List<Penalty>) = db.withTransaction {
        dao.clearPenalties()
        dao.insertPenalties(penalties.map { PenaltyEntity(name = it.name, detail = it.detail) })
    }

    private suspend fun writeSlices(setId: Long, slices: List<RouletteSlice>) {
        dao.clearSlices(setId)
        dao.insertSlices(
            slices.mapIndexed { i, s ->
                RouletteSliceEntity(
                    setId = setId, orderIndex = i, label = s.label, score = s.score,
                    coins = s.coins, colorHex = s.colorHex, type = s.type, detail = s.detail
                )
            }
        )
    }

    /** 같은 이름이 있으면 덮어쓴다. */
    suspend fun saveSet(name: String, slices: List<RouletteSlice>) = db.withTransaction {
        val id = dao.findSet(name)?.id ?: dao.insertSet(RouletteSetEntity(name = name))
        writeSlices(id, slices)
    }

    /** 기본 세트는 지운 것으로 기억해 업데이트해도 다시 나타나지 않게 한다. */
    suspend fun deleteSets(sets: List<RouletteSet>) = db.withTransaction {
        sets.filterNot { it.builtIn }.forEach {
            dao.clearSlices(it.id)
            dao.deleteSet(it.id)
        }
        hideBuiltIn(sets) { hidden, ids -> hidden + ids }
    }

    suspend fun restoreSets(sets: List<RouletteSet>) = db.withTransaction {
        sets.filterNot { it.builtIn }.forEach { saveSet(it.name, it.slices) }
        hideBuiltIn(sets) { hidden, ids -> hidden - ids }
    }

    /** 기본 세트의 이름을 바꾸면 내 세트로 저장되고 원래 세트는 사라진다. */
    suspend fun renameSet(set: RouletteSet, name: String) = db.withTransaction {
        if (set.builtIn) {
            saveSet(name, set.slices)
            deleteSets(listOf(set))
        } else {
            dao.renameSet(set.id, name)
        }
    }

    private suspend fun hideBuiltIn(sets: List<RouletteSet>, change: (Set<Long>, Set<Long>) -> Set<Long>) {
        val ids = sets.filter { it.builtIn }.map { it.id }.toSet()
        if (ids.isNotEmpty()) updateSettings { it.copy(hiddenSets = change(it.hiddenSetIds, ids).joinToString(",")) }
    }

    suspend fun resetGame() = db.withTransaction {
        dao.clearPlayers()
        dao.clearSlices(CURRENT)
        dao.clearRoundRecords()
        dao.clearActiveRound()
        updateSettings { it.copy(hasSavedGame = false, endDismissed = false) }
    }

    /** 최소 두 명은 남아 있어야 쉴 수 있다. */
    suspend fun setResting(playerId: Long, resting: Boolean): Boolean = db.withTransaction {
        val all = playersOnce()
        val player = all.firstOrNull { it.id == playerId } ?: return@withTransaction false
        if (resting && all.count { !it.resting && it.id != playerId } < 2) return@withTransaction false
        dao.updatePlayers(listOf(player.copy(resting = resting).toEntity()))
        true
    }

    // ---- 라운드 ----

    suspend fun activeRound(): ActiveRound? = dao.getActiveRound()?.toDomain()

    suspend fun beginRound(round: ActiveRound) = dao.putActiveRound(round.toEntity())

    /**
     * 아이템 사용과 그에 따른 라운드 변화를 한 번에 저장한다.
     * 중간에 앱이 꺼져도 코인만 빠지고 효과가 사라지는 일이 없다.
     */
    suspend fun useItem(playerId: Long, itemType: ItemType, updated: ActiveRound): Boolean = db.withTransaction {
        if (dao.getActiveRound() == null) return@withTransaction false
        val player = playersOnce().firstOrNull { it.id == playerId } ?: return@withTransaction false
        if (activeRound()?.penalty != null) return@withTransaction false
        val price = settingsOnce().priceOf(itemType)
        val paid = when {
            player.ownedCount(itemType) > 0 -> player.withOwned(itemType, -1)
            player.coins >= price -> player.copy(coins = player.coins - price)
            else -> return@withTransaction false
        }
        dao.updatePlayers(listOf(paid.toEntity()))
        dao.putActiveRound(updated.toEntity())
        true
    }

    /**
     * 결과를 거부한다. 벌칙은 이때 하나가 뽑혀 바로 저장되므로 앱을 껐다 켜도 바뀌지 않는다.
     * 한 번 거부하면 되돌릴 수 없다.
     */
    suspend fun refuse(playerIds: Set<Long>): ActiveRound? = db.withTransaction {
        val round = activeRound() ?: return@withTransaction null
        val refusing = playerIds intersect round.winnerIds.toSet()
        if (refusing.isEmpty() || round.penalty != null) return@withTransaction null
        val updated = round.copy(refusedIds = refusing, penalty = dao.getPenalties().toPenalties().random())
        dao.putActiveRound(updated.toEntity())
        updated
    }

    /** 진행 중인 라운드가 있을 때만 지급한다. 두 번 불러도 한 번만 지급된다. */
    suspend fun confirmRound(): Boolean = db.withTransaction {
        val round = activeRound() ?: return@withTransaction false
        val before = playersOnce()
        dao.clearActiveRound()
        dao.updatePlayers(GameRules.applyRound(before, round).map { it.toEntity() })
        val winners = before.filter { it.id in round.winnerIds }
        val victim = before.firstOrNull { it.id == round.victimId }
        val paid = round.paidWinnerIds.isNotEmpty()
        val stoleNothing = round.slice.type == SliceType.STEAL && victim == null
        dao.insertRoundRecord(
            RoundRecordEntity(
                roundNumber = dao.getMaxRoundNumber() + 1,
                winnerName = winners.joinToString(", ") { it.name }.ifEmpty { null },
                victimName = victim?.name?.takeIf { paid },
                sliceLabel = round.slice.label,
                sliceType = round.slice.type,
                finalScore = if (!paid || stoleNothing) 0 else round.finalScore,
                finalCoins = if (!paid) 0 else round.finalCoins,
                doubled = round.doubled && paid,
                timestamp = System.currentTimeMillis(),
                refusedNames = winners.filter { it.id in round.refusedIds }.joinToString(", ") { it.name }.ifEmpty { null },
                penaltyName = round.penalty?.name
            )
        )
        true
    }

    suspend fun purchaseItem(playerId: Long, itemType: ItemType): Boolean = db.withTransaction {
        val player = playersOnce().firstOrNull { it.id == playerId } ?: return@withTransaction false
        val price = settingsOnce().priceOf(itemType)
        if (player.coins < price) return@withTransaction false
        dao.updatePlayers(listOf(player.copy(coins = player.coins - price).withOwned(itemType, 1).toEntity()))
        true
    }

    // ---- 변환 ----

    private fun PlayerEntity.toDomain() =
        Player(id, seatIndex, name, DefaultData.playerColorForSeat(seatIndex), score, coins, passCount, targetCount, doubleCount, resting)

    private fun Player.toEntity() =
        PlayerEntity(id, seatIndex, name, colorHex, score, coins, passCount, targetCount, doubleCount, resting)

    /** 색은 늘 순서에 맞춰 다시 매긴다. 예전 버전에서 저장한 룰렛도 새 색으로 보인다. */
    private fun List<RouletteSliceEntity>.toWheel(): List<RouletteSlice> =
        DefaultData.reindex(map { RouletteSlice(it.id, it.orderIndex, it.label, it.score, it.coins, it.colorHex, it.type, it.detail) })

    private fun List<PenaltyEntity>.toPenalties(): List<Penalty> =
        map { Penalty(it.name, it.detail) }.ifEmpty { DefaultData.penalties }

    private fun RoundRecordEntity.toDomain() = RoundRecord(
        id, roundNumber, winnerName, victimName, sliceLabel, sliceType, finalScore, finalCoins, doubled,
        refusedNames, penaltyName, timestamp
    )

    private fun ActiveRound.toEntity() = ActiveRoundEntity(
        label = slice.label, score = slice.score, coins = slice.coins, colorHex = slice.colorHex,
        type = slice.type, orderIndex = slice.orderIndex, winnerIds = winnerIds.joinToString(","),
        mode = mode, excludedIds = excludedIds.joinToString(","), doubled = doubled,
        victimId = victimId, stopAngle = stopAngle, detail = slice.detail,
        refusedIds = refusedIds.joinToString(","), penaltyName = penalty?.name, penaltyDetail = penalty?.detail
    )

    private fun ActiveRoundEntity.toDomain() = ActiveRound(
        slice = RouletteSlice(0L, orderIndex, label, score, coins, DefaultData.currentColor(colorHex, orderIndex), type, detail),
        winnerIds = winnerIds.toIds(), mode = mode, excludedIds = excludedIds.toIds().toSet(),
        doubled = doubled, victimId = victimId, stopAngle = stopAngle,
        refusedIds = refusedIds.toIds().toSet(), penalty = penaltyName?.let { Penalty(it, penaltyDetail.orEmpty()) }
    )

    private fun String.toIds(): List<Long> = split(",").mapNotNull { it.toLongOrNull() }
}
