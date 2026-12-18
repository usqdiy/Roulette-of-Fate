package com.example.domain.model

enum class SpinMode {
    NORMAL,
    DEALER,
    TRICK
}

enum class ItemType {
    PASS,
    TARGET,
    DOUBLE
}

data class Player(
    val id: Long = 0L,
    val seatIndex: Int,
    val name: String,
    val colorHex: Long,
    val score: Int = 0,
    val coins: Int = 0,
    val passCount: Int = 0,
    val targetCount: Int = 0,
    val doubleCount: Int = 0
) {
    fun ownedCount(itemType: ItemType): Int = when (itemType) {
        ItemType.PASS -> passCount
        ItemType.TARGET -> targetCount
        ItemType.DOUBLE -> doubleCount
    }
}

data class RouletteSlice(
    val id: Long = 0L,
    val orderIndex: Int,
    val label: String,
    val score: Int,
    val coins: Int,
    val colorHex: Long
)

data class RoundRecord(
    val id: Long = 0L,
    val roundNumber: Int,
    val winnerName: String?,
    val sliceLabel: String,
    val finalScore: Int,
    val finalCoins: Int,
    val doubled: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

data class AppSettings(
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val passPrice: Int = 30,
    val targetPrice: Int = 50,
    val doublePrice: Int = 20,
    val trickTargetPlayerId: Long? = null,
    val hasSavedGame: Boolean = false
) {
    fun priceOf(itemType: ItemType): Int = when (itemType) {
        ItemType.PASS -> passPrice
        ItemType.TARGET -> targetPrice
        ItemType.DOUBLE -> doublePrice
    }
}
