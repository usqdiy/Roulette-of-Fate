package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FateRouletteDao {
    @Query("SELECT * FROM players ORDER BY seatIndex ASC")
    fun observePlayers(): Flow<List<PlayerEntity>>

    @Query("SELECT * FROM players ORDER BY seatIndex ASC")
    suspend fun getPlayersOnce(): List<PlayerEntity>

    @Query("SELECT * FROM players WHERE id = :playerId LIMIT 1")
    suspend fun getPlayerById(playerId: Long): PlayerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlayers(players: List<PlayerEntity>)

    @Update
    suspend fun updatePlayer(player: PlayerEntity)

    @Query("DELETE FROM players")
    suspend fun clearPlayers()

    @Query("SELECT * FROM slices ORDER BY orderIndex ASC")
    fun observeSlices(): Flow<List<RouletteSliceEntity>>

    @Query("SELECT * FROM slices ORDER BY orderIndex ASC")
    suspend fun getSlicesOnce(): List<RouletteSliceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSlices(slices: List<RouletteSliceEntity>)

    @Query("DELETE FROM slices")
    suspend fun clearSlices()

    @Query("SELECT * FROM round_records ORDER BY roundNumber DESC, id DESC")
    fun observeRoundRecords(): Flow<List<RoundRecordEntity>>

    @Query("SELECT COALESCE(MAX(roundNumber), 0) FROM round_records")
    suspend fun getMaxRoundNumber(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoundRecord(record: RoundRecordEntity)

    @Query("DELETE FROM round_records")
    suspend fun clearRoundRecords()

    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettingsOnce(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: AppSettingsEntity)

    @Transaction
    suspend fun replaceGameData(
        players: List<PlayerEntity>,
        slices: List<RouletteSliceEntity>,
        resetHistory: Boolean
    ) {
        clearPlayers()
        clearSlices()
        insertPlayers(players)
        insertSlices(slices)
        if (resetHistory) {
            clearRoundRecords()
        }
        val current = getSettingsOnce() ?: AppSettingsEntity()
        upsertSettings(
            current.copy(
                hasSavedGame = true,
                trickTargetPlayerId = if (resetHistory) null else current.trickTargetPlayerId
            )
        )
    }

    @Transaction
    suspend fun replacePlayers(players: List<PlayerEntity>) {
        clearPlayers()
        insertPlayers(players)
        val current = getSettingsOnce() ?: AppSettingsEntity()
        upsertSettings(current.copy(trickTargetPlayerId = null))
    }

    @Transaction
    suspend fun replaceSlices(slices: List<RouletteSliceEntity>) {
        clearSlices()
        insertSlices(slices)
    }

    @Transaction
    suspend fun confirmRoundOutcome(
        winnerPlayerId: Long?,
        sliceLabel: String,
        finalScore: Int,
        finalCoins: Int,
        doubled: Boolean
    ) {
        if (winnerPlayerId != null) {
            val player = getPlayerById(winnerPlayerId)
            if (player != null) {
                updatePlayer(
                    player.copy(
                        score = player.score + finalScore,
                        coins = (player.coins + finalCoins).coerceAtLeast(0)
                    )
                )
            }
        }
        val nextRound = getMaxRoundNumber() + 1
        insertRoundRecord(
            RoundRecordEntity(
                roundNumber = nextRound,
                winnerName = if (winnerPlayerId != null) getPlayerById(winnerPlayerId)?.name else null,
                sliceLabel = sliceLabel,
                finalScore = if (winnerPlayerId != null) finalScore else 0,
                finalCoins = if (winnerPlayerId != null) finalCoins else 0,
                doubled = doubled && winnerPlayerId != null,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    @Transaction
    suspend fun resetEntireGame() {
        clearPlayers()
        clearSlices()
        clearRoundRecords()
        val current = getSettingsOnce() ?: AppSettingsEntity()
        upsertSettings(
            current.copy(
                hasSavedGame = false,
                trickTargetPlayerId = null
            )
        )
    }
}
