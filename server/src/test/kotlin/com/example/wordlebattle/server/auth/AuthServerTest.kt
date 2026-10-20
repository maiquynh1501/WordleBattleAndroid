package com.example.wordlebattle.server.auth

import com.example.wordlebattle.server.db.DatabaseFactory
import com.example.wordlebattle.server.db.PostgresPlayerRepository
import com.example.wordlebattle.server.network.ClientConnection
import com.example.wordlebattle.server.network.ConnectionManager
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.net.ServerSocket
import java.net.Socket
import kotlin.concurrent.thread

class AuthServerTest {

    private lateinit var playerRepository: PostgresPlayerRepository
    private lateinit var authService: AuthService
    private lateinit var connectionManager: ConnectionManager

    @Before
    fun setup() {
        DatabaseFactory.init("jdbc:h2:mem:test_db_${System.currentTimeMillis()};DB_CLOSE_DELAY=-1")
        playerRepository = PostgresPlayerRepository()
        authService = AuthService(playerRepository)
        connectionManager = ConnectionManager()
    }

    @Test
    fun testLoginSuccess() {
        playerRepository.createPlayer("alice", "secret123")

        val response = authService.login(LoginRequestPayload("alice", "secret123"))
        assertTrue(response.success)
        assertNotNull(response.playerId)
        assertEquals("alice", response.username)
        assertEquals(0.0, response.totalScore, 0.001)
        assertNull(response.error)
    }

    @Test
    fun testNonExistentUser() {
        val response = authService.login(LoginRequestPayload("unknown_user", "pass"))
        assertFalse(response.success)
        assertNull(response.playerId)
        assertEquals("Tài khoản không tồn tại.", response.error)
    }

    @Test
    fun testIncorrectPassword() {
        playerRepository.createPlayer("bob", "mypassword")

        val response = authService.login(LoginRequestPayload("bob", "wrongpassword"))
        assertFalse(response.success)
        assertNull(response.playerId)
        assertEquals("Mật khẩu không đúng.", response.error)
    }

    @Test
    fun testLoginResponseExcludesPasswordFields() {
        playerRepository.createPlayer("eve", "secret999")
        val response = authService.login(LoginRequestPayload("eve", "secret999"))

        assertTrue(response.success)
        // LoginResponsePayload class structure confirms password and passwordHash fields do NOT exist on response DTO
        val fields = response::class.java.declaredFields.map { it.name }
        assertFalse("Response payload must not contain password field", fields.contains("password"))
        assertFalse("Response payload must not contain passwordHash field", fields.contains("passwordHash"))
    }

    @Test
    fun testDuplicateLogin() {
        val testPort = 19090
        val serverSocket = ServerSocket(testPort)

        var serverSideSocket1: Socket? = null
        var serverSideSocket2: Socket? = null

        val acceptThread = thread {
            serverSideSocket1 = serverSocket.accept()
            serverSideSocket2 = serverSocket.accept()
        }

        val clientSocket1 = Socket("127.0.0.1", testPort)
        val clientSocket2 = Socket("127.0.0.1", testPort)
        acceptThread.join()

        val conn1 = ClientConnection(serverSideSocket1!!)
        val conn2 = ClientConnection(serverSideSocket2!!)

        val pid = "player-uuid-1"
        connectionManager.registerSession(pid, "charlie", conn1)
        assertEquals(conn1, connectionManager.getSession(pid))

        // Duplicate login: register conn2 for same player
        connectionManager.registerSession(pid, "charlie", conn2)
        assertEquals(conn2, connectionManager.getSession(pid))
        assertTrue(conn1.socket.isClosed)

        clientSocket1.close()
        clientSocket2.close()
        serverSocket.close()
    }

    @Test
    fun testDisconnectRemovesSession() {
        val testPort = 19091
        val serverSocket = ServerSocket(testPort)
        var serverSideSocket: Socket? = null

        val acceptThread = thread {
            serverSideSocket = serverSocket.accept()
        }

        val clientSocket = Socket("127.0.0.1", testPort)
        acceptThread.join()

        val conn = ClientConnection(serverSideSocket!!)
        val pid = "player-uuid-2"

        connectionManager.registerSession(pid, "dave", conn)
        assertEquals(1, connectionManager.getActiveSessionsCount())

        connectionManager.removeConnection(conn)
        assertNull(connectionManager.getSession(pid))
        assertEquals(0, connectionManager.getActiveSessionsCount())

        clientSocket.close()
        serverSocket.close()
    }

    @Test
    fun testRegisterSuccess() {
        val response = authService.register(RegisterRequestPayload("new_user", "pass1234"))
        assertTrue(response.success)
        assertNotNull(response.playerId)
        assertEquals("new_user", response.username)
        assertEquals(0.0, response.totalScore, 0.001)
        assertNull(response.error)

        // Verify player is stored in repository
        val stored = playerRepository.findByUsername("new_user")
        assertNotNull(stored)
        assertEquals("new_user", stored!!.username)
    }

    @Test
    fun testRegisterDuplicateUsernameDifferentPassword() {
        authService.register(RegisterRequestPayload("frank", "pass1234"))

        val dupResponse = authService.register(RegisterRequestPayload("frank", "otherpass"))
        assertFalse(dupResponse.success)
        assertNull(dupResponse.playerId)
        assertEquals("Tên người dùng đã tồn tại.", dupResponse.error)
    }

    @Test
    fun testRegisterDuplicateUsernameSamePassword() {
        // Must reject registration even if user supplies the exact correct password
        authService.register(RegisterRequestPayload("grace", "samepassword"))

        val dupResponse = authService.register(RegisterRequestPayload("grace", "samepassword"))
        assertFalse("Registering an existing username must fail even with same password", dupResponse.success)
        assertNull(dupResponse.playerId)
        assertEquals("Tên người dùng đã tồn tại.", dupResponse.error)
    }

    @Test
    fun testRegisterInvalidUsernameOrPassword() {
        val emptyResp = authService.register(RegisterRequestPayload("", ""))
        assertFalse(emptyResp.success)
        assertEquals("Vui lòng nhập đầy đủ thông tin tài khoản và mật khẩu.", emptyResp.error)

        val shortNameResp = authService.register(RegisterRequestPayload("ab", "pass1234"))
        assertFalse(shortNameResp.success)
        assertEquals("Tên người dùng phải từ 3–18 ký tự.", shortNameResp.error)

        val invalidCharResp = authService.register(RegisterRequestPayload("user@name", "pass1234"))
        assertFalse(invalidCharResp.success)
        assertEquals("Tên người dùng chỉ gồm chữ cái, số và dấu gạch dưới (_).", invalidCharResp.error)

        val shortPassResp = authService.register(RegisterRequestPayload("validuser", "123"))
        assertFalse(shortPassResp.success)
        assertEquals("Mật khẩu phải có ít nhất 4 ký tự.", shortPassResp.error)
    }

    @Test
    fun testRegisterThenLogin() {
        val regResp = authService.register(RegisterRequestPayload("helen", "mysecurepass"))
        assertTrue(regResp.success)

        val loginSuccess = authService.login(LoginRequestPayload("helen", "mysecurepass"))
        assertTrue(loginSuccess.success)
        assertEquals(regResp.playerId, loginSuccess.playerId)

        val loginWrongPass = authService.login(LoginRequestPayload("helen", "wrongpass"))
        assertFalse(loginWrongPass.success)
        assertEquals("Mật khẩu không đúng.", loginWrongPass.error)
    }
}

