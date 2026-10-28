package com.example.wordlebattle.server.controller

import com.example.wordlebattle.shared.model.OnlinePlayer
import com.example.wordlebattle.shared.protocol.LoginRequestPayload
import com.example.wordlebattle.shared.protocol.LoginResponsePayload
import com.example.wordlebattle.shared.protocol.RegisterRequestPayload
import com.example.wordlebattle.shared.protocol.RegisterResponsePayload
import com.example.wordlebattle.server.db.DatabaseFactory
import com.example.wordlebattle.server.db.MatchHistoryDAO
import com.example.wordlebattle.server.db.PlayerDAO
import com.example.wordlebattle.server.db.scoreForResult
import com.example.wordlebattle.server.match.ServerWordleDictionary
import com.example.wordlebattle.shared.model.LeaderboardEntry
import com.example.wordlebattle.server.model.MatchSession
import com.example.wordlebattle.server.model.MatchStatus
import com.example.wordlebattle.server.model.PendingInvitation
import com.example.wordlebattle.server.model.PlayerMatchState
import com.example.wordlebattle.server.model.PlayerSession
import com.example.wordlebattle.shared.model.MatchRecord
import com.example.wordlebattle.shared.model.Player
import com.example.wordlebattle.server.network.ClientConnection
import com.example.wordlebattle.shared.protocol.*
import kotlinx.coroutines.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * The single server-side Control: routes every client message and owns all realtime state
 * (online sessions, invitations, PvP matches, rematches) plus auth, history and leaderboard.
 * Persistence goes through PlayerDAO / MatchHistoryDAO (DAO).
 */
class ServerController(
    private val playerDAO: PlayerDAO? = null,
    private val matchHistoryDAO: MatchHistoryDAO? = null,
    val guessTimeoutSeconds: Int = MatchSession.GUESS_TIMEOUT_SECONDS,
    // 0 = a disconnect forfeits immediately; > 0 = time a dropped player has to log back in
    private val reconnectGraceMs: Long = 0L,
    private val autoCreateOnLogin: Boolean = false,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
) {
    private val json = Json { ignoreUnknownKeys = true }

    // Online sessions: playerId -> active PlayerSession
    private val playerSessions = ConcurrentHashMap<String, PlayerSession>()

    // Invitations: "inviterId->targetId" -> pending invite
    private val pendingInvites = ConcurrentHashMap<String, PendingInvitation>()
    private val inviteLock = Any()

    // PvP matches
    private val activeMatches = ConcurrentHashMap<String, MatchSession>()
    private val playerToMatch = ConcurrentHashMap<String, String>()
    private val playerTimers = ConcurrentHashMap<String, Job>()
    private val matchLocks = ConcurrentHashMap<String, Any>()
    private val scoredMatchPlayerIds = ConcurrentHashMap.newKeySet<String>()

    val finishedMatches = ConcurrentHashMap<String, MatchSession>()
    data class PendingRematch(
        val matchId: String,
        val requesterId: String,
        val targetId: String
    )
    val pendingRematches = ConcurrentHashMap<String, PendingRematch>()
    private val rematchLock = Any()

    // Disconnected players waiting out the reconnect grace period
    private val pendingForfeits = ConcurrentHashMap<String, Job>()
    // Last MATCH_END per player, re-sent if it was missed while disconnected
    private val lastMatchEnd = ConcurrentHashMap<String, Pair<String, String>>()

    fun shutdown() {
        scope.cancel()
    }

    // ===================== Message routing =====================

    fun handleMessage(connection: ClientConnection, rawLine: String) {
        try {
            val msg = json.decodeFromString<Message>(rawLine)
            when (msg.type) {
                "PING" -> connection.send(json.encodeToString(Message(type = "PONG")))
                "LOGIN", "LOGIN_REQUEST" -> handleLogin(connection, msg.payload)
                "REGISTER", "REGISTER_REQUEST" -> handleRegister(connection, msg.payload)
                "ALL_PLAYERS_REQUEST" -> handleAllPlayersRequest(connection)
                "PVE_MATCH_RESULT" -> handlePveMatchResult(connection, msg.payload)
                "HISTORY_REQUEST" -> handleHistoryRequest(connection)
                "LEADERBOARD_REQUEST" -> handleLeaderboardRequest(connection)
                "UPDATE_SCORE" -> {
                    val pid = connection.authenticatedPlayerId
                    println("[ServerController] SECURITY: Rejected client UPDATE_SCORE attempt from $pid. Server is authoritative.")
                }
                "SEND_INVITE" -> sendInvite(connection, msg.payload)
                "CANCEL_INVITE" -> cancelInvite(connection, msg.payload)
                "RESPOND_INVITE" -> respondInvite(connection, msg.payload)
                "SET_PLAYER_STATUS" -> handleSetPlayerStatus(connection, msg.payload)
                "SUBMIT_GUESS" -> {
                    val pid = connection.authenticatedPlayerId
                    if (pid != null) {
                        submitGuess(pid, msg.payload)
                    } else {
                        // Unauthenticated connection: answer GUESS_ERROR "unauthorized"
                        val req = json.decodeFromString<SubmitGuessPayload>(msg.payload)
                        val err = GuessErrorPayload(matchId = req.matchId, reason = "unauthorized")
                        connection.send(json.encodeToString(Message(type = "GUESS_ERROR", payload = json.encodeToString(err))))
                    }
                }
                "REMATCH_REQUEST" -> {
                    val pid = connection.authenticatedPlayerId
                    if (pid != null) requestRematch(pid, msg.payload)
                }
                "REMATCH_RESPONSE" -> {
                    val pid = connection.authenticatedPlayerId
                    if (pid != null) respondRematch(pid, msg.payload)
                }
                "CANCEL_REMATCH" -> {
                    val pid = connection.authenticatedPlayerId
                    if (pid != null) cancelRematch(pid, msg.payload)
                }
                "LEAVE_MATCH" -> {
                    val pid = connection.authenticatedPlayerId
                    if (pid != null) leaveMatch(pid, msg.payload)
                }
                else -> {
                    println("[ServerController] Unknown message type '${msg.type}' from ${connection.id}")
                }
            }
        } catch (e: Exception) {
            println("[ServerController] Failed to parse message from ${connection.id}: $rawLine (${e.message})")
        }
    }

    // ===================== Auth =====================

    fun login(payload: LoginRequestPayload): LoginResponsePayload {
        val u = payload.username.trim()
        val p = payload.password.trim()
        val h = payload.passwordHash.trim().lowercase()

        if (u.isEmpty() || (p.isEmpty() && h.isEmpty())) {
            return LoginResponsePayload(
                success = false,
                error = "Vui lòng nhập đầy đủ thông tin tài khoản và mật khẩu."
            )
        }
        val repo = playerDAO
            ?: return LoginResponsePayload(success = false, error = "Tài khoản không tồn tại.")

        var player = repo.findByUsername(u)
        if (player == null) {
            if (autoCreateOnLogin && p.isNotEmpty()) {
                player = repo.createPlayer(
                    username = u,
                    plainPassword = p
                )
                println("[ServerController] Auto-created player account for: $u (${player.id}) [pvp=${player.pvpScore}, pve=${player.pveScore}, total=${player.totalScore}]")
            } else {
                return LoginResponsePayload(
                    success = false,
                    error = "Tài khoản không tồn tại."
                )
            }
        } else {
            val inputHash = if (p.isNotEmpty()) DatabaseFactory.hashPassword(p) else h
            if (player.passwordHash != inputHash) {
                return LoginResponsePayload(
                    success = false,
                    error = "Mật khẩu không đúng."
                )
            }
        }

        println("[ServerController] Login successful for user: ${player.username} (${player.id}) [pvp=${player.pvpScore}, pve=${player.pveScore}, total=${player.totalScore}]")
        return LoginResponsePayload(
            success = true,
            playerId = player.id,
            username = player.username,
            pvpScore = player.pvpScore,
            pveScore = player.pveScore,
            totalScore = player.totalScore,
            error = null
        )
    }

    fun register(payload: RegisterRequestPayload): RegisterResponsePayload {
        val u = payload.username.trim()
        val p = payload.password.trim()

        if (u.isEmpty() || p.isEmpty()) {
            return RegisterResponsePayload(
                success = false,
                error = "Vui lòng nhập đầy đủ thông tin tài khoản và mật khẩu."
            )
        }

        if (u.length < 3 || u.length > 18) {
            return RegisterResponsePayload(
                success = false,
                error = "Tên người dùng phải từ 3–18 ký tự."
            )
        }

        if (!u.matches(Regex("^[a-zA-Z0-9_]+$"))) {
            return RegisterResponsePayload(
                success = false,
                error = "Tên người dùng chỉ gồm chữ cái, số và dấu gạch dưới (_)."
            )
        }

        if (p.length < 4) {
            return RegisterResponsePayload(
                success = false,
                error = "Mật khẩu phải có ít nhất 4 ký tự."
            )
        }
        val repo = playerDAO
            ?: return RegisterResponsePayload(success = false, error = "Máy chủ chưa kết nối CSDL.")

        val existing = repo.findByUsername(u)
        if (existing != null) {
            return RegisterResponsePayload(
                success = false,
                error = "Tên người dùng đã tồn tại."
            )
        }

        val player = repo.createPlayer(
            username = u,
            plainPassword = p
        )
        println("[ServerController] Registered new player account for: $u (${player.id}) [pvp=${player.pvpScore}, pve=${player.pveScore}, total=${player.totalScore}]")

        return RegisterResponsePayload(
            success = true,
            playerId = player.id,
            username = player.username,
            pvpScore = player.pvpScore,
            pveScore = player.pveScore,
            totalScore = player.totalScore,
            error = null
        )
    }

    private fun handleLogin(connection: ClientConnection, payloadStr: String) {
        try {
            val loginRequest = json.decodeFromString<LoginRequestPayload>(payloadStr)
            val responsePayload = login(loginRequest)

            val loggedInId = responsePayload.playerId
            val loggedInName = responsePayload.username
            if (responsePayload.success && loggedInId != null && loggedInName != null) {
                // A player reconnecting into a running PvP match stays busy
                val inMatch = getMatchForPlayer(loggedInId) != null
                registerSession(
                    playerId = loggedInId,
                    username = loggedInName,
                    newConnection = connection,
                    totalScore = responsePayload.totalScore,
                    status = if (inMatch) "busy" else "idle",
                    pvpScore = responsePayload.pvpScore,
                    pveScore = responsePayload.pveScore
                )
            }

            val responseMessage = Message(
                type = "LOGIN_RESPONSE",
                payload = json.encodeToString(responsePayload)
            )
            connection.send(json.encodeToString(responseMessage))

            if (responsePayload.success && loggedInId != null) {
                broadcastOnlinePlayersUpdate()
                // Resume a PvP match / deliver a missed MATCH_END for a player coming back
                onPlayerReconnected(loggedInId)
            }

        } catch (e: Exception) {
            val errorPayload = LoginResponsePayload(
                success = false,
                error = "Cú pháp gói tin không hợp lệ."
            )
            val responseMessage = Message(
                type = "LOGIN_RESPONSE",
                payload = json.encodeToString(errorPayload)
            )
            connection.send(json.encodeToString(responseMessage))
        }
    }

    private fun handleRegister(connection: ClientConnection, payloadStr: String) {
        try {
            val registerRequest = json.decodeFromString<RegisterRequestPayload>(payloadStr)
            val responsePayload = register(registerRequest)

            val registeredId = responsePayload.playerId
            val registeredName = responsePayload.username
            if (responsePayload.success && registeredId != null && registeredName != null) {
                registerSession(
                    playerId = registeredId,
                    username = registeredName,
                    newConnection = connection,
                    totalScore = responsePayload.totalScore,
                    status = "idle",
                    pvpScore = responsePayload.pvpScore,
                    pveScore = responsePayload.pveScore
                )
            }

            val responseMessage = Message(
                type = "REGISTER_RESPONSE",
                payload = json.encodeToString(responsePayload)
            )
            connection.send(json.encodeToString(responseMessage))

            if (responsePayload.success && responsePayload.playerId != null) {
                broadcastOnlinePlayersUpdate()
            }

        } catch (e: Exception) {
            val errorPayload = RegisterResponsePayload(
                success = false,
                error = "Cú pháp gói tin không hợp lệ."
            )
            val responseMessage = Message(
                type = "REGISTER_RESPONSE",
                payload = json.encodeToString(errorPayload)
            )
            connection.send(json.encodeToString(responseMessage))
        }
    }

    // ===================== Online sessions / presence =====================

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
            println("[ServerController] Duplicate login detected for player $username ($playerId). Closing old connection.")
            onPlayerDisconnected(playerId)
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
            // In-memory copy of the player; the password hash is not kept in the session
            player = Player(
                id = playerId,
                username = username,
                passwordHash = "",
                pvpScore = effPvp,
                pveScore = pveScore,
                totalScore = effTotal
            ),
            status = status,
            connection = newConnection
        )
    }

    fun removeConnection(connection: ClientConnection): Boolean {
        val pid = connection.authenticatedPlayerId
        if (pid != null) {
            val currentSession = playerSessions[pid]
            if (currentSession != null && currentSession.connection === connection) {
                playerSessions.remove(pid)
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
                onPlayerDisconnected(pid)
            }
            broadcastOnlinePlayersUpdate()
        }
    }

    /** A player's connection is gone: settle their match/rematch first, then drop their invitations. */
    fun onPlayerDisconnected(playerId: String) {
        try {
            handleMatchDisconnect(playerId)
        } catch (e: Exception) {
            println("[ServerController] Error handling match disconnect: ${e.message}")
        }
        try {
            handleInviteDisconnect(playerId)
        } catch (e: Exception) {
            println("[ServerController] Error handling invite disconnect: ${e.message}")
        }
    }

    fun getSession(playerId: String): ClientConnection? {
        return playerSessions[playerId]?.connection
    }

    fun getPlayerSession(playerId: String): PlayerSession? {
        return playerSessions[playerId]
    }

    fun getActiveSessionsCount(): Int = playerSessions.size

    fun getAllOnlinePlayers(): List<OnlinePlayer> {
        return playerSessions.values
            .map { session ->
                OnlinePlayer(
                    id = session.playerId,
                    username = session.username,
                    totalScore = session.totalScore,
                    pvpScore = session.pvpScore,
                    status = session.status
                )
            }
            .sortedWith(
                compareByDescending<OnlinePlayer> { it.status != "offline" }
                    .thenByDescending { it.pvpScore }
                    .thenBy { it.username }
            )
    }

    fun setPlayerStatus(playerId: String, status: String): Boolean {
        val session = playerSessions[playerId] ?: return false
        session.status = status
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
                println("[ServerController] Error broadcasting to ${session.username}: ${e.message}")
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
            println("[ServerController] Failed to broadcast online players update: ${e.message}")
        }
    }

    private fun handleSetPlayerStatus(connection: ClientConnection, payloadStr: String) {
        val pid = connection.authenticatedPlayerId
        if (pid == null) {
            println("[ServerController] SET_PLAYER_STATUS rejected: unauthenticated connection")
            return
        }

        // Validate that this connection is the currently active registered session for pid
        val currentSession = getPlayerSession(pid)
        if (currentSession != null && currentSession.connection !== connection) {
            println("[ServerController] SET_PLAYER_STATUS rejected: stale connection for player $pid")
            return
        }

        val req = try {
            json.decodeFromString<SetPlayerStatusPayload>(payloadStr)
        } catch (e: Exception) {
            println("[ServerController] ERROR decoding SetPlayerStatusPayload from $pid: '$payloadStr' (${e.message})")
            return
        }

        // Server is authoritative for PvP: a client cannot switch from busy to idle if actively in a PvP match
        if (req.status == "idle" && getMatchForPlayer(pid) != null) {
            println("[ServerController] Player $pid attempted to change status to 'idle' while in active PvP match. Ignored.")
            return
        }

        if (req.status == "busy" || req.status == "idle") {
            setPlayerStatus(pid, req.status)
            if (req.status == "busy") {
                cleanUpAllInvitesForPlayer(pid)
            } else if (req.status == "idle") {
                markPlayerLeftFinishedMatches(pid)
            }
            broadcastOnlinePlayersUpdate()
        }
    }

    private fun handleAllPlayersRequest(connection: ClientConnection) {
        val allDbPlayers = playerDAO?.getAllPlayers() ?: emptyList()
        val dtos = allDbPlayers.map { entity ->
            val session = getPlayerSession(entity.id)
            val status = when {
                session == null -> "offline"
                session.status == "busy" -> "busy"
                else -> "idle"
            }
            val effTotal = session?.totalScore ?: entity.totalScore
            val effPvp = session?.pvpScore ?: entity.pvpScore
            OnlinePlayer(
                id = entity.id,
                username = entity.username,
                totalScore = effTotal,
                pvpScore = effPvp,
                status = status
            )
        }.sortedWith(
            compareByDescending<OnlinePlayer> { it.status != "offline" }
                .thenByDescending { it.pvpScore }
                .thenBy { it.username }
        )
        val respMsg = Message(
            type = "ALL_PLAYERS_RESPONSE",
            payload = json.encodeToString(AllPlayersResponsePayload(dtos))
        )
        connection.send(json.encodeToString(respMsg))
    }

    // ===================== Invitations =====================

    fun getPendingInvitesCount(): Int = pendingInvites.size
    fun hasPendingInviteFrom(inviterId: String): Boolean = pendingInvites.values.any { it.inviterId == inviterId }
    fun hasPendingInviteFor(targetId: String): Boolean = pendingInvites.values.any { it.targetId == targetId }

    fun sendInvite(inviterConnection: ClientConnection, payloadStr: String) {
        val inviterId = inviterConnection.authenticatedPlayerId ?: return
        val inviterSession = getPlayerSession(inviterId) ?: return

        val req = try {
            json.decodeFromString<SendInvitePayload>(payloadStr)
        } catch (_: Exception) {
            return
        }

        val targetId = req.targetId

        // 1. Cannot invite self
        if (targetId == inviterId) {
            sendInviteResult(inviterConnection, targetId, "cannot_invite_self")
            return
        }

        // 2. Inviter must be idle
        if (inviterSession.status != "idle") {
            println("[ServerController] SEND_INVITE rejected: inviter $inviterId is busy (status=${inviterSession.status})")
            sendInviteResult(inviterConnection, targetId, "player_busy")
            return
        }

        // 3. Target must be online
        val targetSession = getPlayerSession(targetId)
        if (targetSession == null) {
            println("[ServerController] SEND_INVITE rejected: target $targetId is offline")
            sendInviteResult(inviterConnection, targetId, "target_offline")
            return
        }

        // 4. Target must be idle and not in an active match
        if (targetSession.status != "idle" || getMatchForPlayer(targetId) != null) {
            println("[ServerController] SEND_INVITE rejected: target $targetId is busy (status='${targetSession.status}')")
            sendInviteResult(inviterConnection, targetId, "target_busy")
            return
        }

        // Valid: store pending invitation and schedule 15s timeout
        val inviteKey = "$inviterId->$targetId"
        val invite = PendingInvitation(
            inviter = inviterSession,
            target = targetSession,
            createdAt = System.currentTimeMillis()
        )
        val timeoutJob = scope.launch {
            delay(15_000L)
            handleInviteTimeout(inviteKey, inviterId, targetId)
        }
        invite.timeoutJob = timeoutJob

        synchronized(inviteLock) {
            val oldInvite = pendingInvites.put(inviteKey, invite)
            oldInvite?.timeoutJob?.cancel()
        }

        // Send RECEIVE_INVITE to target
        val receivePayload = ReceiveInvitePayload(
            fromId = inviterSession.playerId,
            fromUsername = inviterSession.username,
            fromScore = inviterSession.totalScore
        )
        val msg = Message(type = "RECEIVE_INVITE", payload = json.encodeToString(receivePayload))
        targetSession.connection.send(json.encodeToString(msg))
    }

    private fun sendInviteResult(connection: ClientConnection?, targetId: String, reason: String) {
        val result = InviteResultPayload(targetId = targetId, accepted = false, reason = reason)
        val msg = Message(type = "INVITE_RESULT", payload = json.encodeToString(result))
        connection?.send(json.encodeToString(msg))
    }

    private fun sendInviteCancelled(inviterId: String, targetId: String) {
        val cancelPayload = CancelInvitePayload(fromId = inviterId, targetId = targetId)
        val cancelMsg = Message(type = "INVITE_CANCELLED", payload = json.encodeToString(cancelPayload))
        getSession(targetId)?.send(json.encodeToString(cancelMsg))
    }

    private fun handleInviteTimeout(inviteKey: String, inviterId: String, targetId: String) {
        val removed = synchronized(inviteLock) {
            val current = pendingInvites[inviteKey]
            if (current != null && current.createdAt <= System.currentTimeMillis() - 14_500L) {
                pendingInvites.remove(inviteKey)
            } else {
                null
            }
        } ?: return

        println("[ServerController] Invitation $inviteKey expired after 15s.")
        sendInviteResult(getSession(inviterId), targetId, "timeout")
        sendInviteCancelled(inviterId, targetId)
    }

    fun cancelInvite(inviterConnection: ClientConnection, payloadStr: String) {
        val inviterId = inviterConnection.authenticatedPlayerId ?: return
        val req = try {
            json.decodeFromString<CancelInvitePayload>(payloadStr)
        } catch (_: Exception) {
            return
        }
        cancelInvite(inviterId = inviterId, targetId = req.targetId)
    }

    fun cancelInvite(inviterId: String, targetId: String) {
        val inviteKey = "$inviterId->$targetId"
        val invite = synchronized(inviteLock) {
            pendingInvites.remove(inviteKey)
        } ?: return

        invite.timeoutJob?.cancel()
        println("[ServerController] Invitation $inviteKey cancelled by inviter.")
        sendInviteResult(getSession(inviterId), targetId, "cancelled")
        sendInviteCancelled(inviterId, targetId)
    }

    fun respondInvite(targetConnection: ClientConnection, payloadStr: String) {
        val targetId = targetConnection.authenticatedPlayerId ?: return
        val req = try {
            json.decodeFromString<RespondInvitePayload>(payloadStr)
        } catch (_: Exception) {
            return
        }
        respondInvite(targetPlayerId = targetId, inviterPlayerId = req.fromId, accept = req.accept)
    }

    fun respondInvite(targetPlayerId: String, inviterPlayerId: String, accept: Boolean) {
        val inviteKey = "$inviterPlayerId->$targetPlayerId"

        synchronized(inviteLock) {
            val invite = pendingInvites.remove(inviteKey) ?: return
            invite.timeoutJob?.cancel()

            if (!accept) {
                sendInviteResult(getSession(inviterPlayerId), targetPlayerId, "rejected")
                return
            }

            // Accepted: Atomically mark both players as busy
            if (!markPlayersBusyIfIdle(inviterPlayerId, targetPlayerId)) {
                sendInviteResult(getSession(inviterPlayerId), targetPlayerId, "player_busy")
                return
            }

            // Clean up any other pending invitations involving either player
            cleanUpAllInvitesForPlayers(inviterPlayerId, targetPlayerId)

            // Broadcast presence update (both players are now "busy")
            broadcastOnlinePlayersUpdate()

            val matchId = UUID.randomUUID().toString()
            val inviterSession = getPlayerSession(inviterPlayerId)
            val targetSession = getPlayerSession(targetPlayerId)

            if (inviterSession != null && targetSession != null) {
                createMatch(
                    matchId = matchId,
                    playerAId = inviterSession.playerId,
                    playerAUsername = inviterSession.username,
                    playerATotalScore = inviterSession.totalScore,
                    playerBId = targetSession.playerId,
                    playerBUsername = targetSession.username,
                    playerBTotalScore = targetSession.totalScore
                )
            }
        }
    }

    private fun cleanUpAllInvitesForPlayers(playerAId: String, playerBId: String) {
        val iterator = pendingInvites.entries.iterator()
        while (iterator.hasNext()) {
            val invite = iterator.next().value
            val involvesA = (invite.inviterId == playerAId || invite.targetId == playerAId)
            val involvesB = (invite.inviterId == playerBId || invite.targetId == playerBId)
            if (involvesA || involvesB) {
                iterator.remove()
                invite.timeoutJob?.cancel()
                // If a third-party was waiting for player A or B
                if (invite.inviterId != playerAId && invite.inviterId != playerBId) {
                    sendInviteResult(getSession(invite.inviterId), invite.targetId, "target_busy")
                }
            }
        }
    }

    private fun handleInviteDisconnect(playerId: String) {
        synchronized(inviteLock) {
            val iterator = pendingInvites.entries.iterator()
            while (iterator.hasNext()) {
                val invite = iterator.next().value
                if (invite.inviterId == playerId) {
                    // Inviter disconnected: remove invite
                    iterator.remove()
                    invite.timeoutJob?.cancel()
                } else if (invite.targetId == playerId) {
                    // Target disconnected before responding
                    iterator.remove()
                    invite.timeoutJob?.cancel()
                    sendInviteResult(getSession(invite.inviterId), playerId, "target_disconnected")
                }
            }
        }
    }

    fun cleanUpAllInvitesForPlayer(playerId: String) {
        synchronized(inviteLock) {
            val iterator = pendingInvites.entries.iterator()
            while (iterator.hasNext()) {
                val invite = iterator.next().value
                if (invite.targetId == playerId) {
                    iterator.remove()
                    invite.timeoutJob?.cancel()
                    sendInviteResult(getSession(invite.inviterId), playerId, "target_busy")
                } else if (invite.inviterId == playerId) {
                    iterator.remove()
                    invite.timeoutJob?.cancel()
                    sendInviteCancelled(playerId, invite.targetId)
                }
            }
        }
    }

    // ===================== PvP matches =====================

    fun getActiveMatchesCount(): Int = activeMatches.size
    fun getMatchForPlayer(playerId: String): MatchSession? = playerToMatch[playerId]?.let { activeMatches[it] }

    // Player snapshot at match start: online session data with the score passed in by the caller
    private fun matchPlayer(playerId: String, username: String, totalScore: Double): Player =
        getPlayerSession(playerId)?.player?.copy(username = username, totalScore = totalScore)
            ?: Player(id = playerId, username = username, passwordHash = "", totalScore = totalScore)

    fun createMatch(
        matchId: String,
        playerAId: String, playerAUsername: String, playerATotalScore: Double,
        playerBId: String, playerBUsername: String, playerBTotalScore: Double,
        customSecretWord: String? = null
    ): MatchSession {
        val secretWord = customSecretWord?.uppercase() ?: ServerWordleDictionary.getRandomWord()
        val now = System.currentTimeMillis()

        val session = MatchSession(
            matchId = matchId,
            secretWord = secretWord,
            playerA = PlayerMatchState(
                player = matchPlayer(playerAId, playerAUsername, playerATotalScore),
                lastGuessStartTime = now
            ),
            playerB = PlayerMatchState(
                player = matchPlayer(playerBId, playerBUsername, playerBTotalScore),
                lastGuessStartTime = now
            ),
            status = MatchStatus.ACTIVE
        )

        activeMatches[matchId] = session
        playerToMatch[playerAId] = matchId
        playerToMatch[playerBId] = matchId
        matchLocks[matchId] = Any()

        println("[ServerController] Match $matchId created: ${playerAUsername} vs ${playerBUsername}")

        sendGameStart(session, session.playerA, session.playerB)
        sendGameStart(session, session.playerB, session.playerA)

        // Start per-player timers
        startPlayerTimer(session, playerAId)
        startPlayerTimer(session, playerBId)

        return session
    }

    private fun sendGameStart(session: MatchSession, to: PlayerMatchState, opponent: PlayerMatchState) {
        val conn = getSession(to.playerId) ?: return
        val payload = GameStartPayload(
            matchId = session.matchId,
            guessTimeoutSeconds = guessTimeoutSeconds,
            opponent = OpponentDto(
                id = opponent.playerId,
                username = opponent.username,
                totalScore = opponent.totalScore
            )
        )
        val msg = Message(type = "GAME_START", payload = json.encodeToString(payload))
        conn.send(json.encodeToString(msg))
    }

    fun submitGuess(playerId: String, payloadStr: String) {
        val req = try {
            json.decodeFromString<SubmitGuessPayload>(payloadStr)
        } catch (_: Exception) {
            return
        }

        val matchId = req.matchId
        val session = activeMatches[matchId] ?: finishedMatches[matchId] ?: run {
            sendGuessError(playerId, matchId, "match_not_found")
            return
        }
        val lock = matchLocks[matchId] ?: this

        synchronized(lock) {
            val playerState = session.getPlayerState(playerId)
            if (playerState == null) {
                sendGuessError(playerId, matchId, "not_in_match")
                return
            }

            if (playerState.isFinished) {
                sendGuessError(playerId, matchId, "already_finished")
                return
            }

            if (session.status != MatchStatus.ACTIVE) {
                sendGuessError(playerId, matchId, "match_finished")
                return
            }

            val guess = req.guess.uppercase()

            if (guess.length != 5) {
                sendGuessError(playerId, matchId, "invalid_length")
                return
            }

            if (!ServerWordleDictionary.isValidGuess(guess)) {
                sendGuessError(playerId, matchId, "invalid_word")
                return
            }

            // Cancel current timer for this player
            cancelPlayerTimer(playerId)

            // Perform Wordle evaluation
            val result = ServerWordleDictionary.checkGuess(guess, session.secretWord)
            val isCorrect = result.all { it == "CORRECT" }

            playerState.guesses.add(guess)
            playerState.results.add(result)
            playerState.guessTimestamps.add(System.currentTimeMillis())

            if (isCorrect) {
                playerState.solved = true
            } else if (playerState.totalAttempts >= MatchSession.MAX_GUESSES) {
                playerState.failed = true
            }

            // Send GUESS_RESULT to the guessing player
            val guessResultPayload = GuessResultPayload(
                matchId = matchId,
                guess = guess,
                result = result,
                guessNumber = playerState.totalAttempts,
                isCorrect = isCorrect,
                remainingGuesses = playerState.remainingGuesses
            )
            val msg = Message(type = "GUESS_RESULT", payload = json.encodeToString(guessResultPayload))
            getSession(playerId)?.send(json.encodeToString(msg))

            // Send opponent progress to the other player
            val opponentState = session.getOpponentState(playerId)
            if (opponentState != null) {
                sendOpponentProgress(matchId, opponentState.playerId, playerState, result)
            }

            // Check if match should end
            if (session.shouldFinish()) {
                finishMatch(session)
            } else if (!playerState.isFinished) {
                // Start next timer for this player
                playerState.lastGuessStartTime = System.currentTimeMillis()
                startPlayerTimer(session, playerId)
            }
        }
    }

    private fun sendOpponentProgress(matchId: String, toPlayerId: String, playerState: PlayerMatchState, result: List<String>) {
        val progressPayload = OpponentProgressPayload(
            matchId = matchId,
            opponentGuessCount = playerState.totalAttempts,
            opponentFinished = playerState.isFinished,
            guess = "",
            result = result
        )
        val progressMsg = Message(type = "OPPONENT_PROGRESS", payload = json.encodeToString(progressPayload))
        getSession(toPlayerId)?.send(json.encodeToString(progressMsg))
    }

    private fun startPlayerTimer(session: MatchSession, playerId: String) {
        cancelPlayerTimer(playerId)
        val matchId = session.matchId

        val job = scope.launch {
            delay(guessTimeoutSeconds * 1000L)
            handleGuessTimeout(matchId, playerId)
        }
        playerTimers[playerId] = job
    }

    private fun cancelPlayerTimer(playerId: String) {
        playerTimers.remove(playerId)?.cancel()
    }

    private fun handleGuessTimeout(matchId: String, playerId: String) {
        val session = activeMatches[matchId] ?: return
        val lock = matchLocks[matchId] ?: return

        synchronized(lock) {
            if (session.status != MatchStatus.ACTIVE) return
            val playerState = session.getPlayerState(playerId) ?: return
            if (playerState.isFinished) return

            playerState.timedOutCount++
            playerState.guessTimestamps.add(System.currentTimeMillis())

            // Each timeout consumes a guess slot
            if (playerState.totalAttempts >= MatchSession.MAX_GUESSES) {
                playerState.failed = true
            }

            // Send GUESS_TIMEOUT to the timed-out player
            val timeoutPayload = GuessTimeoutPayload(
                matchId = matchId,
                guessNumber = playerState.totalAttempts,
                remainingGuesses = playerState.remainingGuesses
            )
            val msg = Message(type = "GUESS_TIMEOUT", payload = json.encodeToString(timeoutPayload))
            getSession(playerId)?.send(json.encodeToString(msg))

            // Notify opponent of progress
            val opponentState = session.getOpponentState(playerId)
            if (opponentState != null) {
                sendOpponentProgress(matchId, opponentState.playerId, playerState, List(5) { "ABSENT" })
            }

            if (session.shouldFinish()) {
                finishMatch(session)
            } else if (!playerState.isFinished) {
                playerState.lastGuessStartTime = System.currentTimeMillis()
                startPlayerTimer(session, playerId)
            }
        }
    }

    private fun handleMatchDisconnect(playerId: String) {
        synchronized(rematchLock) {
            // Clean up any pending rematch involving this player
            for ((mid, pending) in pendingRematches) {
                if (pending.targetId == playerId) {
                    pendingRematches.remove(mid)
                    sendRematchResult(pending.requesterId, mid, accepted = false, reason = "opponent_disconnected")
                } else if (pending.requesterId == playerId) {
                    pendingRematches.remove(mid)
                    sendRematchResult(pending.targetId, mid, accepted = false, reason = "opponent_disconnected")
                }
            }

            // Mark player as left from finished matches
            for ((mid, session) in finishedMatches) {
                if (session.getPlayerState(playerId) != null) {
                    session.markPlayerLeft(playerId)
                    if (session.haveBothPlayersLeft()) {
                        finishedMatches.remove(mid)
                    }
                }
            }
        }

        val matchId = playerToMatch[playerId] ?: return
        if (activeMatches[matchId]?.status != MatchStatus.ACTIVE) return

        if (reconnectGraceMs > 0) {
            // Give the player time to reconnect; the match keeps running meanwhile
            pendingForfeits.remove(playerId)?.cancel()
            pendingForfeits[playerId] = scope.launch {
                delay(reconnectGraceMs)
                pendingForfeits.remove(playerId)
                if (getSession(playerId) == null) {
                    forfeitDisconnectedPlayer(matchId, playerId)
                }
            }
            return
        }
        forfeitDisconnectedPlayer(matchId, playerId)
    }

    private fun forfeitDisconnectedPlayer(matchId: String, playerId: String) {
        val session = activeMatches[matchId] ?: return
        val lock = matchLocks[matchId] ?: return

        synchronized(lock) {
            if (session.status != MatchStatus.ACTIVE) return
            val playerState = session.getPlayerState(playerId) ?: return

            playerState.disconnected = true
            cancelPlayerTimer(playerId)

            // Disconnected player loses, opponent wins
            finishMatch(session)
        }
    }

    fun onPlayerReconnected(playerId: String) {
        pendingForfeits.remove(playerId)?.cancel()

        // The match may have ended while the player was away: deliver the result they missed
        val (matchId, msg) = lastMatchEnd[playerId] ?: return
        val finished = finishedMatches[matchId] ?: return
        if (!finished.hasPlayerLeft(playerId)) {
            setPlayerStatus(playerId, "busy")
            getSession(playerId)?.send(msg)
        }
    }

    internal fun finishMatch(session: MatchSession) {
        val lock = matchLocks[session.matchId] ?: session
        synchronized(lock) {
            if (session.status == MatchStatus.FINISHED) return
            session.determineResult()
            session.status = MatchStatus.FINISHED

            cancelPlayerTimer(session.playerA.playerId)
            cancelPlayerTimer(session.playerB.playerId)

            // Players remain busy while viewing the match result screen.
            // Only set a player to idle if they have already left the match or disconnected.
            for (p in listOf(session.playerA, session.playerB)) {
                val leftOrGone = session.hasPlayerLeft(p.playerId) || p.disconnected
                setPlayerStatus(p.playerId, if (leftOrGone) "idle" else "busy")
            }

            val winnerId = session.winnerId
            val isDraw = session.isDraw
            fun resultFor(p: PlayerMatchState) = if (isDraw) "draw" else if (winnerId == p.playerId) "win" else "loss"
            val resultA = resultFor(session.playerA)
            val resultB = resultFor(session.playerB)
            val playerAScoreDelta = scoreForResult(resultA)
            val playerBScoreDelta = scoreForResult(resultB)

            val durationA = matchDuration(session, session.playerA)
            val durationB = matchDuration(session, session.playerB)

            val dateStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(java.util.Date())
            val now = System.currentTimeMillis()

            val recA = pvpRecord(session, session.playerA, session.playerB, resultA, playerAScoreDelta, durationA, durationB, now, dateStr)
            val recB = pvpRecord(session, session.playerB, session.playerA, resultB, playerBScoreDelta, durationB, durationA, now, dateStr)

            // Idempotent history persistence: recordMatch returns true only if record is newly inserted in DB.
            // Also deduplicate via in-memory set to guard against double scoring.
            val recordedA = persistRecord(recA)
            val recordedB = persistRecord(recB)

            // Add score ONLY if this match was newly recorded (prevents duplicate scoring)
            val finalScoreA = applyPvpScore(session.playerA, recordedA, playerAScoreDelta)
            val finalScoreB = applyPvpScore(session.playerB, recordedB, playerBScoreDelta)

            // Cleanup active matches
            activeMatches.remove(session.matchId)
            playerToMatch.remove(session.playerA.playerId)
            playerToMatch.remove(session.playerB.playerId)
            matchLocks.remove(session.matchId)

            // Cache finished match for rematch
            finishedMatches[session.matchId] = session

            // Send MATCH_END to both players with authoritative scores
            sendMatchEnd(session, session.playerA, finalScoreA, finalScoreB)
            sendMatchEnd(session, session.playerB, finalScoreB, finalScoreA)

            broadcastOnlinePlayersUpdate()

            println("[ServerController] Match ${session.matchId} finished. Winner: ${session.winnerId ?: "DRAW"}. Deltas: A(+$playerAScoreDelta, recorded=$recordedA), B(+$playerBScoreDelta, recorded=$recordedB). Final: A($finalScoreA), B($finalScoreB)")

            scheduleFinishedMatchRelease(session.matchId, session.playerA.playerId, session.playerB.playerId)
        }
    }

    private fun matchDuration(session: MatchSession, p: PlayerMatchState): Double =
        if (p.guessTimestamps.isNotEmpty()) {
            maxOf(1.0, (p.guessTimestamps.last() - session.createdAt).toDouble() / 1000.0)
        } else 0.0

    private fun pvpRecord(
        session: MatchSession,
        me: PlayerMatchState,
        opp: PlayerMatchState,
        result: String,
        score: Double,
        myTime: Double,
        oppTime: Double,
        now: Long,
        dateStr: String
    ) = MatchRecord(
        id = "${session.matchId}-${me.playerId}",
        matchId = session.matchId,
        playerId = me.playerId,
        opponentId = opp.playerId,
        opponentUsername = opp.username,
        opponentTotalScore = opp.totalScore,
        result = result,
        score = score,
        myGuesses = if (me.solved) me.guessCount else me.totalAttempts,
        opponentGuesses = if (opp.solved) opp.guessCount else opp.totalAttempts,
        myTime = myTime,
        opponentTime = oppTime,
        mode = "pvp",
        secretWord = session.secretWord,
        createdAt = now,
        date = dateStr
    )

    private fun persistRecord(record: MatchRecord): Boolean {
        val repo = matchHistoryDAO ?: return scoredMatchPlayerIds.add(record.id)
        return try {
            repo.recordMatch(record)
        } catch (e: Exception) {
            println("[ServerController] Error recording match history ${record.id}: ${e.message}")
            false
        }
    }

    /** Adds the PvP delta (only for a newly recorded result) and syncs the online session; returns the final total. */
    private fun applyPvpScore(p: PlayerMatchState, recorded: Boolean, delta: Double): Double {
        val repo = playerDAO
        if (repo != null) {
            val entity = if (recorded && delta > 0.0) repo.addPvpScore(p.playerId, delta) else repo.findById(p.playerId)
            if (entity != null) {
                updatePlayerScores(p.playerId, pvpScore = entity.pvpScore, totalScore = entity.totalScore)
            }
            return entity?.totalScore ?: p.totalScore
        }
        if (recorded && delta > 0.0) {
            val newTotal = (getPlayerSession(p.playerId)?.totalScore ?: p.totalScore) + delta
            updatePlayerScores(p.playerId, totalScore = newTotal)
            return newTotal
        }
        return p.totalScore
    }

    // Safety lease timer: if a player stays in post-match screen without leaving for 60 seconds, auto-release to idle
    private fun scheduleFinishedMatchRelease(finishedMatchId: String, pAId: String, pBId: String) {
        scope.launch {
            delay(60_000L)
            synchronized(rematchLock) {
                val finished = finishedMatches[finishedMatchId] ?: return@launch
                var changed = false
                for (pid in listOf(pAId, pBId)) {
                    if (!finished.hasPlayerLeft(pid)) {
                        finished.markPlayerLeft(pid)
                        if (getPlayerSession(pid)?.status == "busy") {
                            setPlayerStatus(pid, "idle")
                            changed = true
                        }
                    }
                }
                if (finished.haveBothPlayersLeft()) {
                    finishedMatches.remove(finishedMatchId)
                }
                if (changed) {
                    broadcastOnlinePlayersUpdate()
                }
            }
        }
    }

    fun leaveMatch(playerId: String, payloadStr: String) {
        val req = try {
            json.decodeFromString<LeaveMatchPayload>(payloadStr)
        } catch (e: Exception) {
            return
        }
        val matchId = req.matchId

        // Case 1: Match is currently active -> forfeit
        val activeSession = activeMatches[matchId]
        if (activeSession != null && activeSession.status == MatchStatus.ACTIVE) {
            val lock = matchLocks[matchId]
            if (lock != null) {
                synchronized(lock) {
                    if (activeSession.status == MatchStatus.ACTIVE) {
                        val playerState = activeSession.getPlayerState(playerId)
                        if (playerState != null) {
                            playerState.forfeited = true
                            playerState.failed = true
                            activeSession.markPlayerLeft(playerId)
                            finishMatch(activeSession)
                        }
                    }
                }
            }
        }

        synchronized(rematchLock) {
            // Case 2: Match is finished
            val finishedSession = finishedMatches[matchId]
            if (finishedSession != null) {
                finishedSession.markPlayerLeft(playerId)
                setPlayerStatus(playerId, "idle")
                broadcastOnlinePlayersUpdate()
                val playerState = finishedSession.getPlayerState(playerId)

                // Clean up any pending rematch for this match: tell the other side the opponent left
                val pending = pendingRematches.remove(matchId)
                if (pending != null && (pending.targetId == playerId || pending.requesterId == playerId)) {
                    val otherId = if (pending.targetId == playerId) pending.requesterId else pending.targetId
                    sendRematchResult(
                        playerId = otherId,
                        matchId = matchId,
                        accepted = false,
                        reason = "opponent_left",
                        opponentUsername = playerState?.username
                    )
                }


                if (finishedSession.haveBothPlayersLeft()) {
                    finishedMatches.remove(matchId)
                }
            }
        }
    }

    fun markPlayerLeftFinishedMatches(playerId: String) {
        synchronized(rematchLock) {
            for ((mid, session) in finishedMatches) {
                if (session.containsPlayer(playerId) && !session.hasPlayerLeft(playerId)) {
                    session.markPlayerLeft(playerId)
                    setPlayerStatus(playerId, "idle")
                    val pending = pendingRematches.remove(mid)
                    if (pending != null) {
                        val otherId = if (pending.requesterId == playerId) pending.targetId else pending.requesterId
                        val pState = session.getPlayerState(playerId)
                        sendRematchResult(otherId, mid, accepted = false, reason = "opponent_left", opponentUsername = pState?.username)
                    }
                    if (session.haveBothPlayersLeft()) {
                        finishedMatches.remove(mid)
                    }
                    broadcastOnlinePlayersUpdate()
                }
            }
        }
    }

    // ===================== Rematch =====================

    fun requestRematch(requesterId: String, payloadStr: String) {
        try {
            val req = json.decodeFromString<RematchRequestPayload>(payloadStr)
            synchronized(rematchLock) {
                val session = finishedMatches[req.matchId]
                val opponentState = session?.getOpponentState(requesterId)
                val requesterState = session?.getPlayerState(requesterId)


                fun reject(reason: String, opponentUsername: String? = null) {
                    sendRematchResult(requesterId, req.matchId, accepted = false, reason = reason, opponentUsername = opponentUsername)
                }

                if (session == null) return reject("match_not_found")
                if (opponentState == null || requesterState == null) return reject("opponent_not_found")
                if (session.hasPlayerLeft(opponentState.playerId)) return reject("opponent_left", opponentState.username)
                val oppConn = getSession(opponentState.playerId) ?: return reject("opponent_offline", opponentState.username)
                if (playerToMatch.containsKey(opponentState.playerId)) return reject("opponent_busy", opponentState.username)

                val existingPending = pendingRematches[req.matchId]
                if (existingPending != null) {
                    if (existingPending.requesterId == opponentState.playerId && existingPending.targetId == requesterId) {
                        // Mutual rematch: cả 2 bên đều đã gửi yêu cầu tái đấu
                        pendingRematches.remove(req.matchId)
                        startRematchMatch(req.matchId, opponentState.playerId, requesterId, session)
                        return
                    } else if (existingPending.requesterId == requesterId) {
                        // Yêu cầu lặp từ cùng một player, bỏ qua
                        return
                    }
                }

                pendingRematches[req.matchId] = PendingRematch(req.matchId, requesterId, opponentState.playerId)

                val receiveMsg = Message(
                    type = "RECEIVE_REMATCH",
                    payload = json.encodeToString(ReceiveRematchPayload(
                        matchId = req.matchId,
                        fromId = requesterId,
                        fromUsername = requesterState.username
                    ))
                )
                oppConn.send(json.encodeToString(receiveMsg))
            }
        } catch (e: Exception) {
            println("[ServerController] Error requestRematch: ${e.message}")
        }
    }

    private fun startRematchMatch(
        matchId: String,
        player1Id: String,
        player2Id: String,
        origSession: MatchSession?
    ) {
        val reqConn = getSession(player1Id)
        val respConn = getSession(player2Id)
        if (reqConn == null || respConn == null) {
            if (reqConn != null || respConn != null) {
                sendRematchResult(
                    if (reqConn == null) player2Id else player1Id,
                    matchId,
                    accepted = false,
                    reason = "opponent_offline"
                )
            }
            return
        }

        setPlayerStatus(player1Id, "busy")
        setPlayerStatus(player2Id, "busy")

        val p1 = origSession?.getPlayerState(player1Id)
        val p2 = origSession?.getPlayerState(player2Id)

        finishedMatches.remove(matchId)

        createMatch(
            matchId = UUID.randomUUID().toString(),
            playerAId = player1Id,
            playerAUsername = p1?.username ?: "Player A",
            playerATotalScore = getPlayerSession(player1Id)?.totalScore ?: p1?.totalScore ?: 0.0,
            playerBId = player2Id,
            playerBUsername = p2?.username ?: "Player B",
            playerBTotalScore = getPlayerSession(player2Id)?.totalScore ?: p2?.totalScore ?: 0.0
        )
    }

    fun respondRematch(responderId: String, payloadStr: String) {
        try {
            val req = json.decodeFromString<RematchResponsePayload>(payloadStr)
            synchronized(rematchLock) {
                val pending = pendingRematches.remove(req.matchId) ?: return

                if (!req.accept) {
                    val session = finishedMatches[req.matchId]
                    session?.markPlayerLeft(responderId)
                    val responderState = session?.getPlayerState(responderId)
                    sendRematchResult(pending.requesterId, req.matchId, accepted = false, reason = "rejected", opponentUsername = responderState?.username)
                    if (session?.haveBothPlayersLeft() == true) {
                        finishedMatches.remove(req.matchId)
                    }
                    return
                }

                val origSession = finishedMatches[req.matchId]
                if (origSession != null && origSession.hasPlayerLeft(pending.requesterId)) {
                    sendRematchResult(responderId, req.matchId, accepted = false, reason = "opponent_left")
                    return
                }

                startRematchMatch(req.matchId, pending.requesterId, responderId, origSession)
            }
        } catch (e: Exception) {
            println("[ServerController] Error respondRematch: ${e.message}")
        }
    }

    fun cancelRematch(requesterId: String, payloadStr: String) {
        try {
            val req = json.decodeFromString<CancelRematchPayload>(payloadStr)
            synchronized(rematchLock) {
                val pending = pendingRematches.remove(req.matchId) ?: return
                val requesterState = finishedMatches[req.matchId]?.getPlayerState(requesterId)
                sendRematchResult(
                    playerId = pending.targetId,
                    matchId = req.matchId,
                    accepted = false,
                    reason = "cancelled",
                    opponentUsername = requesterState?.username
                )
            }
        } catch (e: Exception) {
            println("[ServerController] Error cancelRematch: ${e.message}")
        }
    }

    private fun sendRematchResult(playerId: String, matchId: String, accepted: Boolean, reason: String? = null, opponentUsername: String? = null) {
        val conn = getSession(playerId) ?: return
        val payload = RematchResultPayload(
            matchId = matchId,
            accepted = accepted,
            reason = reason,
            opponentUsername = opponentUsername
        )
        val msg = Message(type = "REMATCH_RESULT", payload = json.encodeToString(payload))
        conn.send(json.encodeToString(msg))
    }

    private fun sendMatchEnd(
        session: MatchSession,
        playerState: PlayerMatchState,
        yourTotalScore: Double = 0.0,
        opponentTotalScore: Double = 0.0
    ) {
        val opponentState = session.getOpponentState(playerState.playerId) ?: return

        val reason = when {
            session.isDraw -> "draw"
            opponentState.forfeited -> "opponent_forfeited"
            playerState.forfeited -> "you_forfeited"
            opponentState.disconnected -> "opponent_disconnected"
            playerState.disconnected -> "you_disconnected"
            session.winnerId == playerState.playerId -> "you_win"
            else -> "you_lose"
        }

        val payload = MatchEndPayload(
            matchId = session.matchId,
            winnerId = session.winnerId,
            isDraw = session.isDraw,
            reason = reason,
            secretWord = session.secretWord,
            yourGuesses = playerState.guessCount,
            opponentGuesses = opponentState.guessCount,
            yourSolved = playerState.solved,
            opponentSolved = opponentState.solved,
            yourTotalScore = yourTotalScore,
            opponentTotalScore = opponentTotalScore
        )
        val msg = Message(type = "MATCH_END", payload = json.encodeToString(payload))
        val encoded = json.encodeToString(msg)
        lastMatchEnd[playerState.playerId] = session.matchId to encoded
        getSession(playerState.playerId)?.send(encoded)
    }

    private fun sendGuessError(playerId: String, matchId: String, reason: String) {
        val conn = getSession(playerId) ?: return
        val payload = GuessErrorPayload(matchId = matchId, reason = reason)
        val msg = Message(type = "GUESS_ERROR", payload = json.encodeToString(payload))
        conn.send(json.encodeToString(msg))
    }

    // ===================== PvE result, history, leaderboard =====================

    private fun sendPveAck(
        connection: ClientConnection,
        success: Boolean,
        matchId: String,
        isDuplicate: Boolean = false,
        error: String? = null,
        player: Player? = null
    ) {
        try {
            val ack = Message(
                type = "PVE_MATCH_RESULT_ACK",
                payload = json.encodeToString(PveMatchResultAckPayload(
                    success = success,
                    matchId = matchId,
                    isDuplicate = isDuplicate,
                    error = error,
                    pvpScore = player?.pvpScore,
                    pveScore = player?.pveScore,
                    totalScore = player?.totalScore
                ))
            )
            connection.send(json.encodeToString(ack))
        } catch (_: Exception) {}
    }

    private fun handlePveMatchResult(connection: ClientConnection, payloadStr: String) {
        val pid = connection.authenticatedPlayerId
        if (pid == null) {
            println("[ServerController] PVE_MATCH_RESULT rejected: unauthenticated")
            sendPveAck(connection, success = false, matchId = "", error = "Unauthenticated")
            return
        }

        try {
            val payload = json.decodeFromString<PveMatchResultPayload>(payloadStr)
            val matchId = if (payload.matchId.isNotBlank()) payload.matchId else UUID.randomUUID().toString()
            val isPractice = payload.mode == "practice"

            val dateStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(java.util.Date())
            val pveRecord = MatchRecord(
                id = "$matchId-$pid",
                matchId = matchId,
                playerId = pid,
                opponentId = payload.opponentId.ifBlank { "bot" },
                opponentUsername = payload.opponentUsername,
                opponentTotalScore = 0.0,
                result = payload.result,
                score = if (isPractice) 0.0 else scoreForResult(payload.result),
                myGuesses = payload.guesses,
                opponentGuesses = payload.opponentGuesses,
                myTime = payload.timeSeconds,
                opponentTime = 0.0,
                mode = if (isPractice) "practice" else "pve",
                secretWord = payload.secretWord,
                createdAt = System.currentTimeMillis(),
                date = dateStr
            )

            // Deduplication: recordMatch returns false if match already exists in DB
            val recorded = matchHistoryDAO?.recordMatch(pveRecord) ?: true
            if (!recorded) {
                println("[ServerController] Duplicate PVE_MATCH_RESULT handled idempotently for player $pid, matchId $matchId")
                sendPveAck(connection, success = true, matchId = matchId, isDuplicate = true, player = getPlayerSession(pid)?.player)
                return
            }
            if (isPractice) {
                // Practice games are only kept in the history; they never change any score
                sendPveAck(connection, success = true, matchId = matchId, player = getPlayerSession(pid)?.player)
                return
            }

            val updated = playerDAO?.recordPveResult(pid, payload.result)
            if (updated != null) {
                updatePlayerScores(
                    playerId = pid,
                    pvpScore = updated.pvpScore,
                    pveScore = updated.pveScore,
                    totalScore = updated.totalScore
                )
                broadcastOnlinePlayersUpdate()

            }

            sendPveAck(connection, success = true, matchId = matchId, isDuplicate = false, player = updated ?: getPlayerSession(pid)?.player)
        } catch (e: Exception) {
            println("[ServerController] Failed to handle PVE_MATCH_RESULT from $pid: ${e.message}")
            sendPveAck(connection, success = false, matchId = "", error = e.message)
        }
    }

    private fun handleHistoryRequest(connection: ClientConnection) {
        val pid = connection.authenticatedPlayerId
        val uname = connection.authenticatedUsername
        val records = if (pid == null) emptyList() else matchHistoryDAO?.getHistoryForPlayer(pid, uname) ?: emptyList()
        val respMsg = Message(
            type = "HISTORY_RESPONSE",
            payload = json.encodeToString(HistoryResponsePayload(records))
        )
        connection.send(json.encodeToString(respMsg))
    }

    private fun handleLeaderboardRequest(connection: ClientConnection) {
        val pid = connection.authenticatedPlayerId ?: ""
        val respMsg = Message(
            type = "LEADERBOARD_RESPONSE",
            payload = json.encodeToString(LeaderboardResponsePayload(getLeaderboard(pid)))
        )
        connection.send(json.encodeToString(respMsg))
    }

    fun getLeaderboard(currentUserId: String = ""): List<LeaderboardEntry> {
        val players = playerDAO ?: return emptyList()
        val history = matchHistoryDAO ?: return emptyList()
        val historyByPlayer = history.getAllCompetitiveRecords().groupBy { it.playerId }

        val entries = players.getAllPlayers().map { player ->
            val pHistory = historyByPlayer[player.id] ?: emptyList()
            val winningGames = pHistory.filter { it.result == "win" && it.myGuesses > 0 }

            val avgOppScore = if (pHistory.isNotEmpty()) {
                pHistory.map { it.opponentTotalScore }.average()
            } else 0.0

            val avgGuesses = if (winningGames.isNotEmpty()) {
                winningGames.map { it.myGuesses.toDouble() }.average()
            } else 999.0

            val avgTime = if (winningGames.isNotEmpty()) {
                winningGames.map { it.myTime }.average()
            } else 99999.0

            LeaderboardEntry(
                id = player.id,
                username = player.username,
                totalScore = player.totalScore,
                avgOpponentScore = avgOppScore,
                avgGuessesWin = avgGuesses,
                avgTimeWin = avgTime,
                gamesPlayed = pHistory.size,
                wins = winningGames.size,
                isMe = (player.id == currentUserId)
            )
        }

        return entries.sortedWith(
            compareByDescending<LeaderboardEntry> { it.totalScore }
                .thenByDescending { it.avgOpponentScore }
                .thenBy { it.avgGuessesWin }
                .thenBy { it.avgTimeWin }
                .thenBy { it.username }
        )
    }
}
