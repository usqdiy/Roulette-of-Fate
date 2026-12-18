package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.AppSettings
import com.example.domain.model.SliceType
import com.example.domain.model.SpinMode

@Entity(tableName = "players")
data class PlayerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val seatIndex: Int,
    val name: String,
    val colorHex: Long,
    val score: Int,
    val coins: Int,
    val passCount: Int,
    val targetCount: Int,
    val doubleCount: Int,
    val resting: Boolean
)

/** setId가 0이면 지금 게임에서 쓰는 룰렛, 그 외에는 저장된 세트에 속한 칸이다. */
@Entity(tableName = "slices")
data class RouletteSliceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val setId: Long,
    val orderIndex: Int,
    val label: String,
    val score: Int,
    val coins: Int,
    val colorHex: Long,
    val type: SliceType,
    @ColumnInfo(defaultValue = "") val detail: String
)

@Entity(tableName = "penalties")
data class PenaltyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val detail: String
)

@Entity(tableName = "roulette_sets")
data class RouletteSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String
)

@Entity(tableName = "round_records")
data class RoundRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val roundNumber: Int,
    val winnerName: String?,
    val victimName: String?,
    val sliceLabel: String,
    val sliceType: SliceType,
    val finalScore: Int,
    val finalCoins: Int,
    val doubled: Boolean,
    val timestamp: Long,
    val refusedNames: String?,
    val penaltyName: String?
)

@Entity(tableName = "active_round")
data class ActiveRoundEntity(
    @PrimaryKey val id: Int = 1,
    val label: String,
    val score: Int,
    val coins: Int,
    val colorHex: Long,
    val type: SliceType,
    val orderIndex: Int,
    val winnerIds: String,
    val mode: SpinMode,
    val excludedIds: String,
    val doubled: Boolean,
    val victimId: Long?,
    val stopAngle: Float,
    @ColumnInfo(defaultValue = "") val detail: String,
    @ColumnInfo(defaultValue = "") val refusedIds: String,
    val penaltyName: String?,
    val penaltyDetail: String?
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    @Embedded val value: AppSettings
)
