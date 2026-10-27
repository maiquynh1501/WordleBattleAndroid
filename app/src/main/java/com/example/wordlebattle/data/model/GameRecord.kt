package com.example.wordlebattle.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "tblGameRecord")
data class GameRecord(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val playerId: String,
    val opponentId: String,
    val opponentUsername: String,
    val opponentTotalScore: Double,
    val result: String, // "win" | "loss" | "draw"
    val score: Double,
    val myGuesses: Int,
    val opponentGuesses: Int,
    val myTime: Double,
    val opponentTime: Double,
    val date: String,
    val mode: String, // "practice" | "pve" | "pvp" | ...
    val opponentSkillLevel: String? = null,
    val syncStatus: String = "SYNCED" // "PENDING" | "SYNCED"
)
