package com.example.wordlebattle.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface PlayerDao {
    @Query("SELECT * FROM tblPlayer")
    suspend fun getAllPlayers(): List<PlayerEntity>

    @Query("SELECT * FROM tblPlayer WHERE id = :id LIMIT 1")
    suspend fun getPlayerById(id: String): PlayerEntity?

    @Query("SELECT * FROM tblPlayer WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun getPlayerByUsername(username: String): PlayerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlayer(player: PlayerEntity)

    @Update
    suspend fun updatePlayer(player: PlayerEntity)

    @Query("UPDATE tblPlayer SET pvpScore = :pvpScore, pveScore = :pveScore, totalScore = :totalScore, isScoreSynced = :isSynced WHERE id = :id")
    suspend fun updateScores(id: String, pvpScore: Double, pveScore: Double, totalScore: Double, isSynced: Boolean = true)

    @Query("DELETE FROM tblPlayer WHERE id = :id")
    suspend fun deletePlayerById(id: String)
}

