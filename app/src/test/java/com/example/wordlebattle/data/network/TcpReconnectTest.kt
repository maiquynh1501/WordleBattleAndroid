package com.example.wordlebattle.data.network

import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

class TcpReconnectTest {

    private val server = ServerSocket(0)

    @After
    fun tearDown() {
        TcpSocketClient.getInstance().disconnect()
        try { server.close() } catch (_: Exception) {}
    }

    @Test
    fun testClientReconnectsAutomaticallyAfterServerDropsConnection() {
        val accepted = LinkedBlockingQueue<Socket>()
        Thread {
            try {
                while (true) accepted.put(server.accept())
            } catch (_: Exception) {}
        }.start()

        NetworkConfig.serverHost = "127.0.0.1"
        NetworkConfig.serverPort = server.localPort
        TcpSocketClient.getInstance().connect()

        val first = accepted.poll(5, TimeUnit.SECONDS)
        assertNotNull("Client must connect", first)
        first!!.close() // server-side drop

        val second = accepted.poll(NetworkConfig.RECONNECT_DELAY_MS + 5_000, TimeUnit.MILLISECONDS)
        assertNotNull("Client must reconnect on its own after an unexpected drop", second)
        second!!.close()
    }

    @Test
    fun testExplicitDisconnectDoesNotReconnect() {
        val accepted = LinkedBlockingQueue<Socket>()
        Thread {
            try {
                while (true) accepted.put(server.accept())
            } catch (_: Exception) {}
        }.start()

        NetworkConfig.serverHost = "127.0.0.1"
        NetworkConfig.serverPort = server.localPort
        TcpSocketClient.getInstance().connect()
        assertNotNull(accepted.poll(5, TimeUnit.SECONDS))

        TcpSocketClient.getInstance().disconnect()
        val again = accepted.poll(NetworkConfig.RECONNECT_DELAY_MS + 2_000, TimeUnit.MILLISECONDS)
        assertTrue("Logout must not trigger a reconnect", again == null)
    }
}
