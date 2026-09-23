package com.example.wordlebattle.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "players")
data class PlayerEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val username: String,
    val passwordHash: String,
    val totalScore: Double = 0.0
)

data class Player(
    val id: String,
    val username: String,
    val passwordHash: String,
    val totalScore: Double,
    val gameHistory: List<GameRecord> = emptyList()
)
