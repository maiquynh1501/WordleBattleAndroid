package com.example.wordlebattle.data.repository

import com.example.wordlebattle.data.controller.ClientController
import com.example.wordlebattle.shared.model.SkillLevel
import org.junit.Assert.assertEquals
import org.junit.Test

class BotRepositoryTest {

    @Test
    fun testExactlyOneBotPerDifficulty() {
        assertEquals(SkillLevel.values().size, ClientController.BOTS.size)
        for (skill in SkillLevel.values()) {
            assertEquals(1, ClientController.BOTS.count { it.skillLevel == skill })
            assertEquals(skill, ClientController.getBotForSkill(skill).skillLevel)
        }
    }

    @Test
    fun testBotsAreNamedOnlyByDifficulty() {
        assertEquals("Bot - Dễ", ClientController.getBotForSkill(SkillLevel.EASY).username)
        assertEquals("Bot - Trung bình", ClientController.getBotForSkill(SkillLevel.MEDIUM).username)
        assertEquals("Bot - Khó", ClientController.getBotForSkill(SkillLevel.HARD).username)
        assertEquals(SkillLevel.HARD, ClientController.getDifficultyForBot("Bot - Khó"))
    }
}
