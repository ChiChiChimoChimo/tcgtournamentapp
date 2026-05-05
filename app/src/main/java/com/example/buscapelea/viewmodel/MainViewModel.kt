package com.example.buscapelea.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.buscapelea.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class LoginUiState {
    object Idle    : LoginUiState()
    object Loading : LoginUiState()
    data class NavigateToHome(val token: String, val playerId: Long, val nombre: String) : LoginUiState()
    data class NavigateToSetup(val token: String, val playerId: Long) : LoginUiState()
    data class Error(val message: String) : LoginUiState()
}

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val authRepo = AuthRepository(app)

    private val _uiState = MutableStateFlow<LoginUiState>(LoginUiState.Idle)
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun loginWithNfc(nfcUid: String) {
        _uiState.value = LoginUiState.Loading
        viewModelScope.launch {
            try {
                val resp = authRepo.loginWithNfc(nfcUid)
                if (resp.isSuccessful) {
                    val body = resp.body()!!
                    _uiState.value = if (body.setupRequired)
                        LoginUiState.NavigateToSetup(body.token, body.playerId)
                    else
                        LoginUiState.NavigateToHome(body.token, body.playerId, body.nombre)
                } else {
                    _uiState.value = LoginUiState.Error("NFC no reconocido (${resp.code()})")
                }
            } catch (e: Exception) {
                _uiState.value = LoginUiState.Error("Error de conexión: ${e.message}")
            }
        }
    }

    fun resetState() {
        _uiState.value = LoginUiState.Idle
    }
}
