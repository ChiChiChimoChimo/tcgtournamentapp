package com.example.buscapelea.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.buscapelea.api.ApiClient
import com.example.buscapelea.api.bearerToken
import com.example.buscapelea.api.saveAdminJwt
import com.example.buscapelea.repository.AuthRepository
import com.example.buscapelea.repository.PlayerRepository
import com.example.buscapelea.repository.TournamentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AdminUiState(
    val playerCount: Int = 0,
    val tournamentCount: Int = 0,
    val achievementCount: Int = 0,
    val isLoading: Boolean = false,
    val error: String? = null,
    val loginError: String? = null,
    val welcomeName: String? = null
)

class AdminViewModel(app: Application) : AndroidViewModel(app) {

    private val api            = ApiClient.getService(app)
    private val authRepo       = AuthRepository(app)
    private val playerRepo     = PlayerRepository(api) { app.bearerToken() }
    private val tournamentRepo = TournamentRepository(api) { app.bearerToken() }

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    fun loadCounts() {
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            try {
                val playersResp    = playerRepo.getAll()
                val tournamentResp = tournamentRepo.getActive()

                val players          = if (playersResp.isSuccessful) playersResp.body() ?: emptyList() else emptyList()
                val tournament       = if (tournamentResp.isSuccessful) tournamentResp.body() else null
                val achievementsResp = api.getAdminAchievements(getApplication<Application>().bearerToken())
                val achievementCount = if (achievementsResp.isSuccessful) achievementsResp.body()?.size ?: 0 else 0

                _uiState.value = _uiState.value.copy(
                    playerCount      = players.size,
                    tournamentCount  = if (tournament != null) 1 else 0,
                    achievementCount = achievementCount,
                    isLoading        = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            try {
                val resp = authRepo.login(email, password)
                if (resp.isSuccessful) {
                    val body = resp.body()!!
                    getApplication<Application>().saveAdminJwt(body.token)
                    _uiState.value = _uiState.value.copy(loginError = null, welcomeName = body.nombre)
                    loadCounts()
                } else {
                    _uiState.value = _uiState.value.copy(loginError = "Credenciales incorrectas")
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(loginError = "Error de conexión: ${e.message}")
            }
        }
    }

    fun clearLoginError()  { _uiState.value = _uiState.value.copy(loginError  = null) }
    fun clearWelcomeName() { _uiState.value = _uiState.value.copy(welcomeName = null) }
    fun clearError()       { _uiState.value = _uiState.value.copy(error       = null) }
}
