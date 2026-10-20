package com.example.wordlebattle.ui.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.wordlebattle.data.model.Player
import com.example.wordlebattle.data.repository.AuthRepository
import com.example.wordlebattle.data.repository.TcpPvPRepositoryImpl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed class AuthUiState {
    object Idle : AuthUiState()
    object Loading : AuthUiState()
    data class Success(val player: Player) : AuthUiState()
    data class Error(val message: String) : AuthUiState()
}

class LoginViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AuthRepository(application)

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState

    fun checkSession() {
        viewModelScope.launch {
            val sessionPlayer = repository.getSessionPlayer()
            if (sessionPlayer != null) {
                TcpPvPRepositoryImpl.getInstance().login(
                    username = sessionPlayer.username,
                    password = sessionPlayer.passwordHash
                )
                _uiState.value = AuthUiState.Success(sessionPlayer)
            }
        }
    }

    fun submit(isLogin: Boolean, username: String, password: String) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            val result = if (isLogin) {
                repository.login(username, password)
            } else {
                repository.register(username, password)
            }

            result.fold(
                onSuccess = { player ->
                    if (TcpPvPRepositoryImpl.getInstance().currentUserId == null) {
                        TcpPvPRepositoryImpl.getInstance().login(
                            username = player.username,
                            password = player.passwordHash
                        )
                    }
                    _uiState.value = AuthUiState.Success(player)
                },
                onFailure = { error ->
                    _uiState.value = AuthUiState.Error(error.message ?: "Có lỗi xảy ra")
                }
            )
        }
    }
}
