package com.example.wordlebattle.data.repository

import com.example.wordlebattle.data.model.BotPlayer
import com.example.wordlebattle.data.model.SkillLevel

object BotRepository {
    val BOTS: List<BotPlayer> = listOf(
        BotPlayer("bot_1", "WordMaster", SkillLevel.HARD),
        BotPlayer("bot_2", "LexiBot", SkillLevel.MEDIUM),
        BotPlayer("bot_3", "AlphaGuesser", SkillLevel.MEDIUM),
        BotPlayer("bot_4", "QuickTyper", SkillLevel.HARD),
        BotPlayer("bot_5", "Rookie99", SkillLevel.EASY),
        BotPlayer("bot_6", "NoobPlayer", SkillLevel.EASY)
    )

    fun getDifficultyForBot(username: String?): SkillLevel? {
        if (username.isNullOrBlank()) return null
        val trimmed = username.trim()
        return BOTS.find { it.username.equals(trimmed, ignoreCase = true) }?.skillLevel
    }
}
