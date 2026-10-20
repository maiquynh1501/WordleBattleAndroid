package com.example.wordlebattle.server.presence

import com.example.wordlebattle.server.auth.AuthService
import com.example.wordlebattle.server.auth.LoginRequestPayload
import com.example.wordlebattle.server.db.DatabaseFactory
import com.example.wordlebattle.server.db.PostgresPlayerRepository
import com.example.wordlebattle.server.network.ClientConnection
import com.example.wordlebattle.server.network.ConnectionManager
import com.example.wordlebattle.server.network.MessageRouter
import com.example.wordlebattle.server.protocol.Message
import com.example.wordlebattle.server.protocol.OnlinePlayerDto
import com.example.wordlebattle.server.protocol.OnlinePlayersUpdatePayload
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

class PresenceServerTest {

    private lateinit var playerRepository: PostgresPlayerRepository
    private lateinit var authService: AuthService
    private lateinit var connectionManager: ConnectionManager
    private val json = Json { ignoreUnknownKeys = true }

    private var testServer: TestTcpServer? = null

    class TestTcpServer(
        val authService: AuthService,
        val connectionManager: ConnectionManager,
        val playerRepository: PostgresPlayerRepository? = null
    ) {
        val serverSocket = ServerSocket(0)
        val port: Int = serverSocket.localPort
        private val router = MessageRouter(
            authService = authService,
            connectionManager = connectionManager,
            playerRepository = playerRepository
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
        DatabaseFactory.init("jdbc:h2:mem:presence_db_${System.currentTimeMillis()};DB_CLOSE_DELAY=-1")
        playerRepository = PostgresPlayerRepository()
        authService = AuthService(playerRepository)
        connectionManager = ConnectionManager()
    }

    @After
    fun tearDown() {
        testServer?.stop()
    }

    private fun startServer(): TestTcpServer {
        val server = TestTcpServer(authService, connectionManager, playerRepository)
        testServer = server
        return server
    }

    private fun sendLogin(client: TestTcpClient, username: String, pass: String) {
        val req = LoginRequestPayload(username, pass)
        val msg = Message(type = "LOGIN", payload = json.encodeToString(req))
        client.send(json.encodeToString(msg))
    }

    @Test
    fun test1_PlayerALoginShowsOnlineIdle() {
        // TEST 1: Player A login -> A xuất hiện online -> status = idle
        val alice = playerRepository.createPlayer("alice", "pass123")
        val server = startServer()
        val clientA = TestTcpClient(server.port)

        sendLogin(clientA, "alice", "pass123")

        val loginResp = clientA.readLineWithTimeout()
        assertNotNull("Must receive LOGIN_RESPONSE", loginResp)

        val onlinePlayers = connectionManager.getAllOnlinePlayers()
        assertEquals(1, onlinePlayers.size)
        assertEquals(alice.id, onlinePlayers[0].id)
        assertEquals("alice", onlinePlayers[0].username)
        assertEquals("idle", onlinePlayers[0].status)
        assertEquals(0.0, onlinePlayers[0].totalScore, 0.001)

        clientA.close()
    }

    @Test
    fun test2_AAndBLoginOnlineListContainsBoth() {
        // TEST 2: A và B login -> online list chứa A + B
        val alice = playerRepository.createPlayer("alice", "pass123")
        val bob = playerRepository.createPlayer("bob", "pass456")
        val server = startServer()
        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        sendLogin(clientA, "alice", "pass123")
        assertNotNull(clientA.readLineWithTimeout()) // LOGIN_RESPONSE

        sendLogin(clientB, "bob", "pass456")
        assertNotNull(clientB.readLineWithTimeout()) // LOGIN_RESPONSE

        val onlinePlayers = connectionManager.getAllOnlinePlayers()
        assertEquals(2, onlinePlayers.size)
        val usernames = onlinePlayers.map { it.username }
        assertTrue(usernames.contains("alice"))
        assertTrue(usernames.contains("bob"))
        assertTrue(onlinePlayers.all { it.status == "idle" })

        clientA.close()
        clientB.close()
    }

    @Test
    fun test3_ALoginReceivesOnlinePlayersUpdate() {
        // TEST 3: A login -> A nhận ONLINE_PLAYERS_UPDATE
        playerRepository.createPlayer("alice", "pass123")
        val server = startServer()
        val clientA = TestTcpClient(server.port)

        sendLogin(clientA, "alice", "pass123")

        val loginRespLine = clientA.readLineWithTimeout()
        assertNotNull("Client A must receive LOGIN_RESPONSE", loginRespLine)
        val loginMsg = json.decodeFromString<Message>(loginRespLine!!)
        assertEquals("LOGIN_RESPONSE", loginMsg.type)

        val updateLine = clientA.readLineWithTimeout()
        assertNotNull("Client A must receive ONLINE_PLAYERS_UPDATE", updateLine)
        val updateMsg = json.decodeFromString<Message>(updateLine!!)
        assertEquals("ONLINE_PLAYERS_UPDATE", updateMsg.type)

        val updatePayload = json.decodeFromString<OnlinePlayersUpdatePayload>(updateMsg.payload)
        assertEquals(1, updatePayload.players.size)
        assertEquals("alice", updatePayload.players[0].username)
        assertEquals("idle", updatePayload.players[0].status)

        clientA.close()
    }

    @Test
    fun test4_BLoginAfterAReceivesUpdatedListBothAAndB() {
        // TEST 4: B login sau A -> A nhận danh sách mới có A + B -> B cũng nhận danh sách hiện tại có A + B
        playerRepository.createPlayer("alice", "pass123")
        playerRepository.createPlayer("bob", "pass456")
        val server = startServer()
        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        // 1. A login
        sendLogin(clientA, "alice", "pass123")
        assertNotNull(clientA.readLineWithTimeout()) // A LOGIN_RESPONSE
        assertNotNull(clientA.readLineWithTimeout()) // A initial ONLINE_PLAYERS_UPDATE [alice]

        // 2. B login sau A
        sendLogin(clientB, "bob", "pass456")
        val bLoginResp = clientB.readLineWithTimeout()
        assertNotNull("B must receive LOGIN_RESPONSE", bLoginResp)
        val bUpdateLine = clientB.readLineWithTimeout()
        assertNotNull("B must receive ONLINE_PLAYERS_UPDATE", bUpdateLine)

        val bUpdateMsg = json.decodeFromString<Message>(bUpdateLine!!)
        assertEquals("ONLINE_PLAYERS_UPDATE", bUpdateMsg.type)
        val bPayload = json.decodeFromString<OnlinePlayersUpdatePayload>(bUpdateMsg.payload)
        assertEquals(2, bPayload.players.size)
        val bUsernames = bPayload.players.map { it.username }
        assertTrue(bUsernames.contains("alice"))
        assertTrue(bUsernames.contains("bob"))

        // 3. A also receives broadcast update with A + B
        val aBroadcastLine = clientA.readLineWithTimeout()
        assertNotNull("A must receive broadcast ONLINE_PLAYERS_UPDATE", aBroadcastLine)
        val aUpdateMsg = json.decodeFromString<Message>(aBroadcastLine!!)
        assertEquals("ONLINE_PLAYERS_UPDATE", aUpdateMsg.type)
        val aPayload = json.decodeFromString<OnlinePlayersUpdatePayload>(aUpdateMsg.payload)
        assertEquals(2, aPayload.players.size)
        val aUsernames = aPayload.players.map { it.username }
        assertTrue(aUsernames.contains("alice"))
        assertTrue(aUsernames.contains("bob"))

        clientA.close()
        clientB.close()
    }

    @Test
    fun test5_BDisconnectRemovedFromListAndAReceivesOnlyA() {
        // TEST 5: B disconnect -> B bị remove khỏi online list -> A nhận danh sách mới chỉ còn A
        playerRepository.createPlayer("alice", "pass123")
        playerRepository.createPlayer("bob", "pass456")
        val server = startServer()
        val clientA = TestTcpClient(server.port)
        val clientB = TestTcpClient(server.port)

        sendLogin(clientA, "alice", "pass123")
        clientA.readLineWithTimeout() // LOGIN_RESPONSE
        clientA.readLineWithTimeout() // ONLINE_PLAYERS_UPDATE [alice]

        sendLogin(clientB, "bob", "pass456")
        clientB.readLineWithTimeout() // LOGIN_RESPONSE
        clientB.readLineWithTimeout() // ONLINE_PLAYERS_UPDATE [alice, bob]
        clientA.readLineWithTimeout() // A receives ONLINE_PLAYERS_UPDATE [alice, bob]

        // B disconnects
        clientB.close()

        // A receives update with only A
        val aUpdateAfterDisconnect = clientA.readLineWithTimeout()
        assertNotNull("A must receive updated list after B disconnects", aUpdateAfterDisconnect)
        val updateMsg = json.decodeFromString<Message>(aUpdateAfterDisconnect!!)
        assertEquals("ONLINE_PLAYERS_UPDATE", updateMsg.type)
        val payload = json.decodeFromString<OnlinePlayersUpdatePayload>(updateMsg.payload)
        assertEquals(1, payload.players.size)
        assertEquals("alice", payload.players[0].username)

        // ConnectionManager online list only has A
        val onlinePlayers = connectionManager.getAllOnlinePlayers()
        assertEquals(1, onlinePlayers.size)
        assertEquals("alice", onlinePlayers[0].username)

        clientA.close()
    }

    @Test
    fun test6_ClientDisconnectBeforeLoginDoesNotBroadcast() {
        // TEST 6: Client disconnect trước khi login -> không broadcast presence update
        playerRepository.createPlayer("alice", "pass123")
        val server = startServer()
        val clientA = TestTcpClient(server.port)

        sendLogin(clientA, "alice", "pass123")
        clientA.readLineWithTimeout() // LOGIN_RESPONSE
        clientA.readLineWithTimeout() // ONLINE_PLAYERS_UPDATE [alice]

        // Unauthenticated client connects then immediately disconnects without login
        val unauthenticatedClient = TestTcpClient(server.port)
        unauthenticatedClient.close()

        // Client A should NOT receive any broadcast update
        val noMsg = clientA.readLineWithTimeout(400)
        assertNull("Client A should not receive any broadcast on unauthenticated disconnect", noMsg)

        clientA.close()
    }

    @Test
    fun test7_DuplicateLoginKeepsOnlyNewSessionActive() {
        // TEST 7: Duplicate login -> behavior ConnectionManager hiện tại vẫn đúng -> chỉ session mới của player được active
        val server = startServer()
        playerRepository.createPlayer("charlie", "pass789")

        val client1 = TestTcpClient(server.port)
        sendLogin(client1, "charlie", "pass789")
        assertNotNull(client1.readLineWithTimeout()) // LOGIN_RESPONSE
        assertNotNull(client1.readLineWithTimeout()) // ONLINE_PLAYERS_UPDATE

        assertEquals(1, connectionManager.getActiveSessionsCount())

        // Charlie logs in on second client
        val client2 = TestTcpClient(server.port)
        sendLogin(client2, "charlie", "pass789")
        assertNotNull(client2.readLineWithTimeout()) // LOGIN_RESPONSE
        assertNotNull(client2.readLineWithTimeout()) // ONLINE_PLAYERS_UPDATE

        // Still only 1 active session for Charlie
        assertEquals(1, connectionManager.getActiveSessionsCount())

        // client1 socket was closed by duplicate login detection
        val client1Read = client1.readLineWithTimeout(500)
        assertNull("client1 should be closed/EOF upon duplicate login", client1Read)

        client2.close()
    }

    @Test
    fun test8_OnlinePlayerResponseExcludesPasswordFields() {
        // TEST 8: Online player response không chứa: password, password_hash
        val fields = OnlinePlayerDto::class.java.declaredFields.map { it.name }
        assertFalse("OnlinePlayerDto must not contain password field", fields.contains("password"))
        assertFalse("OnlinePlayerDto must not contain passwordHash field", fields.contains("passwordHash"))
        assertFalse("OnlinePlayerDto must not contain password_hash field", fields.contains("password_hash"))

        val dto = OnlinePlayerDto(id = "test-id", username = "tester", totalScore = 15.0, status = "idle")
        val payload = OnlinePlayersUpdatePayload(listOf(dto))
        val rawJson = json.encodeToString(payload)

        assertFalse("Raw JSON must not contain 'password'", rawJson.contains("password", ignoreCase = true))
        assertFalse("Raw JSON must not contain 'hash'", rawJson.contains("hash", ignoreCase = true))
    }

    @Test
    fun test9_AllPlayersRequestReturnsOnlineAndOfflinePlayers() {
        // TEST 9: ALL_PLAYERS_REQUEST returns all players from DB with online/offline status
        playerRepository.createPlayer("alice", "pass123")
        playerRepository.createPlayer("bob", "pass456")
        val server = startServer()
        val clientA = TestTcpClient(server.port)

        sendLogin(clientA, "alice", "pass123")
        assertNotNull(clientA.readLineWithTimeout()) // LOGIN_RESPONSE
        assertNotNull(clientA.readLineWithTimeout()) // ONLINE_PLAYERS_UPDATE

        // Send ALL_PLAYERS_REQUEST
        val reqMsg = Message(type = "ALL_PLAYERS_REQUEST", payload = "{}")
        clientA.send(json.encodeToString(reqMsg))

        val respLine = clientA.readLineWithTimeout()
        assertNotNull("Must receive ALL_PLAYERS_RESPONSE", respLine)
        val respMsg = json.decodeFromString<Message>(respLine!!)
        assertEquals("ALL_PLAYERS_RESPONSE", respMsg.type)

        val payload = json.decodeFromString<com.example.wordlebattle.server.protocol.AllPlayersResponsePayload>(respMsg.payload)
        assertEquals(2, payload.players.size)

        val aliceDto = payload.players.find { it.username == "alice" }
        assertNotNull("Alice must be in all players list", aliceDto)
        assertEquals("idle", aliceDto!!.status)

        val bobDto = payload.players.find { it.username == "bob" }
        assertNotNull("Bob must be in all players list", bobDto)
        assertEquals("offline", bobDto!!.status)

        clientA.close()
    }
}
