package com.example.wordlebattle.server.match

import com.example.wordlebattle.server.db.MatchHistoryRepository
import com.example.wordlebattle.server.db.PlayerRepository
import com.example.wordlebattle.server.db.ServerMatchRecord
import com.example.wordlebattle.server.network.ConnectionManager
import com.example.wordlebattle.server.protocol.*
import kotlinx.coroutines.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap

class MatchSessionManager(
    private val connectionManager: ConnectionManager,
    private val playerRepository: PlayerRepository? = null,
    val guessTimeoutSeconds: Int = MatchSession.GUESS_TIMEOUT_SECONDS,
    private val matchHistoryRepository: MatchHistoryRepository? = null,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
) {
    constructor(
        connectionManager: ConnectionManager,
        guessTimeoutSeconds: Int
    ) : this(connectionManager, null, guessTimeoutSeconds, null)
    private val json = Json { ignoreUnknownKeys = true }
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

    init {
        connectionManager.addOnPlayerDisconnectedListener { pid ->
            onPlayerDisconnected(pid)
        }
    }

    fun getActiveMatchesCount(): Int = activeMatches.size
    fun getMatchForPlayer(playerId: String): MatchSession? = playerToMatch[playerId]?.let { activeMatches[it] }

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
                playerId = playerAId,
                username = playerAUsername,
                totalScore = playerATotalScore,
                lastGuessStartTime = now
            ),
            playerB = PlayerMatchState(
                playerId = playerBId,
                username = playerBUsername,
                totalScore = playerBTotalScore,
                lastGuessStartTime = now
            ),
            status = MatchStatus.ACTIVE
        )

        activeMatches[matchId] = session
        playerToMatch[playerAId] = matchId
        playerToMatch[playerBId] = matchId
        matchLocks[matchId] = Any()

        println("[MatchSessionManager] Match $matchId created: ${playerAUsername} vs ${playerBUsername}")

        // Send GAME_START to both players
        sendGameStart(session)

        // Start per-player timers
        startPlayerTimer(session, playerAId)
        startPlayerTimer(session, playerBId)

        return session
    }

    private fun sendGameStart(session: MatchSession) {
        val playerAConn = connectionManager.getSession(session.playerA.playerId)
        val playerBConn = connectionManager.getSession(session.playerB.playerId)

        if (playerAConn != null) {
            val payload = GameStartPayload(
                matchId = session.matchId,
                guessTimeoutSeconds = guessTimeoutSeconds,
                opponent = OpponentDto(
                    id = session.playerB.playerId,
                    username = session.playerB.username,
                    totalScore = session.playerB.totalScore
                )
            )
            val msg = Message(type = "GAME_START", payload = json.encodeToString(payload))
            playerAConn.send(json.encodeToString(msg))
        }

        if (playerBConn != null) {
            val payload = GameStartPayload(
                matchId = session.matchId,
                guessTimeoutSeconds = guessTimeoutSeconds,
                opponent = OpponentDto(
                    id = session.playerA.playerId,
                    username = session.playerA.username,
                    totalScore = session.playerA.totalScore
                )
            )
            val msg = Message(type = "GAME_START", payload = json.encodeToString(payload))
            playerBConn.send(json.encodeToString(msg))
        }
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
            connectionManager.getSession(playerId)?.send(json.encodeToString(msg))

            // Send opponent progress to the other player
            val opponentState = session.getOpponentState(playerId)
            if (opponentState != null) {
                val progressPayload = OpponentProgressPayload(
                    matchId = matchId,
                    opponentGuessCount = playerState.totalAttempts,
                    opponentFinished = playerState.isFinished,
                    guess = "",
                    result = result
                )
                val progressMsg = Message(type = "OPPONENT_PROGRESS", payload = json.encodeToString(progressPayload))
                connectionManager.getSession(opponentState.playerId)?.send(json.encodeToString(progressMsg))
                println("[MatchSessionManager] OPPONENT_PROGRESS sent to ${opponentState.playerId}: result=$result count=${playerState.totalAttempts}")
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

    private fun startPlayerTimer(session: MatchSession, playerId: String) {
        cancelPlayerTimer(playerId)
        val matchId = session.matchId

        val job = scope.launch {
            delay(guessTimeoutSeconds * 1000L)
            handleTimeout(matchId, playerId)
        }
        playerTimers[playerId] = job
    }

    private fun cancelPlayerTimer(playerId: String) {
        playerTimers.remove(playerId)?.cancel()
    }

    private fun handleTimeout(matchId: String, playerId: String) {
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

            val currentGuessNumber = playerState.totalAttempts

            // Send GUESS_TIMEOUT to the timed-out player
            val timeoutPayload = GuessTimeoutPayload(
                matchId = matchId,
                guessNumber = currentGuessNumber,
                remainingGuesses = playerState.remainingGuesses
            )
            val msg = Message(type = "GUESS_TIMEOUT", payload = json.encodeToString(timeoutPayload))
            connectionManager.getSession(playerId)?.send(json.encodeToString(msg))

            // Notify opponent of progress
            val opponentState = session.getOpponentState(playerId)
            if (opponentState != null) {
                val progressPayload = OpponentProgressPayload(
                    matchId = matchId,
                    opponentGuessCount = currentGuessNumber,
                    opponentFinished = playerState.isFinished,
                    guess = "",
                    result = List(5) { "ABSENT" }
                )
                val progressMsg = Message(type = "OPPONENT_PROGRESS", payload = json.encodeToString(progressPayload))
                connectionManager.getSession(opponentState.playerId)?.send(json.encodeToString(progressMsg))
            }

            if (session.shouldFinish()) {
                finishMatch(session)
            } else if (!playerState.isFinished) {
                playerState.lastGuessStartTime = System.currentTimeMillis()
                startPlayerTimer(session, playerId)
            }
        }
    }

    fun onPlayerDisconnected(playerId: String) {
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
        val session = activeMatches[matchId] ?: return
        val lock = matchLocks[matchId] ?: return

        synchronized(lock) {
            if (session.status != MatchStatus.ACTIVE) return
            val playerState = session.getPlayerState(playerId) ?: return

            playerState.disconnected = true
            cancelPlayerTimer(playerId)

            // When a player disconnects during an active match, immediately resolve match: quitter loses, opponent wins
            finishMatch(session)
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
            if (session.hasPlayerLeft(session.playerA.playerId) || session.playerA.disconnected) {
                connectionManager.setPlayerStatus(session.playerA.playerId, "idle")
            } else {
                connectionManager.setPlayerStatus(session.playerA.playerId, "busy")
            }

            if (session.hasPlayerLeft(session.playerB.playerId) || session.playerB.disconnected) {
                connectionManager.setPlayerStatus(session.playerB.playerId, "idle")
            } else {
                connectionManager.setPlayerStatus(session.playerB.playerId, "busy")
            }

            // Calculate score deltas
            val winnerId = session.winnerId
            val isDraw = session.isDraw

            val playerAScoreDelta = when {
                isDraw -> 0.5
                winnerId == session.playerA.playerId -> 1.0
                else -> 0.0
            }
            val playerBScoreDelta = when {
                isDraw -> 0.5
                winnerId == session.playerB.playerId -> 1.0
                else -> 0.0
            }

            val durationA = if (session.playerA.guessTimestamps.isNotEmpty()) {
                maxOf(1.0, (session.playerA.guessTimestamps.last() - session.createdAt).toDouble() / 1000.0)
            } else 0.0
            val durationB = if (session.playerB.guessTimestamps.isNotEmpty()) {
                maxOf(1.0, (session.playerB.guessTimestamps.last() - session.createdAt).toDouble() / 1000.0)
            } else 0.0

            val dateStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(java.util.Date())
            val now = System.currentTimeMillis()

            val recA = ServerMatchRecord(
                id = "${session.matchId}-${session.playerA.playerId}",
                matchId = session.matchId,
                playerId = session.playerA.playerId,
                opponentId = session.playerB.playerId,
                opponentUsername = session.playerB.username,
                opponentTotalScore = session.playerB.totalScore,
                result = if (isDraw) "draw" else if (winnerId == session.playerA.playerId) "win" else "loss",
                score = playerAScoreDelta,
                myGuesses = if (session.playerA.solved) session.playerA.guessCount else session.playerA.totalAttempts,
                opponentGuesses = if (session.playerB.solved) session.playerB.guessCount else session.playerB.totalAttempts,
                myTime = durationA,
                opponentTime = durationB,
                mode = "pvp",
                secretWord = session.secretWord,
                createdAt = now,
                date = dateStr
            )
            val recB = ServerMatchRecord(
                id = "${session.matchId}-${session.playerB.playerId}",
                matchId = session.matchId,
                playerId = session.playerB.playerId,
                opponentId = session.playerA.playerId,
                opponentUsername = session.playerA.username,
                opponentTotalScore = session.playerA.totalScore,
                result = if (isDraw) "draw" else if (winnerId == session.playerB.playerId) "win" else "loss",
                score = playerBScoreDelta,
                myGuesses = if (session.playerB.solved) session.playerB.guessCount else session.playerB.totalAttempts,
                opponentGuesses = if (session.playerA.solved) session.playerA.guessCount else session.playerA.totalAttempts,
                myTime = durationB,
                opponentTime = durationA,
                mode = "pvp",
                secretWord = session.secretWord,
                createdAt = now,
                date = dateStr
            )

            // Idempotent history persistence: recordMatch returns true only if record is newly inserted in DB.
            // Also deduplicate via in-memory set to guard against double scoring.
            val recordedA = if (matchHistoryRepository != null) {
                try {
                    matchHistoryRepository.recordMatch(recA)
                } catch (e: Exception) {
                    println("[MatchSessionManager] Error recording match history A: ${e.message}")
                    false
                }
            } else {
                scoredMatchPlayerIds.add(recA.id)
            }

            val recordedB = if (matchHistoryRepository != null) {
                try {
                    matchHistoryRepository.recordMatch(recB)
                } catch (e: Exception) {
                    println("[MatchSessionManager] Error recording match history B: ${e.message}")
                    false
                }
            } else {
                scoredMatchPlayerIds.add(recB.id)
            }

            if (matchHistoryRepository != null) {
                println("[MatchSessionManager] History record status for match ${session.matchId}: A=$recordedA, B=$recordedB")
            }

            var finalScoreA = session.playerA.totalScore
            var finalScoreB = session.playerB.totalScore

            // Add score ONLY if this match was newly recorded (prevents duplicate scoring)
            if (playerRepository != null) {
                if (recordedA && playerAScoreDelta > 0.0) {
                    val updatedA = playerRepository.addPvpScore(session.playerA.playerId, playerAScoreDelta)
                    finalScoreA = updatedA.totalScore
                    connectionManager.updatePlayerScores(session.playerA.playerId, pvpScore = updatedA.pvpScore, totalScore = updatedA.totalScore)
                } else {
                    val entityA = playerRepository.findById(session.playerA.playerId)
                    finalScoreA = entityA?.totalScore ?: session.playerA.totalScore
                    if (entityA != null) {
                        connectionManager.updatePlayerScores(session.playerA.playerId, pvpScore = entityA.pvpScore, totalScore = entityA.totalScore)
                    }
                }

                if (recordedB && playerBScoreDelta > 0.0) {
                    val updatedB = playerRepository.addPvpScore(session.playerB.playerId, playerBScoreDelta)
                    finalScoreB = updatedB.totalScore
                    connectionManager.updatePlayerScores(session.playerB.playerId, pvpScore = updatedB.pvpScore, totalScore = updatedB.totalScore)
                } else {
                    val entityB = playerRepository.findById(session.playerB.playerId)
                    finalScoreB = entityB?.totalScore ?: session.playerB.totalScore
                    if (entityB != null) {
                        connectionManager.updatePlayerScores(session.playerB.playerId, pvpScore = entityB.pvpScore, totalScore = entityB.totalScore)
                    }
                }
            } else {
                if (recordedA && playerAScoreDelta > 0.0) {
                    val currentA = connectionManager.getPlayerSession(session.playerA.playerId)?.totalScore ?: session.playerA.totalScore
                    finalScoreA = currentA + playerAScoreDelta
                    connectionManager.updatePlayerScore(session.playerA.playerId, finalScoreA)
                }
                if (recordedB && playerBScoreDelta > 0.0) {
                    val currentB = connectionManager.getPlayerSession(session.playerB.playerId)?.totalScore ?: session.playerB.totalScore
                    finalScoreB = currentB + playerBScoreDelta
                    connectionManager.updatePlayerScore(session.playerB.playerId, finalScoreB)
                }
            }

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

            connectionManager.broadcastOnlinePlayersUpdate()

            println("[MatchSessionManager] Match ${session.matchId} finished. Winner: ${session.winnerId ?: "DRAW"}. Deltas: A(+$playerAScoreDelta, recorded=$recordedA), B(+$playerBScoreDelta, recorded=$recordedB). Final: A($finalScoreA), B($finalScoreB)")

            // Safety lease timer: if a player stays in post-match screen without leaving for 60 seconds, auto-release to idle
            val finishedMatchId = session.matchId
            val pAId = session.playerA.playerId
            val pBId = session.playerB.playerId
            scope.launch {
                delay(60_000L)
                synchronized(rematchLock) {
                    val finished = finishedMatches[finishedMatchId] ?: return@launch
                    var changed = false
                    if (!finished.hasPlayerLeft(pAId)) {
                        finished.markPlayerLeft(pAId)
                        if (connectionManager.getPlayerSession(pAId)?.status == "busy") {
                            connectionManager.setPlayerStatus(pAId, "idle")
                            changed = true
                        }
                    }
                    if (!finished.hasPlayerLeft(pBId)) {
                        finished.markPlayerLeft(pBId)
                        if (connectionManager.getPlayerSession(pBId)?.status == "busy") {
                            connectionManager.setPlayerStatus(pBId, "idle")
                            changed = true
                        }
                    }
                    if (finished.haveBothPlayersLeft()) {
                        finishedMatches.remove(finishedMatchId)
                    }
                    if (changed) {
                        connectionManager.broadcastOnlinePlayersUpdate()
                    }
                }
            }
        }
    }

    fun leaveMatch(playerId: String, payloadStr: String) {
        val req = try {
            json.decodeFromString<LeaveMatchPayload>(payloadStr)
        } catch (e: Exception) {
            println("[REMATCH_TRACE] LEAVE_MATCH decode error: ${e.message} payload=$payloadStr")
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
            val session = finishedMatches[matchId] ?: activeMatches[matchId]
            println("[REMATCH_TRACE] LEAVE_MATCH playerId=$playerId matchId=$matchId sessionExists=${session != null} leftPlayersBefore=${session?.leftPlayers?.toList()}")

            // Case 2: Match is finished
            val finishedSession = finishedMatches[matchId]
            if (finishedSession != null) {
                finishedSession.markPlayerLeft(playerId)
                connectionManager.setPlayerStatus(playerId, "idle")
                connectionManager.broadcastOnlinePlayersUpdate()
                val playerState = finishedSession.getPlayerState(playerId)

                // Clean up any pending rematch for this match
                val pending = pendingRematches.remove(matchId)
                if (pending != null) {
                    if (pending.targetId == playerId) {
                        // The leaving player was target; notify requester that opponent left
                        sendRematchResult(
                            playerId = pending.requesterId,
                            matchId = matchId,
                            accepted = false,
                            reason = "opponent_left",
                            opponentUsername = playerState?.username
                        )
                    } else if (pending.requesterId == playerId) {
                        // The leaving player was requester; notify target that opponent left
                        sendRematchResult(
                            playerId = pending.targetId,
                            matchId = matchId,
                            accepted = false,
                            reason = "opponent_left",
                            opponentUsername = playerState?.username
                        )
                    }
                }

                println("[REMATCH_TRACE] LEAVE_MATCH_AFTER leftPlayers=${finishedSession.leftPlayers.toList()} pendingRematch=${pendingRematches[matchId]}")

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
                    connectionManager.setPlayerStatus(playerId, "idle")
                    val pending = pendingRematches.remove(mid)
                    if (pending != null) {
                        val otherId = if (pending.requesterId == playerId) pending.targetId else pending.requesterId
                        val pState = session.getPlayerState(playerId)
                        sendRematchResult(otherId, mid, accepted = false, reason = "opponent_left", opponentUsername = pState?.username)
                    }
                    if (session.haveBothPlayersLeft()) {
                        finishedMatches.remove(mid)
                    }
                    connectionManager.broadcastOnlinePlayersUpdate()
                }
            }
        }
    }

    fun requestRematch(requesterId: String, payloadStr: String) {
        try {
            val req = json.decodeFromString<RematchRequestPayload>(payloadStr)
            synchronized(rematchLock) {
                val session = finishedMatches[req.matchId]
                val opponentState = session?.getOpponentState(requesterId)
                val requesterState = session?.getPlayerState(requesterId)

                println("[REMATCH_TRACE] REQUEST_REMATCH matchId=${req.matchId} requester=$requesterId opponent=${opponentState?.playerId}")
                println("[REMATCH_TRACE] OPPONENT_LEFT_CHECK opponentId=${opponentState?.playerId} hasPlayerLeft=${if (session != null && opponentState != null) session.hasPlayerLeft(opponentState.playerId) else false} sessionExists=${session != null} pendingExists=${pendingRematches.containsKey(req.matchId)}")

                if (session == null) {
                    println("[REMATCH_TRACE] REJECT_REMATCH matchId=${req.matchId} target=$requesterId reason=match_not_found")
                    sendRematchResult(requesterId, req.matchId, accepted = false, reason = "match_not_found")
                    return
                }

                if (opponentState == null || requesterState == null) {
                    println("[REMATCH_TRACE] REJECT_REMATCH matchId=${req.matchId} target=$requesterId reason=opponent_not_found")
                    sendRematchResult(requesterId, req.matchId, accepted = false, reason = "opponent_not_found")
                    return
                }

                if (session.hasPlayerLeft(opponentState.playerId)) {
                    println("[REMATCH_TRACE] REJECT_REMATCH matchId=${req.matchId} target=$requesterId reason=opponent_left")
                    sendRematchResult(requesterId, req.matchId, accepted = false, reason = "opponent_left", opponentUsername = opponentState.username)
                    return
                }

                val oppConn = connectionManager.getSession(opponentState.playerId)
                if (oppConn == null) {
                    println("[REMATCH_TRACE] REJECT_REMATCH matchId=${req.matchId} target=$requesterId reason=opponent_offline")
                    sendRematchResult(requesterId, req.matchId, accepted = false, reason = "opponent_offline", opponentUsername = opponentState.username)
                    return
                }

                if (playerToMatch.containsKey(opponentState.playerId)) {
                    println("[REMATCH_TRACE] REJECT_REMATCH matchId=${req.matchId} target=$requesterId reason=opponent_busy")
                    sendRematchResult(requesterId, req.matchId, accepted = false, reason = "opponent_busy", opponentUsername = opponentState.username)
                    return
                }

                val existingPending = pendingRematches[req.matchId]
                if (existingPending != null) {
                    if (existingPending.requesterId == opponentState.playerId && existingPending.targetId == requesterId) {
                        // Mutual rematch: cả 2 bên đều đã gửi yêu cầu tái đấu
                        println("[REMATCH_TRACE] MUTUAL_REMATCH matchId=${req.matchId} player1=$requesterId player2=${opponentState.playerId}")
                        pendingRematches.remove(req.matchId)
                        startRematchMatch(req.matchId, opponentState.playerId, requesterId, session)
                        return
                    } else if (existingPending.requesterId == requesterId) {
                        // Yêu cầu lặp từ cùng một player, bỏ qua
                        println("[REMATCH_TRACE] DUPLICATE_REMATCH matchId=${req.matchId} from=$requesterId")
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
            println("[MatchSessionManager] Error requestRematch: ${e.message}")
        }
    }

    private fun startRematchMatch(
        matchId: String,
        player1Id: String,
        player2Id: String,
        origSession: MatchSession?
    ) {
        val reqConn = connectionManager.getSession(player1Id)
        val respConn = connectionManager.getSession(player2Id)
        if (reqConn == null || respConn == null) {
            val activeConn = reqConn ?: respConn
            activeConn?.let {
                sendRematchResult(
                    if (reqConn == null) player2Id else player1Id,
                    matchId,
                    accepted = false,
                    reason = "opponent_offline"
                )
            }
            return
        }

        connectionManager.setPlayerStatus(player1Id, "busy")
        connectionManager.setPlayerStatus(player2Id, "busy")

        val p1 = origSession?.getPlayerState(player1Id)
        val p2 = origSession?.getPlayerState(player2Id)

        finishedMatches.remove(matchId)

        val newMatchId = java.util.UUID.randomUUID().toString()
        createMatch(
            matchId = newMatchId,
            playerAId = player1Id,
            playerAUsername = p1?.username ?: "Player A",
            playerATotalScore = connectionManager.getPlayerSession(player1Id)?.totalScore ?: p1?.totalScore ?: 0.0,
            playerBId = player2Id,
            playerBUsername = p2?.username ?: "Player B",
            playerBTotalScore = connectionManager.getPlayerSession(player2Id)?.totalScore ?: p2?.totalScore ?: 0.0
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
            println("[MatchSessionManager] Error respondRematch: ${e.message}")
        }
    }

    fun cancelRematch(requesterId: String, payloadStr: String) {
        try {
            val req = json.decodeFromString<CancelRematchPayload>(payloadStr)
            synchronized(rematchLock) {
                val pending = pendingRematches.remove(req.matchId)
                if (pending != null) {
                    val session = finishedMatches[req.matchId]
                    val requesterState = session?.getPlayerState(requesterId)
                    val oppConn = connectionManager.getSession(pending.targetId)
                    if (oppConn != null) {
                        sendRematchResult(
                            playerId = pending.targetId,
                            matchId = req.matchId,
                            accepted = false,
                            reason = "cancelled",
                            opponentUsername = requesterState?.username
                        )
                    }
                }
            }
        } catch (e: Exception) {
            println("[MatchSessionManager] Error cancelRematch: ${e.message}")
        }
    }

    private fun sendRematchResult(playerId: String, matchId: String, accepted: Boolean, reason: String? = null, opponentUsername: String? = null) {
        val conn = connectionManager.getSession(playerId) ?: return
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
        val conn = connectionManager.getSession(playerState.playerId) ?: return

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
        conn.send(json.encodeToString(msg))
    }

    private fun sendGuessError(playerId: String, matchId: String, reason: String) {
        val conn = connectionManager.getSession(playerId) ?: return
        val payload = GuessErrorPayload(matchId = matchId, reason = reason)
        val msg = Message(type = "GUESS_ERROR", payload = json.encodeToString(payload))
        conn.send(json.encodeToString(msg))
    }

    fun shutdown() {
        scope.cancel()
    }
}
