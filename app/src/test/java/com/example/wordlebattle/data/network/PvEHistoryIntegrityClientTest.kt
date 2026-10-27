package com.example.wordlebattle.data.network

import com.example.wordlebattle.data.model.GameRecord
import com.example.wordlebattle.ui.pve.PvELobbyFragment
import com.example.wordlebattle.ui.pve.PvELobbyViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PvEHistoryIntegrityClientTest {

    @Test
    fun testFormatBotOpponentLabel_StrictlyFormatsWithoutBotUsernames() {
        // Must strictly display Bot - Khó, Bot - Trung bình, Bot - Dễ, or Bot
        // Always displays the difficulty label, never any other opponent name
        assertEquals("Bot - Khó", PvELobbyFragment.formatBotOpponentLabel("hard", "Bot - Khó"))
        assertEquals("Bot - Khó", PvELobbyFragment.formatBotOpponentLabel("HARD", "Bot - Khó"))
        assertEquals("Bot - Trung bình", PvELobbyFragment.formatBotOpponentLabel("medium", "Bot - Trung bình"))
        assertEquals("Bot - Dễ", PvELobbyFragment.formatBotOpponentLabel("easy", "Bot - Dễ"))

        // When skill level is not explicitly present, recover from known bot identity
        assertEquals("Bot - Khó", PvELobbyFragment.formatBotOpponentLabel(null, "Bot - Khó"))
        assertEquals("Bot - Trung bình", PvELobbyFragment.formatBotOpponentLabel("", "Bot - Trung bình"))
        assertEquals("Bot - Dễ", PvELobbyFragment.formatBotOpponentLabel(null, "Bot - Dễ"))

        // When bot identity is truly unknown or not present, fallback to "Bot"
        assertEquals("Bot", PvELobbyFragment.formatBotOpponentLabel(null, null))
        assertEquals("Bot", PvELobbyFragment.formatBotOpponentLabel(null, "Bot"))
        assertEquals("Bot", PvELobbyFragment.formatBotOpponentLabel(null, "Wordle Bot"))
        assertEquals("Bot", PvELobbyFragment.formatBotOpponentLabel(null, "UnknownOpponent"))

        // Fallback inference if username had difficulty in legacy string
        assertEquals("Bot - Khó", PvELobbyFragment.formatBotOpponentLabel(null, "Bot - Khó"))
        assertEquals("Bot - Trung bình", PvELobbyFragment.formatBotOpponentLabel(null, "Bot - Trung bình"))
        assertEquals("Bot - Dễ", PvELobbyFragment.formatBotOpponentLabel(null, "Bot - Dễ"))
    }

    @Test
    fun testPvEHistory_NewerRecordAppearsBeforeOlderRecord() {
        val olderRecord = GameRecord(
            id = "match-old-user1",
            playerId = "user1",
            opponentId = "bot",
            opponentUsername = "Wordle Bot",
            opponentTotalScore = 0.0,
            result = "win",
            score = 1.0,
            myGuesses = 4,
            opponentGuesses = 6,
            myTime = 25.0,
            opponentTime = 0.0,
            date = "2026-10-08 10:00",
            mode = "pve"
        )

        val newerRecord = GameRecord(
            id = "match-new-user1",
            playerId = "user1",
            opponentId = "bot",
            opponentUsername = "Wordle Bot",
            opponentTotalScore = 0.0,
            result = "win",
            score = 1.0,
            myGuesses = 3,
            opponentGuesses = 5,
            myTime = 18.0,
            opponentTime = 0.0,
            date = "2026-10-09 18:05",
            mode = "pve"
        )

        val history = PvELobbyViewModel.combineAndDeduplicatePvE(listOf(olderRecord), listOf(newerRecord))

        assertEquals("History must contain 2 records", 2, history.size)
        assertEquals("Newer record must be at index 0 (top)", "match-new-user1", history[0].id)
        assertEquals("Older record must be at index 1 (bottom)", "match-old-user1", history[1].id)
    }

    @Test
    fun testPvEHistory_MultipleDaysAndHoursOrdering() {
        val m1 = GameRecord(
            id = "m1", playerId = "u1", opponentId = "bot", opponentUsername = "Bot",
            opponentTotalScore = 0.0, result = "win", score = 1.0, myGuesses = 3,
            opponentGuesses = 6, myTime = 20.0, opponentTime = 0.0,
            date = "2026-10-07 09:15", mode = "pve"
        )
        val m2 = GameRecord(
            id = "m2", playerId = "u1", opponentId = "bot", opponentUsername = "Bot",
            opponentTotalScore = 0.0, result = "loss", score = 0.0, myGuesses = 6,
            opponentGuesses = 4, myTime = 30.0, opponentTime = 0.0,
            date = "2026-10-08 14:30", mode = "pve"
        )
        val m3 = GameRecord(
            id = "m3", playerId = "u1", opponentId = "bot", opponentUsername = "Bot",
            opponentTotalScore = 0.0, result = "win", score = 1.0, myGuesses = 2,
            opponentGuesses = 5, myTime = 15.0, opponentTime = 0.0,
            date = "2026-10-09 08:00", mode = "pve"
        )
        val m4 = GameRecord(
            id = "m4", playerId = "u1", opponentId = "bot", opponentUsername = "Bot",
            opponentTotalScore = 0.0, result = "win", score = 1.0, myGuesses = 4,
            opponentGuesses = 6, myTime = 22.0, opponentTime = 0.0,
            date = "2026-10-09 21:45", mode = "pve"
        )

        // Pass in jumbled order
        val history = PvELobbyViewModel.combineAndDeduplicatePvE(listOf(m2, m4), listOf(m1, m3))

        assertEquals(4, history.size)
        assertEquals("m4 (newest: 2026-10-09 21:45) must be 1st", "m4", history[0].id)
        assertEquals("m3 (2026-10-09 08:00) must be 2nd", "m3", history[1].id)
        assertEquals("m2 (2026-10-08 14:30) must be 3rd", "m2", history[2].id)
        assertEquals("m1 (oldest: 2026-10-07 09:15) must be 4th", "m1", history[3].id)
    }

    @Test
    fun testPvEHistory_SameMinuteWithSecondsPrecision_OrdersAccurately() {
        val matchEarlier = GameRecord(
            id = "earlier-in-minute", playerId = "u1", opponentId = "bot", opponentUsername = "Bot",
            opponentTotalScore = 0.0, result = "win", score = 1.0, myGuesses = 4,
            opponentGuesses = 6, myTime = 25.0, opponentTime = 0.0,
            date = "2026-10-09 18:05:10", mode = "pve"
        )
        val matchLater = GameRecord(
            id = "later-in-minute", playerId = "u1", opponentId = "bot", opponentUsername = "Bot",
            opponentTotalScore = 0.0, result = "win", score = 1.0, myGuesses = 3,
            opponentGuesses = 5, myTime = 18.0, opponentTime = 0.0,
            date = "2026-10-09 18:05:45", mode = "pve"
        )

        val history = PvELobbyViewModel.combineAndDeduplicatePvE(listOf(matchEarlier), listOf(matchLater))
        assertEquals(2, history.size)
        assertEquals("Match with later seconds must be on top", "later-in-minute", history[0].id)
        assertEquals("Match with earlier seconds must be on bottom", "earlier-in-minute", history[1].id)
    }

    @Test
    fun testPvEHistory_UnsyncedNewLocalMatchAppearsAtTopOverOlderServerMatches() {
        val serverMatches = listOf(
            GameRecord(
                id = "match1-server-user1",
                playerId = "user1",
                opponentId = "bot",
                opponentUsername = "Wordle Bot",
                opponentTotalScore = 0.0,
                result = "win",
                score = 1.0,
                myGuesses = 4,
                opponentGuesses = 6,
                myTime = 20.0,
                opponentTime = 0.0,
                date = "2026-10-08 14:00",
                mode = "pve"
            ),
            GameRecord(
                id = "match2-server-user1",
                playerId = "user1",
                opponentId = "bot",
                opponentUsername = "Wordle Bot",
                opponentTotalScore = 0.0,
                result = "draw",
                score = 0.5,
                myGuesses = 5,
                opponentGuesses = 5,
                myTime = 30.0,
                opponentTime = 0.0,
                date = "2026-10-08 15:00",
                mode = "pve"
            )
        )

        // User finishes a new match right now (present in local Room history before server sync)
        val freshLocalMatch = GameRecord(
            id = "match3-local-user1",
            playerId = "user1",
            opponentId = "bot",
            opponentUsername = "Wordle Bot",
            opponentTotalScore = 0.0,
            result = "win",
            score = 1.0,
            myGuesses = 3,
            opponentGuesses = 6,
            myTime = 15.0,
            opponentTime = 0.0,
            date = "2026-10-09 18:10",
            mode = "pve"
        )

        val history = PvELobbyViewModel.combineAndDeduplicatePvE(serverMatches, listOf(freshLocalMatch))

        assertEquals("Fresh local match must appear at the top", "match3-local-user1", history[0].id)
        assertEquals("match2-server-user1", history[1].id)
        assertEquals("match1-server-user1", history[2].id)
    }

    @Test
    fun testPvEHistory_DeduplicatesSameMatchBetweenServerAndLocal() {
        val uuid = "3b08e547-5d25-4c07-b2da-3bb98d414a90"
        val serverMatch = GameRecord(
            id = "$uuid-serverUser",
            playerId = "serverUser",
            opponentId = "bot",
            opponentUsername = "Wordle Bot",
            opponentTotalScore = 0.0,
            result = "win",
            score = 1.0,
            myGuesses = 3,
            opponentGuesses = 6,
            myTime = 20.0,
            opponentTime = 0.0,
            date = "2026-10-09 12:00",
            mode = "pve"
        )

        val localMatch = GameRecord(
            id = "$uuid-localUser",
            playerId = "localUser",
            opponentId = "bot",
            opponentUsername = "Wordle Bot",
            opponentTotalScore = 0.0,
            result = "win",
            score = 1.0,
            myGuesses = 3,
            opponentGuesses = 6,
            myTime = 20.0,
            opponentTime = 0.0,
            date = "2026-10-09 12:00",
            mode = "pve"
        )

        val history = PvELobbyViewModel.combineAndDeduplicatePvE(listOf(serverMatch), listOf(localMatch))
        assertEquals("Must deduplicate into exactly 1 record", 1, history.size)
        assertTrue(history[0].id.contains(uuid))
    }

    @Test
    fun testPvEHistory_InvalidOrCorruptedDates_SafelyHandledWithoutCrashing() {
        val validNew = GameRecord(
            id = "match1-valid-new-u1", playerId = "u1", opponentId = "bot", opponentUsername = "Bot",
            opponentTotalScore = 0.0, result = "win", score = 1.0, myGuesses = 3,
            opponentGuesses = 6, myTime = 20.0, opponentTime = 0.0,
            date = "2026-10-09 20:00", mode = "pve"
        )
        val corrupted = GameRecord(
            id = "match2-corrupted-u1", playerId = "u1", opponentId = "bot", opponentUsername = "Bot",
            opponentTotalScore = 0.0, result = "win", score = 1.0, myGuesses = 4,
            opponentGuesses = 6, myTime = 25.0, opponentTime = 0.0,
            date = "not-a-valid-date-string", mode = "pve"
        )
        val emptyDate = GameRecord(
            id = "match3-empty-u1", playerId = "u1", opponentId = "bot", opponentUsername = "Bot",
            opponentTotalScore = 0.0, result = "loss", score = 0.0, myGuesses = 6,
            opponentGuesses = 3, myTime = 30.0, opponentTime = 0.0,
            date = "", mode = "pve"
        )
        val validOld = GameRecord(
            id = "match4-valid-old-u1", playerId = "u1", opponentId = "bot", opponentUsername = "Bot",
            opponentTotalScore = 0.0, result = "win", score = 1.0, myGuesses = 3,
            opponentGuesses = 6, myTime = 20.0, opponentTime = 0.0,
            date = "2026-10-08 10:00", mode = "pve"
        )

        val history = PvELobbyViewModel.combineAndDeduplicatePvE(listOf(corrupted, validOld), listOf(validNew, emptyDate))

        assertEquals(4, history.size)
        assertEquals("Valid new date must be at top", "match1-valid-new-u1", history[0].id)
        assertEquals("Valid old date must be 2nd", "match4-valid-old-u1", history[1].id)
        // Invalid/empty dates sink to bottom safely
        assertTrue(history[2].id == "match2-corrupted-u1" || history[2].id == "match3-empty-u1")
        assertTrue(history[3].id == "match2-corrupted-u1" || history[3].id == "match3-empty-u1")
    }

    @Test
    fun testPvEHistory_DifferentDateFormats_ParsedCorrectly() {
        // Test epoch millis vs ISO vs standard format
        val timeNow = 1791556764000L // 2026-10-09
        val millisParsed = PvELobbyViewModel.parseDateMillis(timeNow.toString())
        assertEquals(timeNow, millisParsed)

        val isoParsed = PvELobbyViewModel.parseDateMillis("2026-10-09T18:05:00")
        assertTrue("ISO format must parse > 0", isoParsed > 0L)

        val standardParsed = PvELobbyViewModel.parseDateMillis("2026-10-09 18:05")
        assertTrue("Standard format must parse > 0", standardParsed > 0L)

        val slashParsed = PvELobbyViewModel.parseDateMillis("09/10/2026 18:05")
        assertTrue("Slash format must parse > 0", slashParsed > 0L)
    }

    @Test
    fun testPvEHistory_ExcludesPvPAndPracticeRecords() {
        val mixedRecords = listOf(
            GameRecord(
                id = "pve-match",
                playerId = "p1", opponentId = "bot", opponentUsername = "Bot",
                opponentTotalScore = 0.0, result = "win", score = 1.0,
                myGuesses = 3, opponentGuesses = 6, myTime = 20.0, opponentTime = 0.0,
                date = "2026-10-09 10:00", mode = "pve"
            ),
            GameRecord(
                id = "pvp-match",
                playerId = "p1", opponentId = "p2", opponentUsername = "Player 2",
                opponentTotalScore = 2.0, result = "win", score = 1.0,
                myGuesses = 4, opponentGuesses = 5, myTime = 25.0, opponentTime = 30.0,
                date = "2026-10-09 10:05", mode = "pvp"
            ),
            GameRecord(
                id = "practice-match",
                playerId = "p1", opponentId = "", opponentUsername = "Luyện tập",
                opponentTotalScore = 0.0, result = "win", score = 0.0,
                myGuesses = 2, opponentGuesses = 0, myTime = 10.0, opponentTime = 0.0,
                date = "2026-10-09 10:10", mode = "practice"
            )
        )

        val history = PvELobbyViewModel.combineAndDeduplicatePvE(mixedRecords, emptyList())
        assertEquals(1, history.size)
        assertEquals("pve-match", history[0].id)
        assertEquals("pve", history[0].mode)
    }

    @Test
    fun testPvEHistory_PreservesSkillLevelForOpponentDisplay() {
        val matchKey = "9f27d889-72c6-4d29-a1d8-a89e4c194518"
        val serverRecord = GameRecord(
            id = "$matchKey-user1",
            playerId = "user1",
            opponentId = "bot",
            opponentUsername = "Wordle Bot",
            opponentTotalScore = 0.0,
            result = "win",
            score = 1.0,
            myGuesses = 3,
            opponentGuesses = 6,
            myTime = 22.0,
            opponentTime = 0.0,
            date = "2026-10-09 14:00",
            mode = "pve",
            opponentSkillLevel = null // Server history doesn't have skillLevel column
        )

        val localRecord = GameRecord(
            id = "$matchKey-user1",
            playerId = "user1",
            opponentId = "bot_hard",
            opponentUsername = "Bot - Khó",
            opponentTotalScore = 0.0,
            result = "win",
            score = 1.0,
            myGuesses = 3,
            opponentGuesses = 6,
            myTime = 22.0,
            opponentTime = 0.0,
            date = "2026-10-09 14:00",
            mode = "pve",
            opponentSkillLevel = "hard"
        )

        val history = PvELobbyViewModel.combineAndDeduplicatePvE(listOf(serverRecord), listOf(localRecord))
        assertEquals(1, history.size)
        // Skill level is preserved as "hard"
        assertEquals("hard", history[0].opponentSkillLevel)
        // UI formats as "Bot - Khó" and NEVER "Bot - Khó"
        val formattedLabel = PvELobbyFragment.formatBotOpponentLabel(history[0].opponentSkillLevel, history[0].opponentUsername)
        assertEquals("Bot - Khó", formattedLabel)
    }
}
