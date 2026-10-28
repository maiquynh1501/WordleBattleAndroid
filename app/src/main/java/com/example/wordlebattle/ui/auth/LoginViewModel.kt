package com.example.wordlebattle.ui.auth

import com.example.wordlebattle.data.controller.ClientController
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.wordlebattle.shared.model.Player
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
    private val controller = ClientController.getInstance(application)

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState

    /** Skips the login screen only while a player is still logged in during this run of the app. */
    fun checkSession() {
        val sessionPlayer = controller.getSessionPlayer()
        if (sessionPlayer != null) {
            _uiState.value = AuthUiState.Success(sessionPlayer)
        }
    }

    fun submit(isLogin: Boolean, username: String, password: String) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            val result = if (isLogin) {
                controller.signIn(username, password)
            } else {
                controller.signUp(username, password)
            }

            result.fold(
                onSuccess = { player ->
                    if (controller.currentUserId == null) {
                        controller.loginWithHash(
                            username = player.username,
                            passwordHash = player.passwordHash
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
