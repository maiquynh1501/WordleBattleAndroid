package com.example.wordlebattle.data.repository

import com.example.wordlebattle.data.model.OnlinePlayer
import com.example.wordlebattle.data.network.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class TcpPvPRepositoryImpl private constructor(
    private val tcpClient: TcpSocketClient = TcpSocketClient.getInstance()
) : PvPRepository {

    companion object {
        @Volatile
        private var INSTANCE: TcpPvPRepositoryImpl? = null

        fun getInstance(): TcpPvPRepositoryImpl {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: TcpPvPRepositoryImpl().also { INSTANCE = it }
            }
        }
    }

    private val json = Json { ignoreUnknownKeys = true }
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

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

    private val _incomingRematch = MutableSharedFlow<ReceiveRematchPayload>(extraBufferCapacity = 16)
    val incomingRematch: SharedFlow<ReceiveRematchPayload> = _incomingRematch.asSharedFlow()

    private val _rematchResult = MutableSharedFlow<RematchResultPayload>(extraBufferCapacity = 16)
    val rematchResult: SharedFlow<RematchResultPayload> = _rematchResult.asSharedFlow()

    private val _serverHistory = MutableStateFlow<List<com.example.wordlebattle.data.model.GameRecord>>(emptyList())
    val serverHistory: StateFlow<List<com.example.wordlebattle.data.model.GameRecord>> = _serverHistory.asStateFlow()

    private val _serverLeaderboard = MutableStateFlow<List<LeaderboardEntry>>(emptyList())
    val serverLeaderboard: StateFlow<List<LeaderboardEntry>> = _serverLeaderboard.asStateFlow()

    private val _loginResponses = MutableSharedFlow<LoginResponsePayload>(extraBufferCapacity = 16)
    val loginResponses: SharedFlow<LoginResponsePayload> = _loginResponses.asSharedFlow()

    private val _registerResponses = MutableSharedFlow<RegisterResponsePayload>(extraBufferCapacity = 16)
    val registerResponses: SharedFlow<RegisterResponsePayload> = _registerResponses.asSharedFlow()

    @Volatile
    var currentUserId: String? = null

    @Volatile
    var currentUsername: String? = null

    private val _selfScore = MutableStateFlow<Double?>(null)
    val selfScore: StateFlow<Double?> = _selfScore.asStateFlow()

    private val _selfPvpScore = MutableStateFlow<Double?>(null)
    val selfPvpScore: StateFlow<Double?> = _selfPvpScore.asStateFlow()

    private val masterPlayersMap = java.util.concurrent.ConcurrentHashMap<String, OnlinePlayerDto>()
    private val activeOnlineMap = java.util.concurrent.ConcurrentHashMap<String, OnlinePlayerDto>()

    fun updateSelfScore(score: Double) {
        _selfScore.value = score
    }

    fun updateSelfScores(totalScore: Double, pvpScore: Double) {
        _selfScore.value = totalScore
        _selfPvpScore.value = pvpScore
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

        val selfDto = combined.find { dto ->
            (uid != null && dto.id == uid) ||
            (uname != null && dto.username.equals(uname, ignoreCase = true))
        }
        if (selfDto != null) {
            _selfScore.value = selfDto.totalScore
            _selfPvpScore.value = selfDto.pvpScore
            scope.launch {
                try {
                    val db = com.example.wordlebattle.data.local.AppDatabase.getInstanceOrNull()
                    if (db != null && uid != null) {
                        val existing = db.playerDao().getPlayerById(uid)
                        if (existing != null && (existing.totalScore != selfDto.totalScore || existing.pvpScore != selfDto.pvpScore)) {
                            val pve = selfDto.totalScore - selfDto.pvpScore
                            db.playerDao().updateScores(
                                id = uid,
                                pvpScore = selfDto.pvpScore,
                                pveScore = pve,
                                totalScore = selfDto.totalScore,
                                isSynced = true
                            )
                        }
                    }
                } catch (_: Exception) {}
            }
        }

        val mapped = combined
            .filter { dto ->
                val isSelf = (uid != null && dto.id == uid) ||
                             (uname != null && dto.username.equals(uname, ignoreCase = true))
                !isSelf
            }
            .map { dto ->
                OnlinePlayer(
                    id = dto.id,
                    username = dto.username,
                    totalScore = dto.totalScore,
                    pvpScore = dto.pvpScore,
                    status = dto.status
                )
            }
            .sortedWith(
                compareByDescending<OnlinePlayer> { it.status != "offline" }
                    .thenByDescending { it.pvpScore }
                    .thenBy { it.username }
            )

        _onlinePlayers.value = mapped
    }

    @Volatile
    private var lastPassword: String = ""

    init {
        scope.launch {
            tcpClient.connectionStatus.collect { status ->
                if (status == ConnectionStatus.DISCONNECTED) {
                    println("[TcpPvPRepo] Disconnected from server, clearing session ID")
                    currentUserId = null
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
                    if (uname != null && lastPassword.isNotEmpty()) {
                        println("[TcpPvPRepo] Reconnected to server: re-authenticating as $uname")
                        login(uname, lastPassword)
                    } else if (currentUserId != null) {
                        println("[TcpPvPRepo] Reconnected to server: restoring status '$lastReportedStatus' and fetching data for $currentUserId")
                        setPlayerStatus(lastReportedStatus)
                        fetchHistory()
                        fetchAllPlayers()
                        syncPendingPveMatches()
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

    private fun handleIncomingMessage(msg: Message) {
        try {
            when (msg.type) {
                "LOGIN_RESPONSE" -> {
                    val resp = json.decodeFromString<LoginResponsePayload>(msg.payload)
                    if (resp.success && resp.playerId != null) {
                        currentUserId = resp.playerId
                        currentUsername = resp.username
                        _selfScore.value = resp.totalScore
                        _selfPvpScore.value = resp.pvpScore
                        println("[TcpPvPRepo] LOGIN_RESPONSE: playerId=${resp.playerId}, username=${resp.username}, totalScore=${resp.totalScore}, pvpScore=${resp.pvpScore}")
                        setPlayerStatus(lastReportedStatus)
                        recomputePlayersList()
                        fetchHistory()
                        fetchAllPlayers()
                        syncPendingPveMatches()

                        scope.launch {
                            try {
                                val db = com.example.wordlebattle.data.local.AppDatabase.getInstanceOrNull()
                                val u = resp.username ?: currentUsername
                                if (db != null && u != null) {
                                    val existing = db.playerDao().getPlayerByUsername(u)
                                    if (existing != null && existing.id != resp.playerId) {
                                        println("[TcpPvPRepo] Reconciling Room: migrating old player id ${existing.id} -> ${resp.playerId}")
                                        db.gameRecordDao().updatePlayerIdForRecords(oldId = existing.id, newId = resp.playerId)
                                        db.playerDao().deletePlayerById(existing.id)
                                        db.playerDao().insertPlayer(
                                            existing.copy(
                                                id = resp.playerId,
                                                totalScore = resp.totalScore,
                                                pvpScore = resp.pvpScore,
                                                pveScore = resp.pveScore,
                                                isScoreSynced = true
                                            )
                                        )
                                    } else if (existing != null) {
                                        db.playerDao().updateScores(
                                            id = existing.id,
                                            pvpScore = resp.pvpScore,
                                            pveScore = resp.pveScore,
                                            totalScore = resp.totalScore,
                                            isSynced = true
                                        )
                                    }
                                }
                            } catch (e: Exception) {
                                println("[TcpPvPRepo] Error reconciling player in Room: ${e.message}")
                            }
                        }
                    } else if (!resp.success) {
                        println("[TcpPvPRepo] LOGIN_RESPONSE failed: ${resp.error}")
                    }
                    _loginResponses.tryEmit(resp)
                }
                "REGISTER_RESPONSE" -> {
                    val resp = json.decodeFromString<RegisterResponsePayload>(msg.payload)
                    if (resp.success && resp.playerId != null) {
                        currentUserId = resp.playerId
                        currentUsername = resp.username
                        _selfScore.value = resp.totalScore
                        _selfPvpScore.value = resp.pvpScore
                        println("[TcpPvPRepo] REGISTER_RESPONSE: playerId=${resp.playerId}, username=${resp.username}, totalScore=${resp.totalScore}, pvpScore=${resp.pvpScore}")
                        setPlayerStatus(lastReportedStatus)
                        recomputePlayersList()
                        fetchHistory()
                        fetchAllPlayers()
                        syncPendingPveMatches()

                        scope.launch {
                            try {
                                val db = com.example.wordlebattle.data.local.AppDatabase.getInstanceOrNull()
                                val u = resp.username ?: currentUsername
                                if (db != null && u != null) {
                                    val existing = db.playerDao().getPlayerByUsername(u)
                                    if (existing != null) {
                                        db.playerDao().updateScores(
                                            id = existing.id,
                                            pvpScore = resp.pvpScore,
                                            pveScore = resp.pveScore,
                                            totalScore = resp.totalScore,
                                            isSynced = true
                                        )
                                    }
                                }
                            } catch (e: Exception) {
                                println("[TcpPvPRepo] Error updating player in Room on register: ${e.message}")
                            }
                        }
                    } else if (!resp.success) {
                        println("[TcpPvPRepo] REGISTER_RESPONSE failed: ${resp.error}")
                    }
                    _registerResponses.tryEmit(resp)
                }
                "ONLINE_PLAYERS_UPDATE" -> {
                    val update = json.decodeFromString<OnlinePlayersUpdatePayload>(msg.payload)
                    activeOnlineMap.clear()
                    update.players.forEach { p ->
                        activeOnlineMap[p.id] = p
                        val existing = masterPlayersMap[p.id]
                        if (existing != null) {
                            masterPlayersMap[p.id] = existing.copy(
                                status = p.status,
                                totalScore = p.totalScore,
                                pvpScore = p.pvpScore
                            )
                        } else {
                            masterPlayersMap[p.id] = p
                        }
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
                    val payload = json.decodeFromString<ReceiveInvitePayload>(msg.payload)
                    _incomingInvite.tryEmit(payload)
                }
                "INVITE_CANCELLED" -> {
                    val payload = json.decodeFromString<CancelInvitePayload>(msg.payload)
                    _incomingInviteCancelled.tryEmit(payload)
                }
                "INVITE_RESULT" -> {
                    val payload = json.decodeFromString<InviteResultPayload>(msg.payload)
                    println("[TcpPvPRepo] INVITE_RESULT: targetId=${payload.targetId}, accepted=${payload.accepted}, reason=${payload.reason}")
                    if (!payload.accepted && (payload.reason == "target_busy" || payload.reason == "target_not_available")) {
                        val existing = masterPlayersMap[payload.targetId]
                        if (existing != null) {
                            masterPlayersMap[payload.targetId] = existing.copy(status = "busy")
                        }
                        val active = activeOnlineMap[payload.targetId]
                        if (active != null) {
                            activeOnlineMap[payload.targetId] = active.copy(status = "busy")
                        }
                        recomputePlayersList()
                    }
                    _inviteResult.tryEmit(payload)
                }
                "RECEIVE_REMATCH" -> {
                    val payload = json.decodeFromString<ReceiveRematchPayload>(msg.payload)
                    _incomingRematch.tryEmit(payload)
                }
                "REMATCH_RESULT" -> {
                    val payload = json.decodeFromString<RematchResultPayload>(msg.payload)
                    _rematchResult.tryEmit(payload)
                }
                "GAME_START" -> {
                    val payload = json.decodeFromString<GameStartPayload>(msg.payload)
                    _gameStart.tryEmit(payload)
                }
                "HISTORY_RESPONSE" -> {
                    val resp = json.decodeFromString<HistoryResponsePayload>(msg.payload)
                    val curPid = currentUserId
                    val records = resp.records.map { r ->
                        com.example.wordlebattle.data.model.GameRecord(
                            id = r.id,
                            playerId = curPid ?: r.playerId,
                            opponentId = r.opponentId,
                            opponentUsername = r.opponentUsername,
                            opponentTotalScore = r.opponentTotalScore,
                            result = r.result,
                            score = r.score,
                            myGuesses = r.myGuesses,
                            opponentGuesses = r.opponentGuesses,
                            myTime = r.myTime,
                            opponentTime = r.opponentTime,
                            date = if (r.createdAt > 0L) {
                                java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).format(java.util.Date(r.createdAt))
                            } else {
                                r.date
                            },
                            mode = r.mode,
                            opponentSkillLevel = null,
                            syncStatus = "SYNCED"
                        )
                    }
                    val curUname = currentUsername
                    println("[TcpPvPRepo] HISTORY_RESPONSE: loaded ${resp.records.size} records from server for $curUname ($curPid)")
                    resp.records.forEachIndexed { i, r ->
                        println("[TcpPvPRepo]   Record[$i] matchId=${r.matchId}, opp=${r.opponentUsername}, res=${r.result}, score=${r.score}, date=${r.date}, mode=${r.mode}")
                    }
                    if (records.isNotEmpty() || curPid != null) {
                        _serverHistory.value = records
                    }

                    // Sync server-authoritative history into Room cache without deleting unconfirmed local records
                    scope.launch {
                        try {
                            val db = com.example.wordlebattle.data.local.AppDatabase.getInstanceOrNull()
                            val pidToUse = curPid ?: records.firstOrNull()?.playerId
                            if (db != null && pidToUse != null) {
                                if (records.isNotEmpty()) {
                                    db.gameRecordDao().insertRecords(records)
                                    println("[TcpPvPRepo] Synced ${records.size} server records into Room DB")
                                }
                                // Mark all matching local records as SYNCED without deleting any records
                                val serverMatchIds = resp.records.map { it.matchId }.toSet()
                                for (smid in serverMatchIds) {
                                    db.gameRecordDao().markRecordSynced(smid, "$smid-%")
                                }
                            }
                        } catch (e: Exception) {
                            println("[TcpPvPRepo] Error saving server history into Room: ${e.message}")
                        }
                    }
                }
                "PVE_MATCH_RESULT_ACK" -> {
                    val resp = json.decodeFromString<PveMatchResultAckPayload>(msg.payload)
                    println("[TcpPvPRepo] Received PVE_MATCH_RESULT_ACK: matchId=${resp.matchId}, success=${resp.success}, isDup=${resp.isDuplicate}")
                    if (resp.success && resp.matchId.isNotBlank()) {
                        val mid = resp.matchId
                        scope.launch {
                            try {
                                val db = com.example.wordlebattle.data.local.AppDatabase.getInstanceOrNull()
                                if (db != null) {
                                    db.gameRecordDao().markRecordSynced(mid, "$mid-%")
                                    println("[TcpPvPRepo] Marked record synced for matchId=$mid")
                                }
                            } catch (e: Exception) {
                                println("[TcpPvPRepo] Error marking record synced: ${e.message}")
                            }
                        }
                        // Refresh history from server to get accurate leaderboard & history state
                        fetchHistory()
                    } else if (!resp.success) {
                        println("[TcpPvPRepo] PVE_MATCH_RESULT_ACK error for matchId=${resp.matchId}: ${resp.error}")
                    }
                }
                "LEADERBOARD_RESPONSE" -> {
                    val resp = json.decodeFromString<LeaderboardResponsePayload>(msg.payload)
                    _serverLeaderboard.value = resp.entries.map { e ->
                        LeaderboardEntry(
                            id = e.id,
                            username = e.username,
                            totalScore = e.totalScore,
                            avgOpponentScore = e.avgOpponentScore,
                            avgGuessesWin = e.avgGuessesWin,
                            avgTimeWin = e.avgTimeWin,
                            gamesPlayed = e.gamesPlayed,
                            wins = e.wins,
                            isMe = e.isMe
                        )
                    }
                    println("[TcpPvPRepo] LEADERBOARD_RESPONSE: loaded ${resp.entries.size} entries from server")
                }
            }
        } catch (e: Exception) {
            println("[TcpPvPRepositoryImpl] Error handling message ${msg.type}: ${e.message}")
        }
    }

    fun ensureConnected() {
        if (!tcpClient.isConnected()) {
            tcpClient.connect()
        }
    }

    suspend fun loginWithServer(
        username: String,
        password: String = "",
        timeoutMs: Long = 7000L
    ): Result<LoginResponsePayload> {
        currentUsername = username
        ensureConnected()

        return withContext(Dispatchers.IO) {
            try {
                val startWait = System.currentTimeMillis()
                while (!tcpClient.isConnected() && (System.currentTimeMillis() - startWait) < NetworkConfig.TIMEOUT_MS) {
                    delay(50)
                }
                if (!tcpClient.isConnected()) {
                    return@withContext Result.failure(java.io.IOException("Không thể kết nối đến máy chủ (${NetworkConfig.serverHost}:${NetworkConfig.serverPort}). Vui lòng thử lại."))
                }

                val responseDeferred = async {
                    _loginResponses.first { resp ->
                        resp.username == null || resp.username.equals(username, ignoreCase = true) || !resp.success
                    }
                }

                val payload = LoginRequestPayload(
                    username = username,
                    password = password
                )
                println("[TcpPvPRepo] Sending synchronous LOGIN for username=$username")
                tcpClient.send("LOGIN", payload)

                val resp: LoginResponsePayload? = withTimeoutOrNull(timeoutMs) {
                    responseDeferred.await()
                }

                if (resp == null) {
                    responseDeferred.cancel()
                    Result.failure(java.io.IOException("Hết thời gian chờ phản hồi từ máy chủ."))
                } else if (resp.success) {
                    Result.success(resp)
                } else {
                    Result.failure(IllegalArgumentException(resp.error ?: "Đăng nhập thất bại."))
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
        currentUsername = username
        ensureConnected()

        return withContext(Dispatchers.IO) {
            try {
                val startWait = System.currentTimeMillis()
                while (!tcpClient.isConnected() && (System.currentTimeMillis() - startWait) < NetworkConfig.TIMEOUT_MS) {
                    delay(50)
                }
                if (!tcpClient.isConnected()) {
                    return@withContext Result.failure(java.io.IOException("Không thể kết nối đến máy chủ (${NetworkConfig.serverHost}:${NetworkConfig.serverPort}). Vui lòng thử lại."))
                }

                val responseDeferred = async {
                    _registerResponses.first { resp ->
                        resp.username == null || resp.username.equals(username, ignoreCase = true) || !resp.success
                    }
                }

                val payload = RegisterRequestPayload(
                    username = username,
                    password = password
                )
                println("[TcpPvPRepo] Sending synchronous REGISTER for username=$username")
                tcpClient.send("REGISTER", payload)

                val resp: RegisterResponsePayload? = withTimeoutOrNull(timeoutMs) {
                    responseDeferred.await()
                }

                if (resp == null) {
                    responseDeferred.cancel()
                    Result.failure(java.io.IOException("Hết thời gian chờ phản hồi từ máy chủ."))
                } else if (resp.success) {
                    Result.success(resp)
                } else {
                    Result.failure(IllegalArgumentException(resp.error ?: "Đăng ký thất bại."))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    fun login(username: String, password: String = "") {
        lastPassword = password
        // Store username so we can filter self before LOGIN_RESPONSE arrives
        val prevUser = currentUsername
        currentUsername = username
        if (prevUser == null || !prevUser.equals(username, ignoreCase = true)) {
            currentUserId = null
        }
        // Do NOT pre-set currentUserId from local Room ID — it's a different ID from the server UUID.
        // currentUserId will be set correctly from LOGIN_RESPONSE.
        ensureConnected()
        val payload = LoginRequestPayload(
            username = username,
            password = password
        )
        println("[TcpPvPRepo] Sending LOGIN for username=$username")
        tcpClient.send("LOGIN", payload)
    }

    fun fetchHistory() {
        ensureConnected()
        if (currentUserId != null) {
            println("[TcpPvPRepo] Sending HISTORY_REQUEST for $currentUsername ($currentUserId)")
            tcpClient.send("HISTORY_REQUEST", "{}")
        } else {
            println("[TcpPvPRepo] fetchHistory called while unauthenticated, skipping until login")
        }
    }

    fun fetchLeaderboard() {
        ensureConnected()
        tcpClient.send("LEADERBOARD_REQUEST", "{}")
    }

    fun fetchAllPlayers() {
        ensureConnected()
        tcpClient.send("ALL_PLAYERS_REQUEST", "{}")
    }

    fun sendPveMatchResult(
        result: String,
        guesses: Int = 0,
        timeSeconds: Double = 0.0,
        opponentUsername: String = "Wordle Bot",
        matchId: String = java.util.UUID.randomUUID().toString()
    ) {
        if (tcpClient.isConnected() && currentUserId != null) {
            val payload = PveMatchResultPayload(
                result = result,
                guesses = guesses,
                timeSeconds = timeSeconds,
                opponentUsername = opponentUsername,
                matchId = matchId
            )
            println("[TcpPvPRepo] Sending PVE_MATCH_RESULT: result=$result, guesses=$guesses, time=$timeSeconds, matchId=$matchId")
            tcpClient.send("PVE_MATCH_RESULT", payload)
        }
    }

    fun isConnected(): Boolean {
        return tcpClient.isConnected()
    }

    fun syncPendingPveMatches() {
        val uid = currentUserId ?: return
        if (!tcpClient.isConnected()) return
        scope.launch {
            try {
                val db = com.example.wordlebattle.data.local.AppDatabase.getInstanceOrNull() ?: return@launch
                val pending = db.gameRecordDao().getPendingPveRecordsForPlayer(uid)
                for (rec in pending) {
                    val matchKey = if (rec.id.length >= 36 && rec.id[8] == '-' && rec.id[13] == '-' && rec.id[18] == '-' && rec.id[23] == '-') {
                        rec.id.substring(0, 36)
                    } else {
                        rec.id
                    }
                    sendPveMatchResult(
                        result = rec.result,
                        guesses = rec.myGuesses,
                        timeSeconds = rec.myTime,
                        opponentUsername = rec.opponentUsername ?: "Wordle Bot",
                        matchId = matchKey
                    )
                    db.gameRecordDao().markRecordSynced(rec.id, "$matchKey%")
                }
            } catch (e: Exception) {
                println("[TcpPvPRepo] Error syncing pending PvE matches: ${e.message}")
            }
        }
    }


    override fun getOnlinePlayers(): Flow<List<OnlinePlayer>> {
        ensureConnected()
        return _onlinePlayers
    }

    override suspend fun sendInvite(targetId: String): Result<Unit> {
        ensureConnected()
        val payload = SendInvitePayload(targetId = targetId)
        tcpClient.send("SEND_INVITE", payload)
        return Result.success(Unit)
    }

    override suspend fun cancelInvite(targetId: String) {
        ensureConnected()
        val payload = CancelInvitePayload(targetId = targetId)
        tcpClient.send("CANCEL_INVITE", payload)
    }

    @Volatile
    private var lastReportedStatus: String = "idle"

    fun setPlayerStatus(status: String) {
        lastReportedStatus = status
        ensureConnected()
        if (tcpClient.isConnected() && currentUserId != null) {
            println("[TcpPvPRepo] setPlayerStatus sending: status=$status for uid=$currentUserId")
            val payload = SetPlayerStatusPayload(status)
            tcpClient.send("SET_PLAYER_STATUS", payload)
        } else {
            println("[TcpPvPRepo] setPlayerStatus queued/pending: connected=${tcpClient.isConnected()}, uid=$currentUserId, status=$status")
        }
    }

    override suspend fun acceptInvite(fromId: String): Result<Unit> {
        ensureConnected()
        val payload = RespondInvitePayload(fromId = fromId, accept = true)
        tcpClient.send("RESPOND_INVITE", payload)
        return Result.success(Unit)
    }

    override suspend fun rejectInvite(fromId: String) {
        ensureConnected()
        val payload = RespondInvitePayload(fromId = fromId, accept = false)
        tcpClient.send("RESPOND_INVITE", payload)
    }

    fun sendRematch(matchId: String) {
        ensureConnected()
        val payload = RematchRequestPayload(matchId = matchId)
        tcpClient.send("REMATCH_REQUEST", payload)
    }

    fun respondRematch(matchId: String, accept: Boolean) {
        ensureConnected()
        val payload = RematchResponsePayload(matchId = matchId, accept = accept)
        tcpClient.send("REMATCH_RESPONSE", payload)
    }

    fun cancelRematch(matchId: String) {
        ensureConnected()
        val payload = CancelRematchPayload(matchId = matchId)
        tcpClient.send("CANCEL_REMATCH", payload)
    }
}
