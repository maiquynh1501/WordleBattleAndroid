package com.example.wordlebattle.server.match

import com.example.wordlebattle.server.controller.ServerController
import com.example.wordlebattle.shared.protocol.LoginRequestPayload
import com.example.wordlebattle.shared.protocol.LoginResponsePayload
import com.example.wordlebattle.server.db.DatabaseFactory
import com.example.wordlebattle.server.db.MatchHistoryDAO
import com.example.wordlebattle.server.db.PlayerDAO
import com.example.wordlebattle.shared.protocol.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.io.PrintWriter
import java.net.Socket

class ReconnectAndHeartbeatTest {

    private lateinit var playerDAO: PlayerDAO
    private lateinit var historyRepository: MatchHistoryDAO
    private lateinit var controller: ServerController
    private var server: MatchServerTest.TestTcpServer? = null
    private val json = Json { ignoreUnknownKeys = true }

    /** UTF-8 client, like the Android TcpSocketClient. */
    class Utf8Client(port: Int) {
        val socket = Socket("127.0.0.1", port)
        private val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
        private val writer = PrintWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8), true)

        fun send(line: String) = writer.println(line)

        fun readLine(timeoutMs: Int = 2000): String? {
            socket.soTimeout = timeoutMs
            return try { reader.readLine() } catch (_: Exception) { null }
        }

        fun close() = try { socket.close() } catch (_: Exception) {}
    }

    @Before
    fun setup() {
        DatabaseFactory.init("jdbc:h2:mem:reconnect_db_${System.currentTimeMillis()};DB_CLOSE_DELAY=-1")
        playerDAO = PlayerDAO()
        historyRepository = MatchHistoryDAO()
        controller = ServerController(
            playerDAO = playerDAO,
            guessTimeoutSeconds = 60,
            matchHistoryDAO = historyRepository,
            reconnectGraceMs = 1500L
        )
        server = MatchServerTest.TestTcpServer(controller)
    }

    @After
    fun tearDown() {
        server?.stop()
        controller.shutdown()
    }

    private fun send(c: Utf8Client, type: String, payload: String = "{}") =
        c.send(json.encodeToString(Message(type = type, payload = payload)))

    private fun readUntil(c: Utf8Client, type: String, timeoutMs: Int = 2000, maxLines: Int = 20): Message? {
        repeat(maxLines) {
            val line = c.readLine(timeoutMs) ?: return null
            val msg = try { json.decodeFromString<Message>(line) } catch (_: Exception) { null }
            if (msg?.type == type) return msg
        }
        return null
    }

    private fun login(username: String, pass: String): Utf8Client {
        val c = Utf8Client(server!!.port)
        send(c, "LOGIN", json.encodeToString(LoginRequestPayload(username, pass)))
        assertNotNull(readUntil(c, "LOGIN_RESPONSE"))
        return c
    }

    /** Starts a PvP match between alice and bob; returns (clientA, clientB, matchId). */
    private fun startMatch(): Triple<Utf8Client, Utf8Client, String> {
        val alice = playerDAO.createPlayer("alice", "pass123")
        playerDAO.createPlayer("bob", "pass456")
        val a = login("alice", "pass123")
        val b = login("bob", "pass456")
        val bobId = playerDAO.findByUsername("bob")!!.id
        send(a, "SEND_INVITE", json.encodeToString(SendInvitePayload(bobId)))
        assertNotNull(readUntil(b, "RECEIVE_INVITE"))
        send(b, "RESPOND_INVITE", json.encodeToString(RespondInvitePayload(alice.id, true)))
        val start = readUntil(a, "GAME_START")!!
        assertNotNull(readUntil(b, "GAME_START"))
        return Triple(a, b, json.decodeFromString<GameStartPayload>(start.payload).matchId)
    }

    @Test
    fun testPingIsAnsweredWithPong() {
        playerDAO.createPlayer("pinger", "pass")
        val c = login("pinger", "pass")
        send(c, "PING")
        assertNotNull("Server must answer PING with PONG", readUntil(c, "PONG"))
        c.close()
    }

    @Test
    fun testVietnameseTextTravelsAsUtf8() {
        playerDAO.createPlayer("utf8_user", "right")
        val c = Utf8Client(server!!.port)
        send(c, "LOGIN", json.encodeToString(LoginRequestPayload("utf8_user", "wrong")))
        val resp = json.decodeFromString<LoginResponsePayload>(readUntil(c, "LOGIN_RESPONSE")!!.payload)
        assertEquals("Mật khẩu không đúng.", resp.error)
        c.close()
    }

    @Test
    fun testReconnectWithinGraceKeepsMatchAlive() {
        val (a, b, matchId) = startMatch()
        val aliceId = playerDAO.findByUsername("alice")!!.id

        a.close()
        Thread.sleep(300)
        val a2 = login("alice", "pass123")
        Thread.sleep(1800) // past the grace period

        assertNotNull("Match must still be running after a reconnect", controller.getMatchForPlayer(aliceId))
        assertEquals("busy", controller.getPlayerSession(aliceId)?.status)

        // Alice can keep playing on the new connection and win
        val secret = controller.getMatchForPlayer(aliceId)!!.secretWord
        send(a2, "SUBMIT_GUESS", json.encodeToString(SubmitGuessPayload(matchId, secret)))
        val end = json.decodeFromString<MatchEndPayload>(readUntil(b, "MATCH_END", timeoutMs = 3000)!!.payload)
        assertEquals(aliceId, end.winnerId)

        a2.close(); b.close()
    }

    @Test
    fun testNoReconnectForfeitsAfterGrace() {
        val (a, b, _) = startMatch()
        val bobId = playerDAO.findByUsername("bob")!!.id

        a.close()
        assertNull("No forfeit before the grace period ends", readUntil(b, "MATCH_END", timeoutMs = 800, maxLines = 3))
        val end = json.decodeFromString<MatchEndPayload>(readUntil(b, "MATCH_END", timeoutMs = 3000)!!.payload)
        assertEquals("opponent_disconnected", end.reason)
        assertEquals(bobId, end.winnerId)
        b.close()
    }

    @Test
    fun testMatchEndMissedWhileDisconnectedIsResent() {
        val (a, b, matchId) = startMatch()
        val aliceId = playerDAO.findByUsername("alice")!!.id
        val secret = controller.getMatchForPlayer(aliceId)!!.secretWord

        a.close()
        Thread.sleep(200)
        send(b, "SUBMIT_GUESS", json.encodeToString(SubmitGuessPayload(matchId, secret)))
        assertNotNull(readUntil(b, "MATCH_END", timeoutMs = 3000))

        val a2 = login("alice", "pass123")
        val missed = readUntil(a2, "MATCH_END", timeoutMs = 3000)
        assertNotNull("Reconnecting player must receive the MATCH_END they missed", missed)
        assertEquals("you_lose", json.decodeFromString<MatchEndPayload>(missed!!.payload).reason)
        a2.close(); b.close()
    }
}
