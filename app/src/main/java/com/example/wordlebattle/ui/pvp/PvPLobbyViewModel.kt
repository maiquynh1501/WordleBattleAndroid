package com.example.wordlebattle.ui.pvp

import com.example.wordlebattle.data.controller.ClientController
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.wordlebattle.shared.model.MatchRecord
import com.example.wordlebattle.shared.model.OnlinePlayer
import com.example.wordlebattle.shared.model.Player
import com.example.wordlebattle.data.network.ConnectionStatus
import com.example.wordlebattle.shared.protocol.GameStartPayload
import com.example.wordlebattle.shared.protocol.InviteResultPayload
import com.example.wordlebattle.shared.protocol.ReceiveInvitePayload
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LobbyStatus {
    IDLE,
    WAITING,
    BUSY
}

class PvPLobbyViewModel(application: Application) : AndroidViewModel(application) {
    val controller = ClientController.getInstance(application)

    val playerState: StateFlow<Player?> = controller.currentPlayer

    val onlinePlayers: StateFlow<List<OnlinePlayer>> = controller.onlinePlayers

    private val _lobbyStatus = MutableStateFlow(LobbyStatus.IDLE)
    val lobbyStatus: StateFlow<LobbyStatus> = _lobbyStatus

    private val _waitingTarget = MutableStateFlow<OnlinePlayer?>(null)
    val waitingTarget: StateFlow<OnlinePlayer?> = _waitingTarget

    // PvP games of the player, newest first, as stored on the server
    val pvpHistory: StateFlow<List<MatchRecord>> = controller.serverHistory
        .map { records -> records.filter { it.mode == "pvp" } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val connectionStatus: StateFlow<ConnectionStatus> = controller.connectionStatus
    val incomingInvite: SharedFlow<ReceiveInvitePayload> = controller.incomingInvite
    val inviteResult: SharedFlow<InviteResultPayload> = controller.inviteResult
    val gameStart: SharedFlow<GameStartPayload> = controller.gameStart

    companion object {
        /** Reason code why an invite to [target] must not be sent, or null if it may be sent. */
        fun inviteBlockReason(target: OnlinePlayer?): String? = when (target?.status) {
            "busy" -> "target_busy"
            "offline" -> "target_offline"
            else -> null
        }
    }

    init {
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
        controller.getSessionPlayer()?.let { controller.connectSession(it) }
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
