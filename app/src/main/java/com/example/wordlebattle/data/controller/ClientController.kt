package com.example.wordlebattle.data.controller

import com.example.wordlebattle.shared.protocol.*
import android.content.Context
import com.example.wordlebattle.shared.model.BotPlayer
import com.example.wordlebattle.shared.model.LeaderboardEntry
import com.example.wordlebattle.shared.model.OnlinePlayer
import com.example.wordlebattle.shared.model.MatchRecord
import com.example.wordlebattle.shared.model.Player
import com.example.wordlebattle.shared.model.SkillLevel
import com.example.wordlebattle.data.network.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.serialization.json.Json

/**
 * The single client-side Control (app-wide singleton): talks to the server through TcpSocketClient and
 * keeps, in memory only, what the screens show (logged-in player, online list, history, leaderboard).
 * The server stores all data; the client has no database. ViewModels call only this class.
 */
class ClientController private constructor(
    private val tcpClient: TcpSocketClient = TcpSocketClient.getInstance()
) {

    companion object {
        @Volatile
        private var INSTANCE: ClientController? = null

        fun getInstance(): ClientController {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: ClientController().also { INSTANCE = it }
            }
        }

        /** Same singleton; the context parameter is kept so screens can call it uniformly. */
        @Suppress("UNUSED_PARAMETER")
        fun getInstance(context: Context): ClientController = getInstance()

        /** SHA-256 hex digest, identical to the server's DatabaseFactory.hashPassword(). */
        fun hashPassword(password: String): String {
            val digest = java.security.MessageDigest.getInstance("SHA-256")
            return digest.digest(password.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
        }

        // Exactly one unnamed bot per difficulty, displayed as "Bot - <độ khó>"
        val BOTS: List<BotPlayer> = SkillLevel.values().map { skill ->
            BotPlayer("bot_${skill.name.lowercase()}", "Bot - ${skill.getLabel()}", skill)
        }

        fun getBotForSkill(skill: SkillLevel): BotPlayer = BOTS.first { it.skillLevel == skill }

        fun getDifficultyForBot(username: String?): SkillLevel? {
            if (username.isNullOrBlank()) return null
            val trimmed = username.trim()
            return BOTS.find { it.username.equals(trimmed, ignoreCase = true) }?.skillLevel
        }
    }

    private val json = Json { ignoreUnknownKeys = true }
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())


    // ===================== Observable state =====================

    private val _onlinePlayers = MutableStateFlow<List<OnlinePlayer>>(emptyList())
    val onlinePlayers: StateFlow<List<OnlinePlayer>> = _onlinePlayers.asStateFlow()

    private val _incomingInvite = MutableSharedFlow<ReceiveInvitePayload>(extraBufferCapacity = 16)
    val incomingInvite: SharedFlow<ReceiveInvitePayload> = _incomingInvite.asSharedFlow()

    private val _incomingInviteCancelled = MutableSharedFlow<CancelInvitePayload>(extraBufferCapacity = 16)
    val incomingInviteCancelled: SharedFlow<CancelInvitePayload> = _incomingInviteCancelled.asSharedFlow()

    private val _inviteResult = MutableSharedFlow<InviteResultPayload>(extraBufferCapacity = 16)
    val inviteResult: SharedFlow<InviteResultPayload> = _inviteResult.asSharedFlow()

    private val _gameStart = MutableSharedFlow<GameStartPayload>(extraBufferCapacity = 16)
    val gameStart: SharedFlow<GameStartPayload> = _gameStart.asSharedFlow()

    /** The logged-in player (scores as last reported by the server); null when logged out. */
    private val _currentPlayer = MutableStateFlow<Player?>(null)
    val currentPlayer: StateFlow<Player?> = _currentPlayer.asStateFlow()

    /** Every game of the logged-in player (PvP, PvE, practice), newest first, as stored on the server. */
    private val _serverHistory = MutableStateFlow<List<MatchRecord>>(emptyList())
    val serverHistory: StateFlow<List<MatchRecord>> = _serverHistory.asStateFlow()

    private val _serverLeaderboard = MutableStateFlow<List<LeaderboardEntry>>(emptyList())
    val serverLeaderboard: StateFlow<List<LeaderboardEntry>> = _serverLeaderboard.asStateFlow()

    private val _loginResponses = MutableSharedFlow<LoginResponsePayload>(extraBufferCapacity = 16)
    private val _registerResponses = MutableSharedFlow<RegisterResponsePayload>(extraBufferCapacity = 16)

    /** Raw server messages, for the in-match screen (GUESS_RESULT, MATCH_END, REMATCH_*...). */
    val incomingMessages: SharedFlow<Message> get() = tcpClient.incomingMessages
    val connectionStatus: StateFlow<ConnectionStatus> get() = tcpClient.connectionStatus

    @Volatile
    var currentUserId: String? = null

    @Volatile
    var currentUsername: String? = null

    private val _selfScore = MutableStateFlow<Double?>(null)
    val selfScore: StateFlow<Double?> = _selfScore.asStateFlow()

    private val _selfPvpScore = MutableStateFlow<Double?>(null)
    val selfPvpScore: StateFlow<Double?> = _selfPvpScore.asStateFlow()

    private val masterPlayersMap = java.util.concurrent.ConcurrentHashMap<String, OnlinePlayer>()
    private val activeOnlineMap = java.util.concurrent.ConcurrentHashMap<String, OnlinePlayer>()

    @Volatile
    private var lastPasswordHash: String = ""

    @Volatile
    private var lastReportedStatus: String = "idle"

    // Status last sent on the current connection; a repeat of the same status is not resent
    @Volatile
    private var lastSentStatus: String? = null

    // A LOGIN is on its way and its LOGIN_RESPONSE has not arrived yet
    @Volatile
    private var loginInFlight = false

    /** New total score from the server (MATCH_END): the PvP part changes, the PvE part stays. */
    fun updateSelfScore(score: Double) {
        _selfScore.value = score
        _currentPlayer.value = _currentPlayer.value?.let { it.copy(totalScore = score, pvpScore = score - it.pveScore) }
    }

    private fun setSelfScores(pvpScore: Double, pveScore: Double, totalScore: Double) {
        _selfScore.value = totalScore
        _selfPvpScore.value = pvpScore
        _currentPlayer.value = _currentPlayer.value?.copy(pvpScore = pvpScore, pveScore = pveScore, totalScore = totalScore)
    }

    init {
        scope.launch {
            tcpClient.connectionStatus.collect { status ->
                if (status == ConnectionStatus.DISCONNECTED) {
                    currentUserId = null
                    loginInFlight = false
                    lastSentStatus = null
                    _selfScore.value = null
                    _selfPvpScore.value = null
                    activeOnlineMap.clear()
                    recomputePlayersList()
                }
            }
        }
        scope.launch {
            tcpClient.connectionStatus.collect { status ->
                if (status == ConnectionStatus.CONNECTED) {
                    val uname = currentUsername
                    if (uname != null && lastPasswordHash.isNotEmpty()) {
                        // Sends the LOGIN that loginWithHash() deferred until the socket was up
                        loginWithHash(uname, lastPasswordHash)
                    } else if (currentUserId != null) {
                        setPlayerStatus(lastReportedStatus)
                        fetchHistory()
                        fetchAllPlayers()
                    }
                }
            }
        }
        scope.launch {
            tcpClient.incomingMessages.collect { msg ->
                handleIncomingMessage(msg)
            }
        }
    }

    private fun recomputePlayersList() {
        val uid = currentUserId
        val uname = currentUsername

        val combined = if (masterPlayersMap.isNotEmpty()) {
            masterPlayersMap.values.map { p ->
                val active = activeOnlineMap[p.id] ?: activeOnlineMap.values.find { it.username.equals(p.username, ignoreCase = true) }
                if (active != null) {
                    p.copy(
                        status = active.status,
                        totalScore = active.totalScore,
                        pvpScore = active.pvpScore
                    )
                } else {
                    p.copy(status = "offline")
                }
            }
        } else {
            activeOnlineMap.values.toList()
        }

        fun isSelf(dto: OnlinePlayer) =
            (uid != null && dto.id == uid) || (uname != null && dto.username.equals(uname, ignoreCase = true))

        val selfDto = combined.find { isSelf(it) }
        if (selfDto != null) {
            setSelfScores(selfDto.pvpScore, selfDto.totalScore - selfDto.pvpScore, selfDto.totalScore)
        }

        _onlinePlayers.value = combined
            .filter { !isSelf(it) }
            .sortedWith(
                compareByDescending<OnlinePlayer> { it.status != "offline" }
                    .thenByDescending { it.pvpScore }
                    .thenBy { it.username }
            )
    }

    /** Common bookkeeping after a successful LOGIN_RESPONSE / REGISTER_RESPONSE. */
    private fun onAuthenticated(playerId: String, username: String?, totalScore: Double, pvpScore: Double, pveScore: Double) {
        currentUserId = playerId
        currentUsername = username
        _currentPlayer.value = Player(
            id = playerId,
            username = username ?: currentUsername ?: "",
            passwordHash = lastPasswordHash,
            pvpScore = pvpScore,
            pveScore = pveScore,
            totalScore = totalScore
        )
        _selfScore.value = totalScore
        _selfPvpScore.value = pvpScore
        lastSentStatus = null
        setPlayerStatus(lastReportedStatus)
        recomputePlayersList()
        fetchHistory()
        fetchAllPlayers()
    }

    private fun handleIncomingMessage(msg: Message) {
        try {
            when (msg.type) {
                "LOGIN_RESPONSE" -> {
                    val resp = json.decodeFromString<LoginResponsePayload>(msg.payload)
                    loginInFlight = false
                    val pid = resp.playerId
                    if (resp.success && pid != null) {
                        onAuthenticated(pid, resp.username, resp.totalScore, resp.pvpScore, resp.pveScore)
                    } else if (!resp.success) {
                        println("[ClientController] LOGIN_RESPONSE failed: ${resp.error}")
                    }
                    _loginResponses.tryEmit(resp)
                }
                "REGISTER_RESPONSE" -> {
                    val resp = json.decodeFromString<RegisterResponsePayload>(msg.payload)
                    val pid = resp.playerId
                    if (resp.success && pid != null) {
                        onAuthenticated(pid, resp.username, resp.totalScore, resp.pvpScore, resp.pveScore)
                    } else if (!resp.success) {
                        println("[ClientController] REGISTER_RESPONSE failed: ${resp.error}")
                    }
                    _registerResponses.tryEmit(resp)
                }
                "ONLINE_PLAYERS_UPDATE" -> {
                    val update = json.decodeFromString<OnlinePlayersUpdatePayload>(msg.payload)
                    activeOnlineMap.clear()
                    update.players.forEach { p ->
                        activeOnlineMap[p.id] = p
                        val existing = masterPlayersMap[p.id]
                        masterPlayersMap[p.id] = existing?.copy(
                            status = p.status,
                            totalScore = p.totalScore,
                            pvpScore = p.pvpScore
                        ) ?: p
                    }
                    recomputePlayersList()
                }
                "ALL_PLAYERS_RESPONSE" -> {
                    val resp = json.decodeFromString<AllPlayersResponsePayload>(msg.payload)
                    masterPlayersMap.clear()
                    resp.players.forEach { p ->
                        masterPlayersMap[p.id] = p
                        if (p.status != "offline") {
                            activeOnlineMap[p.id] = p
                        }
                    }
                    recomputePlayersList()
                }
                "RECEIVE_INVITE" -> {
                    _incomingInvite.tryEmit(json.decodeFromString<ReceiveInvitePayload>(msg.payload))
                }
                "INVITE_CANCELLED" -> {
                    _incomingInviteCancelled.tryEmit(json.decodeFromString<CancelInvitePayload>(msg.payload))
                }
                "INVITE_RESULT" -> {
                    val payload = json.decodeFromString<InviteResultPayload>(msg.payload)
                    if (!payload.accepted && (payload.reason == "target_busy" || payload.reason == "target_not_available")) {
                        masterPlayersMap[payload.targetId]?.let { masterPlayersMap[payload.targetId] = it.copy(status = "busy") }
                        activeOnlineMap[payload.targetId]?.let { activeOnlineMap[payload.targetId] = it.copy(status = "busy") }
                        recomputePlayersList()
                    }
                    _inviteResult.tryEmit(payload)
                }
                "GAME_START" -> {
                    _gameStart.tryEmit(json.decodeFromString<GameStartPayload>(msg.payload))
                }
                "HISTORY_RESPONSE" -> handleHistoryResponse(json.decodeFromString(msg.payload))
                "PVE_MATCH_RESULT_ACK" -> {
                    val resp = json.decodeFromString<PveMatchResultAckPayload>(msg.payload)
                    if (resp.success && resp.matchId.isNotBlank()) {
                        val pvp = resp.pvpScore
                        val pve = resp.pveScore
                        val total = resp.totalScore
                        if (pvp != null && pve != null && total != null) setSelfScores(pvp, pve, total)
                        // The server stored the game: refresh the history shown on the screens
                        fetchHistory()
                    } else if (!resp.success) {
                        println("[ClientController] PVE_MATCH_RESULT_ACK error for matchId=${resp.matchId}: ${resp.error}")
                    }
                }
                "LEADERBOARD_RESPONSE" -> {
                    val resp = json.decodeFromString<LeaderboardResponsePayload>(msg.payload)
                    _serverLeaderboard.value = resp.entries
                }
            }
        } catch (e: Exception) {
            println("[ClientController] Error handling message ${msg.type}: ${e.message}")
        }
    }

    private fun handleHistoryResponse(resp: HistoryResponsePayload) {
        _serverHistory.value = resp.records.sortedByDescending { it.createdAt }
    }

    // ===================== Connection & server authentication =====================

    fun ensureConnected() {
        if (!tcpClient.isConnected()) {
            tcpClient.connect()
        }
    }

    fun isConnected(): Boolean = tcpClient.isConnected()

    fun disconnect() {
        tcpClient.disconnect()
    }

    /**
     * Makes sure [player] is authenticated on the server, then refreshes the online list and the history.
     * Called by every lobby screen when it opens.
     */
    fun connectSession(player: Player) {
        if (currentUserId == null || !tcpClient.isConnected()) {
            // LOGIN_RESPONSE triggers the same refreshes once authenticated
            loginWithHash(player.username, player.passwordHash)
        } else {
            ensureConnected()
            fetchAllPlayers()
            fetchHistory()
        }
    }

    private suspend fun waitForConnection(): Boolean {
        val startWait = System.currentTimeMillis()
        while (!tcpClient.isConnected() && (System.currentTimeMillis() - startWait) < NetworkConfig.TIMEOUT_MS) {
            delay(50)
        }
        return tcpClient.isConnected()
    }

    private fun unreachableServerError() =
        java.io.IOException("Không thể kết nối đến máy chủ (${NetworkConfig.serverHost}:${NetworkConfig.serverPort}). Vui lòng thử lại.")

    suspend fun loginWithServer(
        username: String,
        password: String = "",
        timeoutMs: Long = 7000L
    ): Result<LoginResponsePayload> {
        // Explicit login in progress: no automatic re-login with a previous credential
        lastPasswordHash = ""
        currentUsername = username
        ensureConnected()

        return withContext(Dispatchers.IO) {
            try {
                if (!waitForConnection()) return@withContext Result.failure(unreachableServerError())

                val responseDeferred = async {
                    _loginResponses.first { resp ->
                        resp.username == null || resp.username.equals(username, ignoreCase = true) || !resp.success
                    }
                }
                tcpClient.send("LOGIN", LoginRequestPayload(username = username, password = password))

                val resp = withTimeoutOrNull(timeoutMs) { responseDeferred.await() }
                when {
                    resp == null -> {
                        responseDeferred.cancel()
                        Result.failure(java.io.IOException("Hết thời gian chờ phản hồi từ máy chủ."))
                    }
                    resp.success -> {
                        // Remember the hash so an automatic reconnect can re-authenticate
                        lastPasswordHash = hashPassword(password)
                        Result.success(resp)
                    }
                    else -> Result.failure(IllegalArgumentException(resp.error ?: "Đăng nhập thất bại."))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    suspend fun registerWithServer(
        username: String,
        password: String = "",
        timeoutMs: Long = 7000L
    ): Result<RegisterResponsePayload> {
        // Explicit login in progress: no automatic re-login with a previous credential
        lastPasswordHash = ""
        currentUsername = username
        ensureConnected()

        return withContext(Dispatchers.IO) {
            try {
                if (!waitForConnection()) return@withContext Result.failure(unreachableServerError())

                val responseDeferred = async {
                    _registerResponses.first { resp ->
                        resp.username == null || resp.username.equals(username, ignoreCase = true) || !resp.success
                    }
                }
                tcpClient.send("REGISTER", RegisterRequestPayload(username = username, password = password))

                val resp = withTimeoutOrNull(timeoutMs) { responseDeferred.await() }
                when {
                    resp == null -> {
                        responseDeferred.cancel()
                        Result.failure(java.io.IOException("Hết thời gian chờ phản hồi từ máy chủ."))
                    }
                    resp.success -> {
                        // Remember the hash so an automatic reconnect can re-authenticate
                        lastPasswordHash = hashPassword(password)
                        Result.success(resp)
                    }
                    else -> Result.failure(IllegalArgumentException(resp.error ?: "Đăng ký thất bại."))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    /**
     * Re-authenticates from the local session using the stored SHA-256 password hash
     * (the plain password is only sent once, from the login screen, via [loginWithServer]).
     */
    fun loginWithHash(username: String, passwordHash: String = "") {
        lastPasswordHash = passwordHash
        // Store username so we can filter self before LOGIN_RESPONSE arrives
        val prevUser = currentUsername
        val sameUser = prevUser != null && prevUser.equals(username, ignoreCase = true)
        currentUsername = username
        if (!sameUser) {
            currentUserId = null
        }
        // currentUserId is set from LOGIN_RESPONSE (the server UUID), never from a local Room id
        if (!tcpClient.isConnected()) {
            // The CONNECTED handler sends the LOGIN once the socket is up: one LOGIN per connection
            ensureConnected()
            return
        }
        if (loginInFlight && sameUser) return
        loginInFlight = true
        tcpClient.send("LOGIN", LoginRequestPayload(username = username, passwordHash = passwordHash))
    }

    // ===================== Account (kept in memory only) =====================

    /** The logged-in player, or null when nobody is logged in. */
    fun getSessionPlayer(): Player? = _currentPlayer.value

    private fun accountFromResponse(id: String, username: String, password: String, pvp: Double, pve: Double, total: Double): Player {
        val player = Player(
            id = id,
            username = username,
            passwordHash = hashPassword(password),
            pvpScore = pvp,
            pveScore = pve,
            totalScore = total
        )
        _currentPlayer.value = player
        return player
    }

    /** Login screen: the server checks the account; nothing is stored on the device. */
    suspend fun signIn(username: String, password: String): Result<Player> {
        val trimmedU = username.trim()
        val trimmedP = password.trim()
        if (trimmedU.isEmpty() || trimmedP.isEmpty()) {
            return Result.failure(IllegalArgumentException("Vui lòng nhập đầy đủ thông tin."))
        }

        val serverResp = loginWithServer(trimmedU, trimmedP).getOrElse {
            return Result.failure(it)
        }
        val serverPlayerId = serverResp.playerId
            ?: return Result.failure(IllegalArgumentException(serverResp.error ?: "Đăng nhập thất bại."))

        val player = accountFromResponse(
            id = serverPlayerId,
            username = serverResp.username ?: trimmedU,
            password = trimmedP,
            pvp = serverResp.pvpScore,
            pve = serverResp.pveScore,
            total = serverResp.totalScore
        )
        fetchHistory()
        return Result.success(player)
    }

    suspend fun signUp(username: String, password: String): Result<Player> {
        val u = username.trim()
        val p = password.trim()
        if (u.length < 3 || u.length > 18) {
            return Result.failure(IllegalArgumentException("Tên người dùng từ 3–18 ký tự."))
        }
        if (!u.matches(Regex("^[a-zA-Z0-9_]+$"))) {
            return Result.failure(IllegalArgumentException("Tên chỉ gồm chữ cái, số và dấu _."))
        }
        if (p.length < 4) {
            return Result.failure(IllegalArgumentException("Mật khẩu phải ít nhất 4 ký tự."))
        }

        val serverResp = registerWithServer(u, p).getOrElse {
            return Result.failure(it)
        }
        val serverPlayerId = serverResp.playerId
        if (!serverResp.success || serverPlayerId == null) {
            return Result.failure(IllegalArgumentException(serverResp.error ?: "Đăng ký thất bại."))
        }

        val player = accountFromResponse(
            id = serverPlayerId,
            username = serverResp.username ?: u,
            password = p,
            pvp = serverResp.pvpScore,
            pve = serverResp.pveScore,
            total = serverResp.totalScore
        )
        return Result.success(player)
    }

    fun logout() {
        currentUserId = null
        currentUsername = null
        lastPasswordHash = ""
        _currentPlayer.value = null
        _serverHistory.value = emptyList()
        _serverLeaderboard.value = emptyList()
        try {
            tcpClient.disconnect()
        } catch (_: Exception) {}
    }

    // ===================== History & leaderboard =====================

    fun fetchHistory() {
        ensureConnected()
        // Skipped until login: LOGIN_RESPONSE requests the history itself
        if (currentUserId != null) {
            tcpClient.send("HISTORY_REQUEST", "{}")
        }
    }

    fun fetchLeaderboard() {
        ensureConnected()
        tcpClient.send("LEADERBOARD_REQUEST", "{}")
    }

    // ===================== PvP lobby: players, status, invitations =====================

    fun fetchAllPlayers() {
        ensureConnected()
        tcpClient.send("ALL_PLAYERS_REQUEST", "{}")
    }

    fun getOnlinePlayers(): Flow<List<OnlinePlayer>> {
        ensureConnected()
        return _onlinePlayers
    }

    /** Sent only when it changes; it is resent after every (re)login. */
    fun setPlayerStatus(status: String) {
        lastReportedStatus = status
        ensureConnected()
        if (tcpClient.isConnected() && currentUserId != null && status != lastSentStatus) {
            lastSentStatus = status
            tcpClient.send("SET_PLAYER_STATUS", SetPlayerStatusPayload(status))
        }
    }

    private fun sendToServer(type: String, payload: Any) {
        ensureConnected()
        tcpClient.send(type, payload)
    }

    fun sendInvite(targetId: String) = sendToServer("SEND_INVITE", SendInvitePayload(targetId = targetId))

    fun cancelInvite(targetId: String) = sendToServer("CANCEL_INVITE", CancelInvitePayload(targetId = targetId))

    fun acceptInvite(fromId: String) = sendToServer("RESPOND_INVITE", RespondInvitePayload(fromId = fromId, accept = true))

    fun rejectInvite(fromId: String) = sendToServer("RESPOND_INVITE", RespondInvitePayload(fromId = fromId, accept = false))

    // ===================== PvP match =====================

    fun submitGuess(matchId: String, guess: String) =
        sendToServer("SUBMIT_GUESS", SubmitGuessPayload(matchId = matchId, guess = guess))

    fun requestRematch(matchId: String) = sendToServer("REMATCH_REQUEST", RematchRequestPayload(matchId = matchId))

    fun respondRematch(matchId: String, accept: Boolean) =
        sendToServer("REMATCH_RESPONSE", RematchResponsePayload(matchId = matchId, accept = accept))

    fun cancelRematch(matchId: String) = sendToServer("CANCEL_REMATCH", CancelRematchPayload(matchId = matchId))

    fun leaveMatch(matchId: String) = sendToServer("LEAVE_MATCH", LeaveMatchPayload(matchId = matchId))

    // ===================== PvE / practice results =====================

    /**
     * Sends a finished PvE or practice game to the server, which stores it (and scores it for PvE).
     * Returns false when the server cannot be reached: the result is then not saved anywhere.
     */
    fun sendGameResult(
        mode: String,
        result: String,
        guesses: Int = 0,
        timeSeconds: Double = 0.0,
        opponentId: String = "bot",
        opponentUsername: String = "Bot",
        opponentGuesses: Int = 6,
        secretWord: String = "",
        matchId: String = java.util.UUID.randomUUID().toString()
    ): Boolean {
        if (!tcpClient.isConnected() || currentUserId == null) return false
        val payload = PveMatchResultPayload(
            result = result,
            guesses = guesses,
            timeSeconds = timeSeconds,
            opponentId = opponentId,
            opponentUsername = opponentUsername,
            opponentGuesses = opponentGuesses,
            secretWord = secretWord,
            matchId = matchId,
            mode = mode
        )
        tcpClient.send("PVE_MATCH_RESULT", payload)
        return true
    }
}
