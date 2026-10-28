package com.example.wordlebattle.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update

@Dao
abstract class PlayerDao(con: RoomDatabase) : DAO(con) {
    @Query("SELECT * FROM tblPlayer")
    abstract suspend fun getAllPlayers(): List<PlayerEntity>

    @Query("SELECT * FROM tblPlayer WHERE id = :id LIMIT 1")
    abstract suspend fun getPlayerById(id: String): PlayerEntity?

    @Query("SELECT * FROM tblPlayer WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    abstract suspend fun getPlayerByUsername(username: String): PlayerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertPlayer(player: PlayerEntity)

    @Update
    abstract suspend fun updatePlayer(player: PlayerEntity)

    @Query("UPDATE tblPlayer SET pvpScore = :pvpScore, pveScore = :pveScore, totalScore = :totalScore, isScoreSynced = :isSynced WHERE id = :id")
    abstract suspend fun updateScores(id: String, pvpScore: Double, pveScore: Double, totalScore: Double, isSynced: Boolean = true)

    @Query("DELETE FROM tblPlayer WHERE id = :id")
    abstract suspend fun deletePlayerById(id: String)
}

