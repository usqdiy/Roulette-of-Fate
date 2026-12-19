package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PlayerEntity::class,
        RouletteSliceEntity::class,
        RouletteSetEntity::class,
        ActiveRoundEntity::class,
        RoundRecordEntity::class,
        PenaltyEntity::class,
        AppSettingsEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class FateRouletteDatabase : RoomDatabase() {
    abstract fun dao(): FateRouletteDao

    companion object {
        /** 1.0.1에서 업데이트해도 게임, 세트, 설정이 그대로 남는다. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE slices ADD COLUMN detail TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE active_round ADD COLUMN detail TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE active_round ADD COLUMN refusedIds TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE active_round ADD COLUMN penaltyName TEXT")
                db.execSQL("ALTER TABLE active_round ADD COLUMN penaltyDetail TEXT")
                db.execSQL("ALTER TABLE round_records ADD COLUMN refusedNames TEXT")
                db.execSQL("ALTER TABLE round_records ADD COLUMN penaltyName TEXT")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS penalties (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "name TEXT NOT NULL, detail TEXT NOT NULL)"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE app_settings ADD COLUMN hiddenSets TEXT NOT NULL DEFAULT ''")
            }
        }

        @Volatile
        private var INSTANCE: FateRouletteDatabase? = null

        fun getInstance(context: Context): FateRouletteDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    FateRouletteDatabase::class.java,
                    "fate_roulette.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
