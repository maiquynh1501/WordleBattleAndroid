package com.example.wordlebattle.ui.practice

import com.example.wordlebattle.data.controller.ClientController
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.wordlebattle.shared.model.MatchRecord
import com.example.wordlebattle.shared.model.Player
import kotlinx.coroutines.flow.StateFlow

class SingleLobbyViewModel(application: Application) : AndroidViewModel(application) {
    private val controller = ClientController.getInstance(application)

    val playerState: StateFlow<Player?> = controller.currentPlayer
    val history: StateFlow<List<MatchRecord>> = controller.serverHistory

    fun loadPlayer() {
        controller.getSessionPlayer()?.let { controller.connectSession(it) }
    }
}
