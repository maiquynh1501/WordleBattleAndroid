package com.example.wordlebattle.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.wordlebattle.data.model.GameRecord

@Database(entities = [PlayerEntity::class, GameRecord::class], version = 5, exportSchema = false)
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

        // Old named bots in PvE history -> unnamed per-difficulty bots
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                renameLegacyBots(db, "Bot - Dễ", "bot_easy", "easy", "'rookie99', 'noobplayer'")
                renameLegacyBots(db, "Bot - Trung bình", "bot_medium", "medium", "'lexibot', 'alphaguesser'")
                renameLegacyBots(db, "Bot - Khó", "bot_hard", "hard", "'wordmaster', 'quicktyper'")
            }

            private fun renameLegacyBots(db: SupportSQLiteDatabase, name: String, id: String, skill: String, oldNames: String) {
                db.execSQL(
                    "UPDATE game_records SET opponentUsername = ?, opponentId = ?, opponentSkillLevel = ? " +
                        "WHERE mode = 'pve' AND LOWER(opponentUsername) IN ($oldNames)",
                    arrayOf(name, id, skill)
                )
            }
        }

        // Table names follow the textbook convention tblXxx
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE players RENAME TO tblPlayer")
                db.execSQL("ALTER TABLE game_records RENAME TO tblGameRecord")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "wordle_battle_db"
                )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                .build()
                INSTANCE = instance
                instance
            }
        }

        fun getInstanceOrNull(): AppDatabase? = INSTANCE
    }
}

