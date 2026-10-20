package com.example.wordlebattle.server.match

import com.example.wordlebattle.server.auth.AuthService
import com.example.wordlebattle.server.auth.LoginRequestPayload
import com.example.wordlebattle.server.auth.LoginResponsePayload
import com.example.wordlebattle.server.challenge.ChallengeService
import com.example.wordlebattle.server.db.DatabaseFactory
import com.example.wordlebattle.server.db.PostgresPlayerRepository
import com.example.wordlebattle.server.db.PostgresMatchHistoryRepository
import com.example.wordlebattle.server.leaderboard.LeaderboardService
import com.example.wordlebattle.server.network.ClientConnection
import com.example.wordlebattle.server.network.ConnectionManager
import com.example.wordlebattle.server.network.MessageRouter
import com.example.wordlebattle.server.protocol.*
import org.jetbrains.exposed.sql.insert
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
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class MatchServerTest {

    private lateinit var playerRepository: PostgresPlayerRepository
    private lateinit var matchHistoryRepository: PostgresMatchHistoryRepository
    private lateinit var leaderboardService: LeaderboardService
    private lateinit var authService: AuthService
    private lateinit var connectionManager: ConnectionManager
    private lateinit var matchSessionManager: MatchSessionManager
    private lateinit var challengeService: ChallengeService
    private val json = Json { ignoreUnknownKeys = true }

    private var testServer: TestTcpServer? = null

    class TestTcpServer(
        authService: AuthService,
        connectionManager: ConnectionManager,
        challengeService: ChallengeService,
        matchSessionManager: MatchSessionManager,
        playerRepository: PostgresPlayerRepository? = null,
        matchHistoryRepository: PostgresMatchHistoryRepository? = null,
        leaderboardService: LeaderboardService? = null
    ) {
        val serverSocket = ServerSocket(0)
        val port: Int = serverSocket.localPort
        private val router = MessageRouter(
            authService, connectionManager, challengeService, matchSessionManager,
            playerRepository, matchHistoryRepository, leaderboardService
        )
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
                                    router.handleMessage(connection, line)
                                }
                            } catch (_: Exception) {
                            } finally {
                                connectionManager.handleDisconnect(connection)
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
            try {
                serverSocket.close()
            } catch (_: Exception) {}
            scope.cancel()
        }
    }

    class TestTcpClient(port: Int) {
        val socket = Socket("127.0.0.1", port)
        private val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
        private val writer = PrintWriter(socket.getOutputStream(), true)

        @Synchronized
        fun send(msg: String) {
            writer.println(msg)
        }

        fun readLineWithTimeout(timeoutMs: Long = 2000): String? {
            socket.soTimeout = timeoutMs.toInt()
            return try {
                reader.readLine()
            } catch (_: Exception) {
                null
            }
        }

        fun close() {
            try {
                socket.close()
            } catch (_: Exception) {}
        }
    }

    @Before
    fun setup() {
        DatabaseFactory.init("jdbc:h2:mem:match_db_${System.currentTimeMillis()};DB_CLOSE_DELAY=-1")
        playerRepository = PostgresPlayerRepository()
        matchHistoryRepository = PostgresMatchHistoryRepository()
        leaderboardService = LeaderboardService(playerRepository, matchHistoryRepository)
        authService = AuthService(playerRepository)
        connectionManager = ConnectionManager()
        matchSessionManager = MatchSessionManager(
            connectionManager = connectionManager,
            playerRepository = playerRepository,
            guessTimeoutSeconds = 2,
            matchHistoryRepository = matchHistoryRepository
        )
        challengeService = ChallengeService(connectionManager, matchSessionManager)
    }

    @After
    fun tearDown() {
        testServer?.stop()
        matchSessionManager.shutdown()
    }

    private fun startServer(customTimeoutSec: Int = 2): TestTcpServer {
        if (customTimeoutSec != matchSessionManager.guessTimeoutSeconds) {
            matchSessionManager = MatchSessionManager(
                connectionManager = connectionManager,
                playerRepository = playerRepository,
                guessTimeoutSeconds = customTimeoutSec,
                matchHistoryRepository = matchHistoryRepository
            )
            challengeService.matchSessionManager = matchSessionManager
        }
        val server = TestTcpServer(
            authService, connectionManager, challengeService, matchSessionManager,
            playerRepository, matchHistoryRepository, leaderboardService
        )
        testServer = server
        return server
    }

    private fun login(client: TestTcpClient, username: String, pass: String) {
        val req = LoginRequestPayload(username, pass)
        val msg = Message(type = "LOGIN", payload = json.encodeToString(req))
        client.send(json.encodeToString(msg))
        assertNotNull(client.readLineWithTimeout()) // LOGIN_RESPONSE
        assertNotNull(client.readLineWithTimeout()) // ONLINE_PLAYERS_UPDATE
    }

    private fun sendInvite(client: TestTcpClient, targetId: String) {
        val req = SendInvitePayload(targetId)
        val msg = Message(type = "SEND_INVITE", payload = json.encodeToString(req))
        client.send(json.encodeToString(msg))
    }

    private fun respondInvite(client: TestTcpClient, fromId: String, accept: Boolean) {
        val req = RespondInvitePayload(fromId, accept)
        val msg = Message(type = "RESPOND_INVITE", payload = json.encodeToString(req))
        client.send(json.encodeToString(msg))
    }

    private fun submitGuess(client: TestTcpClient, matchId: String, guess: String) {
        val req = SubmitGuessPayload(matchId, guess)
        val msg = Message(type = "SUBMIT_GUESS", payload = json.encodeToString(req))
        client.send(json.encodeToString(msg))
    }

    private fun readMessageUntil(client: TestTcpClient, type: String, maxAttempts: Int = 15, timeoutMs: Long = 2000): Message? {
        for (i in 0 until maxAttempts) {
            val line = client.readLineWithTimeout(timeoutMs) ?: break
            try {
                val msg = json.decodeFromString<Message>(line)
                if (msg.type == type) return msg
            } catch (_: Exception) {}
        }
        return null
    }

    private fun buildMessage(type: String, payload: String = "{}"): String {
        return json.encodeToString(Message(type = type, payload = payload))
    }

    private fun sendMessage(client: TestTcpClient, type: String, payload: String = "{}") {
        client.send(buildMessage(type, payload))
    }

    // ==========================================
    // TESTS
    // ==========================================

    @Test
    fun test1_MatchReadyCreatesMatchSession() {
        // 1. MATCH_READY creates/initializes MatchSession
        val alice = playerRepository.createPlayer("alice", "pass123")
        val bob = playerRepository.createPlayer("bob", "pass456")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice", "pass123")
        login(clientB, "bob", "pass456")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout()

        respondInvite(clientB, alice.id, accept = true)

        assertNotNull("Alice must receive GAME_START", readMessageUntil(clientA, "GAME_START"))

        assertEquals("Match session must be created when invite is accepted", 1, matchSessionManager.getActiveMatchesCount())
        val sessionA = matchSessionManager.getMatchForPlayer(alice.id)
        assertNotNull(sessionA)
        assertEquals(MatchStatus.ACTIVE, sessionA?.status)

        clientA.close()
        clientB.close()
    }

    @Test
    fun test2_BothPlayersReceiveGameStart() {
        // 2. both players receive GAME_START
        val alice = playerRepository.createPlayer("alice", "pass123")
        val bob = playerRepository.createPlayer("bob", "pass456")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice", "pass123")
        login(clientB, "bob", "pass456")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout()

        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")
        assertNotNull("Alice must receive GAME_START", gameStartA)

        val gameStartB = readMessageUntil(clientB, "GAME_START")
        assertNotNull("Bob must receive GAME_START", gameStartB)

        clientA.close()
        clientB.close()
    }

    @Test
    fun test3_SameMatchIdForBoth() {
        // 3. same matchId for both
        val alice = playerRepository.createPlayer("alice", "pass123")
        val bob = playerRepository.createPlayer("bob", "pass456")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice", "pass123")
        login(clientB, "bob", "pass456")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout()

        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val payloadA = json.decodeFromString<GameStartPayload>(gameStartA.payload)

        val gameStartB = readMessageUntil(clientB, "GAME_START")!!
        val payloadB = json.decodeFromString<GameStartPayload>(gameStartB.payload)

        assertEquals("Both players must have identical matchId", payloadA.matchId, payloadB.matchId)
        assertEquals("Opponent of Alice must be Bob", bob.id, payloadA.opponent.id)
        assertEquals("Opponent of Bob must be Alice", alice.id, payloadB.opponent.id)

        clientA.close()
        clientB.close()
    }

    @Test
    fun test4_SecretWordNeverExposedInGameStart() {
        // 4. secretWord is never exposed in GAME_START
        val alice = playerRepository.createPlayer("alice", "pass123")
        val bob = playerRepository.createPlayer("bob", "pass456")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice", "pass123")
        login(clientB, "bob", "pass456")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout()

        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val payloadAStr = gameStartA.payload

        assertFalse("GAME_START must not contain secretWord", payloadAStr.contains("secretWord", ignoreCase = true))
        assertFalse("GAME_START must not contain answer", payloadAStr.contains("answer", ignoreCase = true))

        clientA.close()
        clientB.close()
    }

    @Test
    fun test5_ValidGuessAccepted() {
        // 5. valid guess accepted
        val alice = playerRepository.createPlayer("alice", "pass123")
        val bob = playerRepository.createPlayer("bob", "pass456")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice", "pass123")
        login(clientB, "bob", "pass456")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout()
        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId
        readMessageUntil(clientB, "GAME_START")

        submitGuess(clientA, matchId, "CRANE")

        val resultMsg = readMessageUntil(clientA, "GUESS_RESULT")
        assertNotNull("Must receive GUESS_RESULT", resultMsg)
        val payload = json.decodeFromString<GuessResultPayload>(resultMsg!!.payload)

        assertEquals("CRANE", payload.guess)
        assertEquals(5, payload.result.size)
        assertEquals(1, payload.guessNumber)
        assertEquals(5, payload.remainingGuesses)

        // Bob receives OPPONENT_PROGRESS
        val progressMsg = readMessageUntil(clientB, "OPPONENT_PROGRESS")
        assertNotNull("Bob should receive OPPONENT_PROGRESS", progressMsg)
        val progressPayload = json.decodeFromString<OpponentProgressPayload>(progressMsg!!.payload)
        assertEquals(1, progressPayload.opponentGuessCount)
        assertEquals(payload.isCorrect, progressPayload.opponentFinished)
        assertEquals("Security: Plaintext guess must NOT be leaked to opponent", "", progressPayload.guess)
        assertEquals("Tile evaluations must be preserved for opponent board", 5, progressPayload.result.size)

        clientA.close()
        clientB.close()
    }

    @Test
    fun test6_InvalidWordRejected() {
        // 6. invalid word rejected
        val alice = playerRepository.createPlayer("alice", "pass123")
        val bob = playerRepository.createPlayer("bob", "pass456")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice", "pass123")
        login(clientB, "bob", "pass456")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout()
        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId

        submitGuess(clientA, matchId, "ZZZZZ")

        val errMsg = readMessageUntil(clientA, "GUESS_ERROR")
        assertNotNull("Must receive GUESS_ERROR", errMsg)
        val errPayload = json.decodeFromString<GuessErrorPayload>(errMsg!!.payload)
        assertEquals("invalid_word", errPayload.reason)

        val session = matchSessionManager.getMatchForPlayer(alice.id)
        assertEquals("Invalid guess must not consume row", 0, session?.playerA?.guessCount)

        clientA.close()
        clientB.close()
    }

    @Test
    fun test7_WrongLengthGuessRejected() {
        // 7. wrong-length guess rejected
        val alice = playerRepository.createPlayer("alice", "pass123")
        val bob = playerRepository.createPlayer("bob", "pass456")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice", "pass123")
        login(clientB, "bob", "pass456")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout()
        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId

        submitGuess(clientA, matchId, "FOUR")

        val errMsg = readMessageUntil(clientA, "GUESS_ERROR")
        assertNotNull("Must receive GUESS_ERROR", errMsg)
        val errPayload = json.decodeFromString<GuessErrorPayload>(errMsg!!.payload)
        assertEquals("invalid_length", errPayload.reason)

        val session = matchSessionManager.getMatchForPlayer(alice.id)
        assertEquals("Wrong length guess must not consume row", 0, session?.playerA?.guessCount)

        clientA.close()
        clientB.close()
    }

    @Test
    fun test8_GuessAfter6AttemptsRejected() {
        // 8. guess after 6 attempts rejected
        val alice = playerRepository.createPlayer("alice", "pass123")
        val bob = playerRepository.createPlayer("bob", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice", "pass123")
        login(clientB, "bob", "pass456")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout()
        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId

        // Alice makes 6 wrong guesses (assuming secret isn't one of them, or using dummy words)
        val dummyGuesses = listOf("CRANE", "MODEL", "PILOT", "TIGER", "PLANT", "LIGHT")
        for (guess in dummyGuesses) {
            submitGuess(clientA, matchId, guess)
            readMessageUntil(clientA, "GUESS_RESULT")
        }

        val session = matchSessionManager.getMatchForPlayer(alice.id)
        assertTrue(session?.playerA?.isFinished == true)

        // 7th guess attempted
        submitGuess(clientA, matchId, "HOUSE")
        val errMsg = readMessageUntil(clientA, "GUESS_ERROR")
        assertNotNull("Must reject 7th guess", errMsg)
        val errPayload = json.decodeFromString<GuessErrorPayload>(errMsg!!.payload)
        assertEquals("already_finished", errPayload.reason)

        clientA.close()
        clientB.close()
    }

    @Test
    fun test9_CorrectGuessDetected() {
        // 9. correct guess detected
        val alice = playerRepository.createPlayer("alice", "pass123")
        val bob = playerRepository.createPlayer("bob", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice", "pass123")
        login(clientB, "bob", "pass456")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout()
        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId

        val session = matchSessionManager.getMatchForPlayer(alice.id)!!
        val secretWord = session.secretWord

        submitGuess(clientA, matchId, secretWord)

        val resultMsg = readMessageUntil(clientA, "GUESS_RESULT")!!
        val resultPayload = json.decodeFromString<GuessResultPayload>(resultMsg.payload)

        assertTrue("isCorrect must be true", resultPayload.isCorrect)
        assertEquals(listOf("CORRECT", "CORRECT", "CORRECT", "CORRECT", "CORRECT"), resultPayload.result)
        assertTrue("Player A state must be solved", session.playerA.solved)

        clientA.close()
        clientB.close()
    }

    @Test
    fun test10_DuplicateLetterWordleEvaluation() {
        // 10. duplicate-letter Wordle evaluation
        // Test standard Wordle duplicate rules:
        // Secret: SPEED
        // Guess: ERECT -> E (pos 0): PRESENT, R: ABSENT, E (pos 2): CORRECT, C: ABSENT, T: ABSENT
        val result1 = ServerWordleDictionary.checkGuess("ERECT", "SPEED")
        assertEquals(listOf("PRESENT", "ABSENT", "CORRECT", "ABSENT", "ABSENT"), result1)

        // Secret: SPEED (two E's)
        // Guess: GEESE (three E's at 1, 2, 4)
        // Pos 2 is exact (CORRECT). Pos 1 gets remaining E (PRESENT). Pos 3 is S (PRESENT). Pos 4 has no E left (ABSENT).
        val result2 = ServerWordleDictionary.checkGuess("GEESE", "SPEED")
        assertEquals(listOf("ABSENT", "PRESENT", "CORRECT", "PRESENT", "ABSENT"), result2)

        // Secret: APPLE (two P's)
        // Guess: PUPIL
        // Pos 2 is exact (CORRECT). Pos 0 matches second P (PRESENT).
        val result3 = ServerWordleDictionary.checkGuess("PUPIL", "APPLE")
        assertEquals(listOf("PRESENT", "ABSENT", "CORRECT", "ABSENT", "PRESENT"), result3)
    }

    @Test
    fun test11_PlayerSpecificGuessCount() {
        // 11. player-specific guess count
        val alice = playerRepository.createPlayer("alice", "pass123")
        val bob = playerRepository.createPlayer("bob", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice", "pass123")
        login(clientB, "bob", "pass456")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout()
        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId
        readMessageUntil(clientB, "GAME_START")

        submitGuess(clientA, matchId, "CRANE")
        readMessageUntil(clientA, "GUESS_RESULT")
        submitGuess(clientA, matchId, "MODEL")
        readMessageUntil(clientA, "GUESS_RESULT")

        submitGuess(clientB, matchId, "PILOT")
        readMessageUntil(clientB, "GUESS_RESULT")

        val session = matchSessionManager.getMatchForPlayer(alice.id)!!
        assertEquals(2, session.playerA.guessCount)
        assertEquals(1, session.playerB.guessCount)

        clientA.close()
        clientB.close()
    }

    @Test
    fun test12_PlayerATimeoutDoesNotStopPlayerB() {
        // 12. player A timeout does not stop player B
        val alice = playerRepository.createPlayer("alice", "pass123")
        val bob = playerRepository.createPlayer("bob", "pass456")
        val server = startServer(customTimeoutSec = 1) // 1 second timeout for fast test

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice", "pass123")
        login(clientB, "bob", "pass456")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout()
        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId
        readMessageUntil(clientB, "GAME_START")

        // Wait 1.5 seconds for Alice to timeout
        val timeoutMsgA = readMessageUntil(clientA, "GUESS_TIMEOUT", timeoutMs = 2500)
        assertNotNull("Alice must receive GUESS_TIMEOUT", timeoutMsgA)

        // Bob should NOT be timed out or stopped; Bob can still guess
        submitGuess(clientB, matchId, "CRANE")
        val resultMsgB = readMessageUntil(clientB, "GUESS_RESULT")
        assertNotNull("Bob can still guess after Alice times out", resultMsgB)

        clientA.close()
        clientB.close()
    }

    @Test
    fun test13_TimeoutStateHandledCorrectly() {
        // 13. timeout state handled correctly
        val alice = playerRepository.createPlayer("alice", "pass123")
        val bob = playerRepository.createPlayer("bob", "pass456")
        val server = startServer(customTimeoutSec = 1)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice", "pass123")
        login(clientB, "bob", "pass456")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout()
        respondInvite(clientB, alice.id, accept = true)

        readMessageUntil(clientA, "GAME_START")
        readMessageUntil(clientB, "GAME_START")

        val timeoutMsg = readMessageUntil(clientA, "GUESS_TIMEOUT", timeoutMs = 2500)
        assertNotNull(timeoutMsg)
        val payload = json.decodeFromString<GuessTimeoutPayload>(timeoutMsg!!.payload)

        assertEquals(1, payload.guessNumber)
        assertEquals(5, payload.remainingGuesses)

        val session = matchSessionManager.getMatchForPlayer(alice.id)!!
        assertEquals(1, session.playerA.timedOutCount)

        clientA.close()
        clientB.close()
    }

    @Test
    fun test14_LateGuessAfterTimeoutExhaustion() {
        // 14. late guess after timeout rejected/handled correctly
        val alice = playerRepository.createPlayer("alice", "pass123")
        val bob = playerRepository.createPlayer("bob", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice", "pass123")
        login(clientB, "bob", "pass456")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout()
        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId

        val session = matchSessionManager.getMatchForPlayer(alice.id)!!
        // Manually set timedOutCount to 6 to simulate 6 timeouts
        session.playerA.timedOutCount = 6
        session.playerA.failed = true

        submitGuess(clientA, matchId, "CRANE")
        val errMsg = readMessageUntil(clientA, "GUESS_ERROR")
        assertNotNull(errMsg)
        val errPayload = json.decodeFromString<GuessErrorPayload>(errMsg!!.payload)
        assertEquals("already_finished", errPayload.reason)

        clientA.close()
        clientB.close()
    }

    @Test
    fun test15_PlayerDisconnectDuringMatch() {
        // 15. player disconnect during match
        val alice = playerRepository.createPlayer("alice", "pass123")
        val bob = playerRepository.createPlayer("bob", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice", "pass123")
        login(clientB, "bob", "pass456")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout()
        respondInvite(clientB, alice.id, accept = true)

        readMessageUntil(clientA, "GAME_START")
        readMessageUntil(clientB, "GAME_START")

        // Alice disconnects
        clientA.close()

        val endMsgB = readMessageUntil(clientB, "MATCH_END", timeoutMs = 2500)
        assertNotNull("Bob must receive MATCH_END on Alice disconnect", endMsgB)
        val endPayload = json.decodeFromString<MatchEndPayload>(endMsgB!!.payload)

        assertEquals("opponent_disconnected", endPayload.reason)
        assertEquals(bob.id, endPayload.winnerId)
        assertFalse(endPayload.isDraw)

        clientB.close()
    }

    @Test
    fun test16_OpponentReceivesMatchEndNotification() {
        // 16. opponent receives match-end notification when both finish
        val alice = playerRepository.createPlayer("alice", "pass123")
        val bob = playerRepository.createPlayer("bob", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice", "pass123")
        login(clientB, "bob", "pass456")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout()
        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId
        readMessageUntil(clientB, "GAME_START")

        val session = matchSessionManager.getMatchForPlayer(alice.id)!!
        val secret = session.secretWord

        // Alice guesses the secret word -> Alice solves and match finishes immediately
        submitGuess(clientA, matchId, secret)
        assertNotNull("Alice must receive GUESS_RESULT", readMessageUntil(clientA, "GUESS_RESULT"))

        val endMsgA = readMessageUntil(clientA, "MATCH_END")
        val endMsgB = readMessageUntil(clientB, "MATCH_END")

        assertNotNull("Alice must receive MATCH_END", endMsgA)
        assertNotNull("Bob must receive MATCH_END", endMsgB)

        val payloadA = json.decodeFromString<MatchEndPayload>(endMsgA!!.payload)
        val payloadB = json.decodeFromString<MatchEndPayload>(endMsgB!!.payload)
        assertEquals(secret, payloadA.secretWord)
        assertEquals(secret, payloadB.secretWord)
        assertEquals(alice.id, payloadA.winnerId)
        assertEquals("you_win", payloadA.reason)
        assertEquals("you_lose", payloadB.reason)

        clientA.close()
        clientB.close()
    }

    @Test
    fun test17_FinishedMatchRejectsFurtherGuesses() {
        // 17. finished match rejects further guesses
        val alice = playerRepository.createPlayer("alice", "pass123")
        val bob = playerRepository.createPlayer("bob", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice", "pass123")
        login(clientB, "bob", "pass456")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout()
        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId
        readMessageUntil(clientB, "GAME_START")

        val session = matchSessionManager.getMatchForPlayer(alice.id)!!
        val secret = session.secretWord

        submitGuess(clientA, matchId, secret)
        submitGuess(clientB, matchId, secret)

        readMessageUntil(clientA, "MATCH_END")

        // Try submitting another guess to finished match
        submitGuess(clientA, matchId, "CRANE")
        val errMsg = readMessageUntil(clientA, "GUESS_ERROR")
        assertNotNull(errMsg)

        clientA.close()
        clientB.close()
    }

    @Test
    fun test18_MatchCleanup() {
        // 18. match cleanup removes match from active registry
        val alice = playerRepository.createPlayer("alice", "pass123")
        val bob = playerRepository.createPlayer("bob", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice", "pass123")
        login(clientB, "bob", "pass456")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout()
        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId
        readMessageUntil(clientB, "GAME_START")

        val session = matchSessionManager.getMatchForPlayer(alice.id)!!
        val secret = session.secretWord

        submitGuess(clientA, matchId, secret)
        submitGuess(clientB, matchId, secret)

        readMessageUntil(clientA, "MATCH_END")

        assertEquals("Active matches must be 0 after cleanup", 0, matchSessionManager.getActiveMatchesCount())
        assertNull(matchSessionManager.getMatchForPlayer(alice.id))
        assertNull(matchSessionManager.getMatchForPlayer(bob.id))

        clientA.close()
        clientB.close()
    }

    @Test
    fun test19_PlayerStatusReturnsToIdleAfterFinish() {
        // 19. player status returns to idle after finish
        val alice = playerRepository.createPlayer("alice", "pass123")
        val bob = playerRepository.createPlayer("bob", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice", "pass123")
        login(clientB, "bob", "pass456")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout()
        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId
        readMessageUntil(clientB, "GAME_START")

        assertEquals("busy", connectionManager.getPlayerSession(alice.id)?.status)
        assertEquals("busy", connectionManager.getPlayerSession(bob.id)?.status)

        val session = matchSessionManager.getMatchForPlayer(alice.id)!!
        val secret = session.secretWord

        submitGuess(clientA, matchId, secret)
        assertNotNull(readMessageUntil(clientA, "GUESS_RESULT"))
        assertNotNull(readMessageUntil(clientA, "MATCH_END"))

        // With post-match result screen presence, players remain busy until leaving
        assertEquals("busy", connectionManager.getPlayerSession(alice.id)?.status)
        assertEquals("busy", connectionManager.getPlayerSession(bob.id)?.status)

        leaveMatch(clientA, matchId)
        leaveMatch(clientB, matchId)
        Thread.sleep(100)

        assertEquals("idle", connectionManager.getPlayerSession(alice.id)?.status)
        assertEquals("idle", connectionManager.getPlayerSession(bob.id)?.status)

        clientA.close()
        clientB.close()
    }

    @Test
    fun test20_ConcurrentGuessRaceDoesNotCreateInvalidState() {
        // 20. concurrent accept/guess/timeout race does not create invalid state
        val alice = playerRepository.createPlayer("alice", "pass123")
        val bob = playerRepository.createPlayer("bob", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice", "pass123")
        login(clientB, "bob", "pass456")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout()
        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId
        readMessageUntil(clientB, "GAME_START")

        val sessionBefore = matchSessionManager.getMatchForPlayer(alice.id)!!
        val guess1 = if (sessionBefore.secretWord.equals("CRANE", ignoreCase = true)) "SLATE" else "CRANE"
        val guess2 = if (sessionBefore.secretWord.equals("MODEL", ignoreCase = true)) "AUDIO" else "MODEL"

        val latch = CountDownLatch(2)
        val thread1 = Thread {
            submitGuess(clientA, matchId, guess1)
            latch.countDown()
        }
        val thread2 = Thread {
            submitGuess(clientA, matchId, guess2)
            latch.countDown()
        }

        thread1.start()
        thread2.start()
        assertTrue(latch.await(2, TimeUnit.SECONDS))

        assertNotNull("Alice must receive first GUESS_RESULT", readMessageUntil(clientA, "GUESS_RESULT"))
        assertNotNull("Alice must receive second GUESS_RESULT", readMessageUntil(clientA, "GUESS_RESULT"))

        val session = matchSessionManager.getMatchForPlayer(alice.id)
        // Both guesses must be cleanly serialized and recorded (or rejected if invalid)
        assertNotNull(session)
        assertEquals(2, session?.playerA?.guessCount)

        clientA.close()
        clientB.close()
    }

    // =========================================================================
    // PHASE 1 — P0 TESTS: EARLY CORRECT, SERVER SCORING, PERSISTENCE & RACE
    // =========================================================================

    @Test
    fun testPhase1_EarlyCorrectGuessEndsImmediatelyAndAwardsPoints() {
        val alice = playerRepository.createPlayer("alice_p1_1", "pass123")
        val bob = playerRepository.createPlayer("bob_p1_1", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_p1_1", "pass123")
        login(clientB, "bob_p1_1", "pass456")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout()
        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId
        readMessageUntil(clientB, "GAME_START")

        val session = matchSessionManager.getMatchForPlayer(alice.id)!!
        val secret = session.secretWord

        // Alice guesses correct word on attempt 1
        submitGuess(clientA, matchId, secret)

        val guessResA = readMessageUntil(clientA, "GUESS_RESULT")
        assertNotNull("Alice must get GUESS_RESULT", guessResA)
        val guessPayloadA = json.decodeFromString<GuessResultPayload>(guessResA!!.payload)
        assertTrue("Guess must be correct", guessPayloadA.isCorrect)

        // Both Alice and Bob must receive MATCH_END IMMEDIATELY without Bob submitting anything
        val endMsgA = readMessageUntil(clientA, "MATCH_END")
        val endMsgB = readMessageUntil(clientB, "MATCH_END")
        assertNotNull("Alice must receive MATCH_END immediately", endMsgA)
        assertNotNull("Bob must receive MATCH_END immediately", endMsgB)

        val payloadA = json.decodeFromString<MatchEndPayload>(endMsgA!!.payload)
        val payloadB = json.decodeFromString<MatchEndPayload>(endMsgB!!.payload)
        assertEquals(alice.id, payloadA.winnerId)
        assertEquals(alice.id, payloadB.winnerId)
        assertFalse(payloadA.isDraw)
        assertEquals("you_win", payloadA.reason)
        assertEquals("you_lose", payloadB.reason)
        assertTrue(payloadA.yourSolved)
        assertFalse(payloadA.opponentSolved)

        // Match must be cleaned up from active matches
        assertNull("Match must be removed from active matches", matchSessionManager.getMatchForPlayer(alice.id))
        assertNull("Match must be removed from active matches", matchSessionManager.getMatchForPlayer(bob.id))

        // Authoritative Server DB scores: Alice = 1.0, Bob = 0.0
        assertEquals(1.0, playerRepository.findById(alice.id)?.totalScore ?: 0.0, 0.001)
        assertEquals(0.0, playerRepository.findById(bob.id)?.totalScore ?: 0.0, 0.001)

        // PlayerSession scores: Alice = 1.0, Bob = 0.0
        assertEquals(1.0, connectionManager.getPlayerSession(alice.id)?.totalScore ?: 0.0, 0.001)
        assertEquals(0.0, connectionManager.getPlayerSession(bob.id)?.totalScore ?: 0.0, 0.001)

        clientA.close()
        clientB.close()
    }

    @Test
    fun testPhase1_BothFailEndsInDrawWithHalfPointEach() {
        val alice = playerRepository.createPlayer("alice_p1_2", "pass123")
        val bob = playerRepository.createPlayer("bob_p1_2", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_p1_2", "pass123")
        login(clientB, "bob_p1_2", "pass456")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout()
        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId
        readMessageUntil(clientB, "GAME_START")

        // Alice and Bob both submit 6 wrong guesses
        val wrongGuesses = listOf("CRANE", "MODEL", "GHOST", "PLANT", "BRICK", "STONE")
        for (g in wrongGuesses) {
            submitGuess(clientA, matchId, g)
            readMessageUntil(clientA, "GUESS_RESULT", maxAttempts = 15)
        }
        for (g in wrongGuesses) {
            submitGuess(clientB, matchId, g)
            readMessageUntil(clientB, "GUESS_RESULT", maxAttempts = 15)
        }

        val endMsgA = readMessageUntil(clientA, "MATCH_END", maxAttempts = 50)
        val endMsgB = readMessageUntil(clientB, "MATCH_END", maxAttempts = 50)
        assertNotNull("Alice must receive MATCH_END", endMsgA)
        assertNotNull("Bob must receive MATCH_END", endMsgB)

        val payloadA = json.decodeFromString<MatchEndPayload>(endMsgA!!.payload)
        val payloadB = json.decodeFromString<MatchEndPayload>(endMsgB!!.payload)
        assertTrue("Game must be draw", payloadA.isDraw)
        assertTrue("Game must be draw", payloadB.isDraw)
        assertEquals("draw", payloadA.reason)
        assertEquals("draw", payloadB.reason)

        // Draw awards +0.5 to both in DB
        assertEquals(0.5, playerRepository.findById(alice.id)?.totalScore ?: 0.0, 0.001)
        assertEquals(0.5, playerRepository.findById(bob.id)?.totalScore ?: 0.0, 0.001)

        // Draw awards +0.5 to both in Session
        assertEquals(0.5, connectionManager.getPlayerSession(alice.id)?.totalScore ?: 0.0, 0.001)
        assertEquals(0.5, connectionManager.getPlayerSession(bob.id)?.totalScore ?: 0.0, 0.001)

        clientA.close()
        clientB.close()
    }

    @Test
    fun testPhase1_DisconnectGrantsWinToOpponent() {
        val alice = playerRepository.createPlayer("alice_p1_3", "pass123")
        val bob = playerRepository.createPlayer("bob_p1_3", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_p1_3", "pass123")
        login(clientB, "bob_p1_3", "pass456")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout()
        respondInvite(clientB, alice.id, accept = true)

        readMessageUntil(clientA, "GAME_START")
        readMessageUntil(clientB, "GAME_START")

        // Alice disconnects
        clientA.close()

        val endMsgB = readMessageUntil(clientB, "MATCH_END")
        assertNotNull("Bob must receive MATCH_END on opponent disconnect", endMsgB)
        val payloadB = json.decodeFromString<MatchEndPayload>(endMsgB!!.payload)
        assertEquals(bob.id, payloadB.winnerId)
        assertEquals("opponent_disconnected", payloadB.reason)

        // Bob wins +1.0 in DB and session, Alice gets +0.0
        assertEquals(1.0, playerRepository.findById(bob.id)?.totalScore ?: 0.0, 0.001)
        assertEquals(0.0, playerRepository.findById(alice.id)?.totalScore ?: 0.0, 0.001)
        assertEquals(1.0, connectionManager.getPlayerSession(bob.id)?.totalScore ?: 0.0, 0.001)

        clientB.close()
    }

    @Test
    fun testPhase1_ScorePersistenceAndOnlinePlayersBroadcast() {
        val alice = playerRepository.createPlayer("alice_p1_4", "pass123")
        val bob = playerRepository.createPlayer("bob_p1_4", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_p1_4", "pass123")
        login(clientB, "bob_p1_4", "pass456")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout()
        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId
        readMessageUntil(clientB, "GAME_START")

        val session = matchSessionManager.getMatchForPlayer(alice.id)!!
        val secret = session.secretWord

        // Alice wins
        submitGuess(clientA, matchId, secret)
        readMessageUntil(clientA, "GUESS_RESULT")
        readMessageUntil(clientA, "MATCH_END")
        readMessageUntil(clientB, "MATCH_END")

        // ONLINE_PLAYERS_UPDATE broadcast must have Alice with 1.0 and Bob with 0.0
        val updateMsgA = readMessageUntil(clientA, "ONLINE_PLAYERS_UPDATE")
        assertNotNull("Client A must receive ONLINE_PLAYERS_UPDATE after match", updateMsgA)
        val updatePayloadA = json.decodeFromString<OnlinePlayersUpdatePayload>(updateMsgA!!.payload)

        val aliceDto = updatePayloadA.players.find { it.id == alice.id }
        val bobDto = updatePayloadA.players.find { it.id == bob.id }
        assertNotNull(aliceDto)
        assertNotNull(bobDto)
        assertEquals(1.0, aliceDto!!.totalScore, 0.001)
        assertEquals(0.0, bobDto!!.totalScore, 0.001)

        clientA.close()
        clientB.close()
    }

    @Test
    fun testPhase1_MultipleMatchesScoreAccumulation() {
        val alice = playerRepository.createPlayer("alice_p1_5", "pass123")
        val bob = playerRepository.createPlayer("bob_p1_5", "pass456")

        // Match 1: Alice wins (+1.0)
        val match1 = matchSessionManager.createMatch(
            matchId = "m1",
            playerAId = alice.id, playerAUsername = alice.username, playerATotalScore = 0.0,
            playerBId = bob.id, playerBUsername = bob.username, playerBTotalScore = 0.0,
            customSecretWord = "WORLD"
        )
        matchSessionManager.submitGuess(alice.id, json.encodeToString(SubmitGuessPayload("m1", "WORLD")))
        assertEquals(1.0, playerRepository.findById(alice.id)?.totalScore ?: 0.0, 0.001)
        assertEquals(0.0, playerRepository.findById(bob.id)?.totalScore ?: 0.0, 0.001)

        // Match 2: Bob wins (+1.0)
        val match2 = matchSessionManager.createMatch(
            matchId = "m2",
            playerAId = alice.id, playerAUsername = alice.username, playerATotalScore = 1.0,
            playerBId = bob.id, playerBUsername = bob.username, playerBTotalScore = 0.0,
            customSecretWord = "HOUSE"
        )
        matchSessionManager.submitGuess(bob.id, json.encodeToString(SubmitGuessPayload("m2", "HOUSE")))
        assertEquals(1.0, playerRepository.findById(alice.id)?.totalScore ?: 0.0, 0.001)
        assertEquals(1.0, playerRepository.findById(bob.id)?.totalScore ?: 0.0, 0.001)

        // Match 3: Draw (both +0.5)
        val match3 = matchSessionManager.createMatch(
            matchId = "m3",
            playerAId = alice.id, playerAUsername = alice.username, playerATotalScore = 1.0,
            playerBId = bob.id, playerBUsername = bob.username, playerBTotalScore = 1.0,
            customSecretWord = "TRAIN"
        )
        // 6 wrong guesses each
        val wrongGuesses = listOf("CRANE", "MODEL", "GHOST", "PLANT", "BRICK", "STONE")
        for (g in wrongGuesses) {
            matchSessionManager.submitGuess(alice.id, json.encodeToString(SubmitGuessPayload("m3", g)))
        }
        for (g in wrongGuesses) {
            matchSessionManager.submitGuess(bob.id, json.encodeToString(SubmitGuessPayload("m3", g)))
        }
        // Cumulative scores: Alice = 1.0 + 0.5 = 1.5, Bob = 1.0 + 0.5 = 1.5
        assertEquals(1.5, playerRepository.findById(alice.id)?.totalScore ?: 0.0, 0.001)
        assertEquals(1.5, playerRepository.findById(bob.id)?.totalScore ?: 0.0, 0.001)
    }

    @Test
    fun testPhase1_DoubleFinishRaceProtection() {
        val alice = playerRepository.createPlayer("alice_p1_6", "pass123")
        val bob = playerRepository.createPlayer("bob_p1_6", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_p1_6", "pass123")
        login(clientB, "bob_p1_6", "pass456")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout()
        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId
        readMessageUntil(clientB, "GAME_START")

        val session = matchSessionManager.getMatchForPlayer(alice.id)!!
        val secret = session.secretWord

        // Race: submit correct guess on thread 1 and disconnect on thread 2 concurrently
        val latch = CountDownLatch(2)
        val t1 = Thread {
            submitGuess(clientA, matchId, secret)
            latch.countDown()
        }
        val t2 = Thread {
            // Concurrently invoke disconnect on player A
            matchSessionManager.onPlayerDisconnected(alice.id)
            latch.countDown()
        }

        t1.start()
        t2.start()
        assertTrue(latch.await(2, TimeUnit.SECONDS))

        // finishMatch must have executed exactly once
        // Either Alice won (+1.0) or Bob won due to disconnect (+1.0), but NEVER +2.0 or corrupt state
        val aliceScore = playerRepository.findById(alice.id)?.totalScore ?: 0.0
        val bobScore = playerRepository.findById(bob.id)?.totalScore ?: 0.0
        val totalAwarded = aliceScore + bobScore
        assertEquals(1.0, totalAwarded, 0.001)

        clientA.close()
        clientB.close()
    }

    // ====================================================
    // REMATCH & LEAVE_MATCH TESTS (TEST 1 to TEST 8)
    // ====================================================

    private fun requestRematch(client: TestTcpClient, matchId: String) {
        val req = RematchRequestPayload(matchId)
        val msg = Message(type = "REMATCH_REQUEST", payload = json.encodeToString(req))
        client.send(json.encodeToString(msg))
    }

    private fun cancelRematch(client: TestTcpClient, matchId: String) {
        val req = CancelRematchPayload(matchId)
        val msg = Message(type = "CANCEL_REMATCH", payload = json.encodeToString(req))
        client.send(json.encodeToString(msg))
    }

    private fun leaveMatch(client: TestTcpClient, matchId: String) {
        val req = LeaveMatchPayload(matchId)
        val msg = Message(type = "LEAVE_MATCH", payload = json.encodeToString(req))
        client.send(json.encodeToString(msg))
    }

    private fun playMatchToCompletion(
        clientA: TestTcpClient,
        clientB: TestTcpClient,
        aliceId: String,
        bobId: String
    ): String {
        sendInvite(clientA, bobId)
        readMessageUntil(clientB, "RECEIVE_INVITE")
        respondInvite(clientB, aliceId, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId
        readMessageUntil(clientB, "GAME_START")

        val session = matchSessionManager.getMatchForPlayer(aliceId)!!
        val secret = session.secretWord

        submitGuess(clientA, matchId, secret)

        readMessageUntil(clientA, "MATCH_END")
        readMessageUntil(clientB, "MATCH_END")

        return matchId
    }

    @Test
    fun testRematch_Test1_ARequestsRematch_BLeaves_PendingRematchRemoved_ANotified() {
        val alice = playerRepository.createPlayer("alice_rm_1", "pass123")
        val bob = playerRepository.createPlayer("bob_rm_1", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_rm_1", "pass123")
        login(clientB, "bob_rm_1", "pass456")

        val matchId = playMatchToCompletion(clientA, clientB, alice.id, bob.id)

        // A requests rematch
        requestRematch(clientA, matchId)

        // B receives RECEIVE_REMATCH
        val recvMsg = readMessageUntil(clientB, "RECEIVE_REMATCH")
        assertNotNull(recvMsg)

        // B selects "VỀ MENU" -> sends LEAVE_MATCH
        leaveMatch(clientB, matchId)

        // A is notified with REMATCH_RESULT: accepted = false, reason = "opponent_left"
        val resultMsg = readMessageUntil(clientA, "REMATCH_RESULT")
        assertNotNull(resultMsg)
        val resultPayload = json.decodeFromString<RematchResultPayload>(resultMsg!!.payload)
        assertFalse(resultPayload.accepted)
        assertEquals("opponent_left", resultPayload.reason)

        // Pending rematch is removed
        assertNull(matchSessionManager.pendingRematches[matchId])

        clientA.close()
        clientB.close()
    }

    @Test
    fun testRematch_Test2_BRequestsRematch_ALeaves_PendingRematchRemoved_BNotified() {
        val alice = playerRepository.createPlayer("alice_rm_2", "pass123")
        val bob = playerRepository.createPlayer("bob_rm_2", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_rm_2", "pass123")
        login(clientB, "bob_rm_2", "pass456")

        val matchId = playMatchToCompletion(clientA, clientB, alice.id, bob.id)

        // B requests rematch
        requestRematch(clientB, matchId)

        // A receives RECEIVE_REMATCH
        val recvMsg = readMessageUntil(clientA, "RECEIVE_REMATCH")
        assertNotNull(recvMsg)

        // A selects "VỀ MENU" -> sends LEAVE_MATCH
        leaveMatch(clientA, matchId)

        // B is notified with REMATCH_RESULT: accepted = false, reason = "opponent_left"
        val resultMsg = readMessageUntil(clientB, "REMATCH_RESULT")
        assertNotNull(resultMsg)
        val resultPayload = json.decodeFromString<RematchResultPayload>(resultMsg!!.payload)
        assertFalse(resultPayload.accepted)
        assertEquals("opponent_left", resultPayload.reason)

        // Pending rematch is removed
        assertNull(matchSessionManager.pendingRematches[matchId])

        clientA.close()
        clientB.close()
    }

    @Test
    fun testRematch_Test3_BothLeave_NoPendingRematch() {
        val alice = playerRepository.createPlayer("alice_rm_3", "pass123")
        val bob = playerRepository.createPlayer("bob_rm_3", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_rm_3", "pass123")
        login(clientB, "bob_rm_3", "pass456")

        val matchId = playMatchToCompletion(clientA, clientB, alice.id, bob.id)

        // Both players leave to menu
        leaveMatch(clientA, matchId)
        leaveMatch(clientB, matchId)

        Thread.sleep(100)

        // No pending rematch and finishedMatch cleaned up
        assertNull(matchSessionManager.pendingRematches[matchId])
        assertNull(matchSessionManager.finishedMatches[matchId])

        // Both still connected and idle
        assertEquals("idle", connectionManager.getPlayerSession(alice.id)?.status)
        assertEquals("idle", connectionManager.getPlayerSession(bob.id)?.status)

        clientA.close()
        clientB.close()
    }

    @Test
    fun testRematch_Test4_ACancelsRematch_BothClean() {
        val alice = playerRepository.createPlayer("alice_rm_4", "pass123")
        val bob = playerRepository.createPlayer("bob_rm_4", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_rm_4", "pass123")
        login(clientB, "bob_rm_4", "pass456")

        val matchId = playMatchToCompletion(clientA, clientB, alice.id, bob.id)

        // A requests rematch
        requestRematch(clientA, matchId)
        readMessageUntil(clientB, "RECEIVE_REMATCH")

        // A cancels rematch
        cancelRematch(clientA, matchId)

        // B receives REMATCH_RESULT: accepted = false, reason = "cancelled"
        val bRes = readMessageUntil(clientB, "REMATCH_RESULT")
        assertNotNull(bRes)
        val payload = json.decodeFromString<RematchResultPayload>(bRes!!.payload)
        assertFalse(payload.accepted)
        assertEquals("cancelled", payload.reason)

        // No pending rematch
        assertNull(matchSessionManager.pendingRematches[matchId])

        clientA.close()
        clientB.close()
    }

    @Test
    fun testRematch_Test5_BLeavesThenASendsNewInvite_BReceivesInvite() {
        val alice = playerRepository.createPlayer("alice_rm_5", "pass123")
        val bob = playerRepository.createPlayer("bob_rm_5", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_rm_5", "pass123")
        login(clientB, "bob_rm_5", "pass456")

        val matchId = playMatchToCompletion(clientA, clientB, alice.id, bob.id)

        // B leaves
        leaveMatch(clientB, matchId)

        // A leaves / returns to lobby
        leaveMatch(clientA, matchId)

        Thread.sleep(100)

        // A sends fresh INVITE from lobby to B
        sendInvite(clientA, bob.id)

        // B receives fresh RECEIVE_INVITE
        val inviteMsg = readMessageUntil(clientB, "RECEIVE_INVITE")
        assertNotNull(inviteMsg)
        val invitePayload = json.decodeFromString<ReceiveInvitePayload>(inviteMsg!!.payload)
        assertEquals(alice.id, invitePayload.fromId)

        // B accepts invite
        respondInvite(clientB, alice.id, accept = true)

        // Both receive GAME_START for new match
        val startA = readMessageUntil(clientA, "GAME_START")
        val startB = readMessageUntil(clientB, "GAME_START")
        assertNotNull(startA)
        assertNotNull(startB)

        clientA.close()
        clientB.close()
    }

    @Test
    fun testRematch_Test6_OldRematchRequestCannotCreateMatchAfterOpponentLeaves() {
        val alice = playerRepository.createPlayer("alice_rm_6", "pass123")
        val bob = playerRepository.createPlayer("bob_rm_6", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_rm_6", "pass123")
        login(clientB, "bob_rm_6", "pass456")

        val matchId = playMatchToCompletion(clientA, clientB, alice.id, bob.id)

        // B leaves FIRST
        leaveMatch(clientB, matchId)
        Thread.sleep(50)

        // Assert session.hasPlayerLeft(B) == true
        val finishedSession = matchSessionManager.finishedMatches[matchId]
        assertNotNull(finishedSession)
        assertTrue(finishedSession!!.hasPlayerLeft(bob.id))

        // Later, A attempts to send REMATCH_REQUEST
        requestRematch(clientA, matchId)

        // A receives REMATCH_RESULT: rejected with "opponent_left"
        val resMsg = readMessageUntil(clientA, "REMATCH_RESULT")
        assertNotNull(resMsg)
        val payload = json.decodeFromString<RematchResultPayload>(resMsg!!.payload)
        assertFalse(payload.accepted)
        assertEquals("opponent_left", payload.reason)

        // B NEVER receives RECEIVE_REMATCH
        val bRecv = readMessageUntil(clientB, "RECEIVE_REMATCH", maxAttempts = 2, timeoutMs = 300)
        assertNull(bRecv)

        // No pending rematch created
        assertNull(matchSessionManager.pendingRematches[matchId])

        // No new match created
        assertEquals(0, matchSessionManager.getActiveMatchesCount())

        clientA.close()
        clientB.close()
    }

    @Test
    fun testRematch_Test7_ARematchRequest_BDisconnect_Cleanup() {
        val alice = playerRepository.createPlayer("alice_rm_7", "pass123")
        val bob = playerRepository.createPlayer("bob_rm_7", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_rm_7", "pass123")
        login(clientB, "bob_rm_7", "pass456")

        val matchId = playMatchToCompletion(clientA, clientB, alice.id, bob.id)

        // A requests rematch
        requestRematch(clientA, matchId)
        readMessageUntil(clientB, "RECEIVE_REMATCH")

        // B abruptly disconnects
        clientB.close()

        // A receives REMATCH_RESULT: opponent_disconnected
        val resMsg = readMessageUntil(clientA, "REMATCH_RESULT")
        assertNotNull(resMsg)
        val payload = json.decodeFromString<RematchResultPayload>(resMsg!!.payload)
        assertFalse(payload.accepted)
        assertEquals("opponent_disconnected", payload.reason)

        // No pending rematch
        assertNull(matchSessionManager.pendingRematches[matchId])

        clientA.close()
    }

    @Test
    fun testRematch_Test8_ConcurrentRematchRequestAndLeave() {
        val alice = playerRepository.createPlayer("alice_rm_8", "pass123")
        val bob = playerRepository.createPlayer("bob_rm_8", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_rm_8", "pass123")
        login(clientB, "bob_rm_8", "pass456")

        val matchId = playMatchToCompletion(clientA, clientB, alice.id, bob.id)

        // Concurrently: A requests rematch, B leaves
        val latch = CountDownLatch(2)
        val t1 = Thread {
            requestRematch(clientA, matchId)
            latch.countDown()
        }
        val t2 = Thread {
            leaveMatch(clientB, matchId)
            latch.countDown()
        }

        t1.start()
        t2.start()
        assertTrue(latch.await(2, TimeUnit.SECONDS))

        Thread.sleep(100)

        // Concurrency guarantee: pendingRematches must be empty because B has left
        assertNull(matchSessionManager.pendingRematches[matchId])

        // No duplicate matches or corrupt state
        assertEquals(0, matchSessionManager.getActiveMatchesCount())

        clientA.close()
        clientB.close()
    }

    @Test
    fun testRematch_Test9_MutualRematch_BothRequestRematch_CreatesSingleNewMatch() {
        val alice = playerRepository.createPlayer("alice_rm_9", "pass123")
        val bob = playerRepository.createPlayer("bob_rm_9", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_rm_9", "pass123")
        login(clientB, "bob_rm_9", "pass456")

        val matchId = playMatchToCompletion(clientA, clientB, alice.id, bob.id)

        // Both players send REMATCH_REQUEST (mutual consent)
        requestRematch(clientA, matchId)
        requestRematch(clientB, matchId)

        // Both players receive GAME_START for the new match
        val startA = readMessageUntil(clientA, "GAME_START")
        val startB = readMessageUntil(clientB, "GAME_START")
        assertNotNull(startA)
        assertNotNull(startB)

        val newMatchA = json.decodeFromString<GameStartPayload>(startA!!.payload)
        val newMatchB = json.decodeFromString<GameStartPayload>(startB!!.payload)

        // Both received the SAME new matchId
        assertEquals(newMatchA.matchId, newMatchB.matchId)
        assertNotEquals(matchId, newMatchA.matchId)

        // Pending rematch is removed
        assertNull(matchSessionManager.pendingRematches[matchId])

        // Exactly 1 new active match is created
        assertEquals(1, matchSessionManager.getActiveMatchesCount())

        clientA.close()
        clientB.close()
    }

    @Test
    fun testScore_Test1_ExistingScoreOnLogin_PlayerSessionAndPresenceReflectDbScore() {
        val alice = playerRepository.createPlayer("alice_sc_1", "pass123")
        playerRepository.addScore(alice.id, 3.5)
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val loginReq = LoginRequestPayload("alice_sc_1", "pass123")
        val msg = Message(type = "LOGIN", payload = json.encodeToString(loginReq))
        clientA.send(json.encodeToString(msg))

        val respLine = clientA.readLineWithTimeout()
        assertNotNull(respLine)
        val respMsg = json.decodeFromString<Message>(respLine!!)
        val respPayload = json.decodeFromString<LoginResponsePayload>(respMsg.payload)
        assertTrue(respPayload.success)
        assertEquals(3.5, respPayload.totalScore, 0.001)

        val session = connectionManager.getPlayerSession(alice.id)
        assertNotNull(session)
        assertEquals(3.5, session!!.totalScore, 0.001)

        val onlineAlice = connectionManager.getAllOnlinePlayers().find { it.id == alice.id }
        assertNotNull(onlineAlice)
        assertEquals(3.5, onlineAlice!!.totalScore, 0.001)

        clientA.close()
    }

    @Test
    fun testScore_Test2_MatchWin_UpdatesDbSessionAndBroadcastsNewScore() {
        val alice = playerRepository.createPlayer("alice_sc_2", "pass123")
        val bob = playerRepository.createPlayer("bob_sc_2", "pass456")
        playerRepository.addScore(alice.id, 3.5)
        playerRepository.addScore(bob.id, 1.0)
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_sc_2", "pass123")
        login(clientB, "bob_sc_2", "pass456")

        sendInvite(clientA, bob.id)
        readMessageUntil(clientB, "RECEIVE_INVITE")
        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId
        readMessageUntil(clientB, "GAME_START")

        val session = matchSessionManager.getMatchForPlayer(alice.id)!!
        val secret = session.secretWord

        // Alice guesses correctly (wins)
        submitGuess(clientA, matchId, secret)

        val endMsgA = readMessageUntil(clientA, "MATCH_END")!!
        val endPayloadA = json.decodeFromString<MatchEndPayload>(endMsgA.payload)
        assertEquals(4.5, endPayloadA.yourTotalScore, 0.001)

        val endMsgB = readMessageUntil(clientB, "MATCH_END")!!
        val endPayloadB = json.decodeFromString<MatchEndPayload>(endMsgB.payload)
        assertEquals(1.0, endPayloadB.yourTotalScore, 0.001)
        assertEquals(4.5, endPayloadB.opponentTotalScore, 0.001)

        // Verify DB authoritative score
        assertEquals(4.5, playerRepository.findById(alice.id)?.totalScore ?: 0.0, 0.001)
        assertEquals(1.0, playerRepository.findById(bob.id)?.totalScore ?: 0.0, 0.001)

        // Verify PlayerSession score
        assertEquals(4.5, connectionManager.getPlayerSession(alice.id)?.totalScore ?: 0.0, 0.001)
        assertEquals(1.0, connectionManager.getPlayerSession(bob.id)?.totalScore ?: 0.0, 0.001)

        // Verify Bob's presence receives ONLINE_PLAYERS_UPDATE showing Alice with 4.5
        val updateMsgB = readMessageUntil(clientB, "ONLINE_PLAYERS_UPDATE")
        assertNotNull(updateMsgB)
        val updatePayloadB = json.decodeFromString<OnlinePlayersUpdatePayload>(updateMsgB!!.payload)
        val aliceOnline = updatePayloadB.players.find { it.id == alice.id }
        assertNotNull(aliceOnline)
        assertEquals(4.5, aliceOnline!!.totalScore, 0.001)

        clientA.close()
        clientB.close()
    }

    @Test
    fun testScore_Test3_MatchDraw_BothReceiveHalfPointInDbSessionAndBroadcast() {
        val alice = playerRepository.createPlayer("alice_sc_3", "pass123")
        val bob = playerRepository.createPlayer("bob_sc_3", "pass456")
        playerRepository.addScore(alice.id, 3.5)
        playerRepository.addScore(bob.id, 2.0)
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_sc_3", "pass123")
        login(clientB, "bob_sc_3", "pass456")

        sendInvite(clientA, bob.id)
        readMessageUntil(clientB, "RECEIVE_INVITE")
        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId
        readMessageUntil(clientB, "GAME_START")

        val session = matchSessionManager.getMatchForPlayer(alice.id)!!
        val secret = session.secretWord

        // Both players submit 6 valid non-matching guesses -> Draw
        val validGuesses = listOf("CRANE", "MODEL", "GHOST", "PLANT", "BRICK", "STONE", "WATER")
            .filter { it != secret }
            .take(6)

        for (g in validGuesses) {
            submitGuess(clientA, matchId, g)
            readMessageUntil(clientA, "GUESS_RESULT")
        }
        for (g in validGuesses) {
            submitGuess(clientB, matchId, g)
            readMessageUntil(clientB, "GUESS_RESULT")
        }

        val endMsgA = readMessageUntil(clientA, "MATCH_END", maxAttempts = 15)!!
        val endPayloadA = json.decodeFromString<MatchEndPayload>(endMsgA.payload)
        assertTrue(endPayloadA.isDraw)
        assertEquals(4.0, endPayloadA.yourTotalScore, 0.001)

        val endMsgB = readMessageUntil(clientB, "MATCH_END", maxAttempts = 15)!!
        val endPayloadB = json.decodeFromString<MatchEndPayload>(endMsgB.payload)
        assertTrue(endPayloadB.isDraw)
        assertEquals(2.5, endPayloadB.yourTotalScore, 0.001)

        // Verify DB
        assertEquals(4.0, playerRepository.findById(alice.id)?.totalScore ?: 0.0, 0.001)
        assertEquals(2.5, playerRepository.findById(bob.id)?.totalScore ?: 0.0, 0.001)

        // Verify PlayerSession
        assertEquals(4.0, connectionManager.getPlayerSession(alice.id)?.totalScore ?: 0.0, 0.001)
        assertEquals(2.5, connectionManager.getPlayerSession(bob.id)?.totalScore ?: 0.0, 0.001)

        clientA.close()
        clientB.close()
    }

    @Test
    fun testScore_Test4_PveMatchResult_AuthoritativeDeltaBroadcastsNewTotalScoreInRealTime() {
        val alice = playerRepository.createPlayer("alice_sync", "pass123", pvpScore = 3.5, pveScore = 2.0)
        val bob = playerRepository.createPlayer("bob_sync", "pass456", pvpScore = 1.0, pveScore = 0.0)
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_sync", "pass123")
        assertEquals(5.5, connectionManager.getPlayerSession(alice.id)?.totalScore ?: 0.0, 0.001)

        login(clientB, "bob_sync", "pass456")
        val aliceEntry1 = connectionManager.getAllOnlinePlayers().find { it.username == "alice_sync" }
        assertNotNull(aliceEntry1)
        assertEquals(5.5, aliceEntry1!!.totalScore, 0.001)

        // Alice completes PvE with "win" -> Server calculates delta +1.0 (pveScore becomes 3.0, total becomes 6.5)
        val pveResultMsg = Message(
            type = "PVE_MATCH_RESULT",
            payload = json.encodeToString(com.example.wordlebattle.server.protocol.PveMatchResultPayload(result = "win"))
        )
        clientA.send(json.encodeToString(pveResultMsg))

        // Bob receives updated ONLINE_PLAYERS_UPDATE in real time with Alice having 6.5
        val updateForB = readMessageUntil(clientB, "ONLINE_PLAYERS_UPDATE", maxAttempts = 10)!!
        val list = json.decodeFromString<com.example.wordlebattle.server.protocol.OnlinePlayersUpdatePayload>(updateForB.payload)
        val aliceEntry2 = list.players.find { it.username == "alice_sync" }
        assertNotNull(aliceEntry2)
        assertEquals(6.5, aliceEntry2!!.totalScore, 0.001)

        // Verify DB on server
        val dbAlice = playerRepository.findById(alice.id)!!
        assertEquals(3.5, dbAlice.pvpScore, 0.001)
        assertEquals(3.0, dbAlice.pveScore, 0.001)
        assertEquals(6.5, dbAlice.totalScore, 0.001)

        clientA.close()
        clientB.close()
    }

    @Test
    fun testScore_Test5_MatchWin_PreservesPveScoreAndIncrementsTotalScore() {
        val alice = playerRepository.createPlayer("alice_preserve", "pass123", pvpScore = 1.0, pveScore = 2.0)
        val bob = playerRepository.createPlayer("bob_preserve", "pass456", pvpScore = 0.5, pveScore = 1.0)
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_preserve", "pass123")
        login(clientB, "bob_preserve", "pass456")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout()
        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId

        // Alice guesses correctly
        val match = matchSessionManager.getMatchForPlayer(alice.id)!!
        val secret = match.secretWord

        submitGuess(clientA, matchId, secret)
        readMessageUntil(clientA, "GUESS_RESULT")

        val endMsgA = readMessageUntil(clientA, "MATCH_END", maxAttempts = 15)!!
        val endPayloadA = json.decodeFromString<MatchEndPayload>(endMsgA.payload)
        // Alice had PvP=1.0, PvE=2.0 (Total=3.0). Win +1.0 PvP -> PvP=2.0, PvE=2.0, Total=4.0
        assertEquals(4.0, endPayloadA.yourTotalScore, 0.001)

        val dbAlice = playerRepository.findById(alice.id)!!
        assertEquals(2.0, dbAlice.pvpScore, 0.001)
        assertEquals(2.0, dbAlice.pveScore, 0.001)
        assertEquals(4.0, dbAlice.totalScore, 0.001)

        val dbBob = playerRepository.findById(bob.id)!!
        assertEquals(0.5, dbBob.pvpScore, 0.001)
        assertEquals(1.0, dbBob.pveScore, 0.001)
        assertEquals(1.5, dbBob.totalScore, 0.001)

        clientA.close()
        clientB.close()
    }

    @Test
    fun testSecurity_ClientSpoofedScoreIgnored() {
        val hacker = playerRepository.createPlayer("hacker", "pass123", pvpScore = 1.0, pveScore = 1.0)
        val server = startServer()

        val client = TestTcpClient(server.port)
        login(client, "hacker", "pass123")

        // Hacker tries to send arbitrary absolute scores
        val spoofMsg = Message(
            type = "UPDATE_SCORE",
            payload = "{\"pveScore\":999999.0,\"pvpScore\":999999.0}"
        )
        client.send(json.encodeToString(spoofMsg))

        // Give server a moment to process
        Thread.sleep(100)

        // Verify DB remains unaffected
        val dbHacker = playerRepository.findById(hacker.id)!!
        assertEquals("Hacker PvP score must NOT be updated by client spoofing", 1.0, dbHacker.pvpScore, 0.001)
        assertEquals("Hacker PvE score must NOT be updated by client spoofing", 1.0, dbHacker.pveScore, 0.001)
        assertEquals("Hacker Total score must NOT be updated by client spoofing", 2.0, dbHacker.totalScore, 0.001)

        // Session also remains unaffected
        val session = connectionManager.getPlayerSession(hacker.id)
        assertNotNull(session)
        assertEquals(2.0, session!!.totalScore, 0.001)

        client.close()
    }

    @Test
    fun testSecurity_LoginRequestWithFakeScoresIgnored() {
        val alice = playerRepository.createPlayer("alice_sec", "pass123", pvpScore = 2.0, pveScore = 1.0)
        val server = startServer()

        val client = TestTcpClient(server.port)
        // Send raw JSON containing spoofed scores
        val spoofLogin = Message(
            type = "LOGIN",
            payload = "{\"username\":\"alice_sec\",\"password\":\"pass123\",\"pvpScore\":999999.0,\"pveScore\":999999.0}"
        )
        client.send(json.encodeToString(spoofLogin))

        val resp = readMessageUntil(client, "LOGIN_RESPONSE")!!
        val loginResp = json.decodeFromString<LoginResponsePayload>(resp.payload)
        assertTrue(loginResp.success)
        assertEquals("Server must return authoritative DB pvpScore", 2.0, loginResp.pvpScore, 0.001)
        assertEquals("Server must return authoritative DB pveScore", 1.0, loginResp.pveScore, 0.001)
        assertEquals("Server must return authoritative DB totalScore", 3.0, loginResp.totalScore, 0.001)

        client.close()
    }

    @Test
    fun testPve_MatchResult_DrawAddsHalfPoint_LossAddsZero() {
        val player = playerRepository.createPlayer("charlie_pve", "pass123", pvpScore = 0.0, pveScore = 0.0)
        val server = startServer()

        val client = TestTcpClient(server.port)
        login(client, "charlie_pve", "pass123")

        // Draw -> Server adds +0.5
        val drawMsg = Message(
            type = "PVE_MATCH_RESULT",
            payload = json.encodeToString(com.example.wordlebattle.server.protocol.PveMatchResultPayload(result = "draw"))
        )
        client.send(json.encodeToString(drawMsg))
        Thread.sleep(100)

        var dbPlayer = playerRepository.findById(player.id)!!
        assertEquals(0.5, dbPlayer.pveScore, 0.001)
        assertEquals(0.5, dbPlayer.totalScore, 0.001)

        // Loss -> Server adds 0.0
        val lossMsg = Message(
            type = "PVE_MATCH_RESULT",
            payload = json.encodeToString(com.example.wordlebattle.server.protocol.PveMatchResultPayload(result = "loss"))
        )
        client.send(json.encodeToString(lossMsg))
        Thread.sleep(100)

        dbPlayer = playerRepository.findById(player.id)!!
        assertEquals(0.5, dbPlayer.pveScore, 0.001)
        assertEquals(0.5, dbPlayer.totalScore, 0.001)

        client.close()
    }

    @Test
    fun testMigration_LegacyTotalScorePreserved() {
        val dbName = "legacy_test_db_${System.currentTimeMillis()}"
        val jdbcUrl = "jdbc:h2:mem:$dbName;DB_CLOSE_DELAY=-1"
        DatabaseFactory.init(jdbcUrl)

        // Simulate legacy record with only totalScore = 3.5 and pvpScore = 0.0, pveScore = 0.0
        org.jetbrains.exposed.sql.transactions.transaction {
            com.example.wordlebattle.server.db.PlayersTable.insert {
                it[id] = "legacy-user-1"
                it[username] = "minh"
                it[passwordHash] = DatabaseFactory.hashPassword("pass123")
                it[pvpScore] = 0.0
                it[pveScore] = 0.0
                it[totalScore] = 3.5
            }
        }

        // Run DatabaseFactory.init() again to trigger migration
        DatabaseFactory.init(jdbcUrl)

        val repo = PostgresPlayerRepository()
        val minh = repo.findByUsername("minh")
        assertNotNull(minh)
        assertEquals("Legacy total_score must be migrated to pvp_score", 3.5, minh!!.pvpScore, 0.001)
        assertEquals(0.0, minh.pveScore, 0.001)
        assertEquals("Total score must remain 3.5", 3.5, minh.totalScore, 0.001)
    }

    @Test
    fun testPersistentH2_ScorePreservedAcrossRestart() {
        val tempDir = java.io.File(System.getProperty("java.io.tmpdir"), "wordle_test_h2_${System.currentTimeMillis()}")
        tempDir.mkdirs()
        val h2Path = tempDir.resolve("test_db").absolutePath.replace("\\", "/")
        val jdbcUrl = "jdbc:h2:file:$h2Path;DB_CLOSE_DELAY=-1"

        try {
            // First run: init DB, create user with score
            DatabaseFactory.init(jdbcUrl)
            val repo1 = PostgresPlayerRepository()
            val user = repo1.createPlayer("persistent_user", "pass123", pvpScore = 2.5, pveScore = 1.0)
            assertEquals(3.5, user.totalScore, 0.001)

            // Simulate restart: re-init DB on the same file URL
            DatabaseFactory.init(jdbcUrl)
            val repo2 = PostgresPlayerRepository()
            val loaded = repo2.findByUsername("persistent_user")
            assertNotNull("User must exist after restart", loaded)
            assertEquals("PvP score must be preserved across restart", 2.5, loaded!!.pvpScore, 0.001)
            assertEquals("PvE score must be preserved across restart", 1.0, loaded.pveScore, 0.001)
            assertEquals("Total score must be preserved across restart", 3.5, loaded.totalScore, 0.001)

            // Auth check: logging in retrieves authoritative DB score
            val auth = AuthService(repo2)
            val loginResp = auth.login(LoginRequestPayload("persistent_user", "pass123"))
            assertTrue(loginResp.success)
            assertEquals(3.5, loginResp.totalScore, 0.001)
            assertEquals(2.5, loginResp.pvpScore, 0.001)
            assertEquals(1.0, loginResp.pveScore, 0.001)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun testHistory_WinLossDrawAndDisconnectRecordedAuthoritatively() {
        val alice = playerRepository.createPlayer("alice_hist_1", "pass123")
        val bob = playerRepository.createPlayer("bob_hist_1", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_hist_1", "pass123")
        login(clientB, "bob_hist_1", "pass456")

        // 1. Match 1: Alice wins
        val matchId1 = playMatchToCompletion(clientA, clientB, alice.id, bob.id)
        leaveMatch(clientA, matchId1)
        leaveMatch(clientB, matchId1)

        val histA1 = matchHistoryRepository.getHistoryForPlayer(alice.id)
        val histB1 = matchHistoryRepository.getHistoryForPlayer(bob.id)
        assertEquals(1, histA1.size)
        assertEquals(1, histB1.size)
        assertEquals("win", histA1[0].result)
        assertEquals(1.0, histA1[0].score, 0.001)
        assertEquals("loss", histB1[0].result)
        assertEquals(0.0, histB1[0].score, 0.001)

        // 2. Draw Match
        val drawMatchId = "match_draw_${System.currentTimeMillis()}"
        val drawSession = matchSessionManager.createMatch(
            matchId = drawMatchId,
            playerAId = alice.id,
            playerAUsername = alice.username,
            playerATotalScore = alice.totalScore,
            playerBId = bob.id,
            playerBUsername = bob.username,
            playerBTotalScore = bob.totalScore
        )
        drawSession.playerA.timedOutCount = 6
        drawSession.playerA.failed = true
        drawSession.playerB.timedOutCount = 6
        drawSession.playerB.failed = true
        matchSessionManager.finishMatch(drawSession)

        val histA2 = matchHistoryRepository.getHistoryForPlayer(alice.id)
        val histB2 = matchHistoryRepository.getHistoryForPlayer(bob.id)
        assertEquals(2, histA2.size)
        assertEquals(2, histB2.size)
        val drawRecordA = histA2.first { it.matchId == drawMatchId }
        val drawRecordB = histB2.first { it.matchId == drawMatchId }
        assertEquals("draw", drawRecordA.result)
        assertEquals(0.5, drawRecordA.score, 0.001)
        assertEquals("draw", drawRecordB.result)
        assertEquals(0.5, drawRecordB.score, 0.001)

        // 3. Duplicate finishMatch call does NOT create duplicate records
        matchSessionManager.finishMatch(drawSession)
        val histAAfterDup = matchHistoryRepository.getHistoryForPlayer(alice.id)
        assertEquals("Duplicate finishMatch must NOT create duplicate history", 2, histAAfterDup.size)

        clientA.close()
        clientB.close()
    }

    @Test
    fun testHistory_ProtocolRequestReturnsOnlyAuthenticatedPlayerInNewestToOldestOrder() {
        val alice = playerRepository.createPlayer("alice_hist_proto", "pass123")
        val bob = playerRepository.createPlayer("bob_hist_proto", "pass456")
        val server = startServer(customTimeoutSec = 60)

        // Manually record 3 matches with distinct timestamps
        matchHistoryRepository.recordMatch(
            matchId = "m1", playerId = alice.id, opponentId = bob.id, opponentUsername = "bob_hist_proto",
            opponentTotalScore = 2.0, result = "win", score = 1.0, myGuesses = 3, opponentGuesses = 4,
            myTime = 15.0, opponentTime = 20.0, mode = "pvp", secretWord = "WORD1", date = "2026-10-08 10:00"
        )
        Thread.sleep(20)
        matchHistoryRepository.recordMatch(
            matchId = "m2", playerId = alice.id, opponentId = bob.id, opponentUsername = "bob_hist_proto",
            opponentTotalScore = 2.0, result = "loss", score = 0.0, myGuesses = 5, opponentGuesses = 3,
            myTime = 25.0, opponentTime = 12.0, mode = "pvp", secretWord = "WORD2", date = "2026-10-08 10:05"
        )
        Thread.sleep(20)
        matchHistoryRepository.recordMatch(
            matchId = "m3", playerId = alice.id, opponentId = bob.id, opponentUsername = "bob_hist_proto",
            opponentTotalScore = 2.0, result = "draw", score = 0.5, myGuesses = 4, opponentGuesses = 4,
            myTime = 18.0, opponentTime = 18.0, mode = "pvp", secretWord = "WORD3", date = "2026-10-08 10:10"
        )

        val clientA = TestTcpClient(server.port)
        login(clientA, "alice_hist_proto", "pass123")

        // Request history
        clientA.send(buildMessage("HISTORY_REQUEST", "{}"))
        val respMsg = readMessageUntil(clientA, "HISTORY_RESPONSE")
        assertNotNull(respMsg)

        val histResp = json.decodeFromString<HistoryResponsePayload>(respMsg!!.payload)
        assertEquals(3, histResp.records.size)

        // Verify order: Newest (m3) -> Middle (m2) -> Oldest (m1)
        assertEquals("m3", histResp.records[0].matchId)
        assertEquals("m2", histResp.records[1].matchId)
        assertEquals("m1", histResp.records[2].matchId)
        assertTrue(histResp.records[0].createdAt >= histResp.records[1].createdAt)
        assertTrue(histResp.records[1].createdAt >= histResp.records[2].createdAt)

        // Verify Bob's client receives 0 records when requesting his history
        val clientB = TestTcpClient(server.port)
        login(clientB, "bob_hist_proto", "pass456")
        clientB.send(buildMessage("HISTORY_REQUEST", "{}"))
        val respB = readMessageUntil(clientB, "HISTORY_RESPONSE")
        assertNotNull(respB)
        val histB = json.decodeFromString<HistoryResponsePayload>(respB!!.payload)
        assertEquals(0, histB.records.size)

        clientA.close()
        clientB.close()
    }

    @Test
    fun testLeaderboard_MultiLevelTieBreakAndProtocol() {
        val server = startServer(customTimeoutSec = 60)

        // Create 5 players
        val p1 = playerRepository.createPlayer("p1_lb", "pass", pvpScore = 10.0) // base
        val p2 = playerRepository.createPlayer("p2_lb", "pass", pvpScore = 10.0) // higher avg opp score
        val p3 = playerRepository.createPlayer("p3_lb", "pass", pvpScore = 10.0) // same avg opp, lower guesses
        val p4 = playerRepository.createPlayer("p4_lb", "pass", pvpScore = 10.0) // same opp & guesses, lower time
        val p5 = playerRepository.createPlayer("p5_lb", "pass", pvpScore = 12.0) // highest total score

        // P1: avgOpp = 5.0, avgGuesses = 3.0, avgTime = 30.0
        matchHistoryRepository.recordMatch(
            matchId = "lb1", playerId = p1.id, opponentId = "opp", opponentUsername = "opp",
            opponentTotalScore = 5.0, result = "win", score = 1.0, myGuesses = 3, opponentGuesses = 4,
            myTime = 30.0, opponentTime = 40.0, mode = "pvp", secretWord = "A", date = "d"
        )

        // P2: avgOpp = 8.0, avgGuesses = 4.0, avgTime = 40.0
        matchHistoryRepository.recordMatch(
            matchId = "lb2", playerId = p2.id, opponentId = "opp", opponentUsername = "opp",
            opponentTotalScore = 8.0, result = "win", score = 1.0, myGuesses = 4, opponentGuesses = 5,
            myTime = 40.0, opponentTime = 50.0, mode = "pvp", secretWord = "B", date = "d"
        )

        // P3: avgOpp = 8.0, avgGuesses = 3.0, avgTime = 40.0
        matchHistoryRepository.recordMatch(
            matchId = "lb3", playerId = p3.id, opponentId = "opp", opponentUsername = "opp",
            opponentTotalScore = 8.0, result = "win", score = 1.0, myGuesses = 3, opponentGuesses = 4,
            myTime = 40.0, opponentTime = 50.0, mode = "pvp", secretWord = "C", date = "d"
        )

        // P4: avgOpp = 8.0, avgGuesses = 3.0, avgTime = 20.0
        matchHistoryRepository.recordMatch(
            matchId = "lb4", playerId = p4.id, opponentId = "opp", opponentUsername = "opp",
            opponentTotalScore = 8.0, result = "win", score = 1.0, myGuesses = 3, opponentGuesses = 4,
            myTime = 20.0, opponentTime = 50.0, mode = "pvp", secretWord = "D", date = "d"
        )

        // P5: highest score (12.0)
        matchHistoryRepository.recordMatch(
            matchId = "lb5", playerId = p5.id, opponentId = "opp", opponentUsername = "opp",
            opponentTotalScore = 1.0, result = "win", score = 1.0, myGuesses = 6, opponentGuesses = 6,
            myTime = 90.0, opponentTime = 90.0, mode = "pvp", secretWord = "E", date = "d"
        )

        val leaderboard = leaderboardService.getLeaderboard(p4.id)
        assertEquals(5, leaderboard.size)

        // Sort order verification:
        // Rank 1: P5 (totalScore 12.0)
        assertEquals("p5_lb", leaderboard[0].username)
        assertEquals(12.0, leaderboard[0].totalScore, 0.001)

        // Rank 2: P4 (totalScore 10.0, avgOpp 8.0, avgGuesses 3.0, avgTime 20.0)
        assertEquals("p4_lb", leaderboard[1].username)
        assertTrue(leaderboard[1].isMe)

        // Rank 3: P3 (totalScore 10.0, avgOpp 8.0, avgGuesses 3.0, avgTime 40.0)
        assertEquals("p3_lb", leaderboard[2].username)

        // Rank 4: P2 (totalScore 10.0, avgOpp 8.0, avgGuesses 4.0, avgTime 40.0)
        assertEquals("p2_lb", leaderboard[3].username)

        // Rank 5: P1 (totalScore 10.0, avgOpp 5.0)
        assertEquals("p1_lb", leaderboard[4].username)

        // Test over protocol
        val client = TestTcpClient(server.port)
        login(client, "p4_lb", "pass")
        client.send(buildMessage("LEADERBOARD_REQUEST", "{}"))
        val respMsg = readMessageUntil(client, "LEADERBOARD_RESPONSE")
        assertNotNull(respMsg)
        val protoLb = json.decodeFromString<LeaderboardResponsePayload>(respMsg!!.payload)
        assertEquals(5, protoLb.entries.size)
        assertEquals("p5_lb", protoLb.entries[0].username)
        assertEquals("p4_lb", protoLb.entries[1].username)
        assertTrue(protoLb.entries[1].isMe)

        client.close()
    }

    @Test
    fun testLeaderboard_PracticeDoesNotAffectRankings() {
        val pA = playerRepository.createPlayer("alice_prac", "pass", pvpScore = 5.0)
        val pB = playerRepository.createPlayer("bob_prac", "pass", pvpScore = 5.0)

        // Practice records must NEVER be added to match history repository
        // Only competitive pvp/pve matches exist
        matchHistoryRepository.recordMatch(
            matchId = "m_comp", playerId = pA.id, opponentId = pB.id, opponentUsername = "bob_prac",
            opponentTotalScore = 5.0, result = "win", score = 1.0, myGuesses = 3, opponentGuesses = 4,
            myTime = 25.0, opponentTime = 30.0, mode = "pvp", secretWord = "TESTS", date = "d"
        )

        val lb = leaderboardService.getLeaderboard()
        assertEquals(2, lb.size)
        assertEquals("alice_prac", lb[0].username) // Won 1 match
        assertEquals("bob_prac", lb[1].username)   // 0 matches played
    }

    @Test
    fun testPersistentH2_MatchHistoryPreservedAcrossRestart() {
        val tempDir = java.io.File(System.getProperty("java.io.tmpdir"), "wordle_test_hist_h2_${System.currentTimeMillis()}")
        tempDir.mkdirs()
        val h2Path = tempDir.resolve("test_hist_db").absolutePath.replace("\\", "/")
        val jdbcUrl = "jdbc:h2:file:$h2Path;DB_CLOSE_DELAY=-1"

        try {
            // First run: insert player and match record
            DatabaseFactory.init(jdbcUrl)
            val pRepo1 = PostgresPlayerRepository()
            val hRepo1 = PostgresMatchHistoryRepository()
            val user = pRepo1.createPlayer("restart_user", "pass", pvpScore = 1.0)
            hRepo1.recordMatch(
                matchId = "restart_match_1",
                playerId = user.id,
                opponentId = "opp_1",
                opponentUsername = "Opponent",
                opponentTotalScore = 2.0,
                result = "win",
                score = 1.0,
                myGuesses = 4,
                opponentGuesses = 5,
                myTime = 22.5,
                opponentTime = 30.0,
                mode = "pvp",
                secretWord = "SMART",
                date = "2026-10-08 12:00"
            )

            // Simulate restart: re-init DB
            DatabaseFactory.init(jdbcUrl)
            val hRepo2 = PostgresMatchHistoryRepository()
            val history = hRepo2.getHistoryForPlayer(user.id)
            assertEquals("History must be preserved across server restart", 1, history.size)
            assertEquals("restart_match_1", history[0].matchId)
            assertEquals("win", history[0].result)
            assertEquals(1.0, history[0].score, 0.001)
            assertEquals("SMART", history[0].secretWord)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun testOpponentProgressSecurityDoesNotLeakGuessWord() {
        val alice = playerRepository.createPlayer("alice_sec", "pass123")
        val bob = playerRepository.createPlayer("bob_sec", "pass123")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_sec", "pass123")
        login(clientB, "bob_sec", "pass123")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout()
        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId
        val session = matchSessionManager.getMatchForPlayer(alice.id)!!
        val guessWord = if (session.secretWord.equals("CRANE", ignoreCase = true)) "SLATE" else "CRANE"

        // Alice guesses word that is not the secret word
        submitGuess(clientA, matchId, guessWord)

        // Alice receives her own GUESS_RESULT which contains her word
        val guessResultMsg = readMessageUntil(clientA, "GUESS_RESULT")
        assertNotNull(guessResultMsg)
        val aliceResultPayload = json.decodeFromString<GuessResultPayload>(guessResultMsg!!.payload)
        assertEquals(guessWord, aliceResultPayload.guess)

        // Bob receives OPPONENT_PROGRESS: must NOT leak Alice's guess
        val oppProgressMsg = readMessageUntil(clientB, "OPPONENT_PROGRESS")
        assertNotNull("Bob must receive OPPONENT_PROGRESS", oppProgressMsg)
        val oppPayload = json.decodeFromString<OpponentProgressPayload>(oppProgressMsg!!.payload)

        // Verify security invariants
        assertEquals("Security requirement: Opponent guess string MUST be empty", "", oppPayload.guess)
        assertFalse("Security requirement: Opponent progress must NOT contain the plaintext word", oppProgressMsg.payload.contains("\"guess\":\"$guessWord\""))
        assertEquals("Evaluated tile results must still be provided", 5, oppPayload.result.size)
        assertEquals(1, oppPayload.opponentGuessCount)
        assertFalse(oppPayload.opponentFinished)

        clientA.close()
        clientB.close()
    }

    // ====================================================
    // PVP FORFEIT / LEAVE MATCH TESTS (TEST 1 to TEST 8)
    // ====================================================

    @Test
    fun testForfeit_Test1_AForfeits_ALoss_BWin() {
        val alice = playerRepository.createPlayer("alice_ff_1", "pass123")
        val bob = playerRepository.createPlayer("bob_ff_1", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_ff_1", "pass123")
        login(clientB, "bob_ff_1", "pass456")

        sendInvite(clientA, bob.id)
        readMessageUntil(clientB, "RECEIVE_INVITE")
        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId
        readMessageUntil(clientB, "GAME_START")

        // Alice forfeits mid-match
        leaveMatch(clientA, matchId)

        val matchEndB = readMessageUntil(clientB, "MATCH_END")
        assertNotNull("Bob must receive MATCH_END", matchEndB)
        val endPayloadB = json.decodeFromString<MatchEndPayload>(matchEndB!!.payload)
        assertEquals(bob.id, endPayloadB.winnerId)
        assertFalse("Must NOT be draw", endPayloadB.isDraw)
        assertEquals("opponent_forfeited", endPayloadB.reason)

        val matchEndA = readMessageUntil(clientA, "MATCH_END")
        assertNotNull("Alice must receive MATCH_END", matchEndA)
        val endPayloadA = json.decodeFromString<MatchEndPayload>(matchEndA!!.payload)
        assertEquals(bob.id, endPayloadA.winnerId)
        assertFalse("Must NOT be draw", endPayloadA.isDraw)
        assertEquals("you_forfeited", endPayloadA.reason)

        clientA.close()
        clientB.close()
    }

    @Test
    fun testForfeit_Test2_BForfeits_BLoss_AWin() {
        val alice = playerRepository.createPlayer("alice_ff_2", "pass123")
        val bob = playerRepository.createPlayer("bob_ff_2", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_ff_2", "pass123")
        login(clientB, "bob_ff_2", "pass456")

        sendInvite(clientA, bob.id)
        readMessageUntil(clientB, "RECEIVE_INVITE")
        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId
        readMessageUntil(clientB, "GAME_START")

        // Bob forfeits mid-match
        leaveMatch(clientB, matchId)

        val matchEndA = readMessageUntil(clientA, "MATCH_END")
        assertNotNull("Alice must receive MATCH_END", matchEndA)
        val endPayloadA = json.decodeFromString<MatchEndPayload>(matchEndA!!.payload)
        assertEquals(alice.id, endPayloadA.winnerId)
        assertFalse("Must NOT be draw", endPayloadA.isDraw)
        assertEquals("opponent_forfeited", endPayloadA.reason)

        val matchEndB = readMessageUntil(clientB, "MATCH_END")
        assertNotNull("Bob must receive MATCH_END", matchEndB)
        val endPayloadB = json.decodeFromString<MatchEndPayload>(matchEndB!!.payload)
        assertEquals(alice.id, endPayloadB.winnerId)
        assertFalse("Must NOT be draw", endPayloadB.isDraw)
        assertEquals("you_forfeited", endPayloadB.reason)

        clientA.close()
        clientB.close()
    }

    @Test
    fun testForfeit_Test3_AForfeits_BDisconnectsNearlySimultaneously_SingleFinish_NoDraw() {
        val alice = playerRepository.createPlayer("alice_ff_3", "pass123")
        val bob = playerRepository.createPlayer("bob_ff_3", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_ff_3", "pass123")
        login(clientB, "bob_ff_3", "pass456")

        sendInvite(clientA, bob.id)
        readMessageUntil(clientB, "RECEIVE_INVITE")
        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId
        readMessageUntil(clientB, "GAME_START")

        // Alice forfeits, Bob disconnects right after
        leaveMatch(clientA, matchId)
        Thread.sleep(50)
        clientB.close()

        val matchEndA = readMessageUntil(clientA, "MATCH_END")
        assertNotNull(matchEndA)
        val endPayloadA = json.decodeFromString<MatchEndPayload>(matchEndA!!.payload)
        assertEquals(bob.id, endPayloadA.winnerId)
        assertFalse("Must NOT be draw", endPayloadA.isDraw)

        // Session in finishedMatches must remain win for Bob if not yet pruned, and history must be recorded
        val finishedSession = matchSessionManager.finishedMatches[matchId]
        if (finishedSession != null) {
            assertEquals(bob.id, finishedSession.winnerId)
            assertFalse(finishedSession.isDraw)
        }
        val historyA = matchHistoryRepository.getHistoryForPlayer(alice.id, alice.username)
        val matchRecA = historyA.find { it.matchId == matchId }
        assertNotNull("Match history must be recorded for Alice", matchRecA)
        assertEquals("loss", matchRecA?.result)

        clientA.close()
    }

    @Test
    fun testForfeit_Test4_AForfeitsAfterBGuesses_ALoss_BWin() {
        val alice = playerRepository.createPlayer("alice_ff_4", "pass123")
        val bob = playerRepository.createPlayer("bob_ff_4", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_ff_4", "pass123")
        login(clientB, "bob_ff_4", "pass456")

        sendInvite(clientA, bob.id)
        readMessageUntil(clientB, "RECEIVE_INVITE")
        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId
        readMessageUntil(clientB, "GAME_START")

        // Bob makes a guess first
        submitGuess(clientB, matchId, "SLATE")
        readMessageUntil(clientB, "GUESS_RESULT")
        readMessageUntil(clientA, "OPPONENT_PROGRESS")

        // Alice forfeits after Bob already guessed
        leaveMatch(clientA, matchId)

        val matchEndB = readMessageUntil(clientB, "MATCH_END")
        assertNotNull(matchEndB)
        val endPayloadB = json.decodeFromString<MatchEndPayload>(matchEndB!!.payload)
        assertEquals(bob.id, endPayloadB.winnerId)
        assertFalse("Must NOT be draw", endPayloadB.isDraw)

        clientA.close()
        clientB.close()
    }

    @Test
    fun testForfeit_Test5_AForfeits_HistoryA_Loss0_HistoryB_Win1() {
        val alice = playerRepository.createPlayer("alice_ff_5", "pass123")
        val bob = playerRepository.createPlayer("bob_ff_5", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_ff_5", "pass123")
        login(clientB, "bob_ff_5", "pass456")

        sendInvite(clientA, bob.id)
        readMessageUntil(clientB, "RECEIVE_INVITE")
        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId
        readMessageUntil(clientB, "GAME_START")

        leaveMatch(clientA, matchId)

        readMessageUntil(clientB, "MATCH_END")
        readMessageUntil(clientA, "MATCH_END")

        // Check DB history records
        val historyA = matchHistoryRepository.getHistoryForPlayer(alice.id)
        val historyB = matchHistoryRepository.getHistoryForPlayer(bob.id)

        assertEquals(1, historyA.size)
        assertEquals("loss", historyA[0].result)
        assertEquals(0.0, historyA[0].score, 0.001)

        assertEquals(1, historyB.size)
        assertEquals("win", historyB[0].result)
        assertEquals(1.0, historyB[0].score, 0.001)

        clientA.close()
        clientB.close()
    }

    @Test
    fun testForfeit_Test6_AForfeits_LeaderboardScoreBIncreasesBy1_ANotIncreased() {
        val alice = playerRepository.createPlayer("alice_ff_6", "pass123")
        val bob = playerRepository.createPlayer("bob_ff_6", "pass456")
        val initialScoreA = alice.totalScore
        val initialScoreB = bob.totalScore

        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_ff_6", "pass123")
        login(clientB, "bob_ff_6", "pass456")

        sendInvite(clientA, bob.id)
        readMessageUntil(clientB, "RECEIVE_INVITE")
        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId
        readMessageUntil(clientB, "GAME_START")

        leaveMatch(clientA, matchId)

        readMessageUntil(clientB, "MATCH_END")
        readMessageUntil(clientA, "MATCH_END")

        val updatedA = playerRepository.findById(alice.id)!!
        val updatedB = playerRepository.findById(bob.id)!!

        assertEquals(initialScoreA, updatedA.totalScore, 0.001)
        assertEquals(initialScoreB + 1.0, updatedB.totalScore, 0.001)

        clientA.close()
        clientB.close()
    }

    @Test
    fun testForfeit_Test7_AForfeits_BothClientsReceiveOpposingMatchEnd_ALoss_BWin() {
        val alice = playerRepository.createPlayer("alice_ff_7", "pass123")
        val bob = playerRepository.createPlayer("bob_ff_7", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_ff_7", "pass123")
        login(clientB, "bob_ff_7", "pass456")

        sendInvite(clientA, bob.id)
        readMessageUntil(clientB, "RECEIVE_INVITE")
        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId
        readMessageUntil(clientB, "GAME_START")

        leaveMatch(clientA, matchId)

        val msgEndA = readMessageUntil(clientA, "MATCH_END")!!
        val msgEndB = readMessageUntil(clientB, "MATCH_END")!!

        val payloadA = json.decodeFromString<MatchEndPayload>(msgEndA.payload)
        val payloadB = json.decodeFromString<MatchEndPayload>(msgEndB.payload)

        // Same winner ID
        assertEquals(bob.id, payloadA.winnerId)
        assertEquals(bob.id, payloadB.winnerId)
        assertFalse(payloadA.isDraw)
        assertFalse(payloadB.isDraw)

        // Opposing reasons
        assertEquals("you_forfeited", payloadA.reason)
        assertEquals("opponent_forfeited", payloadB.reason)

        clientA.close()
        clientB.close()
    }

    @Test
    fun testForfeit_Test8_ZeroGuesses_AForfeits_BStillWins_NoDraw() {
        val alice = playerRepository.createPlayer("alice_ff_8", "pass123")
        val bob = playerRepository.createPlayer("bob_ff_8", "pass456")
        val server = startServer(customTimeoutSec = 60)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_ff_8", "pass123")
        login(clientB, "bob_ff_8", "pass456")

        sendInvite(clientA, bob.id)
        readMessageUntil(clientB, "RECEIVE_INVITE")
        respondInvite(clientB, alice.id, accept = true)

        val gameStartA = readMessageUntil(clientA, "GAME_START")!!
        val matchId = json.decodeFromString<GameStartPayload>(gameStartA.payload).matchId
        readMessageUntil(clientB, "GAME_START")

        // 0 guesses made by either player: Alice forfeits immediately
        leaveMatch(clientA, matchId)

        val msgEndB = readMessageUntil(clientB, "MATCH_END")!!
        val payloadB = json.decodeFromString<MatchEndPayload>(msgEndB.payload)

        assertFalse("Must NOT be draw when 0 guesses and player forfeits", payloadB.isDraw)
        assertEquals(bob.id, payloadB.winnerId)
        assertEquals("opponent_forfeited", payloadB.reason)
        assertEquals(0, payloadB.yourGuesses)
        assertEquals(0, payloadB.opponentGuesses)

        clientA.close()
        clientB.close()
    }
}

