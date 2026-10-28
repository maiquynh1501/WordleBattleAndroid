package com.example.wordlebattle.data.network

import com.example.wordlebattle.shared.model.OnlinePlayer
import com.example.wordlebattle.shared.protocol.AllPlayersResponsePayload
import com.example.wordlebattle.shared.protocol.CancelInvitePayload
import com.example.wordlebattle.shared.protocol.GameStartPayload
import com.example.wordlebattle.shared.protocol.GuessResultPayload
import com.example.wordlebattle.shared.protocol.InviteResultPayload
import com.example.wordlebattle.shared.protocol.LoginRequestPayload
import com.example.wordlebattle.shared.protocol.LoginResponsePayload
import com.example.wordlebattle.shared.protocol.MatchEndPayload
import com.example.wordlebattle.shared.protocol.Message
import com.example.wordlebattle.shared.protocol.OnlinePlayersUpdatePayload
import com.example.wordlebattle.shared.protocol.OpponentDto
import com.example.wordlebattle.shared.protocol.OpponentProgressPayload
import com.example.wordlebattle.shared.protocol.RegisterRequestPayload
import com.example.wordlebattle.shared.protocol.RegisterResponsePayload
import com.example.wordlebattle.shared.protocol.SendInvitePayload
import com.example.wordlebattle.shared.protocol.SetPlayerStatusPayload
import com.example.wordlebattle.shared.protocol.SubmitGuessPayload
import com.example.wordlebattle.data.controller.ClientController
import kotlinx.coroutines.flow.first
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
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class AndroidTcpIntegrationTest {

    private val json = Json { ignoreUnknownKeys = true }
    private var mockServerSocket: ServerSocket? = null
    private var serverPort = 0
    private var serverThread: Thread? = null

    @Before
    fun setup() {
        mockServerSocket = ServerSocket(0)
        serverPort = mockServerSocket!!.localPort
        NetworkConfig.serverPort = serverPort
        NetworkConfig.serverHost = "127.0.0.1"
    }

    @After
    fun tearDown() {
        try {
            TcpSocketClient.getInstance().disconnect()
            ClientController.getInstance().currentUserId = null
            ClientController.getInstance().currentUsername = null
            mockServerSocket?.close()
        } catch (_: Exception) {}
        serverThread?.interrupt()
        try {
            serverThread?.join(500)
        } catch (_: Exception) {}
        Thread.sleep(150)
    }


    @Test
    fun testSerializationModels() {
        // Test message envelope and all DTOs can be serialized and deserialized properly
        val loginReq = LoginRequestPayload(username = "alice", password = "123")
        val msg = Message(type = "LOGIN", payload = json.encodeToString(loginReq))
        val rawJson = json.encodeToString(msg)

        val decodedMsg = json.decodeFromString<Message>(rawJson)
        assertEquals("LOGIN", decodedMsg.type)
        val decodedPayload = json.decodeFromString<LoginRequestPayload>(decodedMsg.payload)
        assertEquals("alice", decodedPayload.username)

        // Test OnlinePlayersUpdate
        val playersUpdate = OnlinePlayersUpdatePayload(
            players = listOf(
                OnlinePlayer(id = "1", username = "alice", totalScore = 10.0, status = "idle"),
                OnlinePlayer(id = "2", username = "bob", totalScore = 5.0, status = "busy")
            )
        )
        val updateMsg = Message(type = "ONLINE_PLAYERS_UPDATE", payload = json.encodeToString(playersUpdate))
        val decodedUpdate = json.decodeFromString<OnlinePlayersUpdatePayload>(updateMsg.payload)
        assertEquals(2, decodedUpdate.players.size)
        assertEquals("alice", decodedUpdate.players[0].username)
        assertEquals("busy", decodedUpdate.players[1].status)

        // Test GuessResult
        val guessResult = GuessResultPayload(
            matchId = "m1",
            guess = "CRANE",
            result = listOf("CORRECT", "PRESENT", "ABSENT", "ABSENT", "CORRECT"),
            guessNumber = 1,
            isCorrect = false,
            remainingGuesses = 5
        )
        val guessMsg = Message(type = "GUESS_RESULT", payload = json.encodeToString(guessResult))
        val decodedGuessResult = json.decodeFromString<GuessResultPayload>(guessMsg.payload)
        assertEquals("CRANE", decodedGuessResult.guess)
        assertEquals(5, decodedGuessResult.result.size)
        assertEquals("CORRECT", decodedGuessResult.result[0])

        // Test MatchEnd
        val matchEnd = MatchEndPayload(
            matchId = "m1",
            winnerId = "1",
            isDraw = false,
            reason = "you_win",
            secretWord = "CRANE",
            yourGuesses = 2,
            opponentGuesses = 4,
            yourSolved = true,
            opponentSolved = false
        )
        val endMsg = Message(type = "MATCH_END", payload = json.encodeToString(matchEnd))
        val decodedMatchEnd = json.decodeFromString<MatchEndPayload>(endMsg.payload)
        assertEquals("CRANE", decodedMatchEnd.secretWord)
        assertEquals("you_win", decodedMatchEnd.reason)

        // Test OpponentProgress with masked guess
        val oppProgress = OpponentProgressPayload(
            matchId = "m1",
            opponentGuessCount = 2,
            opponentFinished = false,
            guess = "",
            result = listOf("CORRECT", "PRESENT", "ABSENT", "ABSENT", "CORRECT")
        )
        val oppMsg = Message(type = "OPPONENT_PROGRESS", payload = json.encodeToString(oppProgress))
        val decodedOppMsg = json.decodeFromString<Message>(json.encodeToString(oppMsg))
        val decodedOppPayload = json.decodeFromString<OpponentProgressPayload>(decodedOppMsg.payload)
        assertEquals("", decodedOppPayload.guess)
        assertEquals(5, decodedOppPayload.result.size)
        assertEquals("CORRECT", decodedOppPayload.result[0])
        assertEquals("PRESENT", decodedOppPayload.result[1])
        assertEquals("ABSENT", decodedOppPayload.result[2])
        assertEquals(2, decodedOppPayload.opponentGuessCount)
    }

    @Test
    fun testTwoClientPvpFlowSimulation() {
        val latch = CountDownLatch(1)
        val clientMessagesReceived = mutableListOf<String>()

        // Spin up mock server that replies to 2-client protocol simulation
        serverThread = Thread {
            try {
                val clientSocket = mockServerSocket!!.accept()
                val reader = BufferedReader(InputStreamReader(clientSocket.getInputStream(), Charsets.UTF_8))
                val writer = PrintWriter(java.io.OutputStreamWriter(clientSocket.getOutputStream(), Charsets.UTF_8), true)

                // 1. Read LOGIN
                val loginLine = reader.readLine()
                if (loginLine != null) {
                    val loginResp = Message(
                        type = "LOGIN_RESPONSE",
                        payload = json.encodeToString(LoginResponsePayload(success = true, playerId = "p1", username = "alice"))
                    )
                    writer.println(json.encodeToString(loginResp))

                    val onlineUpdate = Message(
                        type = "ONLINE_PLAYERS_UPDATE",
                        payload = json.encodeToString(
                            OnlinePlayersUpdatePayload(
                                listOf(
                                    OnlinePlayer(id = "p1", username = "alice", totalScore = 0.0, status = "idle"),
                                    OnlinePlayer(id = "p2", username = "bob", totalScore = 5.0, status = "idle")
                                )
                            )
                        )
                    )
                    writer.println(json.encodeToString(onlineUpdate))
                }

                // 2. Read SEND_INVITE
                val inviteLine = reader.readLine()
                if (inviteLine != null) {
                    val gameStart = Message(
                        type = "GAME_START",
                        payload = json.encodeToString(
                            GameStartPayload(
                                matchId = "match-123",
                                maxGuesses = 6,
                                guessTimeoutSeconds = 30,
                                wordLength = 5,
                                opponent = OpponentDto(id = "p2", username = "bob", totalScore = 5.0)
                            )
                        )
                    )
                    writer.println(json.encodeToString(gameStart))
                }

                // 3. Read SUBMIT_GUESS
                val guessLine = reader.readLine()
                if (guessLine != null) {
                    val guessResult = Message(
                        type = "GUESS_RESULT",
                        payload = json.encodeToString(
                            GuessResultPayload(
                                matchId = "match-123",
                                guess = "CRANE",
                                result = listOf("CORRECT", "CORRECT", "CORRECT", "CORRECT", "CORRECT"),
                                guessNumber = 1,
                                isCorrect = true,
                                remainingGuesses = 5
                            )
                        )
                    )
                    writer.println(json.encodeToString(guessResult))

                    val matchEnd = Message(
                        type = "MATCH_END",
                        payload = json.encodeToString(
                            MatchEndPayload(
                                matchId = "match-123",
                                winnerId = "p1",
                                isDraw = false,
                                reason = "you_win",
                                secretWord = "CRANE",
                                yourGuesses = 1,
                                opponentGuesses = 0,
                                yourSolved = true,
                                opponentSolved = false
                            )
                        )
                    )
                    writer.println(json.encodeToString(matchEnd))
                }

                latch.countDown()
            } catch (_: Exception) {}
        }
        serverThread?.start()

        // Client connects
        val client = Socket("127.0.0.1", serverPort)
        val clientWriter = PrintWriter(java.io.OutputStreamWriter(client.getOutputStream(), Charsets.UTF_8), true)
        val clientReader = BufferedReader(InputStreamReader(client.getInputStream(), Charsets.UTF_8))

        // 1. Send LOGIN
        val loginMsg = Message(type = "LOGIN", payload = json.encodeToString(LoginRequestPayload("alice")))
        clientWriter.println(json.encodeToString(loginMsg))

        val resp1 = clientReader.readLine()
        val resp2 = clientReader.readLine()
        assertNotNull(resp1)
        assertNotNull(resp2)
        val msg1 = json.decodeFromString<Message>(resp1!!)
        assertEquals("LOGIN_RESPONSE", msg1.type)
        val msg2 = json.decodeFromString<Message>(resp2!!)
        assertEquals("ONLINE_PLAYERS_UPDATE", msg2.type)

        // 2. Send SEND_INVITE
        val inviteMsg = Message(type = "SEND_INVITE", payload = json.encodeToString(SendInvitePayload("p2")))
        clientWriter.println(json.encodeToString(inviteMsg))

        val resp3 = clientReader.readLine()
        assertNotNull(resp3)
        val msg3 = json.decodeFromString<Message>(resp3!!)
        assertEquals("GAME_START", msg3.type)
        val gameStartPayload = json.decodeFromString<GameStartPayload>(msg3.payload)
        assertEquals("match-123", gameStartPayload.matchId)
        assertEquals("bob", gameStartPayload.opponent.username)

        // 3. Send SUBMIT_GUESS
        val submitGuess = Message(type = "SUBMIT_GUESS", payload = json.encodeToString(SubmitGuessPayload("match-123", "CRANE")))
        clientWriter.println(json.encodeToString(submitGuess))

        val resp4 = clientReader.readLine()
        val resp5 = clientReader.readLine()
        assertNotNull(resp4)
        assertNotNull(resp5)
        val msg4 = json.decodeFromString<Message>(resp4!!)
        assertEquals("GUESS_RESULT", msg4.type)
        val guessResult = json.decodeFromString<GuessResultPayload>(msg4.payload)
        assertTrue(guessResult.isCorrect)

        val msg5 = json.decodeFromString<Message>(resp5!!)
        assertEquals("MATCH_END", msg5.type)
        val matchEnd = json.decodeFromString<MatchEndPayload>(msg5.payload)
        assertEquals("p1", matchEnd.winnerId)
        assertEquals("CRANE", matchEnd.secretWord)

        client.close()
    }

    @Test
    fun testTcpLoginPayloadIncludesUsernameAndPassword() {
        val payload = LoginRequestPayload(username = "playerA", password = "pass123")
        val message = Message(type = "LOGIN", payload = json.encodeToString(payload))
        val raw = json.encodeToString(message)

        val decoded = json.decodeFromString<Message>(raw)
        assertEquals("LOGIN", decoded.type)

        val decodedPayload = json.decodeFromString<LoginRequestPayload>(decoded.payload)
        assertEquals("playerA", decodedPayload.username)
        assertEquals("pass123", decodedPayload.password)
        assertTrue(decodedPayload.username.isNotBlank())
        assertTrue(decodedPayload.password.isNotBlank())
    }

    @Test
    fun testLoginWithServerCrossDeviceSuccess() = runBlocking {
        serverThread = Thread {
            try {
                val server = mockServerSocket ?: return@Thread
                val socket = server.accept()
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                val writer = PrintWriter(java.io.OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8), true)

                val line = reader.readLine()
                if (line != null) {
                    val msg = json.decodeFromString<Message>(line)
                    if (msg.type == "LOGIN") {
                        val req = json.decodeFromString<LoginRequestPayload>(msg.payload)
                        val respPayload = LoginResponsePayload(
                            success = true,
                            playerId = "server-uuid-alice",
                            username = req.username,
                            totalScore = 42.0,
                            pvpScore = 20.0,
                            pveScore = 22.0
                        )
                        val respMsg = Message(type = "LOGIN_RESPONSE", payload = json.encodeToString(respPayload))
                        writer.println(json.encodeToString(respMsg))
                    }
                }
            } catch (_: Exception) {}
        }
        serverThread?.start()

        val repo = ClientController.getInstance()
        val result = repo.loginWithServer("alice", "secret123")

        assertTrue("Expected login to succeed", result.isSuccess)
        val payload = result.getOrNull()
        assertNotNull(payload)
        assertEquals("server-uuid-alice", payload?.playerId)
        assertEquals("alice", payload?.username)
        assertEquals(42.0, payload?.totalScore)
        assertEquals("server-uuid-alice", repo.currentUserId)
    }

    @Test
    fun testLoginWithServerWrongPasswordFails() = runBlocking {
        serverThread = Thread {
            try {
                val server = mockServerSocket ?: return@Thread
                val socket = server.accept()
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                val writer = PrintWriter(java.io.OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8), true)

                while (true) {
                    val line = reader.readLine() ?: break
                    val msg = json.decodeFromString<Message>(line)
                    if (msg.type == "LOGIN") {
                        val respPayload = LoginResponsePayload(
                            success = false,
                            username = "bob_wrong",
                            error = "Mật khẩu không đúng."
                        )
                        val respMsg = Message(type = "LOGIN_RESPONSE", payload = json.encodeToString(respPayload))
                        writer.println(json.encodeToString(respMsg))
                        break
                    }
                }

            } catch (_: Exception) {}
        }
        serverThread?.start()

        val repo = ClientController.getInstance()
        val result = repo.loginWithServer("bob_wrong", "wrong_pass")

        assertTrue("Expected login to fail", result.isFailure)
        val errorMsg = result.exceptionOrNull()?.message
        assertNotNull(errorMsg)
        assertTrue("Error message should contain 'Mật khẩu không đúng.'", errorMsg!!.contains("Mật khẩu không đúng."))
    }


    @Test
    fun testLoginWithServerAutoCreateNewAccount() = runBlocking {
        serverThread = Thread {
            try {
                val server = mockServerSocket ?: return@Thread
                val socket = server.accept()
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                val writer = PrintWriter(java.io.OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8), true)

                val line = reader.readLine()
                if (line != null) {
                    val msg = json.decodeFromString<Message>(line)
                    if (msg.type == "LOGIN") {
                        val req = json.decodeFromString<LoginRequestPayload>(msg.payload)
                        val respPayload = LoginResponsePayload(
                            success = true,
                            playerId = "server-auto-uuid-bob",
                            username = req.username,
                            totalScore = 0.0
                        )
                        val respMsg = Message(type = "LOGIN_RESPONSE", payload = json.encodeToString(respPayload))
                        writer.println(json.encodeToString(respMsg))
                    }
                }
            } catch (_: Exception) {}
        }
        serverThread?.start()

        val repo = ClientController.getInstance()
        val result = repo.loginWithServer("bob", "bobpass")

        assertTrue("Expected login to succeed", result.isSuccess)
        assertEquals("server-auto-uuid-bob", result.getOrNull()?.playerId)
        assertEquals("server-auto-uuid-bob", repo.currentUserId)
    }

    @Test
    fun testAllPlayersResponseWithOnlineAndOfflineStatuses() = runBlocking {
        // Test AllPlayersResponsePayload serialization and repository handling
        val allPayload = AllPlayersResponsePayload(
            players = listOf(
                OnlinePlayer(id = "self-id", username = "alice", totalScore = 12.0, status = "idle"),
                OnlinePlayer(id = "user-2", username = "bob", totalScore = 5.0, status = "offline"),
                OnlinePlayer(id = "user-3", username = "charlie", totalScore = 20.0, status = "idle")
            )
        )
        val msg = Message(type = "ALL_PLAYERS_RESPONSE", payload = json.encodeToString(allPayload))
        val rawJson = json.encodeToString(msg)

        val decodedMsg = json.decodeFromString<Message>(rawJson)
        assertEquals("ALL_PLAYERS_RESPONSE", decodedMsg.type)
        val decodedPayload = json.decodeFromString<AllPlayersResponsePayload>(decodedMsg.payload)
        assertEquals(3, decodedPayload.players.size)

        val repo = ClientController.getInstance()
        repo.currentUserId = "self-id"
        repo.currentUsername = "alice"

        // Inject message through internal receiver via reflection
        val method = repo.javaClass.getDeclaredMethod("handleIncomingMessage", Message::class.java)
        method.isAccessible = true
        method.invoke(repo, decodedMsg)

        val observedList = repo.getOnlinePlayers().first()

        // Self 'alice' must be excluded
        assertFalse("Self 'alice' must be excluded", observedList.any { it.username == "alice" })
        assertEquals(2, observedList.size)

        val bob = observedList.find { it.username == "bob" }
        assertNotNull("Bob must be present", bob)
        assertEquals("offline", bob!!.status)

        val charlie = observedList.find { it.username == "charlie" }
        assertNotNull("Charlie must be present", charlie)
        assertEquals("idle", charlie!!.status)

        // Offline count verification: only 1 is active (charlie)
        val activeCount = observedList.count { it.status != "offline" }
        assertEquals(1, activeCount)
    }

    @Test
    fun testRegisterModelsSerialization() {
        val regReq = RegisterRequestPayload(username = "newplayer", password = "secretpass")
        val msg = Message(type = "REGISTER", payload = json.encodeToString(regReq))
        val rawJson = json.encodeToString(msg)

        val decodedMsg = json.decodeFromString<Message>(rawJson)
        assertEquals("REGISTER", decodedMsg.type)
        val decodedPayload = json.decodeFromString<RegisterRequestPayload>(decodedMsg.payload)
        assertEquals("newplayer", decodedPayload.username)
        assertEquals("secretpass", decodedPayload.password)

        val regResp = RegisterResponsePayload(
            success = true,
            playerId = "player-uuid-99",
            username = "newplayer",
            pvpScore = 0.0,
            pveScore = 0.0,
            totalScore = 0.0,
            error = null
        )
        val respMsg = Message(type = "REGISTER_RESPONSE", payload = json.encodeToString(regResp))
        val decodedResp = json.decodeFromString<RegisterResponsePayload>(respMsg.payload)
        assertTrue(decodedResp.success)
        assertEquals("player-uuid-99", decodedResp.playerId)
        assertEquals("newplayer", decodedResp.username)
    }

    @Test
    fun testHandleRegisterResponseSuccess() {
        val repo = ClientController.getInstance()
        repo.currentUserId = null
        repo.currentUsername = null

        val regResp = RegisterResponsePayload(
            success = true,
            playerId = "reg-user-123",
            username = "player_one",
            pvpScore = 0.0,
            pveScore = 0.0,
            totalScore = 0.0
        )
        val msg = Message(type = "REGISTER_RESPONSE", payload = json.encodeToString(regResp))

        val method = repo.javaClass.getDeclaredMethod("handleIncomingMessage", Message::class.java)
        method.isAccessible = true
        method.invoke(repo, msg)

        assertEquals("reg-user-123", repo.currentUserId)
        assertEquals("player_one", repo.currentUsername)
        repo.currentUserId = null
        repo.currentUsername = null
        TcpSocketClient.getInstance().disconnect()
    }

    @Test
    fun testHandleRegisterResponseDuplicateError() {
        val repo = ClientController.getInstance()
        repo.currentUserId = null
        repo.currentUsername = null

        val regResp = RegisterResponsePayload(
            success = false,
            playerId = null,
            username = null,
            error = "Tên người dùng đã tồn tại."
        )
        val msg = Message(type = "REGISTER_RESPONSE", payload = json.encodeToString(regResp))

        val method = repo.javaClass.getDeclaredMethod("handleIncomingMessage", Message::class.java)
        method.isAccessible = true
        method.invoke(repo, msg)

        assertNull("currentUserId must remain null on registration error", repo.currentUserId)
        repo.currentUserId = null
        repo.currentUsername = null
        TcpSocketClient.getInstance().disconnect()
    }

    @Test
    fun testRegisterWithServerSuccess() = runBlocking {
        serverThread = Thread {
            try {
                val server = mockServerSocket ?: return@Thread
                val socket = server.accept()
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                val writer = PrintWriter(java.io.OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8), true)

                while (true) {
                    val line = reader.readLine() ?: break
                    val msg = json.decodeFromString<Message>(line)
                    if (msg.type == "REGISTER") {
                        val req = json.decodeFromString<RegisterRequestPayload>(msg.payload)
                        val respPayload = RegisterResponsePayload(
                            success = true,
                            playerId = "server-uuid-newbie",
                            username = req.username,
                            totalScore = 0.0
                        )
                        val respMsg = Message(type = "REGISTER_RESPONSE", payload = json.encodeToString(respPayload))
                        writer.println(json.encodeToString(respMsg))
                        break
                    }
                }
            } catch (_: Exception) {}
        }
        serverThread?.start()

        val repo = ClientController.getInstance()
        val result = repo.registerWithServer("newbie_player", "mypass123")

        assertTrue("Expected register to succeed", result.isSuccess)
        val payload = result.getOrNull()
        assertNotNull(payload)
        assertEquals("server-uuid-newbie", payload?.playerId)
        assertEquals("newbie_player", payload?.username)
        assertEquals(0.0, payload?.totalScore)
        assertEquals("server-uuid-newbie", repo.currentUserId)
    }

    @Test
    fun testRegisterWithServerDuplicateFails() = runBlocking {
        serverThread = Thread {
            try {
                val server = mockServerSocket ?: return@Thread
                val socket = server.accept()
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                val writer = PrintWriter(java.io.OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8), true)

                while (true) {
                    val line = reader.readLine() ?: break
                    val msg = json.decodeFromString<Message>(line)
                    if (msg.type == "REGISTER") {
                        val respPayload = RegisterResponsePayload(
                            success = false,
                            username = "existing_user",
                            error = "Tên người dùng đã tồn tại."
                        )
                        val respMsg = Message(type = "REGISTER_RESPONSE", payload = json.encodeToString(respPayload))
                        writer.println(json.encodeToString(respMsg))
                        break
                    }
                }
            } catch (_: Exception) {}
        }
        serverThread?.start()

        val repo = ClientController.getInstance()
        val result = repo.registerWithServer("existing_user", "mypass123")

        assertTrue("Expected register to fail", result.isFailure)
        val errorMsg = result.exceptionOrNull()?.message
        assertNotNull(errorMsg)
        assertTrue("Error message should contain 'Tên người dùng đã tồn tại.'", errorMsg!!.contains("Tên người dùng đã tồn tại."))
    }

    @Test
    fun testSetPlayerStatusSocketSerialization() = runBlocking {
        var receivedType = ""
        var receivedPayload = ""
        val latch = CountDownLatch(1)

        serverThread = Thread {
            try {
                val server = mockServerSocket ?: return@Thread
                val socket = server.accept()
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                // ClientController (app-wide singleton) may flush its own queued requests first: skip them
                while (true) {
                    val line = reader.readLine() ?: break
                    val msg = json.decodeFromString<Message>(line)
                    if (msg.type == "SET_PLAYER_STATUS") {
                        receivedType = msg.type
                        receivedPayload = msg.payload
                        break
                    }
                }
                latch.countDown()
            } catch (_: Exception) {}
        }
        serverThread?.start()

        val client = TcpSocketClient.getInstance()
        client.connect("127.0.0.1", serverPort)
        client.send("SET_PLAYER_STATUS", SetPlayerStatusPayload("busy"))

        assertTrue("Should receive message on mock server", latch.await(2, TimeUnit.SECONDS))
        assertEquals("SET_PLAYER_STATUS", receivedType)
        // Verify payload is valid JSON object, not a quoted toString()
        val parsed = json.decodeFromString<SetPlayerStatusPayload>(receivedPayload)
        assertEquals("busy", parsed.status)
        client.disconnect()
    }

    @Test
    fun testCancelInviteSocketSerialization() = runBlocking {
        var receivedType = ""
        var receivedPayload = ""
        val latch = CountDownLatch(1)

        serverThread = Thread {
            try {
                val server = mockServerSocket ?: return@Thread
                val socket = server.accept()
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                // ClientController (app-wide singleton) may flush its own queued requests first: skip them
                while (true) {
                    val line = reader.readLine() ?: break
                    val msg = json.decodeFromString<Message>(line)
                    if (msg.type == "CANCEL_INVITE") {
                        receivedType = msg.type
                        receivedPayload = msg.payload
                        break
                    }
                }
                latch.countDown()
            } catch (_: Exception) {}
        }
        serverThread?.start()

        val client = TcpSocketClient.getInstance()
        client.connect("127.0.0.1", serverPort)
        client.send("CANCEL_INVITE", CancelInvitePayload(targetId = "target-bob-id"))

        assertTrue("Should receive message on mock server", latch.await(2, TimeUnit.SECONDS))
        assertEquals("CANCEL_INVITE", receivedType)
        val parsed = json.decodeFromString<CancelInvitePayload>(receivedPayload)
        assertEquals("target-bob-id", parsed.targetId)
        client.disconnect()
    }

    @Test
    fun testInviteResultTargetBusyClearsPendingStateAndMarksTargetBusy() = runBlocking {
        val repo = ClientController.getInstance()
        repo.currentUserId = "alice-id"

        // Put Bob in online list as idle
        val updateMsg = Message(
            type = "ONLINE_PLAYERS_UPDATE",
            payload = json.encodeToString(
                OnlinePlayersUpdatePayload(
                    players = listOf(
                        OnlinePlayer(id = "bob-id", username = "bob", totalScore = 10.0, status = "idle")
                    )
                )
            )
        )
        val handleMsgMethod = repo.javaClass.getDeclaredMethod("handleIncomingMessage", Message::class.java)
        handleMsgMethod.isAccessible = true
        handleMsgMethod.invoke(repo, updateMsg)

        val bobInitial = repo.getOnlinePlayers().first().find { it.id == "bob-id" }
        assertNotNull(bobInitial)
        assertEquals("idle", bobInitial?.status)

        // Receive INVITE_RESULT with target_busy
        val resultPayload = InviteResultPayload(
            targetId = "bob-id",
            accepted = false,
            reason = "target_busy"
        )
        val resultMsg = Message(
            type = "INVITE_RESULT",
            payload = json.encodeToString(resultPayload)
        )
        handleMsgMethod.invoke(repo, resultMsg)

        // Bob should now be marked as busy in repo's players list immediately
        val bobAfter = repo.getOnlinePlayers().first().find { it.id == "bob-id" }
        assertNotNull(bobAfter)
        assertEquals("busy", bobAfter?.status)
    }
}



