package com.example.wordlebattle.server.network

import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.Socket
import java.util.UUID

class ClientConnection(
    val socket: Socket,
    val id: String = UUID.randomUUID().toString()
) {
    var authenticatedPlayerId: String? = null
    var authenticatedUsername: String? = null

    private val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
    private val writer = PrintWriter(socket.getOutputStream(), true)

    fun readLine(): String? {
        return try {
            reader.readLine()
        } catch (e: Exception) {
            null
        }
    }

    fun send(message: String) {
        try {
            synchronized(writer) {
                writer.println(message)
            }
        } catch (e: Exception) {
            // Write failure handled gracefully
        }
    }

    fun close() {
        try {
            socket.close()
        } catch (e: Exception) {
            // Ignore close exception
        }
    }
}
