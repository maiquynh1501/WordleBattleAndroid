package com.example.wordlebattle.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.wordlebattle.data.model.GameRecord
import com.example.wordlebattle.data.model.PlayerEntity

@Database(entities = [PlayerEntity::class, GameRecord::class], version = 3, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun playerDao(): PlayerDao
    abstract fun gameRecordDao(): GameRecordDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE players ADD COLUMN pvpScore REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE players ADD COLUMN pveScore REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE players ADD COLUMN isScoreSynced INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE game_records ADD COLUMN syncStatus TEXT NOT NULL DEFAULT 'SYNCED'")
                // Local PvE records should default to PENDING so they can be safely synced when the user logs in
                db.execSQL("UPDATE game_records SET syncStatus = 'PENDING' WHERE mode = 'pve'")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "wordle_battle_db"
                )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
                INSTANCE = instance
                instance
            }
        }

        fun getInstanceOrNull(): AppDatabase? = INSTANCE
    }
}

