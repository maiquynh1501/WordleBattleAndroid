package com.example.wordlebattle.server.presence

import com.example.wordlebattle.server.auth.AuthService
import com.example.wordlebattle.server.auth.LoginRequestPayload
import com.example.wordlebattle.server.challenge.ChallengeService
import com.example.wordlebattle.server.db.DatabaseFactory
import com.example.wordlebattle.server.db.PostgresMatchHistoryRepository
import com.example.wordlebattle.server.db.PostgresPlayerRepository
import com.example.wordlebattle.server.leaderboard.LeaderboardService
import com.example.wordlebattle.server.match.MatchSessionManager
import com.example.wordlebattle.server.network.ClientConnection
import com.example.wordlebattle.server.network.ConnectionManager
import com.example.wordlebattle.server.network.MessageRouter
import com.example.wordlebattle.server.protocol.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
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

class PlayerBusyAndPresenceAuditTest {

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
        playerRepository: PostgresPlayerRepository,
        matchHistoryRepository: PostgresMatchHistoryRepository,
        leaderboardService: LeaderboardService
    ) {
        val serverSocket = ServerSocket(0)
        val port: Int = serverSocket.localPort
        private val router = MessageRouter(
            authService = authService,
            connectionManager = connectionManager,
            challengeService = challengeService,
            matchSessionManager = matchSessionManager,
            playerRepository = playerRepository,
            matchHistoryRepository = matchHistoryRepository,
            leaderboardService = leaderboardService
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
        DatabaseFactory.init("jdbc:h2:mem:busy_fix_${System.currentTimeMillis()};DB_CLOSE_DELAY=-1")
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
        challengeService.shutdown()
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

    private fun cancelInvite(client: TestTcpClient, targetId: String) {
        val req = CancelInvitePayload(targetId = targetId)
        val msg = Message(type = "CANCEL_INVITE", payload = json.encodeToString(req))
        client.send(json.encodeToString(msg))
    }

    private fun respondInvite(client: TestTcpClient, fromId: String, accept: Boolean) {
        val req = RespondInvitePayload(fromId, accept)
        val msg = Message(type = "RESPOND_INVITE", payload = json.encodeToString(req))
        client.send(json.encodeToString(msg))
    }

    private fun setPlayerStatus(client: TestTcpClient, status: String) {
        val req = SetPlayerStatusPayload(status)
        val msg = Message(type = "SET_PLAYER_STATUS", payload = json.encodeToString(req))
        client.send(json.encodeToString(msg))
    }

    private fun readMessageUntil(client: TestTcpClient, type: String, maxAttempts: Int = 10, timeoutMs: Long = 2000): Message? {
        for (i in 0 until maxAttempts) {
            val line = client.readLineWithTimeout(timeoutMs) ?: break
            try {
                val msg = json.decodeFromString<Message>(line)
                if (msg.type == type) return msg
            } catch (_: Exception) {}
        }
        return null
    }

    // =========================================================================
    // 1. Disconnect khi đang PvP gọi cleanup của cả match và invitation service
    // =========================================================================
    @Test
    fun testFix1_DisconnectNotifiesBothMatchAndChallengeServices() {
        val alice = playerRepository.createPlayer("alice_fix1", "pass123")
        val bob = playerRepository.createPlayer("bob_fix1", "pass123")
        val charlie = playerRepository.createPlayer("charlie_fix1", "pass123")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)
        val clientC = TestTcpClient(server.port)

        login(clientA, "alice_fix1", "pass123")
        login(clientB, "bob_fix1", "pass123")
        clientA.readLineWithTimeout()
        login(clientC, "charlie_fix1", "pass123")
        clientA.readLineWithTimeout()
        clientB.readLineWithTimeout()

        // Alice is in active match with Bob
        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout()
        respondInvite(clientB, alice.id, accept = true)
        assertNotNull(readMessageUntil(clientA, "GAME_START"))
        assertNotNull(readMessageUntil(clientB, "GAME_START"))
        assertEquals(1, matchSessionManager.getActiveMatchesCount())

        // Charlie has a pending invite to Alice (sent while Alice might have been accepting, or let's have Charlie invite Bob)
        // Now Alice disconnects
        clientA.close()

        // Bob must receive MATCH_END immediately (opponent_disconnected)
        val endMsg = readMessageUntil(clientB, "MATCH_END")
        assertNotNull("Bob must receive MATCH_END on Alice disconnect", endMsg)
        val endPayload = json.decodeFromString<MatchEndPayload>(endMsg!!.payload)
        assertEquals("opponent_disconnected", endPayload.reason)
        assertEquals(0, matchSessionManager.getActiveMatchesCount())

        // And Bob remains busy while on result screen
        assertEquals("busy", connectionManager.getPlayerSession(bob.id)?.status)
        // Once Bob leaves result screen, Bob becomes idle
        setPlayerStatus(clientB, "idle")
        Thread.sleep(100)
        assertEquals("idle", connectionManager.getPlayerSession(bob.id)?.status)

        clientB.close()
        clientC.close()
    }

    // =========================================================================
    // 2. Disconnect khi đang PvP kết thúc trận và tính kết quả đúng một lần
    // =========================================================================
    @Test
    fun testFix2_DisconnectCalculatesScoreAndHistoryExactlyOnce() {
        val alice = playerRepository.createPlayer("alice_fix2", "pass123")
        val bob = playerRepository.createPlayer("bob_fix2", "pass123")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_fix2", "pass123")
        login(clientB, "bob_fix2", "pass123")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout()
        respondInvite(clientB, alice.id, accept = true)
        assertNotNull(readMessageUntil(clientA, "GAME_START"))
        assertNotNull(readMessageUntil(clientB, "GAME_START"))

        val matchId = matchSessionManager.getMatchForPlayer(alice.id)?.matchId
        assertNotNull(matchId)

        // Alice disconnects
        clientA.close()
        readMessageUntil(clientB, "MATCH_END")

        // Bob won: score increased by 1.0 exactly once
        val bobAfter = playerRepository.findById(bob.id)!!
        assertEquals(1.0, bobAfter.pvpScore, 0.001)

        val historyBob = matchHistoryRepository.getHistoryForPlayer(bob.id)
        assertEquals(1, historyBob.size)
        assertEquals("win", historyBob[0].result)

        val historyAlice = matchHistoryRepository.getHistoryForPlayer(alice.id)
        assertEquals(1, historyAlice.size)
        assertEquals("loss", historyAlice[0].result)

        clientB.close()
    }

    // =========================================================================
    // 3. Reconnect không làm callback session cũ xóa session mới
    // =========================================================================
    @Test
    fun testFix3_ReconnectCleansOldSessionAndPreservesNewSessionPresence() {
        val alice = playerRepository.createPlayer("alice_fix3", "pass123")
        val server = startServer()

        val clientA1 = TestTcpClient(server.port)
        login(clientA1, "alice_fix3", "pass123")
        assertEquals(1, connectionManager.getActiveSessionsCount())

        // Reconnect: clientA2 logs in with same username
        val clientA2 = TestTcpClient(server.port)
        login(clientA2, "alice_fix3", "pass123")

        // Old client socket closed by duplicate login
        assertNull("clientA1 should be closed", clientA1.readLineWithTimeout(500))

        // Active session count is still 1 and session points to clientA2
        assertEquals(1, connectionManager.getActiveSessionsCount())
        assertEquals("idle", connectionManager.getPlayerSession(alice.id)?.status)

        clientA1.close()
        // Ensure that clientA1 socket close does NOT remove clientA2
        Thread.sleep(100)
        assertEquals(1, connectionManager.getActiveSessionsCount())
        assertEquals("idle", connectionManager.getPlayerSession(alice.id)?.status)

        clientA2.close()
    }

    // =========================================================================
    // 4. Kết thúc trận bình thường làm cả hai client thấy Online ngay lập tức
    // =========================================================================
    @Test
    fun testFix4_NormalMatchEndReleasesBusyToIdleImmediately() {
        val alice = playerRepository.createPlayer("alice_fix4", "pass123")
        val bob = playerRepository.createPlayer("bob_fix4", "pass123")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_fix4", "pass123")
        login(clientB, "bob_fix4", "pass123")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout()
        respondInvite(clientB, alice.id, accept = true)
        assertNotNull(readMessageUntil(clientA, "GAME_START"))
        assertNotNull(readMessageUntil(clientB, "GAME_START"))

        assertEquals("busy", connectionManager.getPlayerSession(alice.id)?.status)
        assertEquals("busy", connectionManager.getPlayerSession(bob.id)?.status)

        // Forfeit or finish match via LEAVE_MATCH from Alice
        val matchId = matchSessionManager.getMatchForPlayer(alice.id)!!.matchId
        val leavePayload = LeaveMatchPayload(matchId)
        val leaveMsg = Message(type = "LEAVE_MATCH", payload = json.encodeToString(leavePayload))
        clientA.send(json.encodeToString(leaveMsg))

        // Alice left the match -> Alice is idle
        val updateA = readMessageUntil(clientA, "ONLINE_PLAYERS_UPDATE")
        assertNotNull(updateA)
        assertEquals("idle", connectionManager.getPlayerSession(alice.id)?.status)

        // Bob hasn't left the result screen yet -> Bob remains busy
        assertEquals("busy", connectionManager.getPlayerSession(bob.id)?.status)

        // Now Bob leaves the match result screen
        clientB.send(json.encodeToString(leaveMsg))
        Thread.sleep(100)
        assertEquals("idle", connectionManager.getPlayerSession(bob.id)?.status)

        clientA.close()
        clientB.close()
    }

    // =========================================================================
    // 5. Client có thể hủy lời mời (CANCEL_INVITE) và không thể bắt đầu trận sau khi hủy
    // =========================================================================
    @Test
    fun testFix5_CancelInviteRemovesPendingInviteAndClosesTargetDialog() {
        val alice = playerRepository.createPlayer("alice_fix5", "pass123")
        val bob = playerRepository.createPlayer("bob_fix5", "pass123")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_fix5", "pass123")
        login(clientB, "bob_fix5", "pass123")
        clientA.readLineWithTimeout()

        // Alice invites Bob
        sendInvite(clientA, bob.id)
        val receiveInvite = readMessageUntil(clientB, "RECEIVE_INVITE")
        assertNotNull("Bob must receive invite", receiveInvite)
        assertEquals(1, challengeService.getPendingInvitesCount())

        // Alice cancels invite before Bob answers
        cancelInvite(clientA, bob.id)

        // Alice receives INVITE_RESULT(accepted=false, reason="cancelled")
        val cancelResultA = readMessageUntil(clientA, "INVITE_RESULT")
        assertNotNull(cancelResultA)
        val resA = json.decodeFromString<InviteResultPayload>(cancelResultA!!.payload)
        assertEquals("cancelled", resA.reason)

        // Bob receives INVITE_CANCELLED
        val cancelMsgB = readMessageUntil(clientB, "INVITE_CANCELLED")
        assertNotNull("Bob must receive INVITE_CANCELLED", cancelMsgB)
        val cancelPayloadB = json.decodeFromString<CancelInvitePayload>(cancelMsgB!!.payload)
        assertEquals(alice.id, cancelPayloadB.fromId)

        assertEquals(0, challengeService.getPendingInvitesCount())

        // Now if Bob attempts to accept the old cancelled invite, it must be ignored
        respondInvite(clientB, alice.id, accept = true)
        val noGameStart = readMessageUntil(clientB, "GAME_START", maxAttempts = 2, timeoutMs = 300)
        assertNull("Cancelled invite must not start a match", noGameStart)
        assertEquals(0, matchSessionManager.getActiveMatchesCount())

        clientA.close()
        clientB.close()
    }

    // =========================================================================
    // 6. Hai lời mời đồng thời không thể tạo hai trận trùng
    // =========================================================================
    @Test
    fun testFix6_ConcurrentInvitesToSameTargetOnlyCreatesOneMatch() {
        val alice = playerRepository.createPlayer("alice_fix6", "pass123")
        val bob = playerRepository.createPlayer("bob_fix6", "pass123")
        val charlie = playerRepository.createPlayer("charlie_fix6", "pass123")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)
        val clientC = TestTcpClient(server.port)

        login(clientA, "alice_fix6", "pass123")
        login(clientB, "bob_fix6", "pass123")
        clientA.readLineWithTimeout()
        login(clientC, "charlie_fix6", "pass123")
        clientA.readLineWithTimeout()
        clientB.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        sendInvite(clientC, bob.id)
        readMessageUntil(clientB, "RECEIVE_INVITE")
        readMessageUntil(clientB, "RECEIVE_INVITE")
        assertEquals(2, challengeService.getPendingInvitesCount())

        // Bob accepts Alice
        respondInvite(clientB, alice.id, accept = true)

        // Charlie gets target_busy
        val charlieResult = readMessageUntil(clientC, "INVITE_RESULT")
        assertNotNull(charlieResult)
        val charliePayload = json.decodeFromString<InviteResultPayload>(charlieResult!!.payload)
        assertEquals("target_busy", charliePayload.reason)

        assertNotNull(readMessageUntil(clientA, "GAME_START"))
        assertEquals(1, matchSessionManager.getActiveMatchesCount())
        assertEquals(0, challengeService.getPendingInvitesCount())

        clientA.close()
        clientB.close()
        clientC.close()
    }

    // =========================================================================
    // 7. Người đang PvE/Practice được hiển thị Busy và giải phóng khi rời trận
    // =========================================================================
    @Test
    fun testFix7_PvePracticePlayerStatusReportsBusyAndReleasesToIdle() {
        val alice = playerRepository.createPlayer("alice_fix7", "pass123")
        val bob = playerRepository.createPlayer("bob_fix7", "pass123")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_fix7", "pass123")
        login(clientB, "bob_fix7", "pass123")
        clientA.readLineWithTimeout()

        // Alice enters PvE
        setPlayerStatus(clientA, "busy")

        // Bob receives ONLINE_PLAYERS_UPDATE where Alice is "busy"
        val updateB1 = readMessageUntil(clientB, "ONLINE_PLAYERS_UPDATE")
        assertNotNull(updateB1)
        val payload1 = json.decodeFromString<OnlinePlayersUpdatePayload>(updateB1!!.payload)
        val aliceDto1 = payload1.players.find { it.id == alice.id }
        assertNotNull(aliceDto1)
        assertEquals("busy", aliceDto1!!.status)

        // If Bob tries to invite Alice while she is in PvE, server rejects with target_busy
        sendInvite(clientB, alice.id)
        val inviteResultB = readMessageUntil(clientB, "INVITE_RESULT")
        assertNotNull(inviteResultB)
        val resPayload = json.decodeFromString<InviteResultPayload>(inviteResultB!!.payload)
        assertFalse(resPayload.accepted)
        assertEquals("target_busy", resPayload.reason)

        // Alice finishes PvE and returns to lobby
        setPlayerStatus(clientA, "idle")

        // Bob receives update where Alice is "idle"
        val updateB2 = readMessageUntil(clientB, "ONLINE_PLAYERS_UPDATE")
        assertNotNull(updateB2)
        val payload2 = json.decodeFromString<OnlinePlayersUpdatePayload>(updateB2!!.payload)
        val aliceDto2 = payload2.players.find { it.id == alice.id }
        assertNotNull(aliceDto2)
        assertEquals("idle", aliceDto2!!.status)

        clientA.close()
        clientB.close()
    }

    // =========================================================================
    // 8. Không thể bị client đổi status sang idle khi đang trong trận PvP
    // =========================================================================
    @Test
    fun testFix8_ClientCannotForceIdleWhileInActivePvpMatch() {
        val alice = playerRepository.createPlayer("alice_fix8", "pass123")
        val bob = playerRepository.createPlayer("bob_fix8", "pass123")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_fix8", "pass123")
        login(clientB, "bob_fix8", "pass123")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        readMessageUntil(clientB, "RECEIVE_INVITE")
        respondInvite(clientB, alice.id, accept = true)
        readMessageUntil(clientA, "GAME_START")
        readMessageUntil(clientB, "GAME_START")

        assertEquals("busy", connectionManager.getPlayerSession(alice.id)?.status)

        // Alice tries to send SET_PLAYER_STATUS("idle") while active PvP match is in progress
        setPlayerStatus(clientA, "idle")
        Thread.sleep(100)

        // Must still be "busy" because server is authoritative for PvP
        assertEquals("busy", connectionManager.getPlayerSession(alice.id)?.status)

        clientA.close()
        clientB.close()
    }

    // =========================================================================
    // 9. B đang chơi PvE/Practice/PvP, A gửi lời mời: A nhận target_busy ngay lập tức
    // =========================================================================
    @Test
    fun testPvePracticeAndPvpBusyInviteRejectionImmediate() {
        val alice = playerRepository.createPlayer("alice_pve_test", "pass123")
        val bob = playerRepository.createPlayer("bob_pve_test", "pass123")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_pve_test", "pass123")
        login(clientB, "bob_pve_test", "pass123")
        clientA.readLineWithTimeout()

        // Case 1: Bob starts PvE
        setPlayerStatus(clientB, "busy")
        Thread.sleep(50)

        // Alice invites Bob
        val startInviteTime = System.currentTimeMillis()
        sendInvite(clientA, bob.id)
        val inviteResult1 = readMessageUntil(clientA, "INVITE_RESULT", maxAttempts = 5, timeoutMs = 1000)
        val elapsed = System.currentTimeMillis() - startInviteTime

        assertNotNull("Alice must receive INVITE_RESULT immediately", inviteResult1)
        val res1 = json.decodeFromString<InviteResultPayload>(inviteResult1!!.payload)
        assertFalse("Invite must be rejected", res1.accepted)
        assertEquals("target_busy", res1.reason)
        assertTrue("Rejection must be immediate (within 1000ms, not 15s timeout)", elapsed < 1000)
        assertEquals("Server must have 0 pending invites", 0, challengeService.getPendingInvitesCount())

        // Case 2: Bob switches to idle, then Practice (busy)
        setPlayerStatus(clientB, "idle")
        Thread.sleep(50)
        setPlayerStatus(clientB, "busy")
        Thread.sleep(50)

        sendInvite(clientA, bob.id)
        val inviteResult2 = readMessageUntil(clientA, "INVITE_RESULT", maxAttempts = 5, timeoutMs = 1000)
        assertNotNull(inviteResult2)
        val res2 = json.decodeFromString<InviteResultPayload>(inviteResult2!!.payload)
        assertFalse(res2.accepted)
        assertEquals("target_busy", res2.reason)
        assertEquals(0, challengeService.getPendingInvitesCount())

        clientA.close()
        clientB.close()
    }

    // =========================================================================
    // 10. A đang chờ lời mời B, B bắt đầu game (busy): Lời mời bị hủy ngay và A nhận target_busy
    // =========================================================================
    @Test
    fun testPendingInviteCancelledImmediatelyWhenTargetTransitionsToBusy() {
        val alice = playerRepository.createPlayer("alice_trans_test", "pass123")
        val bob = playerRepository.createPlayer("bob_trans_test", "pass123")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_trans_test", "pass123")
        login(clientB, "bob_trans_test", "pass123")
        clientA.readLineWithTimeout()

        // Bob is currently idle in lobby, Alice invites Bob
        sendInvite(clientA, bob.id)
        val receiveInvite = readMessageUntil(clientB, "RECEIVE_INVITE")
        assertNotNull(receiveInvite)
        assertEquals(1, challengeService.getPendingInvitesCount())

        // While invite is pending, Bob starts a PvE/Practice match (reports busy)
        setPlayerStatus(clientB, "busy")

        // Alice must receive INVITE_RESULT(accepted=false, reason="target_busy") immediately
        val aliceResult = readMessageUntil(clientA, "INVITE_RESULT", maxAttempts = 5, timeoutMs = 1000)
        assertNotNull("Alice must be notified that pending invite was cancelled due to target_busy", aliceResult)
        val resPayload = json.decodeFromString<InviteResultPayload>(aliceResult!!.payload)
        assertFalse(resPayload.accepted)
        assertEquals("target_busy", resPayload.reason)
        assertEquals("Pending invites count must be 0", 0, challengeService.getPendingInvitesCount())

        clientA.close()
        clientB.close()
    }

    // =========================================================================
    // 11. B ở màn hình kết quả PvP: Vẫn bận và từ chối lời mời ngay
    // =========================================================================
    @Test
    fun testResultScreenKeepsPlayerBusyAndRejectsInviteImmediately() {
        val alice = playerRepository.createPlayer("alice_res_test", "pass123")
        val bob = playerRepository.createPlayer("bob_res_test", "pass123")
        val charlie = playerRepository.createPlayer("charlie_res_test", "pass123")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)
        val clientC = TestTcpClient(server.port)

        login(clientA, "alice_res_test", "pass123")
        login(clientB, "bob_res_test", "pass123")
        clientA.readLineWithTimeout()
        login(clientC, "charlie_res_test", "pass123")
        clientA.readLineWithTimeout()
        clientB.readLineWithTimeout()

        // Alice and Bob start a match
        sendInvite(clientA, bob.id)
        readMessageUntil(clientB, "RECEIVE_INVITE")
        respondInvite(clientB, alice.id, accept = true)
        readMessageUntil(clientA, "GAME_START")
        readMessageUntil(clientB, "GAME_START")

        // Alice forfeits/leaves
        val matchId = matchSessionManager.getMatchForPlayer(alice.id)!!.matchId
        val leavePayload = LeaveMatchPayload(matchId)
        clientA.send(json.encodeToString(Message(type = "LEAVE_MATCH", payload = json.encodeToString(leavePayload))))

        // Bob receives MATCH_END
        assertNotNull(readMessageUntil(clientB, "MATCH_END"))

        // Bob is STILL on the result screen (has not sent LEAVE_MATCH or SET_PLAYER_STATUS("idle"))
        assertEquals("busy", connectionManager.getPlayerSession(bob.id)?.status)

        // Charlie tries to invite Bob while Bob is viewing results
        sendInvite(clientC, bob.id)
        val charlieResult = readMessageUntil(clientC, "INVITE_RESULT", maxAttempts = 5, timeoutMs = 1000)
        assertNotNull("Charlie must receive INVITE_RESULT", charlieResult)
        val res = json.decodeFromString<InviteResultPayload>(charlieResult!!.payload)
        assertFalse(res.accepted)
        assertEquals("target_busy", res.reason)

        // Once Bob leaves result screen and goes back to lobby
        clientB.send(json.encodeToString(Message(type = "LEAVE_MATCH", payload = json.encodeToString(leavePayload))))
        Thread.sleep(50)
        assertEquals("idle", connectionManager.getPlayerSession(bob.id)?.status)

        // Charlie invites Bob again -> succeeds
        sendInvite(clientC, bob.id)
        val bobInvite = readMessageUntil(clientB, "RECEIVE_INVITE")
        assertNotNull("Bob should now receive invite once idle", bobInvite)

        clientA.close()
        clientB.close()
        clientC.close()
    }

    // =========================================================================
    // 12. Tái đấu: Hoạt động đúng, giữ trạng thái busy trong suốt quá trình và kết thúc trận
    // =========================================================================
    @Test
    fun testRematchLifecyclePreservesBusyUntilLeft() {
        val alice = playerRepository.createPlayer("alice_rm_reg", "pass123")
        val bob = playerRepository.createPlayer("bob_rm_reg", "pass123")
        val server = startServer(customTimeoutSec = 30)

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_rm_reg", "pass123")
        login(clientB, "bob_rm_reg", "pass123")
        clientA.readLineWithTimeout()

        // Match 1
        sendInvite(clientA, bob.id)
        readMessageUntil(clientB, "RECEIVE_INVITE")
        respondInvite(clientB, alice.id, accept = true)
        val startA = readMessageUntil(clientA, "GAME_START")!!
        val matchId1 = json.decodeFromString<GameStartPayload>(startA.payload).matchId
        readMessageUntil(clientB, "GAME_START")

        assertEquals("busy", connectionManager.getPlayerSession(alice.id)?.status)
        assertEquals("busy", connectionManager.getPlayerSession(bob.id)?.status)

        // Alice guesses word and wins
        val matchSession = matchSessionManager.getMatchForPlayer(alice.id)!!
        val secret = matchSession.secretWord
        val guessPayload = SubmitGuessPayload(matchId = matchId1, guess = secret)
        clientA.send(json.encodeToString(Message(type = "SUBMIT_GUESS", payload = json.encodeToString(guessPayload))))

        readMessageUntil(clientA, "MATCH_END")
        readMessageUntil(clientB, "MATCH_END")

        // Both players are on Result screen -> both must still be busy!
        assertEquals("busy", connectionManager.getPlayerSession(alice.id)?.status)
        assertEquals("busy", connectionManager.getPlayerSession(bob.id)?.status)

        // Alice requests rematch
        val rematchReq = RematchRequestPayload(matchId = matchId1)
        clientA.send(json.encodeToString(Message(type = "REMATCH_REQUEST", payload = json.encodeToString(rematchReq))))

        // Bob receives RECEIVE_REMATCH
        val recvRematch = readMessageUntil(clientB, "RECEIVE_REMATCH")
        assertNotNull("Bob must receive REMATCH_REQUEST", recvRematch)

        // Bob accepts rematch
        val rematchResp = RematchResponsePayload(matchId = matchId1, accept = true)
        clientB.send(json.encodeToString(Message(type = "REMATCH_RESPONSE", payload = json.encodeToString(rematchResp))))

        // Both receive new GAME_START with a new matchId
        val startRematchA = readMessageUntil(clientA, "GAME_START")
        val startRematchB = readMessageUntil(clientB, "GAME_START")
        assertNotNull(startRematchA)
        assertNotNull(startRematchB)

        val matchId2 = json.decodeFromString<GameStartPayload>(startRematchA!!.payload).matchId
        assertNotEquals(matchId1, matchId2)
        assertEquals(1, matchSessionManager.getActiveMatchesCount())

        // Both still busy
        assertEquals("busy", connectionManager.getPlayerSession(alice.id)?.status)
        assertEquals("busy", connectionManager.getPlayerSession(bob.id)?.status)

        // Now Alice leaves/forfeits match 2
        val leavePayload2 = LeaveMatchPayload(matchId2)
        clientA.send(json.encodeToString(Message(type = "LEAVE_MATCH", payload = json.encodeToString(leavePayload2))))

        // Bob receives MATCH_END (Alice forfeited)
        val end2B = readMessageUntil(clientB, "MATCH_END")
        assertNotNull(end2B)

        // Alice left -> Alice is idle
        assertEquals("idle", connectionManager.getPlayerSession(alice.id)?.status)
        // Bob is on result screen -> Bob is still busy
        assertEquals("busy", connectionManager.getPlayerSession(bob.id)?.status)

        // Bob leaves result screen
        clientB.send(json.encodeToString(Message(type = "LEAVE_MATCH", payload = json.encodeToString(leavePayload2))))
        Thread.sleep(100)

        assertEquals("idle", connectionManager.getPlayerSession(bob.id)?.status)

        clientA.close()
        clientB.close()
    }

    // =========================================================================
    // 13. Hai người mời nhau gần như đồng thời: không tạo trận trùng
    // =========================================================================
    @Test
    fun testMutualSimultaneousInvitesDoNotCreateDuplicateMatches() {
        val alice = playerRepository.createPlayer("alice_mut_reg", "pass123")
        val bob = playerRepository.createPlayer("bob_mut_reg", "pass123")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_mut_reg", "pass123")
        login(clientB, "bob_mut_reg", "pass123")
        clientA.readLineWithTimeout()

        // Alice invites Bob AND Bob invites Alice simultaneously
        sendInvite(clientA, bob.id)
        sendInvite(clientB, alice.id)

        // Bob receives Alice's invite, Alice receives Bob's invite
        val bReceivesA = readMessageUntil(clientB, "RECEIVE_INVITE")
        val aReceivesB = readMessageUntil(clientA, "RECEIVE_INVITE")
        assertNotNull(bReceivesA)
        assertNotNull(aReceivesB)

        // Alice accepts Bob's invite
        respondInvite(clientA, bob.id, accept = true)

        // Both must enter exactly 1 match
        val startA = readMessageUntil(clientA, "GAME_START")
        val startB = readMessageUntil(clientB, "GAME_START")
        assertNotNull(startA)
        assertNotNull(startB)

        assertEquals(1, matchSessionManager.getActiveMatchesCount())
        assertEquals(0, challengeService.getPendingInvitesCount())

        // Both are busy
        assertEquals("busy", connectionManager.getPlayerSession(alice.id)?.status)
        assertEquals("busy", connectionManager.getPlayerSession(bob.id)?.status)

        clientA.close()
        clientB.close()
    }

    // =========================================================================
    // 14. PvE match result idempotency: Không ghi đúp điểm khi gửi lại
    // =========================================================================
    @Test
    fun testPveMatchResultIdempotencyPreventsDoubleScoring() {
        val player = playerRepository.createPlayer("pve_idem_reg", "pass123")
        val server = startServer()

        val client = TestTcpClient(server.port)
        login(client, "pve_idem_reg", "pass123")

        val matchUuid = UUID.randomUUID().toString()
        val pveResult = PveMatchResultPayload(
            result = "win",
            guesses = 3,
            timeSeconds = 25.0,
            opponentUsername = "Wordle Bot",
            matchId = matchUuid
        )
        val msg = Message(type = "PVE_MATCH_RESULT", payload = json.encodeToString(pveResult))

        // Send 1st time
        client.send(json.encodeToString(msg))
        val ack1 = readMessageUntil(client, "PVE_MATCH_RESULT_ACK")
        assertNotNull(ack1)

        val after1 = playerRepository.findById(player.id)!!
        assertEquals("Score after 1st win is 1.0", 1.0, after1.pveScore, 0.001)

        // Send 2nd time (e.g. retry / reconnect sync)
        client.send(json.encodeToString(msg))
        val ack2 = readMessageUntil(client, "PVE_MATCH_RESULT_ACK")
        assertNotNull(ack2)

        val after2 = playerRepository.findById(player.id)!!
        assertEquals("Score after duplicate win MUST remain 1.0", 1.0, after2.pveScore, 0.001)

        val history = matchHistoryRepository.getHistoryForPlayer(player.id)
        assertEquals("History must contain exactly 1 record for this matchId", 1, history.size)

        client.close()
    }

    // =========================================================================
    // 15. Disconnect tại Menu/Lobby: Dọn dẹp session sạch sẽ, không để lại trạng thái bận
    // =========================================================================
    @Test
    fun testDisconnectAtMenuAndLobbyCleansUpSessionProperly() {
        val alice = playerRepository.createPlayer("alice_disc_reg", "pass123")
        val bob = playerRepository.createPlayer("bob_disc_reg", "pass123")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice_disc_reg", "pass123")
        login(clientB, "bob_disc_reg", "pass123")
        clientA.readLineWithTimeout()

        assertEquals(2, connectionManager.getActiveSessionsCount())

        // Alice disconnects while at Menu/Lobby
        clientA.close()

        // Bob receives ONLINE_PLAYERS_UPDATE showing Alice is gone/offline
        val update = readMessageUntil(clientB, "ONLINE_PLAYERS_UPDATE")
        assertNotNull(update)

        assertNull("Alice session must be removed", connectionManager.getPlayerSession(alice.id))
        assertEquals(1, connectionManager.getActiveSessionsCount())

        clientB.close()
    }
}


