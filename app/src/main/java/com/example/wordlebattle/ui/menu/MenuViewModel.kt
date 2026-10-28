package com.example.wordlebattle.ui.menu

import com.example.wordlebattle.data.controller.ClientController
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.wordlebattle.shared.model.MatchRecord
import com.example.wordlebattle.shared.model.Player
import kotlinx.coroutines.flow.StateFlow

class MenuViewModel(application: Application) : AndroidViewModel(application) {
    private val controller = ClientController.getInstance(application)

    // Both come from the server through ClientController; nothing is stored on the device
    val playerState: StateFlow<Player?> = controller.currentPlayer
    val history: StateFlow<List<MatchRecord>> = controller.serverHistory

    fun loadPlayer() {
        controller.getSessionPlayer()?.let { controller.connectSession(it) }
    }

    fun logout() {
        controller.logout()
    }
}
