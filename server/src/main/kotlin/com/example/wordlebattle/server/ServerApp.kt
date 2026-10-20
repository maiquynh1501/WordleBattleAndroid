package com.example.wordlebattle.server

import com.example.wordlebattle.server.auth.AuthService
import com.example.wordlebattle.server.challenge.ChallengeService
import com.example.wordlebattle.server.db.DatabaseFactory
import com.example.wordlebattle.server.db.PostgresPlayerRepository
import com.example.wordlebattle.server.match.MatchSessionManager
import com.example.wordlebattle.server.network.ClientConnection
import com.example.wordlebattle.server.network.ConnectionManager
import com.example.wordlebattle.server.network.MessageRouter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.net.ServerSocket

const val SERVER_PORT = 9090

fun main() = runBlocking {
    DatabaseFactory.init()
    val playerRepository = PostgresPlayerRepository()
    val matchHistoryRepository = com.example.wordlebattle.server.db.PostgresMatchHistoryRepository()
    val leaderboardService = com.example.wordlebattle.server.leaderboard.LeaderboardService(playerRepository, matchHistoryRepository)
    val authService = AuthService(playerRepository, autoCreateOnLogin = false)
    val connectionManager = ConnectionManager()
    val matchSessionManager = MatchSessionManager(connectionManager, playerRepository, matchHistoryRepository = matchHistoryRepository)
    val challengeService = ChallengeService(connectionManager, matchSessionManager)
    val router = MessageRouter(
        authService = authService,
        connectionManager = connectionManager,
        challengeService = challengeService,
        matchSessionManager = matchSessionManager,
        playerRepository = playerRepository,
        matchHistoryRepository = matchHistoryRepository,
        leaderboardService = leaderboardService
    )

    println("==================================================")
    println("  Wordle Battle Kotlin/JVM TCP Server (PvP Match Active)")
    println("  Port: $SERVER_PORT")
    println("==================================================")

    try {
        val serverSocket = ServerSocket(SERVER_PORT)
        println("[Server] Listening for TCP connections on port $SERVER_PORT...")

        while (true) {
            val socket = serverSocket.accept()
            val connection = ClientConnection(socket)
            println("[Server] Client connected: ${connection.id} (${socket.inetAddress.hostAddress}:${socket.port})")

            launch(Dispatchers.IO) {
                try {
                    while (true) {
                        val line = connection.readLine() ?: break
                        router.handleMessage(connection, line)
                    }
                } catch (e: Exception) {
                    println("[Server] Error on connection ${connection.id}: ${e.message}")
                } finally {
                    connectionManager.handleDisconnect(connection)
                    connection.close()
                    println("[Server] Client disconnected: ${connection.id}")
                }
            }
        }
    } catch (e: Exception) {
        println("[Server] Fatal Server Error: ${e.message}")
    }
}
