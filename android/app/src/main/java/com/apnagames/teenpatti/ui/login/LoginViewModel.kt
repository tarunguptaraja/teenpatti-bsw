package com.apnagames.teenpatti.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apnagames.teenpatti.data.InAppMessageEventTracker
import com.apnagames.teenpatti.data.auth.AuthManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LoginViewModel : ViewModel() {

    sealed class UiState {
        object Idle : UiState()
        object Loading : UiState()
        data class Success(val userId: String) : UiState()
        data class Error(val message: String) : UiState()
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Idle)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    fun startGuestLogin() {
        if (_uiState.value is UiState.Loading) return
        _uiState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val result = AuthManager.ensureGuestLogin()
                InAppMessageEventTracker.onLoginSuccess()
                _uiState.value = UiState.Success(result.userId)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Login failed. Check your connection.")
            }
        }
    }
}
