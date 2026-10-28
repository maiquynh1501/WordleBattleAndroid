package com.example.wordlebattle.ui.pvp

import com.example.wordlebattle.data.controller.ClientController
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
    val controller = ClientController.getInstance(application)

    private val _playerState = MutableStateFlow<Player?>(null)
    val playerState: StateFlow<Player?> = _playerState

    val onlinePlayers: StateFlow<List<OnlinePlayer>> = controller.onlinePlayers

    private val _lobbyStatus = MutableStateFlow(LobbyStatus.IDLE)
    val lobbyStatus: StateFlow<LobbyStatus> = _lobbyStatus

    private val _waitingTarget = MutableStateFlow<OnlinePlayer?>(null)
    val waitingTarget: StateFlow<OnlinePlayer?> = _waitingTarget

    private val _pvpHistory = MutableStateFlow<List<GameRecord>>(emptyList())
    val pvpHistory: StateFlow<List<GameRecord>> = _pvpHistory

    val connectionStatus: StateFlow<ConnectionStatus> = controller.connectionStatus
    val incomingInvite: SharedFlow<ReceiveInvitePayload> = controller.incomingInvite
    val inviteResult: SharedFlow<InviteResultPayload> = controller.inviteResult
    val gameStart: SharedFlow<GameStartPayload> = controller.gameStart

    companion object {
        fun extractMatchKey(id: String): String {
            if (ClientController.isUuidPrefixed(id)) {
                return ClientController.matchKeyOf(id)
            }
            val lastDash = id.lastIndexOf('-')
            if (lastDash > 0) {
                return id.substring(0, lastDash)
            }
            return id
        }

        /** Reason code why an invite to [target] must not be sent, or null if it may be sent. */
        fun inviteBlockReason(target: OnlinePlayer?): String? = when (target?.status) {
            "busy" -> "target_busy"
            "offline" -> "target_offline"
            else -> null
        }
    }

    init {
        viewModelScope.launch {
            combine(_playerState, controller.serverHistory) { player, serverRecs ->
                val serverPvp = serverRecs.filter { it.mode == "pvp" || it.mode == "multiplayer" }
                val localPvp = player?.gameHistory?.filter { it.mode == "pvp" || it.mode == "multiplayer" } ?: emptyList()
                val serverMatchKeys = serverPvp.map { extractMatchKey(it.id) }.toSet()
                val unsyncedLocal = localPvp.filter { extractMatchKey(it.id) !in serverMatchKeys }
                val combined = (serverPvp + unsyncedLocal)
                    .distinctBy { extractMatchKey(it.id) }
                    .sortedByDescending { it.date }
                combined
            }.collect { list ->
                _pvpHistory.value = list
            }
        }
        viewModelScope.launch {
            controller.serverHistory.collect {
                val refreshed = controller.getSessionPlayer()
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
            controller.incomingInviteCancelled.collect {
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
            val player = controller.getSessionPlayer()
            _playerState.value = player
            if (player != null) {
                controller.connectSession(player)
            }
        }
    }

    /**
     * Sends the invite unless the latest online list already shows the target as unavailable
     * (it may have changed while the confirm dialog was open).
     * Returns null when the invite was sent, otherwise the same reason code the server uses in INVITE_RESULT.
     */
    fun sendInvite(targetId: String): String? {
        val target = onlinePlayers.value.find { it.id == targetId }
        inviteBlockReason(target)?.let { return it }
        _waitingTarget.value = target
        _lobbyStatus.value = LobbyStatus.WAITING
        controller.sendInvite(targetId)
        return null
    }

    fun cancelInvite() {
        val target = _waitingTarget.value
        viewModelScope.launch {
            _waitingTarget.value = null
            _lobbyStatus.value = LobbyStatus.IDLE
            if (target != null) {
                controller.cancelInvite(target.id)
            }
        }
    }

    fun acceptInvite(fromId: String) {
        viewModelScope.launch {
            _lobbyStatus.value = LobbyStatus.BUSY
            controller.acceptInvite(fromId)
        }
    }

    fun rejectInvite(fromId: String) {
        viewModelScope.launch {
            controller.rejectInvite(fromId)
        }
    }

    fun logout() {
        controller.logout()
    }
}
