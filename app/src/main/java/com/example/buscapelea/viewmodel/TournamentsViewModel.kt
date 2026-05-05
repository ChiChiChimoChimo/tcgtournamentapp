package com.example.buscapelea.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.buscapelea.api.ApiClient
import com.example.buscapelea.api.bearerToken
import com.example.buscapelea.api.models.TournamentResponse
import com.example.buscapelea.api.models.TournamentRequest
import com.example.buscapelea.repository.TournamentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class TournamentsUiState(
    val tournament: TournamentResponse? = null,
    val history: List<TournamentResponse> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val message: String? = null
)

class TournamentsViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = TournamentRepository(ApiClient.getService(app)) { app.bearerToken() }

    private val _uiState = MutableStateFlow(TournamentsUiState(isLoading = true))
    val uiState: StateFlow<TournamentsUiState> = _uiState.asStateFlow()

    fun loadTournament() {
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            try {
                val activeResp  = repo.getActive()
                val historyResp = repo.getHistory()

                if (!activeResp.isSuccessful && activeResp.code() in listOf(401, 403)) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error     = "Sesión expirada — vuelve a iniciar sesión como admin"
                    )
                    return@launch
                }
                if (!historyResp.isSuccessful && historyResp.code() in listOf(401, 403)) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error     = "Error al cargar historial (${historyResp.code()})"
                    )
                    return@launch
                }

                _uiState.value = _uiState.value.copy(
                    tournament = if (activeResp.isSuccessful) activeResp.body() else null,
                    history    = if (historyResp.isSuccessful) historyResp.body() ?: emptyList() else emptyList(),
                    isLoading  = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun createTournament(name: String, rounds: Int, format: String) {
        viewModelScope.launch {
            try {
                val resp = repo.create(TournamentRequest(nombre = name, rondasTotales = rounds, formato = format))
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(message = "Torneo \"$name\" creado")
                    loadTournament()
                } else {
                    val msg = when (resp.code()) {
                        400  -> "Ya existe un torneo activo"
                        401, 403 -> "Sesión expirada — vuelve a iniciar sesión como admin"
                        else -> "Error: ${resp.code()}"
                    }
                    _uiState.value = _uiState.value.copy(error = msg)
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun clearMessage() { _uiState.value = _uiState.value.copy(message = null) }
    fun clearError()   { _uiState.value = _uiState.value.copy(error   = null) }
}
