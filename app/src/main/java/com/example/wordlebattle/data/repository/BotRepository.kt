package com.example.wordlebattle.data.repository

import com.example.wordlebattle.data.model.BotPlayer
import com.example.wordlebattle.data.model.SkillLevel

object BotRepository {
    val BOTS: List<BotPlayer> = listOf(
        BotPlayer("bot_1", "WordMaster", 47.5, "idle", SkillLevel.HARD, 28.2, 3.1, 44.3, 52),
        BotPlayer("bot_2", "LexiBot", 35.0, "offline", SkillLevel.MEDIUM, 21.7, 3.8, 68.1, 41),
        BotPlayer("bot_3", "AlphaGuesser", 29.5, "idle", SkillLevel.MEDIUM, 19.4, 4.1, 83.5, 35),
        BotPlayer("bot_4", "QuickTyper", 41.0, "offline", SkillLevel.HARD, 25.3, 3.4, 38.7, 48),
        BotPlayer("bot_5", "Rookie99", 12.0, "idle", SkillLevel.EASY, 15.1, 5.2, 135.2, 18),
        BotPlayer("bot_6", "NoobPlayer", 7.5, "offline", SkillLevel.EASY, 12.0, 5.6, 158.9, 12)
    )
}
