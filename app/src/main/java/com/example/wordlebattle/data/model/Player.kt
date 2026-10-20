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
    val totalScore: Double = 0.0,
    val pvpScore: Double = 0.0,
    val pveScore: Double = 0.0,
    val isScoreSynced: Boolean = false
)

data class Player(
    val id: String,
    val username: String,
    val passwordHash: String,
    val totalScore: Double,
    val cachedPvpScore: Double? = null,
    val cachedPveScore: Double? = null,
    val isScoreSynced: Boolean = false,
    val gameHistory: List<GameRecord> = emptyList()
) {
    val pvpScore: Double
        get() = cachedPvpScore ?: gameHistory.filter { it.mode == "pvp" || it.mode == "multiplayer" }.sumOf { it.score }

    val pveScore: Double
        get() = cachedPveScore ?: gameHistory.filter { it.mode == "pve" }.sumOf { it.score }

    val computedTotalScore: Double
        get() = pvpScore + pveScore
}

