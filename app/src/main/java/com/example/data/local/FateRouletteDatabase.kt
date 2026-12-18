package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PlayerEntity::class,
        RouletteSliceEntity::class,
        RouletteSetEntity::class,
        ActiveRoundEntity::class,
        RoundRecordEntity::class,
        AppSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class FateRouletteDatabase : RoomDatabase() {
    abstract fun dao(): FateRouletteDao

    companion object {
        @Volatile
        private var INSTANCE: FateRouletteDatabase? = null

        fun getInstance(context: Context): FateRouletteDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    FateRouletteDatabase::class.java,
                    "fate_roulette.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
