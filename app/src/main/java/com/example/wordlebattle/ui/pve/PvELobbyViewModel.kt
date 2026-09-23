package com.example.wordlebattle.ui.pve

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.wordlebattle.data.model.BotPlayer
import com.example.wordlebattle.data.model.Player
import com.example.wordlebattle.data.model.SkillLevel
import com.example.wordlebattle.data.repository.AuthRepository
import com.example.wordlebattle.data.repository.BotRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class PvELobbyViewModel(application: Application) : AndroidViewModel(application) {
    private val authRepository = AuthRepository(application)

    private val _playerState = MutableStateFlow<Player?>(null)
    val playerState: StateFlow<Player?> = _playerState

    private val _difficulty = MutableStateFlow(SkillLevel.MEDIUM)
    val difficulty: StateFlow<SkillLevel> = _difficulty

    fun setDifficulty(level: SkillLevel) {
        _difficulty.value = level
    }

    fun loadPlayer() {
        viewModelScope.launch {
            _playerState.value = authRepository.getSessionPlayer()
        }
    }

    fun getRandomBotForSelectedDifficulty(): BotPlayer? {
        val botsAtDiff = BotRepository.BOTS.filter { it.skillLevel == _difficulty.value }
        return if (botsAtDiff.isNotEmpty()) {
            botsAtDiff.random()
        } else {
            null
        }
    }
}
