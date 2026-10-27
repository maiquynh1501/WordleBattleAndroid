package com.example.wordlebattle.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.wordlebattle.data.model.GameRecord

@Dao
interface GameRecordDao {
    @Query("SELECT * FROM tblGameRecord WHERE playerId = :playerId ORDER BY date DESC, rowid DESC")
    suspend fun getRecordsForPlayer(playerId: String): List<GameRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: GameRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecords(records: List<GameRecord>)

    @Query("UPDATE tblGameRecord SET playerId = :newId WHERE playerId = :oldId")
    suspend fun updatePlayerIdForRecords(oldId: String, newId: String)

    @Query("SELECT * FROM tblGameRecord WHERE playerId = :playerId AND mode = 'pve' AND syncStatus = 'PENDING' ORDER BY date ASC, rowid ASC")
    suspend fun getPendingPveRecordsForPlayer(playerId: String): List<GameRecord>

    @Query("UPDATE tblGameRecord SET syncStatus = 'SYNCED' WHERE id = :id OR id LIKE :matchPattern")
    suspend fun markRecordSynced(id: String, matchPattern: String)
}
