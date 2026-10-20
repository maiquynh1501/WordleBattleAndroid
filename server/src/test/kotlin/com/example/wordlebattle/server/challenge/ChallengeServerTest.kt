package com.example.wordlebattle.server.challenge

import com.example.wordlebattle.server.auth.AuthService
import com.example.wordlebattle.server.auth.LoginRequestPayload
import com.example.wordlebattle.server.db.DatabaseFactory
import com.example.wordlebattle.server.db.PostgresPlayerRepository
import com.example.wordlebattle.server.network.ClientConnection
import com.example.wordlebattle.server.network.ConnectionManager
import com.example.wordlebattle.server.network.MessageRouter
import com.example.wordlebattle.server.protocol.*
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

class ChallengeServerTest {

    private lateinit var playerRepository: PostgresPlayerRepository
    private lateinit var authService: AuthService
    private lateinit var connectionManager: ConnectionManager
    private lateinit var challengeService: ChallengeService
    private val json = Json { ignoreUnknownKeys = true }

    private var testServer: TestTcpServer? = null

    class TestTcpServer(
        authService: AuthService,
        connectionManager: ConnectionManager,
        challengeService: ChallengeService
    ) {
        val serverSocket = ServerSocket(0)
        val port: Int = serverSocket.localPort
        private val router = MessageRouter(authService, connectionManager, challengeService)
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
        DatabaseFactory.init("jdbc:h2:mem:challenge_db_${System.currentTimeMillis()};DB_CLOSE_DELAY=-1")
        playerRepository = PostgresPlayerRepository()
        authService = AuthService(playerRepository)
        connectionManager = ConnectionManager()
        challengeService = ChallengeService(connectionManager)
    }

    @After
    fun tearDown() {
        testServer?.stop()
    }

    private fun startServer(): TestTcpServer {
        val server = TestTcpServer(authService, connectionManager, challengeService)
        testServer = server
        return server
    }

    private fun login(client: TestTcpClient, username: String, pass: String) {
        val req = LoginRequestPayload(username, pass)
        val msg = Message(type = "LOGIN", payload = json.encodeToString(req))
        client.send(json.encodeToString(msg))
        // Consume LOGIN_RESPONSE and initial ONLINE_PLAYERS_UPDATE
        assertNotNull(client.readLineWithTimeout())
        assertNotNull(client.readLineWithTimeout())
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

    @Test
    fun test1_AInviteBOnlineIdle_BReceivesInvitation() {
        // CASE 1: A invite B online idle -> B nhận invitation
        val alice = playerRepository.createPlayer("alice", "pass123")
        val bob = playerRepository.createPlayer("bob", "pass456")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice", "pass123")
        login(clientB, "bob", "pass456")
        // clientA consumes the online update caused by bob logging in
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)

        val inviteLine = clientB.readLineWithTimeout()
        assertNotNull("B must receive invitation", inviteLine)
        val inviteMsg = json.decodeFromString<Message>(inviteLine!!)
        assertEquals("RECEIVE_INVITE", inviteMsg.type)

        val invitePayload = json.decodeFromString<ReceiveInvitePayload>(inviteMsg.payload)
        assertEquals(alice.id, invitePayload.fromId)
        assertEquals("alice", invitePayload.fromUsername)
        assertEquals(0.0, invitePayload.fromScore, 0.001)

        clientA.close()
        clientB.close()
    }

    @Test
    fun test2_BReject_AReceivesRejected() {
        // CASE 2: B reject -> A nhận rejected
        val alice = playerRepository.createPlayer("alice", "pass123")
        val bob = playerRepository.createPlayer("bob", "pass456")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice", "pass123")
        login(clientB, "bob", "pass456")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout() // B receives RECEIVE_INVITE

        respondInvite(clientB, alice.id, accept = false)

        val resultLine = clientA.readLineWithTimeout()
        assertNotNull("A must receive INVITE_RESULT", resultLine)
        val resultMsg = json.decodeFromString<Message>(resultLine!!)
        assertEquals("INVITE_RESULT", resultMsg.type)

        val resultPayload = json.decodeFromString<InviteResultPayload>(resultMsg.payload)
        assertEquals(bob.id, resultPayload.targetId)
        assertFalse(resultPayload.accepted)
        assertEquals("rejected", resultPayload.reason)

        assertEquals("idle", connectionManager.getPlayerSession(alice.id)?.status)
        assertEquals("idle", connectionManager.getPlayerSession(bob.id)?.status)

        clientA.close()
        clientB.close()
    }

    @Test
    fun test3_BAccept_BothReceiveMatchReadyWithSameMatchId() {
        // CASE 3: B accept -> A và B nhận MATCH_READY cùng matchId
        val alice = playerRepository.createPlayer("alice", "pass123")
        val bob = playerRepository.createPlayer("bob", "pass456")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice", "pass123")
        login(clientB, "bob", "pass456")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout() // B receives RECEIVE_INVITE

        respondInvite(clientB, alice.id, accept = true)

        // Read messages for A (A gets ONLINE_PLAYERS_UPDATE and MATCH_READY)
        val line1A = clientA.readLineWithTimeout()
        val line2A = clientA.readLineWithTimeout()
        assertNotNull(line1A)
        assertNotNull(line2A)

        val msg1A = json.decodeFromString<Message>(line1A!!)
        val msg2A = json.decodeFromString<Message>(line2A!!)

        val matchReadyA = if (msg1A.type == "MATCH_READY") msg1A else msg2A
        assertEquals("MATCH_READY", matchReadyA.type)
        val payloadA = json.decodeFromString<MatchReadyPayload>(matchReadyA.payload)
        assertEquals(bob.id, payloadA.opponent.id)
        assertEquals("bob", payloadA.opponent.username)

        // Read messages for B (B gets ONLINE_PLAYERS_UPDATE and MATCH_READY)
        val line1B = clientB.readLineWithTimeout()
        val line2B = clientB.readLineWithTimeout()
        assertNotNull(line1B)
        assertNotNull(line2B)

        val msg1B = json.decodeFromString<Message>(line1B!!)
        val msg2B = json.decodeFromString<Message>(line2B!!)

        val matchReadyB = if (msg1B.type == "MATCH_READY") msg1B else msg2B
        assertEquals("MATCH_READY", matchReadyB.type)
        val payloadB = json.decodeFromString<MatchReadyPayload>(matchReadyB.payload)
        assertEquals(alice.id, payloadB.opponent.id)
        assertEquals("alice", payloadB.opponent.username)

        // Same matchId
        assertEquals(payloadA.matchId, payloadB.matchId)

        // Both are now "busy"
        assertEquals("busy", connectionManager.getPlayerSession(alice.id)?.status)
        assertEquals("busy", connectionManager.getPlayerSession(bob.id)?.status)

        clientA.close()
        clientB.close()
    }

    @Test
    fun test4_AInviteOfflinePlayer_Error() {
        // CASE 4: A invite player offline -> reject/error
        playerRepository.createPlayer("alice", "pass123")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        login(clientA, "alice", "pass123")

        sendInvite(clientA, "offline-target-id")

        val resultLine = clientA.readLineWithTimeout()
        assertNotNull(resultLine)
        val resultMsg = json.decodeFromString<Message>(resultLine!!)
        assertEquals("INVITE_RESULT", resultMsg.type)

        val payload = json.decodeFromString<InviteResultPayload>(resultMsg.payload)
        assertEquals("offline-target-id", payload.targetId)
        assertFalse(payload.accepted)
        assertEquals("target_offline", payload.reason)

        clientA.close()
    }

    @Test
    fun test5_AInviteSelf_Error() {
        // CASE 5: A invite chính mình -> reject/error
        val alice = playerRepository.createPlayer("alice", "pass123")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        login(clientA, "alice", "pass123")

        sendInvite(clientA, alice.id)

        val resultLine = clientA.readLineWithTimeout()
        assertNotNull(resultLine)
        val resultMsg = json.decodeFromString<Message>(resultLine!!)
        assertEquals("INVITE_RESULT", resultMsg.type)

        val payload = json.decodeFromString<InviteResultPayload>(resultMsg.payload)
        assertEquals(alice.id, payload.targetId)
        assertFalse(payload.accepted)
        assertEquals("cannot_invite_self", payload.reason)

        clientA.close()
    }

    @Test
    fun test6_AIsBusy_CannotInvite() {
        // CASE 6: A đang BUSY -> không được invite
        val alice = playerRepository.createPlayer("alice", "pass123")
        val bob = playerRepository.createPlayer("bob", "pass456")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice", "pass123")
        login(clientB, "bob", "pass456")
        clientA.readLineWithTimeout()

        // Set Alice status to busy
        connectionManager.setPlayerStatus(alice.id, "busy")

        sendInvite(clientA, bob.id)

        val resultLine = clientA.readLineWithTimeout()
        assertNotNull(resultLine)
        val resultMsg = json.decodeFromString<Message>(resultLine!!)
        assertEquals("INVITE_RESULT", resultMsg.type)

        val payload = json.decodeFromString<InviteResultPayload>(resultMsg.payload)
        assertFalse(payload.accepted)
        assertEquals("player_busy", payload.reason)

        clientA.close()
        clientB.close()
    }

    @Test
    fun test7_BIsBusy_CannotInvite() {
        // CASE 7: B đang BUSY -> không được invite
        val alice = playerRepository.createPlayer("alice", "pass123")
        val bob = playerRepository.createPlayer("bob", "pass456")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice", "pass123")
        login(clientB, "bob", "pass456")
        clientA.readLineWithTimeout()

        // Set Bob status to busy
        connectionManager.setPlayerStatus(bob.id, "busy")

        sendInvite(clientA, bob.id)

        val resultLine = clientA.readLineWithTimeout()
        assertNotNull(resultLine)
        val resultMsg = json.decodeFromString<Message>(resultLine!!)
        assertEquals("INVITE_RESULT", resultMsg.type)

        val payload = json.decodeFromString<InviteResultPayload>(resultMsg.payload)
        assertFalse(payload.accepted)
        assertEquals("target_busy", payload.reason)

        clientA.close()
        clientB.close()
    }

    @Test
    fun test8_BDisconnectsBeforeRespond_InvitationCleanedUpAndANotified() {
        // CASE 8: B disconnect trước khi respond -> invitation được cleanup và A nhận kết quả phù hợp
        val alice = playerRepository.createPlayer("alice", "pass123")
        val bob = playerRepository.createPlayer("bob", "pass456")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice", "pass123")
        login(clientB, "bob", "pass456")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout() // B receives RECEIVE_INVITE

        assertEquals(1, challengeService.getPendingInvitesCount())

        // B disconnects
        clientB.close()

        val line1 = clientA.readLineWithTimeout()
        val line2 = clientA.readLineWithTimeout()
        assertNotNull(line1)
        assertNotNull(line2)

        val msg1 = json.decodeFromString<Message>(line1!!)
        val msg2 = json.decodeFromString<Message>(line2!!)
        val inviteResult = if (msg1.type == "INVITE_RESULT") msg1 else msg2

        assertEquals("INVITE_RESULT", inviteResult.type)
        val payload = json.decodeFromString<InviteResultPayload>(inviteResult.payload)
        assertEquals(bob.id, payload.targetId)
        assertFalse(payload.accepted)
        assertEquals("target_disconnected", payload.reason)

        assertEquals(0, challengeService.getPendingInvitesCount())

        clientA.close()
    }

    @Test
    fun test9_ADisconnectsWhileInvitePending_InvitationCleanedUp() {
        // CASE 9: A disconnect khi invitation pending -> invitation được cleanup
        val alice = playerRepository.createPlayer("alice", "pass123")
        val bob = playerRepository.createPlayer("bob", "pass456")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        login(clientA, "alice", "pass123")
        login(clientB, "bob", "pass456")
        clientA.readLineWithTimeout()

        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout() // B receives RECEIVE_INVITE

        assertEquals(1, challengeService.getPendingInvitesCount())

        // A disconnects
        clientA.close()

        // Give server brief moment to handle disconnect
        clientB.readLineWithTimeout() // online update without Alice

        assertEquals(0, challengeService.getPendingInvitesCount())

        // B attempts to respond to now-gone invite
        respondInvite(clientB, alice.id, accept = true)
        assertEquals("idle", connectionManager.getPlayerSession(bob.id)?.status)

        clientB.close()
    }

    @Test
    fun test10_TwoInvitesToSameTarget_DeterministicResolution() {
        // CASE 10: Hai invitation cùng lúc tới cùng B -> server xử lý deterministic, không tạo hai match với B
        val alice = playerRepository.createPlayer("alice", "pass123")
        val bob = playerRepository.createPlayer("bob", "pass456")
        val charlie = playerRepository.createPlayer("charlie", "pass789")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)
        val clientC = TestTcpClient(server.port)

        login(clientA, "alice", "pass123")
        login(clientB, "bob", "pass456")
        clientA.readLineWithTimeout()
        login(clientC, "charlie", "pass789")
        clientA.readLineWithTimeout()
        clientB.readLineWithTimeout()

        // Alice invites Bob
        sendInvite(clientA, bob.id)
        clientB.readLineWithTimeout() // B receives invite from Alice

        // Charlie invites Bob
        sendInvite(clientC, bob.id)
        clientB.readLineWithTimeout() // B receives invite from Charlie

        assertEquals(2, challengeService.getPendingInvitesCount())

        // Bob accepts Alice
        respondInvite(clientB, alice.id, accept = true)

        // Charlie should receive INVITE_RESULT with target_busy
        var charlieReceivedTargetBusy = false
        for (i in 0 until 3) {
            val line = clientC.readLineWithTimeout(500) ?: break
            val msg = json.decodeFromString<Message>(line)
            if (msg.type == "INVITE_RESULT") {
                val p = json.decodeFromString<InviteResultPayload>(msg.payload)
                if (p.targetId == bob.id && !p.accepted && p.reason == "target_busy") {
                    charlieReceivedTargetBusy = true
                }
            }
        }
        assertTrue("Charlie must be notified target is busy", charlieReceivedTargetBusy)

        // All pending invites involving B are cleaned up
        assertEquals(0, challengeService.getPendingInvitesCount())

        // Bob is busy, Alice is busy, Charlie is idle
        assertEquals("busy", connectionManager.getPlayerSession(alice.id)?.status)
        assertEquals("busy", connectionManager.getPlayerSession(bob.id)?.status)
        assertEquals("idle", connectionManager.getPlayerSession(charlie.id)?.status)

        clientA.close()
        clientB.close()
        clientC.close()
    }

    @Test
    fun test11_CannotAcceptExpiredOrProcessedInvitation() {
        // CASE 11: Không được chấp nhận một invitation đã hết/đã xử lý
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

        // First accept succeeds
        respondInvite(clientB, alice.id, accept = true)
        clientA.readLineWithTimeout() // online update
        clientA.readLineWithTimeout() // match ready
        clientB.readLineWithTimeout() // online update
        clientB.readLineWithTimeout() // match ready

        // Second accept of same invite
        respondInvite(clientB, alice.id, accept = true)

        // Ensure no new match or crash
        assertEquals("busy", connectionManager.getPlayerSession(alice.id)?.status)
        assertEquals("busy", connectionManager.getPlayerSession(bob.id)?.status)

        clientA.close()
        clientB.close()
    }

    @Test
    fun test12_NoSecretWordInChallengePhase() {
        // CASE 12: Không tạo secretWord trong Challenge phase
        val matchFields = MatchReadyPayload::class.java.declaredFields.map { it.name }
        assertFalse("MatchReadyPayload must not contain secretWord", matchFields.contains("secretWord"))
        assertFalse("MatchReadyPayload must not contain secret_word", matchFields.contains("secret_word"))

        val opponentFields = OpponentDto::class.java.declaredFields.map { it.name }
        assertFalse("OpponentDto must not contain secretWord", opponentFields.contains("secretWord"))
        assertFalse("OpponentDto must not contain secret_word", opponentFields.contains("secret_word"))

        val sampleMatch = MatchReadyPayload(
            matchId = "test-match",
            opponent = OpponentDto(id = "opp-id", username = "opp", totalScore = 5.0)
        )
        val rawJson = json.encodeToString(sampleMatch)
        assertFalse("Serialized JSON must not contain secretWord", rawJson.contains("secretWord", ignoreCase = true))
    }

    @Test
    fun test13_OnlinePresenceAndChallengeIndependentOfScreen() {
        val alice = playerRepository.createPlayer("alice_screen", "pass123")
        val bob = playerRepository.createPlayer("bob_screen", "pass456")
        val server = startServer()

        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        // 1. Connect & Login A
        val reqA = LoginRequestPayload("alice_screen", "pass123")
        clientA.send(json.encodeToString(Message("LOGIN", json.encodeToString(reqA))))
        val respA = clientA.readLineWithTimeout(1000) // LOGIN_RESPONSE
        assertNotNull(respA)
        val updateA1 = clientA.readLineWithTimeout(1000) // initial ONLINE_PLAYERS_UPDATE
        assertNotNull(updateA1)

        // 2. Connect & Login B (B has active authenticated connection, without any screen concept)
        val reqB = LoginRequestPayload("bob_screen", "pass456")
        clientB.send(json.encodeToString(Message("LOGIN", json.encodeToString(reqB))))
        val respB = clientB.readLineWithTimeout(1000) // LOGIN_RESPONSE
        assertNotNull(respB)
        val updateB = clientB.readLineWithTimeout(1000) // initial ONLINE_PLAYERS_UPDATE for B
        assertNotNull(updateB)

        // 3. A receives broadcast ONLINE_PLAYERS_UPDATE containing B
        val aUpdateLine = clientA.readLineWithTimeout(1000)
        assertNotNull("A must receive ONLINE_PLAYERS_UPDATE containing B", aUpdateLine)
        val aUpdateMsg = json.decodeFromString<Message>(aUpdateLine!!)
        assertEquals("ONLINE_PLAYERS_UPDATE", aUpdateMsg.type)
        val aUpdatePayload = json.decodeFromString<OnlinePlayersUpdatePayload>(aUpdateMsg.payload)
        assertTrue("A must see B in online players", aUpdatePayload.players.any { it.id == bob.id })

        // 4. A SEND_INVITE B
        sendInvite(clientA, bob.id)

        // 5. B receives RECEIVE_INVITE
        val bInviteLine = clientB.readLineWithTimeout(1000)
        assertNotNull("B must receive RECEIVE_INVITE", bInviteLine)
        val bInviteMsg = json.decodeFromString<Message>(bInviteLine!!)
        assertEquals("RECEIVE_INVITE", bInviteMsg.type)
        val bInvitePayload = json.decodeFromString<ReceiveInvitePayload>(bInviteMsg.payload)
        assertEquals(alice.id, bInvitePayload.fromId)

        // 6. B disconnects
        clientB.close()

        // 7. A receives ONLINE_PLAYERS_UPDATE where B is no longer present
        var bRemovedFromA = false
        for (i in 0 until 5) {
            val line = clientA.readLineWithTimeout(1000) ?: break
            val msg = json.decodeFromString<Message>(line)
            if (msg.type == "ONLINE_PLAYERS_UPDATE") {
                val update = json.decodeFromString<OnlinePlayersUpdatePayload>(msg.payload)
                if (update.players.none { it.id == bob.id }) {
                    bRemovedFromA = true
                    break
                }
            }
        }
        assertTrue("A must receive ONLINE_PLAYERS_UPDATE without B after B disconnects", bRemovedFromA)

        clientA.close()
    }
}
