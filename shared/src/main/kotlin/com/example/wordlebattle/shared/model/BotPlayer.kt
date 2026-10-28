package com.example.wordlebattle.shared.model

// The computer opponent of a PvE game; one bot per skill level
data class BotPlayer(
    override val id: String,
    override val username: String,
    val skillLevel: SkillLevel,
    override val totalScore: Double = 0.0
) : GameOpponent
