package com.example.wordlebattle.ui.menu

import com.example.wordlebattle.data.controller.ClientController
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.wordlebattle.data.model.Player
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MenuViewModel(application: Application) : AndroidViewModel(application) {
    private val controller = ClientController.getInstance(application)

    private val _playerState = MutableStateFlow<Player?>(null)
    val playerState: StateFlow<Player?> = _playerState

    init {
        viewModelScope.launch {
            controller.selfScore.collect { serverScore ->
                if (serverScore != null) {
                    val current = controller.getSessionPlayer()
                    if (current != null) {
                        val serverPvp = controller.selfPvpScore.value ?: current.pvpScore
                        val serverPve = serverScore - serverPvp
                        // ClientController already stored these server scores in Room; only the screen is updated here
                        if (current.totalScore != serverScore || current.pvpScore != serverPvp || !current.isScoreSynced) {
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
            controller.serverHistory.collect { history ->
                if (history.isNotEmpty()) {
                    val current = controller.getSessionPlayer()
                    if (current != null) {
                        _playerState.value = current
                    }
                }
            }
        }
    }

    fun loadPlayer() {
        viewModelScope.launch {
            val player = controller.getSessionPlayer()
            if (player != null) {
                val serverScore = controller.selfScore.value
                val serverPvp = controller.selfPvpScore.value
                val finalTotal = serverScore ?: player.totalScore
                val finalPvp = serverPvp ?: player.pvpScore
                val finalPve = if (serverScore != null && serverPvp != null) serverScore - serverPvp else player.pveScore
                val isSynced = player.isScoreSynced || serverScore != null

                if (player.totalScore != finalTotal || player.pvpScore != finalPvp || player.isScoreSynced != isSynced) {
                    _playerState.value = player.copy(
                        totalScore = finalTotal,
                        cachedPvpScore = finalPvp,
                        cachedPveScore = finalPve,
                        isScoreSynced = isSynced
                    )
                } else {
                    _playerState.value = player
                }
                controller.connectSession(player)
            }
        }
    }

    fun logout() {
        controller.logout()
    }
}
