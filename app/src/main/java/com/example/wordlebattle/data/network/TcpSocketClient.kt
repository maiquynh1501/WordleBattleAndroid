package com.example.wordlebattle.data.network

import com.example.wordlebattle.shared.protocol.CancelInvitePayload
import com.example.wordlebattle.shared.protocol.CancelRematchPayload
import com.example.wordlebattle.shared.protocol.LeaveMatchPayload
import com.example.wordlebattle.shared.protocol.LoginRequestPayload
import com.example.wordlebattle.shared.protocol.Message
import com.example.wordlebattle.shared.protocol.PveMatchResultPayload
import com.example.wordlebattle.shared.protocol.RegisterRequestPayload
import com.example.wordlebattle.shared.protocol.RematchRequestPayload
import com.example.wordlebattle.shared.protocol.RematchResponsePayload
import com.example.wordlebattle.shared.protocol.RespondInvitePayload
import com.example.wordlebattle.shared.protocol.SendInvitePayload
import com.example.wordlebattle.shared.protocol.SetPlayerStatusPayload
import com.example.wordlebattle.shared.protocol.SubmitGuessPayload
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.io.PrintWriter
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.atomic.AtomicInteger

enum class ConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED
}

class TcpSocketClient private constructor() {

    companion object {
        @Volatile
        private var instance: TcpSocketClient? = null

        fun getInstance(): TcpSocketClient {
            return instance ?: synchronized(this) {
                instance ?: TcpSocketClient().also { instance = it }
            }
        }
    }

    private val json = Json { ignoreUnknownKeys = true }
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private var socket: Socket? = null
    private var writer: PrintWriter? = null
    private var readerJob: Job? = null
    private var connectJob: Job? = null
    private var heartbeatJob: Job? = null
    private var reconnectJob: Job? = null

    // True between connect() and an explicit disconnect() (logout): drops are retried automatically
    @Volatile
    private var keepConnected = false

    private val _connectionStatus = MutableStateFlow(ConnectionStatus.DISCONNECTED)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _incomingMessages = MutableSharedFlow<Message>(extraBufferCapacity = 64)
    val incomingMessages: SharedFlow<Message> = _incomingMessages.asSharedFlow()

    // Debug stats
    val messagesSent = AtomicInteger(0)
    val messagesReceived = AtomicInteger(0)
    val reconnectCount = AtomicInteger(0)

    @Synchronized
    fun connect(host: String = NetworkConfig.serverHost, port: Int = NetworkConfig.serverPort) {
        if (_connectionStatus.value == ConnectionStatus.CONNECTED ||
            _connectionStatus.value == ConnectionStatus.CONNECTING) {
            return
        }

        _connectionStatus.value = ConnectionStatus.CONNECTING
        keepConnected = true
        reconnectJob?.cancel()
        reconnectJob = null

        connectJob?.cancel()
        connectJob = scope.launch {
            try {
                val s = Socket()
                s.connect(InetSocketAddress(host, port), NetworkConfig.TIMEOUT_MS)
                s.tcpNoDelay = true
                // Server answers every PING, so a silent socket means the link is dead
                s.soTimeout = NetworkConfig.READ_TIMEOUT_MS

                if (!isActive) {
                    s.close()
                    return@launch
                }

                socket = s
                writer = PrintWriter(OutputStreamWriter(s.getOutputStream(), Charsets.UTF_8), true)

                _connectionStatus.value = ConnectionStatus.CONNECTED
                reconnectCount.incrementAndGet()

                startHeartbeat()
                startReading(s)
            } catch (e: Exception) {
                if (isActive) {
                    println("[TcpSocketClient] Connect error: ${e.message}")
                    onConnectionLost()
                }
            }
        }
    }


    private fun startReading(s: Socket) {
        readerJob?.cancel()
        readerJob = scope.launch {
            try {
                val reader = BufferedReader(InputStreamReader(s.getInputStream(), Charsets.UTF_8))
                while (isActive) {
                    val line = reader.readLine() ?: break
                    messagesReceived.incrementAndGet()
                    try {
                        val msg = json.decodeFromString<Message>(line)
                        _incomingMessages.emit(msg)
                    } catch (pe: Exception) {
                        println("[TcpSocketClient] Parse error for line '$line': ${pe.message}")
                    }
                }
            } catch (e: Exception) {
                println("[TcpSocketClient] Socket read loop ended: ${e.message}")
            } finally {
                onConnectionLost()
            }
        }
    }

    private fun startHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            val ping = json.encodeToString(Message(type = "PING"))
            while (isActive) {
                delay(NetworkConfig.HEARTBEAT_INTERVAL_MS)
                try {
                    writer?.println(ping)
                } catch (_: Exception) {}
            }
        }
    }

    /** Unexpected drop: release the socket and keep retrying until connected or logged out. */
    private fun onConnectionLost() {
        closeSocket()
        if (!keepConnected) return
        synchronized(this) {
            if (reconnectJob?.isActive == true) return
            reconnectJob = scope.launch {
                delay(NetworkConfig.RECONNECT_DELAY_MS)
                if (keepConnected && _connectionStatus.value == ConnectionStatus.DISCONNECTED) {
                    connect()
                }
            }
        }
    }

    fun send(type: String, payloadObj: Any) {
        val payloadStr = when (payloadObj) {
            is String -> payloadObj
            is LoginRequestPayload -> json.encodeToString(payloadObj)
            is RegisterRequestPayload -> json.encodeToString(payloadObj)
            is SendInvitePayload -> json.encodeToString(payloadObj)
            is RespondInvitePayload -> json.encodeToString(payloadObj)
            is SubmitGuessPayload -> json.encodeToString(payloadObj)
            is RematchRequestPayload -> json.encodeToString(payloadObj)
            is RematchResponsePayload -> json.encodeToString(payloadObj)
            is CancelRematchPayload -> json.encodeToString(payloadObj)
            is LeaveMatchPayload -> json.encodeToString(payloadObj)
            is PveMatchResultPayload -> json.encodeToString(payloadObj)
            is SetPlayerStatusPayload -> json.encodeToString(payloadObj)
            is CancelInvitePayload -> json.encodeToString(payloadObj)
            else -> json.encodeToString(payloadObj.toString())
        }
        val msg = Message(type = type, payload = payloadStr)
        sendRaw(json.encodeToString(msg))
    }

    fun sendRaw(jsonMessage: String) {
        scope.launch {
            try {
                if (writer == null && _connectionStatus.value == ConnectionStatus.DISCONNECTED) {
                    connect()
                }

                var attempts = 0
                while (writer == null && attempts < 100) {
                    delay(100)
                    attempts++
                }

                val currentWriter = writer
                if (currentWriter != null) {
                    currentWriter.println(jsonMessage)
                    messagesSent.incrementAndGet()
                } else {
                    println("[TcpSocketClient] Failed to send, writer is null after waiting: $jsonMessage")
                }
            } catch (e: Exception) {
                println("[TcpSocketClient] Send error: ${e.message}")
            }
        }
    }

    /** Explicit disconnect (logout): stops automatic reconnection. */
    @Synchronized
    fun disconnect() {
        keepConnected = false
        reconnectJob?.cancel()
        reconnectJob = null
        closeSocket()
    }

    @Synchronized
    private fun closeSocket() {
        connectJob?.cancel()
        connectJob = null

        heartbeatJob?.cancel()
        heartbeatJob = null

        readerJob?.cancel()
        readerJob = null

        try {
            writer?.close()
        } catch (_: Exception) {}
        writer = null

        try {
            socket?.close()
        } catch (_: Exception) {}
        socket = null

        _connectionStatus.value = ConnectionStatus.DISCONNECTED
    }

    fun isConnected(): Boolean {
        return _connectionStatus.value == ConnectionStatus.CONNECTED && socket?.isConnected == true && socket?.isClosed == false
    }
}
