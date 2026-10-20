package com.example.wordlebattle.server.network

import com.example.wordlebattle.server.auth.AuthService
import com.example.wordlebattle.server.auth.LoginRequestPayload
import com.example.wordlebattle.server.auth.LoginResponsePayload
import com.example.wordlebattle.server.auth.RegisterRequestPayload
import com.example.wordlebattle.server.auth.RegisterResponsePayload
import com.example.wordlebattle.server.challenge.ChallengeService
import com.example.wordlebattle.server.match.MatchSessionManager
import com.example.wordlebattle.server.protocol.GuessErrorPayload
import com.example.wordlebattle.server.protocol.Message
import com.example.wordlebattle.server.protocol.SubmitGuessPayload
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class MessageRouter(
    private val authService: AuthService,
    private val connectionManager: ConnectionManager,
    private val challengeService: ChallengeService = ChallengeService(connectionManager),
    private val matchSessionManager: MatchSessionManager? = null,
    private val playerRepository: com.example.wordlebattle.server.db.PlayerRepository? = null,
    private val matchHistoryRepository: com.example.wordlebattle.server.db.MatchHistoryRepository? = null,
    private val leaderboardService: com.example.wordlebattle.server.leaderboard.LeaderboardService? = null
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun handleMessage(connection: ClientConnection, rawLine: String) {
        try {
            val msg = json.decodeFromString<Message>(rawLine)
            when (msg.type) {
                "LOGIN", "LOGIN_REQUEST" -> handleLogin(connection, msg.payload)
                "REGISTER", "REGISTER_REQUEST" -> handleRegister(connection, msg.payload)
                "ALL_PLAYERS_REQUEST" -> handleAllPlayersRequest(connection)
                "PVE_MATCH_RESULT" -> handlePveMatchResult(connection, msg.payload)
                "HISTORY_REQUEST" -> handleHistoryRequest(connection)
                "LEADERBOARD_REQUEST" -> handleLeaderboardRequest(connection)
                "UPDATE_SCORE" -> {
                    val pid = connection.authenticatedPlayerId
                    println("[MessageRouter] SECURITY: Rejected client UPDATE_SCORE attempt from $pid. Server is authoritative.")
                }
                "SEND_INVITE" -> challengeService.sendInvite(connection, msg.payload)
                "CANCEL_INVITE" -> challengeService.cancelInvite(connection, msg.payload)
                "RESPOND_INVITE" -> challengeService.respondInvite(connection, msg.payload)
                "SET_PLAYER_STATUS" -> handleSetPlayerStatus(connection, msg.payload)
                "SUBMIT_GUESS" -> handleGuess(connection, msg.payload)
                "REMATCH_REQUEST" -> {
                    val pid = connection.authenticatedPlayerId
                    println("[REMATCH_TRACE] RECEIVE REMATCH_REQUEST playerId=$pid")
                    if (pid != null) matchSessionManager?.requestRematch(pid, msg.payload)
                }
                "REMATCH_RESPONSE" -> {
                    val pid = connection.authenticatedPlayerId
                    println("[REMATCH_TRACE] RECEIVE REMATCH_RESPONSE playerId=$pid")
                    if (pid != null) matchSessionManager?.respondRematch(pid, msg.payload)
                }
                "CANCEL_REMATCH" -> {
                    val pid = connection.authenticatedPlayerId
                    println("[REMATCH_TRACE] RECEIVE CANCEL_REMATCH playerId=$pid")
                    if (pid != null) matchSessionManager?.cancelRematch(pid, msg.payload)
                }
                "LEAVE_MATCH" -> {
                    val pid = connection.authenticatedPlayerId
                    println("[REMATCH_TRACE] RECEIVE LEAVE_MATCH playerId=$pid")
                    if (pid != null) matchSessionManager?.leaveMatch(pid, msg.payload)
                }
                else -> {
                    println("[MessageRouter] Unknown message type '${msg.type}' from ${connection.id}")
                }
            }
        } catch (e: Exception) {
            println("[MessageRouter] Failed to parse message from ${connection.id}: $rawLine (${e.message})")
        }
    }

    private fun handlePveMatchResult(connection: ClientConnection, payloadStr: String) {
        val pid = connection.authenticatedPlayerId
        if (pid == null) {
            println("[MessageRouter] PVE_MATCH_RESULT rejected: unauthenticated")
            try {
                val unauthAck = Message(
                    type = "PVE_MATCH_RESULT_ACK",
                    payload = json.encodeToString(com.example.wordlebattle.server.protocol.PveMatchResultAckPayload(
                        success = false,
                        matchId = "",
                        error = "Unauthenticated"
                    ))
                )
                connection.send(json.encodeToString(unauthAck))
            } catch (_: Exception) {}
            return
        }

        try {
            val payload = json.decodeFromString<com.example.wordlebattle.server.protocol.PveMatchResultPayload>(payloadStr)
            val matchId = if (payload.matchId.isNotBlank()) payload.matchId else java.util.UUID.randomUUID().toString()
            val recordId = "$matchId-$pid"

            val delta = when (payload.result.lowercase().trim()) {
                "win" -> 1.0
                "draw" -> 0.5
                else -> 0.0
            }
            val dateStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(java.util.Date())
            val pveRecord = com.example.wordlebattle.server.db.ServerMatchRecord(
                id = recordId,
                matchId = matchId,
                playerId = pid,
                opponentId = "bot",
                opponentUsername = payload.opponentUsername,
                opponentTotalScore = 0.0,
                result = payload.result,
                score = delta,
                myGuesses = payload.guesses,
                opponentGuesses = 6,
                myTime = payload.timeSeconds,
                opponentTime = 0.0,
                mode = "pve",
                secretWord = "",
                createdAt = System.currentTimeMillis(),
                date = dateStr
            )

            // Deduplication: recordMatch returns false if match already exists in DB
            val recorded = matchHistoryRepository?.recordMatch(pveRecord) ?: true
            if (!recorded) {
                println("[MessageRouter] Duplicate PVE_MATCH_RESULT handled idempotently for player $pid, matchId $matchId")
                val dupAck = Message(
                    type = "PVE_MATCH_RESULT_ACK",
                    payload = json.encodeToString(com.example.wordlebattle.server.protocol.PveMatchResultAckPayload(
                        success = true,
                        matchId = matchId,
                        isDuplicate = true
                    ))
                )
                connection.send(json.encodeToString(dupAck))
                return
            }

            val updated = playerRepository?.recordPveResult(pid, payload.result)
            if (updated != null) {
                connectionManager.updatePlayerScores(
                    playerId = pid,
                    pvpScore = updated.pvpScore,
                    pveScore = updated.pveScore,
                    totalScore = updated.totalScore
                )
                connectionManager.broadcastOnlinePlayersUpdate()

                println("[MessageRouter] PVE_MATCH_RESULT for player $pid: result=${payload.result}, pvp=${updated.pvpScore}, pve=${updated.pveScore}, total=${updated.totalScore}")
            }

            val ack = Message(
                type = "PVE_MATCH_RESULT_ACK",
                payload = json.encodeToString(com.example.wordlebattle.server.protocol.PveMatchResultAckPayload(
                    success = true,
                    matchId = matchId,
                    isDuplicate = false
                ))
            )
            connection.send(json.encodeToString(ack))
        } catch (e: Exception) {
            println("[MessageRouter] Failed to handle PVE_MATCH_RESULT from $pid: ${e.message}")
            try {
                val errAck = Message(
                    type = "PVE_MATCH_RESULT_ACK",
                    payload = json.encodeToString(com.example.wordlebattle.server.protocol.PveMatchResultAckPayload(
                        success = false,
                        matchId = "",
                        error = e.message
                    ))
                )
                connection.send(json.encodeToString(errAck))
            } catch (_: Exception) {}
        }
    }

    private fun handleHistoryRequest(connection: ClientConnection) {
        val pid = connection.authenticatedPlayerId
        val uname = connection.authenticatedUsername
        println("[MessageRouter] HISTORY_REQUEST received from user=$uname (pid=$pid)")
        if (pid == null) {
            println("[MessageRouter] HISTORY_REQUEST: connection unauthenticated! Sending empty records.")
            val emptyMsg = Message(
                type = "HISTORY_RESPONSE",
                payload = json.encodeToString(com.example.wordlebattle.server.protocol.HistoryResponsePayload(emptyList()))
            )
            connection.send(json.encodeToString(emptyMsg))
            return
        }
        val records = matchHistoryRepository?.getHistoryForPlayer(pid, uname) ?: emptyList()
        println("[MessageRouter] HISTORY_REQUEST: returning ${records.size} records for user=$uname (pid=$pid)")
        records.forEachIndexed { i, r ->
            println("[MessageRouter]   Record[$i]: matchId=${r.matchId}, opp=${r.opponentUsername}, res=${r.result}, score=${r.score}, date=${r.date}, mode=${r.mode}")
        }
        val dtos = records.map {
            com.example.wordlebattle.server.protocol.MatchHistoryRecordDto(
                id = it.id,
                matchId = it.matchId,
                playerId = it.playerId,
                opponentId = it.opponentId,
                opponentUsername = it.opponentUsername,
                opponentTotalScore = it.opponentTotalScore,
                result = it.result,
                score = it.score,
                myGuesses = it.myGuesses,
                opponentGuesses = it.opponentGuesses,
                myTime = it.myTime,
                opponentTime = it.opponentTime,
                mode = it.mode,
                secretWord = it.secretWord,
                date = it.date,
                createdAt = it.createdAt
            )
        }
        val respMsg = Message(
            type = "HISTORY_RESPONSE",
            payload = json.encodeToString(com.example.wordlebattle.server.protocol.HistoryResponsePayload(dtos))
        )
        connection.send(json.encodeToString(respMsg))
    }

    private fun handleLeaderboardRequest(connection: ClientConnection) {
        val pid = connection.authenticatedPlayerId ?: ""
        val entries = leaderboardService?.getLeaderboard(pid) ?: emptyList()
        val respMsg = Message(
            type = "LEADERBOARD_RESPONSE",
            payload = json.encodeToString(com.example.wordlebattle.server.protocol.LeaderboardResponsePayload(entries))
        )
        connection.send(json.encodeToString(respMsg))
    }

    private fun handleAllPlayersRequest(connection: ClientConnection) {
        val allDbPlayers = playerRepository?.getAllPlayers() ?: emptyList()
        val dtos = allDbPlayers.map { entity ->
            val session = connectionManager.getPlayerSession(entity.id)
            val status = when {
                session == null -> "offline"
                session.status == "busy" -> "busy"
                else -> "idle"
            }
            val effTotal = session?.totalScore ?: entity.totalScore
            val effPvp = session?.pvpScore ?: entity.pvpScore
            com.example.wordlebattle.server.protocol.OnlinePlayerDto(
                id = entity.id,
                username = entity.username,
                totalScore = effTotal,
                pvpScore = effPvp,
                status = status
            )
        }.sortedWith(
            compareByDescending<com.example.wordlebattle.server.protocol.OnlinePlayerDto> { it.status != "offline" }
                .thenByDescending { it.pvpScore }
                .thenBy { it.username }
        )
        val respMsg = Message(
            type = "ALL_PLAYERS_RESPONSE",
            payload = json.encodeToString(com.example.wordlebattle.server.protocol.AllPlayersResponsePayload(dtos))
        )
        connection.send(json.encodeToString(respMsg))
    }

    private fun handleGuess(connection: ClientConnection, payloadStr: String) {
        val playerId = connection.authenticatedPlayerId
        if (playerId == null) {
            try {
                val req = json.decodeFromString<SubmitGuessPayload>(payloadStr)
                val errPayload = GuessErrorPayload(matchId = req.matchId, reason = "unauthorized")
                val errMsg = Message(type = "GUESS_ERROR", payload = json.encodeToString(errPayload))
                connection.send(json.encodeToString(errMsg))
            } catch (_: Exception) {}
            return
        }
        matchSessionManager?.submitGuess(playerId, payloadStr)
    }

    private fun handleLogin(connection: ClientConnection, payloadStr: String) {
        try {
            val loginRequest = json.decodeFromString<LoginRequestPayload>(payloadStr)
            val responsePayload = authService.login(loginRequest)

            if (responsePayload.success && responsePayload.playerId != null && responsePayload.username != null) {
                connectionManager.registerSession(
                    playerId = responsePayload.playerId,
                    username = responsePayload.username,
                    newConnection = connection,
                    totalScore = responsePayload.totalScore,
                    status = "idle",
                    pvpScore = responsePayload.pvpScore,
                    pveScore = responsePayload.pveScore
                )
            }

            val responseMessage = Message(
                type = "LOGIN_RESPONSE",
                payload = json.encodeToString(responsePayload)
            )
            connection.send(json.encodeToString(responseMessage))

            if (responsePayload.success && responsePayload.playerId != null) {
                connectionManager.broadcastOnlinePlayersUpdate()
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
            val responsePayload = authService.register(registerRequest)

            if (responsePayload.success && responsePayload.playerId != null && responsePayload.username != null) {
                connectionManager.registerSession(
                    playerId = responsePayload.playerId,
                    username = responsePayload.username,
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
                connectionManager.broadcastOnlinePlayersUpdate()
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

    private fun handleSetPlayerStatus(connection: ClientConnection, payloadStr: String) {
        val pid = connection.authenticatedPlayerId
        if (pid == null) {
            println("[MessageRouter] SET_PLAYER_STATUS rejected: unauthenticated connection")
            return
        }

        // Validate that this connection is the currently active registered session for pid
        val currentSession = connectionManager.getPlayerSession(pid)
        if (currentSession != null && currentSession.connection !== connection) {
            println("[MessageRouter] SET_PLAYER_STATUS rejected: stale connection for player $pid")
            return
        }

        val req = try {
            json.decodeFromString<com.example.wordlebattle.server.protocol.SetPlayerStatusPayload>(payloadStr)
        } catch (e: Exception) {
            println("[MessageRouter] ERROR decoding SetPlayerStatusPayload from $pid: '$payloadStr' (${e.message})")
            return
        }

        // Server is authoritative for PvP: a client cannot switch from busy to idle if actively in a PvP match
        if (req.status == "idle" && matchSessionManager?.getMatchForPlayer(pid) != null) {
            println("[MessageRouter] Player $pid attempted to change status to 'idle' while in active PvP match. Ignored.")
            return
        }

        if (req.status == "busy" || req.status == "idle") {
            val oldStatus = currentSession?.status ?: "unknown"
            connectionManager.setPlayerStatus(pid, req.status)
            if (req.status == "busy") {
                challengeService.cleanUpAllInvitesForPlayer(pid)
            } else if (req.status == "idle") {
                matchSessionManager?.markPlayerLeftFinishedMatches(pid)
            }
            connectionManager.broadcastOnlinePlayersUpdate()
            println("[MessageRouter] Player $pid status changed: '$oldStatus' -> '${req.status}'")
        }
    }
}

