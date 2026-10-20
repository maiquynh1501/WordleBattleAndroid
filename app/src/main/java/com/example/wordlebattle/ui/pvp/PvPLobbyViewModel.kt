package com.example.wordlebattle.ui.pvp

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.wordlebattle.data.model.GameRecord
import com.example.wordlebattle.data.model.OnlinePlayer
import com.example.wordlebattle.data.model.Player
import com.example.wordlebattle.data.network.ConnectionStatus
import com.example.wordlebattle.data.network.GameStartPayload
import com.example.wordlebattle.data.network.InviteResultPayload
import com.example.wordlebattle.data.network.ReceiveInvitePayload
import com.example.wordlebattle.data.network.TcpSocketClient
import com.example.wordlebattle.data.repository.AuthRepository
import com.example.wordlebattle.data.repository.TcpPvPRepositoryImpl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

enum class LobbyStatus {
    IDLE,
    WAITING,
    BUSY
}

class PvPLobbyViewModel(application: Application) : AndroidViewModel(application) {
    private val authRepository = AuthRepository(application)
    val pvpRepository = TcpPvPRepositoryImpl.getInstance()

    private val _playerState = MutableStateFlow<Player?>(null)
    val playerState: StateFlow<Player?> = _playerState

    val onlinePlayers: StateFlow<List<OnlinePlayer>> = pvpRepository.onlinePlayers

    private val _lobbyStatus = MutableStateFlow(LobbyStatus.IDLE)
    val lobbyStatus: StateFlow<LobbyStatus> = _lobbyStatus

    private val _waitingTarget = MutableStateFlow<OnlinePlayer?>(null)
    val waitingTarget: StateFlow<OnlinePlayer?> = _waitingTarget

    private val _pvpHistory = MutableStateFlow<List<GameRecord>>(emptyList())
    val pvpHistory: StateFlow<List<GameRecord>> = _pvpHistory

    val connectionStatus: StateFlow<ConnectionStatus> = TcpSocketClient.getInstance().connectionStatus
    val incomingInvite: SharedFlow<ReceiveInvitePayload> = pvpRepository.incomingInvite
    val inviteResult: SharedFlow<InviteResultPayload> = pvpRepository.inviteResult
    val gameStart: SharedFlow<GameStartPayload> = pvpRepository.gameStart

    companion object {
        fun extractMatchKey(id: String): String {
            if (id.length >= 36 && id[8] == '-' && id[13] == '-' && id[18] == '-' && id[23] == '-') {
                return id.substring(0, 36)
            }
            val lastDash = id.lastIndexOf('-')
            if (lastDash > 0) {
                return id.substring(0, lastDash)
            }
            return id
        }
    }

    init {
        viewModelScope.launch {
            combine(_playerState, pvpRepository.serverHistory) { player, serverRecs ->
                val serverPvp = serverRecs.filter { it.mode == "pvp" || it.mode == "multiplayer" }
                val localPvp = player?.gameHistory?.filter { it.mode == "pvp" || it.mode == "multiplayer" } ?: emptyList()
                val serverMatchKeys = serverPvp.map { extractMatchKey(it.id) }.toSet()
                val unsyncedLocal = localPvp.filter { extractMatchKey(it.id) !in serverMatchKeys }
                val combined = (serverPvp + unsyncedLocal)
                    .distinctBy { extractMatchKey(it.id) }
                    .sortedByDescending { it.date }
                println("[PvPLobbyVM] History combined for ${player?.username ?: "unknown"}: serverPvp=${serverPvp.size}, localPvp=${localPvp.size}, unsyncedLocal=${unsyncedLocal.size}, total=${combined.size}")
                combined.forEachIndexed { i, rec ->
                    println("[PvPLobbyVM]   PvP[$i] id=${rec.id}, matchKey=${extractMatchKey(rec.id)}, opp=${rec.opponentUsername}, res=${rec.result}, score=${rec.score}, date=${rec.date}")
                }
                combined
            }.collect { list ->
                _pvpHistory.value = list
            }
        }
        viewModelScope.launch {
            pvpRepository.serverHistory.collect {
                val refreshed = authRepository.getSessionPlayer()
                if (refreshed != null) {
                    _playerState.value = refreshed
                }
            }
        }
        viewModelScope.launch {
            inviteResult.collect {
                _waitingTarget.value = null
                _lobbyStatus.value = LobbyStatus.IDLE
            }
        }
        viewModelScope.launch {
            pvpRepository.incomingInviteCancelled.collect {
                // If the invite we were waiting on or receiving was cancelled/expired
                if (_lobbyStatus.value == LobbyStatus.WAITING) {
                    _waitingTarget.value = null
                    _lobbyStatus.value = LobbyStatus.IDLE
                }
            }
        }
        viewModelScope.launch {
            gameStart.collect {
                _waitingTarget.value = null
                _lobbyStatus.value = LobbyStatus.BUSY
            }
        }
    }

    fun resetStatus() {
        _waitingTarget.value = null
        _lobbyStatus.value = LobbyStatus.IDLE
    }

    fun loadData() {
        viewModelScope.launch {
            val player = authRepository.getSessionPlayer()
            _playerState.value = player
            if (player != null) {
                // Login if not authenticated or if disconnected from server
                val repo = pvpRepository
                if (repo.currentUserId == null || connectionStatus.value != ConnectionStatus.CONNECTED) {
                    println("[PvPLobbyVM] Authenticating with server: username=${player.username}")
                    repo.login(
                        username = player.username,
                        password = player.passwordHash
                    )
                } else {
                    println("[PvPLobbyVM] Already authenticated as ${repo.currentUserId}, refreshing players & history")
                    repo.ensureConnected()
                    repo.fetchAllPlayers()
                    repo.fetchHistory()
                }
            }
        }
    }

    fun sendInvite(targetId: String) {
        val target = onlinePlayers.value.find { it.id == targetId }
        if (target != null && target.status != "idle") {
            println("[PvPLobbyVM] Cannot invite target $targetId with status ${target.status}")
            return
        }
        viewModelScope.launch {
            _waitingTarget.value = target
            _lobbyStatus.value = LobbyStatus.WAITING
            pvpRepository.sendInvite(targetId)
        }
    }

    fun cancelInvite() {
        val target = _waitingTarget.value
        viewModelScope.launch {
            _waitingTarget.value = null
            _lobbyStatus.value = LobbyStatus.IDLE
            if (target != null) {
                pvpRepository.cancelInvite(target.id)
            }
        }
    }

    fun acceptInvite(fromId: String) {
        viewModelScope.launch {
            _lobbyStatus.value = LobbyStatus.BUSY
            pvpRepository.acceptInvite(fromId)
        }
    }

    fun rejectInvite(fromId: String) {
        viewModelScope.launch {
            pvpRepository.rejectInvite(fromId)
        }
    }

    fun logout() {
        pvpRepository.currentUserId = null
        pvpRepository.currentUsername = null
        TcpSocketClient.getInstance().disconnect()
        authRepository.logout()
    }
}
