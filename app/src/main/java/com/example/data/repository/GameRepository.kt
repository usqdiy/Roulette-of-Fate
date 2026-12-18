package com.example.data.repository

import com.example.data.local.AppSettingsEntity
import com.example.data.local.FateRouletteDao
import com.example.data.local.PlayerEntity
import com.example.data.local.RouletteSliceEntity
import com.example.data.local.RoundRecordEntity
import com.example.domain.model.AppSettings
import com.example.domain.model.ItemType
import com.example.domain.model.Player
import com.example.domain.model.RouletteSlice
import com.example.domain.model.RoundRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GameRepository(private val dao: FateRouletteDao) {
    val players: Flow<List<Player>> = dao.observePlayers().map { list -> list.map { it.toDomain() } }
    val slices: Flow<List<RouletteSlice>> = dao.observeSlices().map { list -> list.map { it.toDomain() } }
    val roundRecords: Flow<List<RoundRecord>> = dao.observeRoundRecords().map { list -> list.map { it.toDomain() } }
    val settings: Flow<AppSettings> = dao.observeSettings().map { (it ?: AppSettingsEntity()).toDomain() }

    suspend fun startNewGame(players: List<Player>, slices: List<RouletteSlice>) {
        dao.replaceGameData(
            players = players.mapIndexed { idx, p ->
                PlayerEntity(
                    id = 0L,
                    seatIndex = idx,
                    name = p.name,
                    colorHex = p.colorHex,
                    score = 0,
                    coins = 0,
                    passCount = 0,
                    targetCount = 0,
                    doubleCount = 0
                )
            },
            slices = slices.mapIndexed { idx, s ->
                RouletteSliceEntity(
                    id = 0L,
                    orderIndex = idx,
                    label = s.label,
                    score = s.score,
                    coins = s.coins,
                    colorHex = s.colorHex
                )
            },
            resetHistory = true
        )
    }

    suspend fun updatePlayersKeepProgress(players: List<Player>) {
        val currentBySeat = dao.getPlayersOnce().associateBy { it.seatIndex }
        val merged = players.mapIndexed { idx, draft ->
            val existing = currentBySeat[idx]
            PlayerEntity(
                id = 0L,
                seatIndex = idx,
                name = draft.name,
                colorHex = draft.colorHex,
                score = existing?.score ?: 0,
                coins = existing?.coins ?: 0,
                passCount = existing?.passCount ?: 0,
                targetCount = existing?.targetCount ?: 0,
                doubleCount = existing?.doubleCount ?: 0
            )
        }
        dao.replacePlayers(merged)
    }

    suspend fun updateSlices(slices: List<RouletteSlice>) {
        dao.replaceSlices(
            slices.mapIndexed { idx, s ->
                RouletteSliceEntity(
                    id = 0L,
                    orderIndex = idx,
                    label = s.label,
                    score = s.score,
                    coins = s.coins,
                    colorHex = s.colorHex
                )
            }
        )
    }

    suspend fun confirmRound(
        winnerPlayerId: Long?,
        sliceLabel: String,
        finalScore: Int,
        finalCoins: Int,
        doubled: Boolean
    ) {
        dao.confirmRoundOutcome(
            winnerPlayerId = winnerPlayerId,
            sliceLabel = sliceLabel,
            finalScore = finalScore,
            finalCoins = finalCoins,
            doubled = doubled
        )
    }

    suspend fun purchaseItem(playerId: Long, itemType: ItemType): Boolean {
        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        val price = when (itemType) {
            ItemType.PASS -> settings.passPrice
            ItemType.TARGET -> settings.targetPrice
            ItemType.DOUBLE -> settings.doublePrice
        }
        val player = dao.getPlayerById(playerId) ?: return false
        if (player.coins < price) return false

        val updated = when (itemType) {
            ItemType.PASS -> player.copy(coins = player.coins - price, passCount = player.passCount + 1)
            ItemType.TARGET -> player.copy(coins = player.coins - price, targetCount = player.targetCount + 1)
            ItemType.DOUBLE -> player.copy(coins = player.coins - price, doubleCount = player.doubleCount + 1)
        }
        dao.updatePlayer(updated)
        return true
    }

    /**
     * Uses an owned item if available, otherwise buys and uses it immediately if the player has enough coins.
     * Coins never drop below 0.
     */
    suspend fun consumeOrBuyItem(playerId: Long, itemType: ItemType): Boolean {
        val player = dao.getPlayerById(playerId) ?: return false
        val owned = when (itemType) {
            ItemType.PASS -> player.passCount
            ItemType.TARGET -> player.targetCount
            ItemType.DOUBLE -> player.doubleCount
        }
        if (owned > 0) {
            val updated = when (itemType) {
                ItemType.PASS -> player.copy(passCount = player.passCount - 1)
                ItemType.TARGET -> player.copy(targetCount = player.targetCount - 1)
                ItemType.DOUBLE -> player.copy(doubleCount = player.doubleCount - 1)
            }
            dao.updatePlayer(updated)
            return true
        }

        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        val price = when (itemType) {
            ItemType.PASS -> settings.passPrice
            ItemType.TARGET -> settings.targetPrice
            ItemType.DOUBLE -> settings.doublePrice
        }
        if (player.coins < price) return false

        dao.updatePlayer(player.copy(coins = (player.coins - price).coerceAtLeast(0)))
        return true
    }

    suspend fun saveSettings(
        soundEnabled: Boolean,
        vibrationEnabled: Boolean,
        passPrice: Int,
        targetPrice: Int,
        doublePrice: Int
    ) {
        val current = dao.getSettingsOnce() ?: AppSettingsEntity()
        dao.upsertSettings(
            current.copy(
                soundEnabled = soundEnabled,
                vibrationEnabled = vibrationEnabled,
                passPrice = passPrice.coerceIn(0, 999),
                targetPrice = targetPrice.coerceIn(0, 999),
                doublePrice = doublePrice.coerceIn(0, 999)
            )
        )
    }

    suspend fun setTrickTarget(playerId: Long?) {
        val current = dao.getSettingsOnce() ?: AppSettingsEntity()
        dao.upsertSettings(current.copy(trickTargetPlayerId = playerId))
    }

    suspend fun resetGame() {
        dao.resetEntireGame()
    }

    private fun PlayerEntity.toDomain() = Player(
        id = id,
        seatIndex = seatIndex,
        name = name,
        colorHex = colorHex,
        score = score,
        coins = coins,
        passCount = passCount,
        targetCount = targetCount,
        doubleCount = doubleCount
    )

    private fun RouletteSliceEntity.toDomain() = RouletteSlice(
        id = id,
        orderIndex = orderIndex,
        label = label,
        score = score,
        coins = coins,
        colorHex = colorHex
    )

    private fun RoundRecordEntity.toDomain() = RoundRecord(
        id = id,
        roundNumber = roundNumber,
        winnerName = winnerName,
        sliceLabel = sliceLabel,
        finalScore = finalScore,
        finalCoins = finalCoins,
        doubled = doubled,
        timestamp = timestamp
    )

    private fun AppSettingsEntity.toDomain() = AppSettings(
        soundEnabled = soundEnabled,
        vibrationEnabled = vibrationEnabled,
        passPrice = passPrice,
        targetPrice = targetPrice,
        doublePrice = doublePrice,
        trickTargetPlayerId = trickTargetPlayerId,
        hasSavedGame = hasSavedGame
    )
}
