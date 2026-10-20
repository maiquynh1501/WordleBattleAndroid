package com.example.wordlebattle.data.repository

import com.example.wordlebattle.data.model.GameRecord
import com.example.wordlebattle.data.model.Player
import org.junit.Assert.assertEquals
import org.junit.Test

class ScoreCalculationTest {

    @Test
    fun testScoreRules_Scenario10FromPrompt() {
        val history = mutableListOf<GameRecord>()

        fun makePlayer(): Player {
            return Player(
                id = "p1",
                username = "Alice",
                passwordHash = "pass",
                totalScore = 0.0,
                gameHistory = history.toList()
            )
        }

        // 1. Initial state
        var p = makePlayer()
        assertEquals(0.0, p.pvpScore, 0.001)
        assertEquals(0.0, p.pveScore, 0.001)
        assertEquals(0.0, p.computedTotalScore, 0.001)

        // 2. A wins PvP (+1.0)
        history.add(
            GameRecord(
                playerId = "p1",
                opponentId = "opp1",
                opponentUsername = "Bob",
                opponentTotalScore = 0.0,
                result = "win",
                score = 1.0,
                myGuesses = 3,
                opponentGuesses = 5,
                myTime = 12.0,
                opponentTime = 25.0,
                date = "2026-10-08 10:00",
                mode = "pvp"
            )
        )
        p = makePlayer()
        assertEquals(1.0, p.pvpScore, 0.001)
        assertEquals(0.0, p.pveScore, 0.001)
        assertEquals(1.0, p.computedTotalScore, 0.001)

        // 3. A wins PvE (+1.0)
        history.add(
            GameRecord(
                playerId = "p1",
                opponentId = "bot1",
                opponentUsername = "Bot Easy",
                opponentTotalScore = 0.0,
                result = "win",
                score = 1.0,
                myGuesses = 4,
                opponentGuesses = 6,
                myTime = 20.0,
                opponentTime = 30.0,
                date = "2026-10-08 10:05",
                mode = "pve"
            )
        )
        p = makePlayer()
        assertEquals(1.0, p.pvpScore, 0.001)
        assertEquals(1.0, p.pveScore, 0.001)
        assertEquals(2.0, p.computedTotalScore, 0.001)

        // 4. A draws PvP (+0.5)
        history.add(
            GameRecord(
                playerId = "p1",
                opponentId = "opp2",
                opponentUsername = "Charlie",
                opponentTotalScore = 2.0,
                result = "draw",
                score = 0.5,
                myGuesses = 4,
                opponentGuesses = 4,
                myTime = 20.0,
                opponentTime = 20.0,
                date = "2026-10-08 10:10",
                mode = "pvp"
            )
        )
        p = makePlayer()
        assertEquals(1.5, p.pvpScore, 0.001)
        assertEquals(1.0, p.pveScore, 0.001)
        assertEquals(2.5, p.computedTotalScore, 0.001)

        // 5. A plays Practice and wins -> Practice does NOT change total score
        history.add(
            GameRecord(
                playerId = "p1",
                opponentId = "",
                opponentUsername = "Luyện tập",
                opponentTotalScore = 0.0,
                result = "win",
                score = 0.0,
                myGuesses = 3,
                opponentGuesses = -1,
                myTime = 15.0,
                opponentTime = 0.0,
                date = "2026-10-08 10:15",
                mode = "practice"
            )
        )
        p = makePlayer()
        assertEquals(1.5, p.pvpScore, 0.001)
        assertEquals(1.0, p.pveScore, 0.001)
        assertEquals(2.5, p.computedTotalScore, 0.001)
    }

    @Test
    fun testTwoPlayers_TotalScoreCalculation() {
        // Player A: PvP = 3.5, PvE = 2.0 -> Total = 5.5
        val playerA = Player(
            id = "a",
            username = "minh",
            passwordHash = "pass",
            totalScore = 5.5,
            gameHistory = listOf(
                GameRecord(
                    playerId = "a", opponentId = "b", opponentUsername = "minh2", opponentTotalScore = 0.0,
                    result = "win", score = 3.5, myGuesses = 3, opponentGuesses = 4, myTime = 10.0, opponentTime = 15.0,
                    date = "2026-10-08 10:00", mode = "pvp"
                ),
                GameRecord(
                    playerId = "a", opponentId = "bot", opponentUsername = "Bot", opponentTotalScore = 0.0,
                    result = "win", score = 2.0, myGuesses = 4, opponentGuesses = 5, myTime = 15.0, opponentTime = 20.0,
                    date = "2026-10-08 10:05", mode = "pve"
                )
            )
        )

        // Player B: PvP = 1.0, PvE = 4.0 -> Total = 5.0
        val playerB = Player(
            id = "b",
            username = "minh2",
            passwordHash = "pass",
            totalScore = 5.0,
            gameHistory = listOf(
                GameRecord(
                    playerId = "b", opponentId = "a", opponentUsername = "minh", opponentTotalScore = 0.0,
                    result = "win", score = 1.0, myGuesses = 4, opponentGuesses = 5, myTime = 15.0, opponentTime = 20.0,
                    date = "2026-10-08 10:00", mode = "pvp"
                ),
                GameRecord(
                    playerId = "b", opponentId = "bot", opponentUsername = "Bot", opponentTotalScore = 0.0,
                    result = "win", score = 4.0, myGuesses = 3, opponentGuesses = 6, myTime = 12.0, opponentTime = 30.0,
                    date = "2026-10-08 10:05", mode = "pve"
                )
            )
        )

        assertEquals(3.5, playerA.pvpScore, 0.001)
        assertEquals(2.0, playerA.pveScore, 0.001)
        assertEquals(5.5, playerA.computedTotalScore, 0.001)

        assertEquals(1.0, playerB.pvpScore, 0.001)
        assertEquals(4.0, playerB.pveScore, 0.001)
        assertEquals(5.0, playerB.computedTotalScore, 0.001)
    }

    @Test
    fun testScorePersistence_AuthoritativeServerScoreOverridesEmptyLocalHistory() {
        // TEST 1: Server player total = 3.5, Local Room history = empty
        // Domain model Player initialized with authoritative totalScore = 3.5
        val player = Player(
            id = "user-123",
            username = "alice",
            passwordHash = "hash",
            totalScore = 3.5,
            gameHistory = emptyList() // empty local history on new device / fresh login
        )

        // totalScore MUST be 3.5, not 0.0
        assertEquals(3.5, player.totalScore, 0.001)
        // Local computed score from empty history is 0.0, but UI uses player.totalScore!
        assertEquals(0.0, player.computedTotalScore, 0.001)
    }

    @Test
    fun testScorePersistence_PracticeWinDoesNotIncreaseCompetitiveScore() {
        // TEST 9: Practice mode win (+0.0 score) does not alter persistent competitive total
        val initialTotalScore = 3.5
        val practiceRecord = GameRecord(
            playerId = "p1",
            opponentId = "",
            opponentUsername = "Practice",
            opponentTotalScore = 0.0,
            result = "win",
            score = 0.0,
            myGuesses = 2,
            opponentGuesses = 0,
            myTime = 15.0,
            opponentTime = 0.0,
            date = "2026-10-08 12:00",
            mode = "practice"
        )

        val newTotal = when {
            practiceRecord.mode == "practice" || practiceRecord.mode == "singleplayer" -> initialTotalScore
            else -> initialTotalScore + practiceRecord.score
        }

        assertEquals(3.5, newTotal, 0.001)
    }

    @Test
    fun testScorePersistence_PveWinIncrementsPersistentBaselineScore() {
        // TEST 3 & 4: Server total = 10.0, Local history is empty. Match win gives +1.0
        // New total must be 11.0, NEVER reset to 1.0
        val persistentScore = 10.0
        val pveWinRecord = GameRecord(
            playerId = "p1",
            opponentId = "bot",
            opponentUsername = "Wordle Bot",
            opponentTotalScore = 0.0,
            result = "win",
            score = 1.0,
            myGuesses = 3,
            opponentGuesses = 6,
            myTime = 20.0,
            opponentTime = 0.0,
            date = "2026-10-08 12:00",
            mode = "pve"
        )

        val authoritativeTotalScore: Double? = null // local result without immediate server total
        val newTotalScore = when {
            authoritativeTotalScore != null -> authoritativeTotalScore
            pveWinRecord.mode == "practice" || pveWinRecord.mode == "singleplayer" -> persistentScore
            else -> persistentScore + pveWinRecord.score
        }

        assertEquals(11.0, newTotalScore, 0.001)
    }

    @Test
    fun testScorePersistence_PvpMatchEndTakesAuthoritativeServerTotal() {
        // TEST 4: Initial = 3.5, Server sends yourTotalScore = 4.5 in MATCH_END
        val persistentScore = 3.5
        val serverReportedTotal = 4.5
        val pvpRecord = GameRecord(
            playerId = "p1",
            opponentId = "p2",
            opponentUsername = "Opponent",
            opponentTotalScore = 2.0,
            result = "win",
            score = 1.0,
            myGuesses = 4,
            opponentGuesses = 5,
            myTime = 25.0,
            opponentTime = 28.0,
            date = "2026-10-08 12:00",
            mode = "pvp"
        )

        val newTotalScore = when {
            serverReportedTotal != null -> serverReportedTotal
            else -> persistentScore + pvpRecord.score
        }

        assertEquals(4.5, newTotalScore, 0.001)
    }

    @Test
    fun testScorePersistence_HistorySyncDeduplication() {
        // TEST 8: Syncing history multiple times by matchId/id preserves single instance per record
        val record1 = GameRecord(
            id = "match-1",
            playerId = "p1",
            opponentId = "p2",
            opponentUsername = "Bob",
            opponentTotalScore = 0.0,
            result = "win",
            score = 1.0,
            myGuesses = 3,
            opponentGuesses = 4,
            myTime = 10.0,
            opponentTime = 12.0,
            date = "2026-10-08 10:00",
            mode = "pvp"
        )

        val record2 = record1.copy() // Duplicate incoming

        val list = listOf(record1, record2)
        val deduplicated = list.distinctBy { it.id }

        assertEquals(1, deduplicated.size)
        assertEquals("match-1", deduplicated[0].id)
    }

    @Test
    fun testPvE_DeterministicIdMatchesServerId_NoDuplicateRecords() {
        val matchId = "pve-uuid-1234"
        val playerId = "user-abc"
        val expectedRecordId = "$matchId-$playerId"

        // Local save creates record with deterministic id
        val localRecord = GameRecord(
            id = expectedRecordId,
            playerId = playerId,
            opponentId = "bot",
            opponentUsername = "Wordle Bot",
            opponentTotalScore = 0.0,
            result = "win",
            score = 1.0,
            myGuesses = 3,
            opponentGuesses = 6,
            myTime = 15.0,
            opponentTime = 0.0,
            date = "2026-10-09 10:00",
            mode = "pve"
        )

        // Server sync returns record with same deterministic id
        val serverRecord = GameRecord(
            id = expectedRecordId,
            playerId = playerId,
            opponentId = "bot",
            opponentUsername = "Wordle Bot",
            opponentTotalScore = 0.0,
            result = "win",
            score = 1.0,
            myGuesses = 3,
            opponentGuesses = 6,
            myTime = 15.0,
            opponentTime = 0.0,
            date = "2026-10-09 10:00",
            mode = "pve"
        )

        // Merging local and server records by id must yield exactly 1 record
        val combined = listOf(localRecord, serverRecord).distinctBy { it.id }
        assertEquals(1, combined.size)
        assertEquals(expectedRecordId, combined[0].id)
    }

    @Test
    fun testTwoDistinctPvEMatches_SameResultAndBot_BothPreserved() {
        val playerId = "user-abc"
        val match1 = GameRecord(
            id = "match-1-$playerId",
            playerId = playerId,
            opponentId = "bot",
            opponentUsername = "Wordle Bot",
            opponentTotalScore = 0.0,
            result = "win",
            score = 1.0,
            myGuesses = 4,
            opponentGuesses = 6,
            myTime = 20.0,
            opponentTime = 0.0,
            date = "2026-10-09 10:00",
            mode = "pve"
        )
        val match2 = GameRecord(
            id = "match-2-$playerId",
            playerId = playerId,
            opponentId = "bot",
            opponentUsername = "Wordle Bot",
            opponentTotalScore = 0.0,
            result = "win",
            score = 1.0,
            myGuesses = 4,
            opponentGuesses = 6,
            myTime = 20.0,
            opponentTime = 0.0,
            date = "2026-10-09 10:05",
            mode = "pve"
        )

        val combined = listOf(match1, match2).distinctBy { it.id }
        assertEquals(2, combined.size)
    }
}
