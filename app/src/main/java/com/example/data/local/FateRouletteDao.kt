package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FateRouletteDao {
    @Query("SELECT * FROM players ORDER BY seatIndex ASC")
    fun observePlayers(): Flow<List<PlayerEntity>>

    @Query("SELECT * FROM players ORDER BY seatIndex ASC")
    suspend fun getPlayers(): List<PlayerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlayers(players: List<PlayerEntity>)

    @Update
    suspend fun updatePlayers(players: List<PlayerEntity>)

    @Query("DELETE FROM players")
    suspend fun clearPlayers()

    @Query("SELECT * FROM slices ORDER BY setId ASC, orderIndex ASC")
    fun observeAllSlices(): Flow<List<RouletteSliceEntity>>

    @Query("SELECT * FROM slices WHERE setId = :setId ORDER BY orderIndex ASC")
    suspend fun getSlices(setId: Long): List<RouletteSliceEntity>

    @Insert
    suspend fun insertSlices(slices: List<RouletteSliceEntity>)

    @Query("DELETE FROM slices WHERE setId = :setId")
    suspend fun clearSlices(setId: Long)

    @Query("SELECT * FROM roulette_sets ORDER BY name ASC")
    fun observeSets(): Flow<List<RouletteSetEntity>>

    @Query("SELECT * FROM roulette_sets WHERE name = :name LIMIT 1")
    suspend fun findSet(name: String): RouletteSetEntity?

    @Insert
    suspend fun insertSet(set: RouletteSetEntity): Long

    @Query("UPDATE roulette_sets SET name = :name WHERE id = :id")
    suspend fun renameSet(id: Long, name: String)

    @Query("DELETE FROM roulette_sets WHERE id = :id")
    suspend fun deleteSet(id: Long)

    @Query("SELECT * FROM penalties ORDER BY id ASC")
    fun observePenalties(): Flow<List<PenaltyEntity>>

    @Query("SELECT * FROM penalties ORDER BY id ASC")
    suspend fun getPenalties(): List<PenaltyEntity>

    @Insert
    suspend fun insertPenalties(penalties: List<PenaltyEntity>)

    @Query("DELETE FROM penalties")
    suspend fun clearPenalties()

    @Query("SELECT * FROM round_records ORDER BY roundNumber DESC")
    fun observeRoundRecords(): Flow<List<RoundRecordEntity>>

    @Query("SELECT COALESCE(MAX(roundNumber), 0) FROM round_records")
    suspend fun getMaxRoundNumber(): Int

    @Insert
    suspend fun insertRoundRecord(record: RoundRecordEntity)

    @Query("DELETE FROM round_records")
    suspend fun clearRoundRecords()

    @Query("SELECT * FROM active_round WHERE id = 1")
    suspend fun getActiveRound(): ActiveRoundEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putActiveRound(round: ActiveRoundEntity)

    @Query("DELETE FROM active_round")
    suspend fun clearActiveRound()

    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1")
    suspend fun getSettings(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putSettings(settings: AppSettingsEntity)
}
