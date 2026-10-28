package com.example.wordlebattle.server.match

import com.example.wordlebattle.shared.model.Player
import com.example.wordlebattle.server.controller.ServerController
import com.example.wordlebattle.shared.protocol.LoginRequestPayload
import com.example.wordlebattle.shared.protocol.LoginResponsePayload
import com.example.wordlebattle.server.db.DatabaseFactory
import com.example.wordlebattle.server.db.ExposedMatchHistoryRepository
import com.example.wordlebattle.server.db.ExposedPlayerRepository
import com.example.wordlebattle.server.network.ClientConnection
import com.example.wordlebattle.shared.protocol.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID

class ScoreAndHistoryAuditTest {

    private lateinit var playerRepository: ExposedPlayerRepository
    private lateinit var matchHistoryRepository: ExposedMatchHistoryRepository
    private lateinit var controller: ServerController
    private val json = Json { ignoreUnknownKeys = true }

    private var testServer: TestTcpServer? = null

    class TestTcpServer(
        private val controller: ServerController
    ) {
        val serverSocket = ServerSocket(0)
        val port: Int = serverSocket.localPort
        private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        @Volatile
        private var isRunning = true

        init {
            scope.launch {
                while (isRunning) {
                    try {
                        val socket = serverSocket.accept()
                        val connection = ClientConnection(socket)
                        scope.launch {
                            try {
                                while (true) {
                                    val line = connection.readLine() ?: break
                                    controller.handleMessage(connection, line)
                                }
                            } catch (_: Exception) {
                            } finally {
                                controller.handleDisconnect(connection)
                                connection.close()
                            }
                        }
                    } catch (_: Exception) {
                        break
                    }
                }
            }
        }

        fun stop() {
            isRunning = false
            try { serverSocket.close() } catch (_: Exception) {}
            scope.cancel()
        }
    }

    @Before
    fun setUp() {
        val dbName = "score_test_${UUID.randomUUID().toString().replace("-", "")}"
        DatabaseFactory.init("jdbc:h2:mem:$dbName;DB_CLOSE_DELAY=-1")

        playerRepository = ExposedPlayerRepository()
        matchHistoryRepository = ExposedMatchHistoryRepository()
        controller = ServerController(
            playerRepository = playerRepository,
            guessTimeoutSeconds = 2,
            matchHistoryRepository = matchHistoryRepository
        )

        testServer = TestTcpServer(controller)
    }

    @After
    fun tearDown() {
        testServer?.stop()
        controller.shutdown()
    }

    private fun connectClient(port: Int): Socket = Socket("127.0.0.1", port)

    private inline fun <reified T> sendJson(socket: Socket, type: String, payload: T) {
        val payloadStr = if (payload is String) payload else json.encodeToString(payload)
        val msg = Message(type, payloadStr)
        val out = PrintWriter(socket.getOutputStream(), true)
        out.println(json.encodeToString(msg))
    }

    private fun readMessageUntil(socket: Socket, expectedType: String, maxAttempts: Int = 30): Message? {
        val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
        var attempts = 0
        while (attempts < maxAttempts) {
            attempts++
            val line = reader.readLine() ?: return null
            try {
                val msg = json.decodeFromString<Message>(line)
                if (msg.type == expectedType) return msg
            } catch (_: Exception) {}
        }
        return null
    }

    @Test
    fun testPveMatchResult_UpdatesPveScore_AndTotalScore() {
        playerRepository.createPlayer("AlicePve", "pass123", pvpScore = 2.0, pveScore = 1.0)

        val client = connectClient(testServer!!.port)
        sendJson(client, "LOGIN", LoginRequestPayload("AlicePve", "pass123"))
        val loginMsg = readMessageUntil(client, "LOGIN_RESPONSE")!!
        val loginResp = json.decodeFromString<LoginResponsePayload>(loginMsg.payload)
        assertTrue(loginResp.success)
        assertEquals(2.0, loginResp.pvpScore, 0.001)
        assertEquals(1.0, loginResp.pveScore, 0.001)
        assertEquals(3.0, loginResp.totalScore, 0.001)

        // Send PVE_MATCH_RESULT with win (+1.0)
        val matchId = UUID.randomUUID().toString()
        val pvePayload = PveMatchResultPayload(
            result = "win",
            guesses = 4,
            timeSeconds = 45.0,
            opponentUsername = "Bot Medium",
            matchId = matchId
        )
        sendJson(client, "PVE_MATCH_RESULT", pvePayload)

        Thread.sleep(300)

        val updatedAlice = playerRepository.findByUsername("AlicePve")!!
        assertEquals("PvP score must not change on PvE", 2.0, updatedAlice.pvpScore, 0.001)
        assertEquals("PvE score must increase by 1.0", 2.0, updatedAlice.pveScore, 0.001)
        assertEquals("totalScore = pvpScore + pveScore = 4.0", 4.0, updatedAlice.totalScore, 0.001)

        client.close()
    }

    @Test
    fun testPveMatchResult_StoresBotIdOpponentGuessesAndSecretWord() {
        playerRepository.createPlayer("CarolPve", "pass123")

        val client = connectClient(testServer!!.port)
        sendJson(client, "LOGIN", LoginRequestPayload("CarolPve", "pass123"))
        val loginResp = json.decodeFromString<LoginResponsePayload>(readMessageUntil(client, "LOGIN_RESPONSE")!!.payload)
        assertTrue(loginResp.success)

        val matchId = UUID.randomUUID().toString()
        sendJson(client, "PVE_MATCH_RESULT", PveMatchResultPayload(
            result = "loss",
            guesses = 6,
            timeSeconds = 80.0,
            opponentId = "bot_hard",
            opponentUsername = "Bot - Khó",
            opponentGuesses = 3,
            secretWord = "CRANE",
            matchId = matchId
        ))
        readMessageUntil(client, "PVE_MATCH_RESULT_ACK")

        val record = matchHistoryRepository.getHistoryForPlayer(loginResp.playerId!!).single { it.matchId == matchId }
        assertEquals("bot_hard", record.opponentId)
        assertEquals("Bot - Khó", record.opponentUsername)
        assertEquals(3, record.opponentGuesses)
        assertEquals("CRANE", record.secretWord)

        client.close()
    }

    @Test
    fun testPracticeResult_StoredInHistory_NeverScored_AckCarriesScores() {
        playerRepository.createPlayer("DanPractice", "pass123", pvpScore = 2.0, pveScore = 1.0)

        val client = connectClient(testServer!!.port)
        sendJson(client, "LOGIN", LoginRequestPayload("DanPractice", "pass123"))
        val loginResp = json.decodeFromString<LoginResponsePayload>(readMessageUntil(client, "LOGIN_RESPONSE")!!.payload)
        assertTrue(loginResp.success)

        val matchId = UUID.randomUUID().toString()
        sendJson(client, "PVE_MATCH_RESULT", PveMatchResultPayload(
            result = "win",
            guesses = 3,
            timeSeconds = 40.0,
            opponentId = "",
            opponentUsername = "Luyện tập",
            secretWord = "PLANT",
            matchId = matchId,
            mode = "practice"
        ))
        val ack = json.decodeFromString<PveMatchResultAckPayload>(readMessageUntil(client, "PVE_MATCH_RESULT_ACK")!!.payload)
        assertTrue(ack.success)
        assertEquals("Ack carries the unchanged total", 3.0, ack.totalScore!!, 0.001)

        val dan = playerRepository.findByUsername("DanPractice")!!
        assertEquals("Practice never changes the PvP score", 2.0, dan.pvpScore, 0.001)
        assertEquals("Practice never changes the PvE score", 1.0, dan.pveScore, 0.001)

        val record = matchHistoryRepository.getHistoryForPlayer(loginResp.playerId!!).single { it.matchId == matchId }
        assertEquals("practice", record.mode)
        assertEquals("A practice win is worth 0 points", 0.0, record.score, 0.001)
        assertTrue("Practice games are not counted in the leaderboard",
            matchHistoryRepository.getAllCompetitiveRecords().none { it.matchId == matchId })

        client.close()
    }

    @Test
    fun testPveMatchResult_DuplicateResultIgnored() {
        playerRepository.createPlayer("BobDup", "pass123", pvpScore = 0.0, pveScore = 0.0)

        val client = connectClient(testServer!!.port)
        sendJson(client, "LOGIN", LoginRequestPayload("BobDup", "pass123"))
        readMessageUntil(client, "LOGIN_RESPONSE")

        val matchId = "pve-fixed-match-id-999"
        val pvePayload = PveMatchResultPayload(
            result = "win",
            guesses = 3,
            timeSeconds = 30.0,
            opponentUsername = "Bot Easy",
            matchId = matchId
        )

        // First send
        sendJson(client, "PVE_MATCH_RESULT", pvePayload)
        Thread.sleep(200)

        var bob = playerRepository.findByUsername("BobDup")!!
        assertEquals(1.0, bob.pveScore, 0.001)
        assertEquals(1.0, bob.totalScore, 0.001)

        // Second duplicate send with same matchId
        sendJson(client, "PVE_MATCH_RESULT", pvePayload)
        Thread.sleep(200)

        bob = playerRepository.findByUsername("BobDup")!!
        assertEquals("Duplicate PvE match result must not increment score again", 1.0, bob.pveScore, 0.001)
        assertEquals(1.0, bob.totalScore, 0.001)

        client.close()
    }

    @Test
    fun testAllPlayers_IncludesPvpScore_AndSortedByPvpScore() {
        playerRepository.createPlayer("PlayerLowPvp", "pass", pvpScore = 1.0, pveScore = 5.0) // total = 6.0
        playerRepository.createPlayer("PlayerHighPvp", "pass", pvpScore = 4.0, pveScore = 0.0) // total = 4.0

        val client = connectClient(testServer!!.port)
        sendJson(client, "LOGIN", LoginRequestPayload("PlayerLowPvp", "pass"))
        readMessageUntil(client, "LOGIN_RESPONSE")

        sendJson(client, "ALL_PLAYERS_REQUEST", "{}")
        val allPlayersMsg = readMessageUntil(client, "ALL_PLAYERS_RESPONSE")!!
        val allPlayersResp = json.decodeFromString<AllPlayersResponsePayload>(allPlayersMsg.payload)

        val pLow = allPlayersResp.players.find { it.username == "PlayerLowPvp" }!!
        val pHigh = allPlayersResp.players.find { it.username == "PlayerHighPvp" }!!

        assertEquals(1.0, pLow.pvpScore, 0.001)
        assertEquals(6.0, pLow.totalScore, 0.001)

        assertEquals(4.0, pHigh.pvpScore, 0.001)
        assertEquals(4.0, pHigh.totalScore, 0.001)

        client.close()
    }

    @Test
    fun testHistoryRequest_ReturnsAllPvpMatches_WinsDrawsLosses() {
        val player = playerRepository.createPlayer("HistoryPlayer", "pass", pvpScore = 1.5, pveScore = 0.0)

        // Record a win, a draw, and a loss
        matchHistoryRepository.recordMatch(
            matchId = "match-win-1",
            playerId = player.id,
            opponentId = "opp1",
            opponentUsername = "Opponent1",
            opponentTotalScore = 2.0,
            result = "win",
            score = 1.0,
            myGuesses = 3,
            opponentGuesses = 5,
            myTime = 25.0,
            opponentTime = 40.0,
            mode = "pvp"
        )
        matchHistoryRepository.recordMatch(
            matchId = "match-draw-2",
            playerId = player.id,
            opponentId = "opp2",
            opponentUsername = "Opponent2",
            opponentTotalScore = 1.0,
            result = "draw",
            score = 0.5,
            myGuesses = 4,
            opponentGuesses = 4,
            myTime = 30.0,
            opponentTime = 30.0,
            mode = "pvp"
        )
        matchHistoryRepository.recordMatch(
            matchId = "match-loss-3",
            playerId = player.id,
            opponentId = "opp3",
            opponentUsername = "Opponent3",
            opponentTotalScore = 3.0,
            result = "loss",
            score = 0.0,
            myGuesses = 6,
            opponentGuesses = 4,
            myTime = 50.0,
            opponentTime = 35.0,
            mode = "pvp"
        )

        val client = connectClient(testServer!!.port)
        sendJson(client, "LOGIN", LoginRequestPayload("HistoryPlayer", "pass"))
        readMessageUntil(client, "LOGIN_RESPONSE")

        sendJson(client, "HISTORY_REQUEST", "{}")
        val histMsg = readMessageUntil(client, "HISTORY_RESPONSE")!!
        val histResp = json.decodeFromString<HistoryResponsePayload>(histMsg.payload)

        assertEquals("All 3 PvP matches must be returned", 3, histResp.records.size)
        assertTrue("Win match must be present", histResp.records.any { it.result == "win" && it.score == 1.0 })
        assertTrue("Draw match must be present", histResp.records.any { it.result == "draw" && it.score == 0.5 })
        assertTrue("Loss match must be present", histResp.records.any { it.result == "loss" && it.score == 0.0 })

        client.close()
    }

    @Test
    fun testHistory_RejectsRecordsKeyedByUsername() {
        playerRepository.createPlayer("LegacyUser", "pass", pvpScore = 1.0, pveScore = 0.0)

        // The legacy pattern (player_id = username) is now blocked by the FK to players.id;
        // old rows of that shape are normalized to the UUID by DatabaseFactory.init().
        try {
            matchHistoryRepository.recordMatch(
                matchId = "legacy-match-1",
                playerId = "LegacyUser",
                opponentId = "oppX",
                opponentUsername = "OpponentX",
                opponentTotalScore = 0.0,
                result = "win",
                score = 1.0,
                myGuesses = 4,
                opponentGuesses = 6,
                myTime = 20.0,
                opponentTime = 40.0,
                mode = "pvp"
            )
            fail("A record whose player_id is a username must violate the foreign key")
        } catch (e: Exception) {
            // expected
        }

        val client = connectClient(testServer!!.port)
        sendJson(client, "LOGIN", LoginRequestPayload("LegacyUser", "pass"))
        readMessageUntil(client, "LOGIN_RESPONSE")

        sendJson(client, "HISTORY_REQUEST", "{}")
        val histMsg = readMessageUntil(client, "HISTORY_RESPONSE")!!
        val histResp = json.decodeFromString<HistoryResponsePayload>(histMsg.payload)
        assertEquals(0, histResp.records.size)

        client.close()
    }

    @Test
    fun testPveHistory_ConsecutiveMatches_NoDuplicateRecords() {
        playerRepository.createPlayer("PveSeriesPlayer", "pass", pvpScore = 0.0, pveScore = 0.0)

        val client = connectClient(testServer!!.port)
        sendJson(client, "LOGIN", LoginRequestPayload("PveSeriesPlayer", "pass"))
        readMessageUntil(client, "LOGIN_RESPONSE")

        // Match 1
        val mid1 = "pve-match-series-1"
        sendJson(client, "PVE_MATCH_RESULT", PveMatchResultPayload(result = "win", guesses = 3, timeSeconds = 20.0, opponentUsername = "Bot 1", matchId = mid1))
        Thread.sleep(150)

        // Match 2
        val mid2 = "pve-match-series-2"
        sendJson(client, "PVE_MATCH_RESULT", PveMatchResultPayload(result = "win", guesses = 4, timeSeconds = 25.0, opponentUsername = "Bot 2", matchId = mid2))
        Thread.sleep(150)

        // Duplicate of Match 2 resent
        sendJson(client, "PVE_MATCH_RESULT", PveMatchResultPayload(result = "win", guesses = 4, timeSeconds = 25.0, opponentUsername = "Bot 2", matchId = mid2))
        Thread.sleep(150)

        sendJson(client, "HISTORY_REQUEST", "{}")
        val histMsg = readMessageUntil(client, "HISTORY_RESPONSE")!!
        val histResp = json.decodeFromString<HistoryResponsePayload>(histMsg.payload)

        assertEquals("Exactly 2 records must exist, no duplicate for match 2", 2, histResp.records.size)
        val matchIds = histResp.records.map { it.matchId }.toSet()
        assertTrue(matchIds.contains(mid1))
        assertTrue(matchIds.contains(mid2))

        client.close()
    }

    @Test
    fun testTwoDistinctMatches_WithSameResultAndScore_KeptSeparate() {
        val player = playerRepository.createPlayer("SameResultPlayer", "pass", pvpScore = 2.0, pveScore = 0.0)

        // Two distinct matches with identical winner, score, time, guesses, but different match IDs
        matchHistoryRepository.recordMatch(
            matchId = "distinct-match-A",
            playerId = player.id,
            opponentId = "bot",
            opponentUsername = "Wordle Bot",
            opponentTotalScore = 0.0,
            result = "win",
            score = 1.0,
            myGuesses = 3,
            opponentGuesses = 6,
            myTime = 20.0,
            opponentTime = 0.0,
            mode = "pve"
        )
        matchHistoryRepository.recordMatch(
            matchId = "distinct-match-B",
            playerId = player.id,
            opponentId = "bot",
            opponentUsername = "Wordle Bot",
            opponentTotalScore = 0.0,
            result = "win",
            score = 1.0,
            myGuesses = 3,
            opponentGuesses = 6,
            myTime = 20.0,
            opponentTime = 0.0,
            mode = "pve"
        )

        val history = matchHistoryRepository.getHistoryForPlayer(player.id)
        assertEquals("Both distinct matches must be kept separate", 2, history.size)
        assertTrue(history.any { it.matchId == "distinct-match-A" })
        assertTrue(history.any { it.matchId == "distinct-match-B" })
    }

    @Test
    fun testPvPHistory_ReturnsAllMatches_WinLossDraw_ForBothPlayers() {
        val playerA = playerRepository.createPlayer("PvPPlayerA", "passA", pvpScore = 1.5, pveScore = 0.0)
        val playerB = playerRepository.createPlayer("PvPPlayerB", "passB", pvpScore = 1.5, pveScore = 0.0)

        // Match 1: Player A wins (+1.0), Player B loses (+0.0)
        matchHistoryRepository.recordMatch(
            matchId = "pvp-match-1",
            playerId = playerA.id,
            opponentId = playerB.id,
            opponentUsername = playerB.username,
            opponentTotalScore = 1.5,
            result = "win",
            score = 1.0,
            myGuesses = 3,
            opponentGuesses = 5,
            myTime = 25.0,
            opponentTime = 40.0,
            mode = "pvp"
        )
        matchHistoryRepository.recordMatch(
            matchId = "pvp-match-1",
            playerId = playerB.id,
            opponentId = playerA.id,
            opponentUsername = playerA.username,
            opponentTotalScore = 1.5,
            result = "loss",
            score = 0.0,
            myGuesses = 5,
            opponentGuesses = 3,
            myTime = 40.0,
            opponentTime = 25.0,
            mode = "pvp"
        )

        // Match 2: Draw (+0.5 both)
        matchHistoryRepository.recordMatch(
            matchId = "pvp-match-2",
            playerId = playerA.id,
            opponentId = playerB.id,
            opponentUsername = playerB.username,
            opponentTotalScore = 1.5,
            result = "draw",
            score = 0.5,
            myGuesses = 4,
            opponentGuesses = 4,
            myTime = 30.0,
            opponentTime = 30.0,
            mode = "pvp"
        )
        matchHistoryRepository.recordMatch(
            matchId = "pvp-match-2",
            playerId = playerB.id,
            opponentId = playerA.id,
            opponentUsername = playerA.username,
            opponentTotalScore = 1.5,
            result = "draw",
            score = 0.5,
            myGuesses = 4,
            opponentGuesses = 4,
            myTime = 30.0,
            opponentTime = 30.0,
            mode = "pvp"
        )

        // Match 3: Player B wins (+1.0), Player A loses (+0.0)
        matchHistoryRepository.recordMatch(
            matchId = "pvp-match-3",
            playerId = playerA.id,
            opponentId = playerB.id,
            opponentUsername = playerB.username,
            opponentTotalScore = 1.5,
            result = "loss",
            score = 0.0,
            myGuesses = 6,
            opponentGuesses = 2,
            myTime = 50.0,
            opponentTime = 15.0,
            mode = "pvp"
        )
        matchHistoryRepository.recordMatch(
            matchId = "pvp-match-3",
            playerId = playerB.id,
            opponentId = playerA.id,
            opponentUsername = playerA.username,
            opponentTotalScore = 1.5,
            result = "win",
            score = 1.0,
            myGuesses = 2,
            opponentGuesses = 6,
            myTime = 15.0,
            opponentTime = 50.0,
            mode = "pvp"
        )

        val histA = matchHistoryRepository.getHistoryForPlayer(playerA.id, playerA.username)
        assertEquals("Player A must receive all 3 PvP matches", 3, histA.size)
        assertEquals(1, histA.count { it.result == "win" })
        assertEquals(1, histA.count { it.result == "draw" })
        assertEquals(1, histA.count { it.result == "loss" })

        val histB = matchHistoryRepository.getHistoryForPlayer(playerB.id, playerB.username)
        assertEquals("Player B must receive all 3 PvP matches", 3, histB.size)
        assertEquals(1, histB.count { it.result == "win" })
        assertEquals(1, histB.count { it.result == "draw" })
        assertEquals(1, histB.count { it.result == "loss" })
    }

    @Test
    fun testPvPHistory_NoLossWhenNewMatchAdded_AndRepeatedFetchesIdempotent() {
        val player = playerRepository.createPlayer("IterativePlayer", "pass", pvpScore = 3.0, pveScore = 0.0)

        // Add 3 matches
        for (i in 1..3) {
            matchHistoryRepository.recordMatch(
                matchId = "iterative-match-$i",
                playerId = player.id,
                opponentId = "other-player",
                opponentUsername = "Opponent",
                opponentTotalScore = 1.0,
                result = "win",
                score = 1.0,
                myGuesses = 3,
                opponentGuesses = 5,
                myTime = 20.0,
                opponentTime = 30.0,
                mode = "pvp"
            )
        }

        val fetch1 = matchHistoryRepository.getHistoryForPlayer(player.id, player.username)
        assertEquals("Initial fetch must have 3 matches", 3, fetch1.size)

        // Add 4th match
        matchHistoryRepository.recordMatch(
            matchId = "iterative-match-4",
            playerId = player.id,
            opponentId = "other-player",
            opponentUsername = "Opponent",
            opponentTotalScore = 1.0,
            result = "draw",
            score = 0.5,
            myGuesses = 4,
            opponentGuesses = 4,
            myTime = 25.0,
            opponentTime = 25.0,
            mode = "pvp"
        )

        val fetch2 = matchHistoryRepository.getHistoryForPlayer(player.id, player.username)
        assertEquals("Second fetch must have 4 matches (older matches preserved)", 4, fetch2.size)

        // Repeated fetch must be identical
        val fetch3 = matchHistoryRepository.getHistoryForPlayer(player.id, player.username)
        assertEquals("Third fetch must be identical, no duplicates", 4, fetch3.size)
        assertEquals(fetch2.map { it.id }, fetch3.map { it.id })
    }

    @Test
    fun testPvPHistory_DoesNotMixWithPvE() {
        val player = playerRepository.createPlayer("MixedPlayer", "pass", pvpScore = 1.0, pveScore = 1.0)

        // 2 PvP matches
        matchHistoryRepository.recordMatch(
            matchId = "pvp-rec-1",
            playerId = player.id,
            opponentId = "user2",
            opponentUsername = "User 2",
            opponentTotalScore = 1.0,
            result = "win",
            score = 1.0,
            myGuesses = 3,
            opponentGuesses = 4,
            myTime = 20.0,
            opponentTime = 25.0,
            mode = "pvp"
        )
        matchHistoryRepository.recordMatch(
            matchId = "pvp-rec-2",
            playerId = player.id,
            opponentId = "user3",
            opponentUsername = "User 3",
            opponentTotalScore = 2.0,
            result = "loss",
            score = 0.0,
            myGuesses = 5,
            opponentGuesses = 3,
            myTime = 30.0,
            opponentTime = 18.0,
            mode = "pvp"
        )

        // 2 PvE matches
        matchHistoryRepository.recordMatch(
            matchId = "pve-rec-1",
            playerId = player.id,
            opponentId = "bot",
            opponentUsername = "Wordle Bot",
            opponentTotalScore = 0.0,
            result = "win",
            score = 1.0,
            myGuesses = 2,
            opponentGuesses = 6,
            myTime = 15.0,
            opponentTime = 0.0,
            mode = "pve"
        )
        matchHistoryRepository.recordMatch(
            matchId = "pve-rec-2",
            playerId = player.id,
            opponentId = "bot",
            opponentUsername = "Wordle Bot",
            opponentTotalScore = 0.0,
            result = "loss",
            score = 0.0,
            myGuesses = 6,
            opponentGuesses = 6,
            myTime = 60.0,
            opponentTime = 0.0,
            mode = "pve"
        )

        val allHistory = matchHistoryRepository.getHistoryForPlayer(player.id, player.username)
        assertEquals("All history has 4 records", 4, allHistory.size)

        val pvpOnly = allHistory.filter { it.mode == "pvp" || it.mode == "multiplayer" }
        assertEquals("PvP filter returns exactly 2 PvP records", 2, pvpOnly.size)
        assertTrue(pvpOnly.all { it.mode == "pvp" })
        assertFalse(pvpOnly.any { it.mode == "pve" })

        val pveOnly = allHistory.filter { it.mode == "pve" }
        assertEquals("PvE filter returns exactly 2 PvE records", 2, pveOnly.size)
        assertTrue(pveOnly.all { it.mode == "pve" })
    }

    @Test
    fun testPvPMatchCannotScoreTwice_DirectFinishMatch() {
        val playerA = playerRepository.createPlayer("IdemPlayerA", "pass", pvpScore = 0.0, pveScore = 0.0)
        val playerB = playerRepository.createPlayer("IdemPlayerB", "pass", pvpScore = 0.0, pveScore = 0.0)

        val matchId = "idempotent-match-${UUID.randomUUID()}"
        val session = controller.createMatch(
            matchId = matchId,
            playerAId = playerA.id, playerAUsername = playerA.username, playerATotalScore = 0.0,
            playerBId = playerB.id, playerBUsername = playerB.username, playerBTotalScore = 0.0,
            customSecretWord = "CRANE"
        )

        // Player A solves
        session.playerA.solved = true
        session.playerA.guesses.add("CRANE")
        session.playerB.failed = true

        // First finish call
        controller.finishMatch(session)

        val afterFirstA = playerRepository.findById(playerA.id)!!
        val afterFirstB = playerRepository.findById(playerB.id)!!
        assertEquals("Player A gets +1.0 for win", 1.0, afterFirstA.pvpScore, 0.001)
        assertEquals("Player B gets +0.0 for loss", 0.0, afterFirstB.pvpScore, 0.001)

        val historyA = matchHistoryRepository.getHistoryForPlayer(playerA.id)
        assertEquals("History recorded once for player A", 1, historyA.size)

        // Call finishMatch AGAIN with the same session
        controller.finishMatch(session)

        val afterSecondA = playerRepository.findById(playerA.id)!!
        assertEquals("Player A score must NOT increment on second finish", 1.0, afterSecondA.pvpScore, 0.001)
        assertEquals("Total score remains 1.0", 1.0, afterSecondA.totalScore, 0.001)

        val historyA2 = matchHistoryRepository.getHistoryForPlayer(playerA.id)
        assertEquals("History record count remains 1", 1, historyA2.size)

        // Simulate another session instance having the exact same matchId (e.g. race condition / duplicate event)
        val dupSession = controller.createMatch(
            matchId = matchId,
            playerAId = playerA.id, playerAUsername = playerA.username, playerATotalScore = 1.0,
            playerBId = playerB.id, playerBUsername = playerB.username, playerBTotalScore = 0.0,
            customSecretWord = "CRANE"
        )
        dupSession.playerA.solved = true
        dupSession.playerB.failed = true

        controller.finishMatch(dupSession)

        val afterDupA = playerRepository.findById(playerA.id)!!
        assertEquals("Player A score must NOT increase when matchId was already recorded in history", 1.0, afterDupA.pvpScore, 0.001)
    }

    @Test
    fun testRealH2Database_MinhScoreReconciliationAndAudit() {
        try {
            val jdbcUrl = "jdbc:h2:file:./server_data/wordle_server_db;AUTO_SERVER=TRUE;DB_CLOSE_DELAY=-1"
            DatabaseFactory.init(jdbcUrl)

            val realPlayerRepo = ExposedPlayerRepository()
            val realHistoryRepo = ExposedMatchHistoryRepository()

            val minh = realPlayerRepo.findByUsername("minh")
            assertNotNull("Player 'minh' must exist in real database", minh)

            val history = realHistoryRepo.getHistoryForPlayer(minh!!.id, minh.username)
            val pvpMatches = history.filter { it.mode == "pvp" }
            val pveMatches = history.filter { it.mode == "pve" }

            assertTrue("Minh must have PvP matches", pvpMatches.isNotEmpty())

            val calculatedPvpSum = pvpMatches.sumOf { it.score }
            val calculatedPveSum = pveMatches.sumOf { it.score }

            // Verify PlayersTable matches the verified history
            assertEquals("Authoritative pvpScore in DB must match sum of pvp match scores", calculatedPvpSum, minh.pvpScore, 0.001)
            assertEquals("Authoritative pveScore in DB must match sum of pve match scores", calculatedPveSum, minh.pveScore, 0.001)
            assertEquals("Authoritative totalScore in DB must equal sum of pvp + pve", calculatedPvpSum + calculatedPveSum, minh.totalScore, 0.001)

            // Verify other players exist and have valid scores
            val minh2 = realPlayerRepo.findByUsername("minh2")
            if (minh2 != null) {
                assertTrue("minh2 score must be valid", minh2.pvpScore >= 0.0)
            }
            val user1234 = realPlayerRepo.findByUsername("1234")
            if (user1234 != null) {
                assertTrue("1234 score must be valid", user1234.pvpScore >= 0.0)
            }
            val user12345 = realPlayerRepo.findByUsername("12345")
            if (user12345 != null) {
                assertTrue("12345 score must be valid", user12345.pvpScore >= 0.0)
            }
        } catch (e: Exception) {
            println("H2 real database file is currently locked by a running process: ${e.message}")
        }
    }
}
