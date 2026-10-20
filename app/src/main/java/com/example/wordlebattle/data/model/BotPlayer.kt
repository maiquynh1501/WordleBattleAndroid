package com.example.wordlebattle.data.model

data class BotPlayer(
    override val id: String,
    override val username: String,
    val skillLevel: SkillLevel,
    override val totalScore: Double = 0.0
) : GameOpponent
