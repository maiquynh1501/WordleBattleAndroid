package com.example.wordlebattle.server

import com.example.wordlebattle.server.controller.ServerController
import com.example.wordlebattle.server.db.DatabaseFactory
import com.example.wordlebattle.server.db.ExposedMatchHistoryRepository
import com.example.wordlebattle.server.db.ExposedPlayerRepository
import com.example.wordlebattle.server.network.ClientConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.net.ServerSocket

const val SERVER_PORT = 9090

// Clients send PING every 10s; a connection silent for this long is treated as dead
const val CLIENT_READ_TIMEOUT_MS = 30_000

// How long a player who drops mid-PvP-match has to reconnect before forfeiting
const val PVP_RECONNECT_GRACE_MS = 15_000L

fun main() = runBlocking {
    DatabaseFactory.init()
    val controller = ServerController(
        playerRepository = ExposedPlayerRepository(),
        matchHistoryRepository = ExposedMatchHistoryRepository(),
        reconnectGraceMs = PVP_RECONNECT_GRACE_MS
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
            socket.soTimeout = CLIENT_READ_TIMEOUT_MS
            val connection = ClientConnection(socket)
            println("[Server] Client connected: ${connection.id} (${socket.inetAddress.hostAddress}:${socket.port})")

            launch(Dispatchers.IO) {
                try {
                    while (true) {
                        val line = connection.readLine() ?: break
                        controller.handleMessage(connection, line)
                    }
                } catch (e: Exception) {
                    println("[Server] Error on connection ${connection.id}: ${e.message}")
                } finally {
                    controller.handleDisconnect(connection)
                    connection.close()
                    println("[Server] Client disconnected: ${connection.id}")
                }
            }
        }
    } catch (e: Exception) {
        println("[Server] Fatal Server Error: ${e.message}")
    }
}
