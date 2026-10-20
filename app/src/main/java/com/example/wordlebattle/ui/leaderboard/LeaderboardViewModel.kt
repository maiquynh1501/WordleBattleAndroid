package com.example.wordlebattle.ui.leaderboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.wordlebattle.data.repository.AuthRepository
import com.example.wordlebattle.data.repository.LeaderboardEntry
import com.example.wordlebattle.data.repository.LeaderboardRepository
import com.example.wordlebattle.data.repository.TcpPvPRepositoryImpl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LeaderboardViewModel(application: Application) : AndroidViewModel(application) {
    private val authRepository = AuthRepository(application)
    private val leaderboardRepository = LeaderboardRepository(application)
    private val tcpRepo = TcpPvPRepositoryImpl.getInstance()

    private val _entries = MutableStateFlow<List<LeaderboardEntry>>(emptyList())
    val entries: StateFlow<List<LeaderboardEntry>> = _entries.asStateFlow()

    init {
        viewModelScope.launch {
            tcpRepo.serverLeaderboard.collect { serverEntries ->
                if (serverEntries.isNotEmpty()) {
                    val sessionPlayer = authRepository.getSessionPlayer()
                    val currentUserId = sessionPlayer?.id ?: ""
                    _entries.value = serverEntries.map { entry ->
                        entry.copy(
                            isMe = (entry.id == currentUserId || (sessionPlayer != null && entry.username.equals(sessionPlayer.username, ignoreCase = true)))
                        )
                    }
                }
            }
        }
    }

    fun loadLeaderboard() {
        viewModelScope.launch {
            val sessionPlayer = authRepository.getSessionPlayer()
            val currentUserId = sessionPlayer?.id ?: ""

            // Request authoritative server-side leaderboard
            tcpRepo.fetchLeaderboard()

            // If server entries haven't arrived yet, show local Room DB entries as fallback
            if (_entries.value.isEmpty()) {
                _entries.value = leaderboardRepository.getLeaderboard(currentUserId)
            }
        }
    }
}
