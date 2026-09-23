package com.example.wordlebattle.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.wordlebattle.data.model.GameRecord

@Dao
interface GameRecordDao {
    @Query("SELECT * FROM game_records WHERE playerId = :playerId ORDER BY date DESC")
    suspend fun getRecordsForPlayer(playerId: String): List<GameRecord>

    @Query("SELECT * FROM game_records ORDER BY date DESC")
    suspend fun getAllRecords(): List<GameRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: GameRecord)
}
