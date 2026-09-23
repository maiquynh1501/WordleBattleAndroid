package com.example.wordlebattle.data.model

data class BotPlayer(
    val id: String,
    val username: String,
    val totalScore: Double,
    val status: String, // "idle" | "busy" | "offline"
    val skillLevel: SkillLevel,
    val avgOpponentScore: Double,
    val avgGuessesWin: Double,
    val avgTimeWin: Double,
    val gamesPlayed: Int
)
