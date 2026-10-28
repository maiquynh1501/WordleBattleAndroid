package com.example.wordlebattle.shared.model

// Whoever the player plays against: another player (OnlinePlayer) or a bot (BotPlayer)
interface GameOpponent {
    val id: String
    val username: String
    val totalScore: Double
}
