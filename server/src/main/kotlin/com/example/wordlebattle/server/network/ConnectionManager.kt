package com.example.wordlebattle.server.network

import com.example.wordlebattle.server.protocol.Message
import com.example.wordlebattle.server.protocol.OnlinePlayerDto
import com.example.wordlebattle.server.protocol.OnlinePlayersUpdatePayload
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap

data class PlayerSession(
    val playerId: String,
    val username: String,
    @Volatile var pvpScore: Double = 0.0,
    @Volatile var pveScore: Double = 0.0,
    @Volatile var totalScore: Double = 0.0,
    @Volatile var status: String = "idle",
    val connection: ClientConnection
)

class ConnectionManager {
    // Maps playerId -> active PlayerSession
    private val playerSessions = ConcurrentHashMap<String, PlayerSession>()
    private val json = Json { ignoreUnknownKeys = true }

    var onPlayerDisconnected: ((playerId: String) -> Unit)? = null
    private val disconnectListeners = java.util.concurrent.CopyOnWriteArrayList<(playerId: String) -> Unit>()

    fun addOnPlayerDisconnectedListener(listener: (playerId: String) -> Unit) {
        disconnectListeners.add(listener)
    }

    fun notifyDisconnectListeners(playerId: String) {
        onPlayerDisconnected?.invoke(playerId)
        for (listener in disconnectListeners) {
            try {
                listener.invoke(playerId)
            } catch (e: Exception) {
                println("[ConnectionManager] Error in disconnect listener: ${e.message}")
            }
        }
    }

    fun registerSession(
        playerId: String,
        username: String,
        newConnection: ClientConnection,
        totalScore: Double = 0.0,
        status: String = "idle",
        pvpScore: Double = 0.0,
        pveScore: Double = 0.0
    ) {
        val existingSession = playerSessions[playerId]
        if (existingSession != null && existingSession.connection !== newConnection) {
            println("[ConnectionManager] Duplicate login detected for player $username ($playerId). Closing old connection.")
            notifyDisconnectListeners(playerId)
            existingSession.connection.authenticatedPlayerId = null
            existingSession.connection.authenticatedUsername = null
            try {
                existingSession.connection.close()
            } catch (_: Exception) {}
        }

        val effPvp = if (pvpScore == 0.0 && pveScore == 0.0 && totalScore > 0.0) totalScore else pvpScore
        val effTotal = if (totalScore > 0.0 && pvpScore == 0.0 && pveScore == 0.0) totalScore else (effPvp + pveScore)

        newConnection.authenticatedPlayerId = playerId
        newConnection.authenticatedUsername = username
        playerSessions[playerId] = PlayerSession(
            playerId = playerId,
            username = username,
            pvpScore = effPvp,
            pveScore = pveScore,
            totalScore = effTotal,
            status = status,
            connection = newConnection
        )
        println("[ConnectionManager] Player $username ($playerId) registered active session [totalScore=$effTotal, pvp=$effPvp, pve=$pveScore].")
    }

    fun removeConnection(connection: ClientConnection): Boolean {
        val pid = connection.authenticatedPlayerId
        if (pid != null) {
            val currentSession = playerSessions[pid]
            if (currentSession != null && currentSession.connection === connection) {
                playerSessions.remove(pid)
                println("[ConnectionManager] Removed session for player ${connection.authenticatedUsername} ($pid).")
                connection.authenticatedPlayerId = null
                connection.authenticatedUsername = null
                return true
            }
        }
        return false
    }

    fun handleDisconnect(connection: ClientConnection) {
        val pid = connection.authenticatedPlayerId
        val wasAuthenticated = removeConnection(connection)
        if (wasAuthenticated) {
            if (pid != null) {
                notifyDisconnectListeners(pid)
            }
            broadcastOnlinePlayersUpdate()
        }
    }

    fun getSession(playerId: String): ClientConnection? {
        return playerSessions[playerId]?.connection
    }

    fun getPlayerSession(playerId: String): PlayerSession? {
        return playerSessions[playerId]
    }

    fun getActiveSessionsCount(): Int = playerSessions.size

    fun getAllOnlinePlayers(): List<OnlinePlayerDto> {
        return playerSessions.values
            .map { session ->
                OnlinePlayerDto(
                    id = session.playerId,
                    username = session.username,
                    totalScore = session.totalScore,
                    pvpScore = session.pvpScore,
                    status = session.status
                )
            }
            .sortedWith(
                compareByDescending<OnlinePlayerDto> { it.status != "offline" }
                    .thenByDescending { it.pvpScore }
                    .thenBy { it.username }
            )
    }

    fun setPlayerStatus(playerId: String, status: String): Boolean {
        val session = playerSessions[playerId] ?: return false
        session.status = status
        return true
    }

    fun updatePlayerScore(playerId: String, newScore: Double): Boolean {
        val session = playerSessions[playerId] ?: return false
        session.totalScore = newScore
        return true
    }

    fun updatePlayerScores(
        playerId: String,
        pvpScore: Double? = null,
        pveScore: Double? = null,
        totalScore: Double? = null
    ): Boolean {
        val session = playerSessions[playerId] ?: return false
        if (pvpScore != null) session.pvpScore = pvpScore
        if (pveScore != null) session.pveScore = pveScore
        session.totalScore = totalScore ?: (session.pvpScore + session.pveScore)
        return true
    }

    @Synchronized
    fun markPlayersBusyIfIdle(playerAId: String, playerBId: String): Boolean {
        val sessionA = playerSessions[playerAId] ?: return false
        val sessionB = playerSessions[playerBId] ?: return false
        if (sessionA.status != "idle" || sessionB.status != "idle") {
            return false
        }
        sessionA.status = "busy"
        sessionB.status = "busy"
        return true
    }

    fun broadcast(message: String) {
        for (session in playerSessions.values) {
            try {
                session.connection.send(message)
            } catch (e: Exception) {
                println("[ConnectionManager] Error broadcasting to ${session.username}: ${e.message}")
            }
        }
    }

    fun broadcastOnlinePlayersUpdate() {
        try {
            val players = getAllOnlinePlayers()
            val payload = json.encodeToString(OnlinePlayersUpdatePayload(players))
            val message = Message(
                type = "ONLINE_PLAYERS_UPDATE",
                payload = payload
            )
            broadcast(json.encodeToString(message))
        } catch (e: Exception) {
            println("[ConnectionManager] Failed to broadcast online players update: ${e.message}")
        }
    }
}
