package com.example.buscapelea.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.buscapelea.api.ApiClient
import com.example.buscapelea.api.bearerToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class StatsUiState(
    val trainerCount: Int = 0,
    val tournamentCount: Int = 0,
    val totalVictories: Int = 0,
    val mostActivePlayer: String = "",
    val isLoading: Boolean = false,
    val error: String? = null
)

class StatsViewModel(app: Application) : AndroidViewModel(app) {

    private val api = ApiClient.getService(app)

    private val _uiState = MutableStateFlow(StatsUiState(isLoading = true))
    val uiState: StateFlow<StatsUiState> = _uiState.asStateFlow()

    fun loadStats() {
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            try {
                val bearer = getApplication<Application>().bearerToken()

                // Total de jugadores registrados (global, no depende del torneo)
                val playersResp  = api.getAllPlayers(bearer)
                val totalPlayers = if (playersResp.isSuccessful) playersResp.body()?.size ?: 0 else 0

                // Torneo activo
                val tResp      = api.getActiveTournament(bearer)
                val tournament = if (tResp.isSuccessful) tResp.body() else null

                // Historial de torneos finalizados
                val historyResp      = api.getAdminTournamentHistory()
                val history          = if (historyResp.isSuccessful) historyResp.body() ?: emptyList() else emptyList()
                val totalTournaments = history.size + if (tournament != null) 1 else 0

                // Standings del torneo activo (para victorias y jugador más activo)
                val standings = if (tournament != null) {
                    api.getStandings(bearer, tournament.id).body() ?: emptyList()
                } else emptyList()

                _uiState.value = StatsUiState(
                    trainerCount     = totalPlayers,
                    tournamentCount  = totalTournaments,
                    totalVictories   = standings.sumOf { it.victorias },
                    mostActivePlayer = standings.maxByOrNull { it.victorias }
                        ?.let { "${it.player.nombre} (${it.victorias} victorias)" }
                        ?: if (tournament == null) "Sin torneo activo" else "Sin datos",
                    isLoading        = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun clearError() { _uiState.value = _uiState.value.copy(error = null) }
}
