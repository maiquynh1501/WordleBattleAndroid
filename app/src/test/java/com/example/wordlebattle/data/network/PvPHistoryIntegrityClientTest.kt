package com.example.wordlebattle.data.network

import com.example.wordlebattle.data.model.GameRecord
import org.junit.Assert.*
import org.junit.Test

class PvPHistoryIntegrityClientTest {

    private fun combineAndDeduplicate(
        serverRecs: List<GameRecord>,
        localRecs: List<GameRecord>
    ): List<GameRecord> {
        val serverPvp = serverRecs.filter { it.mode == "pvp" || it.mode == "multiplayer" }
        val localPvp = localRecs.filter { it.mode == "pvp" || it.mode == "multiplayer" }
        val serverMatchKeys = serverPvp.map { com.example.wordlebattle.ui.pvp.PvPLobbyViewModel.extractMatchKey(it.id) }.toSet()
        val unsyncedLocal = localPvp.filter { com.example.wordlebattle.ui.pvp.PvPLobbyViewModel.extractMatchKey(it.id) !in serverMatchKeys }
        return (serverPvp + unsyncedLocal)
            .distinctBy { com.example.wordlebattle.ui.pvp.PvPLobbyViewModel.extractMatchKey(it.id) }
            .sortedByDescending { it.date }
    }

    @Test
    fun testPvPHistory_PreservesAllDistinctMatches_WinDrawLoss() {
        val serverMatches = listOf(
            GameRecord(
                id = "match-1-playerA",
                playerId = "playerA",
                opponentId = "playerB",
                opponentUsername = "Player B",
                opponentTotalScore = 2.0,
                result = "win",
                score = 1.0,
                myGuesses = 3,
                opponentGuesses = 5,
                myTime = 20.0,
                opponentTime = 40.0,
                date = "2026-10-09 10:00",
                mode = "pvp"
            ),
            GameRecord(
                id = "match-2-playerA",
                playerId = "playerA",
                opponentId = "playerC",
                opponentUsername = "Player C",
                opponentTotalScore = 1.5,
                result = "draw",
                score = 0.5,
                myGuesses = 4,
                opponentGuesses = 4,
                myTime = 30.0,
                opponentTime = 30.0,
                date = "2026-10-09 10:15",
                mode = "pvp"
            ),
            GameRecord(
                id = "match-3-playerA",
                playerId = "playerA",
                opponentId = "playerD",
                opponentUsername = "Player D",
                opponentTotalScore = 3.0,
                result = "loss",
                score = 0.0,
                myGuesses = 6,
                opponentGuesses = 2,
                myTime = 50.0,
                opponentTime = 15.0,
                date = "2026-10-09 10:30",
                mode = "pvp"
            )
        )

        val combined = combineAndDeduplicate(serverMatches, emptyList())
        assertEquals("Must contain all 3 matches", 3, combined.size)
        assertEquals(1, combined.count { it.result == "win" })
        assertEquals(1, combined.count { it.result == "draw" })
        assertEquals(1, combined.count { it.result == "loss" })
        // Check sorted newest to oldest
        assertEquals("match-3-playerA", combined[0].id)
        assertEquals("match-2-playerA", combined[1].id)
        assertEquals("match-1-playerA", combined[2].id)
    }

    @Test
    fun testPvPHistory_DeduplicatesExactMatchesBetweenServerAndLocal_WithoutLosingUnsyncedLocal() {
        val serverMatches = listOf(
            GameRecord(
                id = "match-1-serverUUID",
                playerId = "serverUUID",
                opponentId = "playerB",
                opponentUsername = "Player B",
                opponentTotalScore = 1.0,
                result = "win",
                score = 1.0,
                myGuesses = 3,
                opponentGuesses = 4,
                myTime = 20.0,
                opponentTime = 30.0,
                date = "2026-10-09 10:00",
                mode = "pvp"
            )
        )

        val localMatches = listOf(
            // Local version of match-1 with local player entity ID
            GameRecord(
                id = "match-1-localRoomId",
                playerId = "localRoomId",
                opponentId = "playerB",
                opponentUsername = "Player B",
                opponentTotalScore = 1.0,
                result = "win",
                score = 1.0,
                myGuesses = 3,
                opponentGuesses = 4,
                myTime = 20.0,
                opponentTime = 30.0,
                date = "2026-10-09 10:00",
                mode = "pvp"
            ),
            // Unsynced local match-2
            GameRecord(
                id = "match-2-localRoomId",
                playerId = "localRoomId",
                opponentId = "playerC",
                opponentUsername = "Player C",
                opponentTotalScore = 2.0,
                result = "draw",
                score = 0.5,
                myGuesses = 4,
                opponentGuesses = 4,
                myTime = 25.0,
                opponentTime = 25.0,
                date = "2026-10-09 10:10",
                mode = "pvp"
            )
        )

        val combined = combineAndDeduplicate(serverMatches, localMatches)
        assertEquals("Duplicate match-1 is collapsed, while unsynced match-2 is preserved", 2, combined.size)
        // match-2 is newer than match-1
        assertEquals("match-2-localRoomId", combined[0].id)
        assertEquals("match-1-serverUUID", combined[1].id)
    }

    @Test
    fun testPvPHistory_ExcludesPvEAndPracticeRecords() {
        val mixedRecords = listOf(
            GameRecord(
                id = "pvp-1",
                playerId = "p1",
                opponentId = "p2",
                opponentUsername = "P2",
                opponentTotalScore = 1.0,
                result = "win",
                score = 1.0,
                myGuesses = 3,
                opponentGuesses = 4,
                myTime = 20.0,
                opponentTime = 30.0,
                date = "2026-10-09 10:00",
                mode = "pvp"
            ),
            GameRecord(
                id = "pve-1",
                playerId = "p1",
                opponentId = "bot",
                opponentUsername = "Bot",
                opponentTotalScore = 0.0,
                result = "win",
                score = 1.0,
                myGuesses = 2,
                opponentGuesses = 6,
                myTime = 15.0,
                opponentTime = 0.0,
                date = "2026-10-09 10:05",
                mode = "pve"
            ),
            GameRecord(
                id = "practice-1",
                playerId = "p1",
                opponentId = "",
                opponentUsername = "Chơi đơn",
                opponentTotalScore = 0.0,
                result = "win",
                score = 0.0,
                myGuesses = 4,
                opponentGuesses = 0,
                myTime = 40.0,
                opponentTime = 0.0,
                date = "2026-10-09 10:10",
                mode = "practice"
            )
        )

        val combined = combineAndDeduplicate(mixedRecords, emptyList())
        assertEquals("Only PvP records should be retained", 1, combined.size)
        assertEquals("pvp-1", combined[0].id)
        assertEquals("pvp", combined[0].mode)
    }

    @Test
    fun testPvPHistory_RepeatedFetchesAreIdempotent() {
        val serverMatches = listOf(
            GameRecord(
                id = "match-A-p1",
                playerId = "p1",
                opponentId = "p2",
                opponentUsername = "P2",
                opponentTotalScore = 1.0,
                result = "win",
                score = 1.0,
                myGuesses = 3,
                opponentGuesses = 4,
                myTime = 20.0,
                opponentTime = 30.0,
                date = "2026-10-09 10:00",
                mode = "pvp"
            ),
            GameRecord(
                id = "match-B-p1",
                playerId = "p1",
                opponentId = "p3",
                opponentUsername = "P3",
                opponentTotalScore = 2.0,
                result = "loss",
                score = 0.0,
                myGuesses = 5,
                opponentGuesses = 2,
                myTime = 35.0,
                opponentTime = 12.0,
                date = "2026-10-09 10:20",
                mode = "pvp"
            )
        )

        val firstFetch = combineAndDeduplicate(serverMatches, emptyList())
        val secondFetch = combineAndDeduplicate(serverMatches, firstFetch)
        val thirdFetch = combineAndDeduplicate(serverMatches, secondFetch)

        assertEquals(2, firstFetch.size)
        assertEquals(2, secondFetch.size)
        assertEquals(2, thirdFetch.size)
        assertEquals(firstFetch.map { it.id }, thirdFetch.map { it.id })
    }

    @Test
    fun testPvPHistory_RealUuidMatchIds_PreservedAndDeduplicatedWithoutLoss() {
        val serverPlayerId = "72b6e769-3ab1-4cb3-b15b-7feb9aa2abba"
        val m1 = "bc316095-d328-463e-a481-4b4a39339895"
        val m2 = "e3b400c3-19ed-4daf-be03-80937cabd9c4"
        val m3 = "4ca4ad73-acca-4d4b-bf07-3c3b2d921d27"

        val serverMatches = listOf(
            GameRecord(
                id = "$m1-$serverPlayerId",
                playerId = serverPlayerId,
                opponentId = "opp1",
                opponentUsername = "1234",
                opponentTotalScore = 3.0,
                result = "win",
                score = 1.0,
                myGuesses = 3,
                opponentGuesses = 4,
                myTime = 20.0,
                opponentTime = 30.0,
                date = "2026-10-09 14:16",
                mode = "pvp"
            ),
            GameRecord(
                id = "$m2-$serverPlayerId",
                playerId = serverPlayerId,
                opponentId = "opp1",
                opponentUsername = "1234",
                opponentTotalScore = 3.0,
                result = "win",
                score = 1.0,
                myGuesses = 4,
                opponentGuesses = 5,
                myTime = 25.0,
                opponentTime = 35.0,
                date = "2026-10-09 14:16",
                mode = "pvp"
            )
        )

        // Local has m1 (synced but under different local id formatting) and unsynced m3
        val localMatches = listOf(
            GameRecord(
                id = "$m1-minh",
                playerId = "minh",
                opponentId = "opp1",
                opponentUsername = "1234",
                opponentTotalScore = 3.0,
                result = "win",
                score = 1.0,
                myGuesses = 3,
                opponentGuesses = 4,
                myTime = 20.0,
                opponentTime = 30.0,
                date = "2026-10-09 14:16",
                mode = "pvp"
            ),
            GameRecord(
                id = "$m3-minh",
                playerId = "minh",
                opponentId = "opp1",
                opponentUsername = "1234",
                opponentTotalScore = 2.0,
                result = "loss",
                score = 0.0,
                myGuesses = 6,
                opponentGuesses = 3,
                myTime = 40.0,
                opponentTime = 20.0,
                date = "2026-10-08 21:12",
                mode = "pvp"
            )
        )

        val combined = combineAndDeduplicate(serverMatches, localMatches)
        assertEquals("Must contain 3 distinct matches (m1 collapsed, m2 kept, m3 kept)", 3, combined.size)
        val matchKeys = combined.map { com.example.wordlebattle.ui.pvp.PvPLobbyViewModel.extractMatchKey(it.id) }.toSet()
        assertTrue("Contains m1", matchKeys.contains(m1))
        assertTrue("Contains m2", matchKeys.contains(m2))
        assertTrue("Contains m3", matchKeys.contains(m3))
    }
}
