package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "players")
data class PlayerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val seatIndex: Int,
    val name: String,
    val colorHex: Long,
    val score: Int = 0,
    val coins: Int = 0,
    val passCount: Int = 0,
    val targetCount: Int = 0,
    val doubleCount: Int = 0
)

@Entity(tableName = "slices")
data class RouletteSliceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val orderIndex: Int,
    val label: String,
    val score: Int,
    val coins: Int,
    val colorHex: Long
)

@Entity(tableName = "round_records")
data class RoundRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val roundNumber: Int,
    val winnerName: String?,
    val sliceLabel: String,
    val finalScore: Int,
    val finalCoins: Int,
    val doubled: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val passPrice: Int = 30,
    val targetPrice: Int = 50,
    val doublePrice: Int = 20,
    val trickTargetPlayerId: Long? = null,
    val hasSavedGame: Boolean = false
)
