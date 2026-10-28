package com.example.wordlebattle.shared.model

import kotlinx.serialization.Serializable

// One row of the leaderboard; every field is computed by the server from tblPlayer and tblMatchHistory
@Serializable
data class LeaderboardEntry(
    val id: String,
    val username: String,
    val totalScore: Double,
    val avgOpponentScore: Double = 0.0,
    val avgGuessesWin: Double = 0.0,
    val avgTimeWin: Double = 0.0,
    val gamesPlayed: Int = 0,
    val wins: Int = 0,
    val isMe: Boolean = false
)
