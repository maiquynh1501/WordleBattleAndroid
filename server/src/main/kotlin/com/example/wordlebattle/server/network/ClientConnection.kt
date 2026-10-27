package com.example.wordlebattle.server.network

import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.io.PrintWriter
import java.net.Socket
import java.util.UUID

class ClientConnection(
    val socket: Socket,
    val id: String = UUID.randomUUID().toString()
) {
    var authenticatedPlayerId: String? = null
    var authenticatedUsername: String? = null

    // Protocol is UTF-8 on both ends; never rely on the platform charset (cp1252 on Windows JDK 17)
    private val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
    private val writer = PrintWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8), true)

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
