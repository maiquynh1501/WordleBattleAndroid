package com.example.wordlebattle.ui.pvp

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.wordlebattle.data.model.BotPlayer
import com.example.wordlebattle.data.model.Player
import com.example.wordlebattle.data.repository.AuthRepository
import com.example.wordlebattle.data.repository.LocalPvPRepositoryImpl
import com.example.wordlebattle.data.repository.PvPRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

enum class LobbyStatus {
    IDLE,
    WAITING,
    BUSY
}

class PvPLobbyViewModel(application: Application) : AndroidViewModel(application) {
    private val authRepository = AuthRepository(application)
    val pvpRepository: PvPRepository = LocalPvPRepositoryImpl()

    private val _playerState = MutableStateFlow<Player?>(null)
    val playerState: StateFlow<Player?> = _playerState

    private val _onlinePlayers = MutableStateFlow<List<BotPlayer>>(emptyList())
    val onlinePlayers: StateFlow<List<BotPlayer>> = _onlinePlayers

    private val _lobbyStatus = MutableStateFlow(LobbyStatus.IDLE)
    val lobbyStatus: StateFlow<LobbyStatus> = _lobbyStatus

    fun loadData() {
        viewModelScope.launch {
            _playerState.value = authRepository.getSessionPlayer()
            pvpRepository.getOnlinePlayers().collect { list ->
                _onlinePlayers.value = list
            }
        }
    }

    fun logout() {
        authRepository.logout()
    }
}
