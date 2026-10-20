package com.example.wordlebattle.ui.menu

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.wordlebattle.data.model.Player
import com.example.wordlebattle.data.repository.AuthRepository
import com.example.wordlebattle.data.network.TcpSocketClient
import com.example.wordlebattle.data.repository.TcpPvPRepositoryImpl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MenuViewModel(application: Application) : AndroidViewModel(application) {
    private val authRepository = AuthRepository(application)
    private val pvpRepository = TcpPvPRepositoryImpl.getInstance()

    private val _playerState = MutableStateFlow<Player?>(null)
    val playerState: StateFlow<Player?> = _playerState

    init {
        viewModelScope.launch {
            pvpRepository.selfScore.collect { serverScore ->
                if (serverScore != null) {
                    val current = authRepository.getSessionPlayer()
                    if (current != null) {
                        val serverPvp = pvpRepository.selfPvpScore.value ?: current.pvpScore
                        val serverPve = serverScore - serverPvp
                        if (current.totalScore != serverScore || current.pvpScore != serverPvp || !current.isScoreSynced) {
                            authRepository.syncServerScores(current.username, serverPvp, serverPve, serverScore)
                            _playerState.value = current.copy(
                                totalScore = serverScore,
                                cachedPvpScore = serverPvp,
                                cachedPveScore = serverPve,
                                isScoreSynced = true
                            )
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            pvpRepository.serverHistory.collect { history ->
                if (history.isNotEmpty()) {
                    val current = authRepository.getSessionPlayer()
                    if (current != null) {
                        _playerState.value = current
                    }
                }
            }
        }
    }

    fun loadPlayer() {
        viewModelScope.launch {
            val player = authRepository.getSessionPlayer()
            if (player != null) {
                val serverScore = pvpRepository.selfScore.value
                val serverPvp = pvpRepository.selfPvpScore.value
                val finalTotal = serverScore ?: player.totalScore
                val finalPvp = serverPvp ?: player.pvpScore
                val finalPve = if (serverScore != null && serverPvp != null) serverScore - serverPvp else player.pveScore
                val isSynced = player.isScoreSynced || serverScore != null

                if (player.totalScore != finalTotal || player.pvpScore != finalPvp || player.isScoreSynced != isSynced) {
                    authRepository.syncServerScores(player.username, finalPvp, finalPve, finalTotal)
                    _playerState.value = player.copy(
                        totalScore = finalTotal,
                        cachedPvpScore = finalPvp,
                        cachedPveScore = finalPve,
                        isScoreSynced = isSynced
                    )
                } else {
                    _playerState.value = player
                }
                if (pvpRepository.currentUserId == null || !TcpSocketClient.getInstance().isConnected()) {
                    pvpRepository.login(
                        username = player.username,
                        password = player.passwordHash
                    )
                } else {
                    pvpRepository.fetchHistory()
                }
            }
        }
    }

    fun logout() {
        pvpRepository.currentUserId = null
        pvpRepository.currentUsername = null
        TcpSocketClient.getInstance().disconnect()
        authRepository.logout()
    }
}
