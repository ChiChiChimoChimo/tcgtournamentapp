package com.example.buscapelea.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.buscapelea.api.ApiClient
import com.example.buscapelea.api.bearerToken
import com.example.buscapelea.api.models.InscribirRequest
import com.example.buscapelea.api.models.MatchResponse
import com.example.buscapelea.api.models.PlayerResponse
import com.example.buscapelea.api.models.TournamentPlayerResponse
import com.example.buscapelea.api.models.TournamentResponse
import com.example.buscapelea.repository.PlayerRepository
import com.example.buscapelea.repository.TournamentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class TournamentDetailUiState(
    val tournament: TournamentResponse? = null,
    val standings: List<TournamentPlayerResponse> = emptyList(),
    val allPlayers: List<PlayerResponse> = emptyList(),
    val startPairings: List<MatchResponse>? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val shouldFinish: Boolean = false
)

class TournamentDetailViewModel(app: Application) : AndroidViewModel(app) {

    private val tournamentRepo = TournamentRepository(ApiClient.getService(app)) { app.bearerToken() }
    private val playerRepo     = PlayerRepository(ApiClient.getService(app)) { app.bearerToken() }

    private val _uiState = MutableStateFlow(TournamentDetailUiState(isLoading = true))
    val uiState: StateFlow<TournamentDetailUiState> = _uiState.asStateFlow()

    private var tournamentId: Long = -1L

    fun init(id: Long) {
        tournamentId = id
        loadData()
    }

    fun loadData() {
        viewModelScope.launch {
            try {
                val standingsResp  = tournamentRepo.getStandings(tournamentId)
                val allPlayersResp = playerRepo.getAll()
                val tournamentResp = tournamentRepo.getActive()

                _uiState.value = _uiState.value.copy(
                    tournament  = if (tournamentResp.isSuccessful) tournamentResp.body() else null,
                    standings   = standingsResp.body()  ?: emptyList(),
                    allPlayers  = allPlayersResp.body() ?: emptyList(),
                    isLoading   = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun enrollPlayer(playerId: Long) {
        viewModelScope.launch {
            try {
                val resp = tournamentRepo.enrollPlayer(InscribirRequest(tournamentId, playerId))
                if (resp.isSuccessful) {
                    val nombre = _uiState.value.allPlayers.firstOrNull { it.id == playerId }?.nombre ?: "Jugador"
                    _uiState.value = _uiState.value.copy(message = "$nombre inscrito en el torneo")
                    loadData()
                } else {
                    _uiState.value = _uiState.value.copy(error = "Error al inscribir: ${resp.code()}")
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun startTournament() {
        viewModelScope.launch {
            try {
                val resp = tournamentRepo.start(tournamentId)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(startPairings = resp.body() ?: emptyList())
                    loadData()
                } else {
                    _uiState.value = _uiState.value.copy(error = "Error al iniciar: ${resp.code()}")
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun nextRound() {
        viewModelScope.launch {
            try {
                val resp = tournamentRepo.nextRound(tournamentId)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(message = "Nueva ronda generada")
                    loadData()
                } else {
                    val msg = if (resp.code() == 400) "Hay partidas sin reportar" else "Error: ${resp.code()}"
                    _uiState.value = _uiState.value.copy(error = msg)
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun deleteTournament() {
        viewModelScope.launch {
            try {
                val resp = tournamentRepo.delete(tournamentId)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(shouldFinish = true)
                } else {
                    _uiState.value = _uiState.value.copy(error = "Error al eliminar: ${resp.code()}")
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun retirePlayer(playerId: Long) {
        viewModelScope.launch {
            try {
                val resp = tournamentRepo.retirePlayer(tournamentId, playerId)
                if (resp.isSuccessful) {
                    val nombre = _uiState.value.standings.firstOrNull { it.player.id == playerId }?.player?.nombre ?: "Jugador"
                    _uiState.value = _uiState.value.copy(message = "$nombre retirado")
                    loadData()
                } else {
                    _uiState.value = _uiState.value.copy(error = "Error: ${resp.code()}")
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun clearMessage()       { _uiState.value = _uiState.value.copy(message      = null) }
    fun clearError()         { _uiState.value = _uiState.value.copy(error        = null) }
    fun clearStartPairings() { _uiState.value = _uiState.value.copy(startPairings = null) }
}
