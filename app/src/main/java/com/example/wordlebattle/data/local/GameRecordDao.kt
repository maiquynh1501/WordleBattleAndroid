package com.example.wordlebattle.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.wordlebattle.data.model.GameRecord

@Dao
interface GameRecordDao {
    @Query("SELECT * FROM game_records WHERE playerId = :playerId ORDER BY date DESC, rowid DESC")
    suspend fun getRecordsForPlayer(playerId: String): List<GameRecord>

    @Query("SELECT * FROM game_records ORDER BY date DESC, rowid DESC")
    suspend fun getAllRecords(): List<GameRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: GameRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecords(records: List<GameRecord>)

    @Query("UPDATE game_records SET playerId = :newId WHERE playerId = :oldId")
    suspend fun updatePlayerIdForRecords(oldId: String, newId: String)

    @Query("SELECT * FROM game_records WHERE playerId = :playerId AND mode = 'pve' AND syncStatus = 'PENDING' ORDER BY date ASC, rowid ASC")
    suspend fun getPendingPveRecordsForPlayer(playerId: String): List<GameRecord>

    @Query("UPDATE game_records SET syncStatus = 'SYNCED' WHERE id = :id OR id LIKE :matchPattern")
    suspend fun markRecordSynced(id: String, matchPattern: String)

    @Query("UPDATE game_records SET syncStatus = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: String)

    @Query("DELETE FROM game_records WHERE id = :id")
    suspend fun deleteRecordById(id: String)
}
