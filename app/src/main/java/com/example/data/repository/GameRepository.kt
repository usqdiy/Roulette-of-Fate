package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.ActiveRoundEntity
import com.example.data.local.AppSettingsEntity
import com.example.data.local.FateRouletteDatabase
import com.example.data.local.PlayerEntity
import com.example.data.local.RouletteSetEntity
import com.example.data.local.RouletteSliceEntity
import com.example.data.local.RoundRecordEntity
import com.example.domain.GameRules
import com.example.domain.model.ActiveRound
import com.example.domain.model.AppSettings
import com.example.domain.model.ItemType
import com.example.domain.model.Player
import com.example.domain.model.RouletteSet
import com.example.domain.model.RouletteSlice
import com.example.domain.model.RoundRecord
import com.example.domain.model.SliceType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private const val CURRENT = 0L

class GameRepository(private val db: FateRouletteDatabase) {
    private val dao = db.dao()

    val players: Flow<List<Player>> = dao.observePlayers().map { list -> list.map { it.toDomain() } }
    val slices: Flow<List<RouletteSlice>> = dao.observeAllSlices()
        .map { list -> list.filter { it.setId == CURRENT }.map { it.toDomain() } }
        .distinctUntilChanged()
    val savedSets: Flow<List<RouletteSet>> = combine(dao.observeSets(), dao.observeAllSlices()) { sets, all ->
        val bySet = all.groupBy { it.setId }
        sets.map { set -> RouletteSet(set.id, set.name, bySet[set.id].orEmpty().map { it.toDomain() }) }
    }
    val roundRecords: Flow<List<RoundRecord>> =
        dao.observeRoundRecords().map { list -> list.map { it.toDomain() } }
    val settings: Flow<AppSettings> = dao.observeSettings().map { it?.value ?: AppSettings() }

    suspend fun playersOnce(): List<Player> = dao.getPlayers().map { it.toDomain() }
    suspend fun slicesOnce(): List<RouletteSlice> = dao.getSlices(CURRENT).map { it.toDomain() }
    suspend fun roundCount(): Int = dao.getMaxRoundNumber()
    suspend fun settingsOnce(): AppSettings = dao.getSettings()?.value ?: AppSettings()

    suspend fun updateSettings(change: (AppSettings) -> AppSettings) = db.withTransaction {
        dao.putSettings(AppSettingsEntity(value = change(settingsOnce())))
    }

    // ---- 게임 준비 ----

    suspend fun startNewGame(players: List<Player>, slices: List<RouletteSlice>) = db.withTransaction {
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

    suspend fun updatePlayersKeepProgress(drafts: List<Player>) = db.withTransaction {
        val bySeat = playersOnce().associateBy { it.seatIndex }
        var merged = drafts.mapIndexed { i, d ->
            bySeat[i]?.copy(name = d.name) ?: Player(seatIndex = i, name = d.name, colorHex = d.colorHex)
        }
        if (merged.count { !it.resting } < 2) merged = merged.map { it.copy(resting = false) }
        dao.clearPlayers()
        dao.insertPlayers(merged.map { it.toEntity() })
    }

    suspend fun updateSlices(slices: List<RouletteSlice>) = db.withTransaction { writeSlices(CURRENT, slices) }

    private suspend fun writeSlices(setId: Long, slices: List<RouletteSlice>) {
        dao.clearSlices(setId)
        dao.insertSlices(
            slices.mapIndexed { i, s ->
                RouletteSliceEntity(
                    setId = setId, orderIndex = i, label = s.label, score = s.score,
                    coins = s.coins, colorHex = s.colorHex, type = s.type
                )
            }
        )
    }

    /** 같은 이름이 있으면 덮어쓴다. */
    suspend fun saveSet(name: String, slices: List<RouletteSlice>) = db.withTransaction {
        val id = dao.findSet(name)?.id ?: dao.insertSet(RouletteSetEntity(name = name))
        writeSlices(id, slices)
    }

    suspend fun deleteSet(id: Long) = db.withTransaction {
        dao.clearSlices(id)
        dao.deleteSet(id)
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

    /** 진행 중인 라운드가 있을 때만 지급한다. 두 번 불러도 한 번만 지급된다. */
    suspend fun confirmRound(): Boolean = db.withTransaction {
        val round = activeRound() ?: return@withTransaction false
        val before = playersOnce()
        dao.clearActiveRound()
        dao.updatePlayers(GameRules.applyRound(before, round).map { it.toEntity() })
        val winners = before.filter { it.id in round.winnerIds }
        val victim = before.firstOrNull { it.id == round.victimId }
        val stoleNothing = round.slice.type == SliceType.STEAL && victim == null
        dao.insertRoundRecord(
            RoundRecordEntity(
                roundNumber = dao.getMaxRoundNumber() + 1,
                winnerName = winners.joinToString(", ") { it.name }.ifEmpty { null },
                victimName = victim?.name,
                sliceLabel = round.slice.label,
                sliceType = round.slice.type,
                finalScore = if (winners.isEmpty() || stoleNothing) 0 else round.finalScore,
                finalCoins = if (winners.isEmpty()) 0 else round.finalCoins,
                doubled = round.doubled && winners.isNotEmpty(),
                timestamp = System.currentTimeMillis()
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
        Player(id, seatIndex, name, colorHex, score, coins, passCount, targetCount, doubleCount, resting)

    private fun Player.toEntity() =
        PlayerEntity(id, seatIndex, name, colorHex, score, coins, passCount, targetCount, doubleCount, resting)

    private fun RouletteSliceEntity.toDomain() =
        RouletteSlice(id, orderIndex, label, score, coins, colorHex, type)

    private fun RoundRecordEntity.toDomain() = RoundRecord(
        id, roundNumber, winnerName, victimName, sliceLabel, sliceType, finalScore, finalCoins, doubled, timestamp
    )

    private fun ActiveRound.toEntity() = ActiveRoundEntity(
        label = slice.label, score = slice.score, coins = slice.coins, colorHex = slice.colorHex,
        type = slice.type, orderIndex = slice.orderIndex, winnerIds = winnerIds.joinToString(","),
        mode = mode, excludedIds = excludedIds.joinToString(","), doubled = doubled,
        victimId = victimId, stopAngle = stopAngle
    )

    private fun ActiveRoundEntity.toDomain() = ActiveRound(
        slice = RouletteSlice(0L, orderIndex, label, score, coins, colorHex, type),
        winnerIds = winnerIds.toIds(), mode = mode, excludedIds = excludedIds.toIds().toSet(),
        doubled = doubled, victimId = victimId, stopAngle = stopAngle
    )

    private fun String.toIds(): List<Long> = split(",").mapNotNull { it.toLongOrNull() }
}
