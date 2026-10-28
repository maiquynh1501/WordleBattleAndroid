package com.example.wordlebattle.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import com.example.wordlebattle.data.model.GameRecord

@Dao
abstract class GameRecordDao(con: RoomDatabase) : DAO(con) {
    @Query("SELECT * FROM tblGameRecord WHERE playerId = :playerId ORDER BY date DESC, rowid DESC")
    abstract suspend fun getRecordsForPlayer(playerId: String): List<GameRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertRecord(record: GameRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertRecords(records: List<GameRecord>)

    @Query("UPDATE tblGameRecord SET playerId = :newId WHERE playerId = :oldId")
    abstract suspend fun updatePlayerIdForRecords(oldId: String, newId: String)

    @Query("SELECT * FROM tblGameRecord WHERE playerId = :playerId AND mode = 'pve' AND syncStatus = 'PENDING' ORDER BY date ASC, rowid ASC")
    abstract suspend fun getPendingPveRecordsForPlayer(playerId: String): List<GameRecord>

    @Query("UPDATE tblGameRecord SET syncStatus = 'SYNCED' WHERE id = :id OR id LIKE :matchPattern")
    abstract suspend fun markRecordSynced(id: String, matchPattern: String)
}
