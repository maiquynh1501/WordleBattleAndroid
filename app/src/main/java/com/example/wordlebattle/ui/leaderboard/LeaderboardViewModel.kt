package com.example.wordlebattle.ui.leaderboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.wordlebattle.data.repository.AuthRepository
import com.example.wordlebattle.data.repository.LeaderboardEntry
import com.example.wordlebattle.data.repository.LeaderboardRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class LeaderboardViewModel(application: Application) : AndroidViewModel(application) {
    private val authRepository = AuthRepository(application)
    private val leaderboardRepository = LeaderboardRepository(application)

    private val _entries = MutableStateFlow<List<LeaderboardEntry>>(emptyList())
    val entries: StateFlow<List<LeaderboardEntry>> = _entries

    fun loadLeaderboard() {
        viewModelScope.launch {
            val sessionPlayer = authRepository.getSessionPlayer()
            val currentUserId = sessionPlayer?.id ?: ""
            _entries.value = leaderboardRepository.getLeaderboard(currentUserId)
        }
    }
}
