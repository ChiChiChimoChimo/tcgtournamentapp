package com.example.buscapelea.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.buscapelea.api.models.SetupRequest
import com.example.buscapelea.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SetupUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val success: Triple<String, Long, String>? = null  // token, playerId, nombre
)

class SetupViewModel(app: Application) : AndroidViewModel(app) {

    private val authRepo = AuthRepository(app)

    private val _uiState = MutableStateFlow(SetupUiState())
    val uiState: StateFlow<SetupUiState> = _uiState.asStateFlow()

    fun setup(playerId: Long, nombre: String, email: String, password: String) {
        _uiState.value = SetupUiState(isLoading = true)
        viewModelScope.launch {
            try {
                val resp = authRepo.setupAccount(playerId, SetupRequest(nombre, email, password))
                if (resp.isSuccessful) {
                    val body = resp.body()!!
                    _uiState.value = SetupUiState(success = Triple(body.token, body.playerId, body.nombre))
                } else {
                    _uiState.value = SetupUiState(error = resp.errorBody()?.string() ?: "Error ${resp.code()}")
                }
            } catch (e: Exception) {
                _uiState.value = SetupUiState(error = "Error de conexión: ${e.message}")
            }
        }
    }
}
