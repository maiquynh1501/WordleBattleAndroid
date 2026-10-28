package com.example.wordlebattle.ui.pve

import com.example.wordlebattle.data.controller.ClientController
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.wordlebattle.shared.model.MatchRecord
import com.example.wordlebattle.shared.model.SkillLevel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class PvELobbyViewModel(application: Application) : AndroidViewModel(application) {
    private val controller = ClientController.getInstance(application)

    private val _difficulty = MutableStateFlow(SkillLevel.MEDIUM)
    val difficulty: StateFlow<SkillLevel> = _difficulty

    // PvE games of the player, newest first, as stored on the server
    val pveHistory: StateFlow<List<MatchRecord>> = controller.serverHistory
        .map { records -> records.filter { it.mode == "pve" } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun setDifficulty(level: SkillLevel) {
        _difficulty.value = level
    }

    fun loadPlayer() {
        controller.getSessionPlayer()?.let { controller.connectSession(it) }
    }
}
