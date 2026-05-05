package com.example.buscapelea.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.buscapelea.api.ApiClient
import com.example.buscapelea.api.bearerToken
import com.example.buscapelea.api.models.PlayerResponse
import com.example.buscapelea.api.models.TournamentPlayerResponse
import com.example.buscapelea.repository.PlayerRepository
import com.example.buscapelea.repository.TournamentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class TrainersUiState(
    val players: List<PlayerResponse> = emptyList(),
    val standings: List<TournamentPlayerResponse> = emptyList(),
    val tournamentId: Long = -1L,
    val tournamentName: String? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val awaitingNfc: Boolean = false,
    // Token a escribir en la tarjeta tras un provisioning exitoso
    val pendingNfcToken: String? = null,
    // Modo reescritura: token del jugador ya existente que hay que grabar en una tarjeta nueva
    val awaitingRewrite: Boolean = false,
    val rewriteToken: String? = null
)

class TrainersViewModel(app: Application) : AndroidViewModel(app) {

    private val playerRepo     = PlayerRepository(ApiClient.getService(app)) { app.bearerToken() }
    private val tournamentRepo = TournamentRepository(ApiClient.getService(app)) { app.bearerToken() }

    private val _uiState = MutableStateFlow(TrainersUiState(isLoading = true))
    val uiState: StateFlow<TrainersUiState> = _uiState.asStateFlow()

    fun loadData() {
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            try {
                val playersResp    = playerRepo.getAll()
                val tournamentResp = tournamentRepo.getActive()

                val players    = playersResp.body() ?: emptyList()
                val tournament = if (tournamentResp.isSuccessful) tournamentResp.body() else null
                val standings  = if (tournament != null)
                    tournamentRepo.getStandings(tournament.id).body() ?: emptyList()
                else emptyList()

                _uiState.value = _uiState.value.copy(
                    players        = players,
                    standings      = standings,
                    tournamentId   = tournament?.id ?: -1L,
                    tournamentName = tournament?.nombre,
                    isLoading      = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun setAwaitingNfc(awaiting: Boolean) {
        _uiState.value = _uiState.value.copy(awaitingNfc = awaiting)
    }

    fun provisionWithNfc(uid: String) {
        viewModelScope.launch {
            try {
                val resp = playerRepo.provision(uid)
                if (resp.isSuccessful) {
                    val prov = resp.body()!!
                    val tid  = _uiState.value.tournamentId
                    // Emitir token para que la Activity lo escriba en la tarjeta aún en campo
                    _uiState.value = _uiState.value.copy(
                        awaitingNfc    = false,
                        pendingNfcToken = prov.nfcToken
                    )
                    if (tid != -1L) {
                        val enrollResp = playerRepo.enrollByNfc(tid, uid)
                        _uiState.value = _uiState.value.copy(
                            message = if (enrollResp.isSuccessful) "Jugador inscrito en el torneo"
                                      else "Jugador creado (inscripción fallida: ${enrollResp.code()})"
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(
                            message = "Jugador creado · ID: ${prov.playerId}"
                        )
                    }
                    loadData()
                } else {
                    _uiState.value = _uiState.value.copy(
                        awaitingNfc = false,
                        error = "Error al provisionar: ${resp.code()}"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(awaitingNfc = false, error = e.message)
            }
        }
    }

    fun clearPendingNfcToken() {
        _uiState.value = _uiState.value.copy(pendingNfcToken = null)
    }

    /** Inicia el modo reescritura para el jugador con [playerId]: obtiene su nfcToken del backend. */
    fun startRewrite(playerId: Long) {
        viewModelScope.launch {
            try {
                val resp = playerRepo.getNfcToken(playerId)
                if (resp.isSuccessful) {
                    val token = resp.body()?.get("nfcToken")
                    if (token != null) {
                        _uiState.value = _uiState.value.copy(
                            awaitingRewrite = true,
                            rewriteToken    = token
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(error = "El jugador no tiene token NFC asignado")
                    }
                } else {
                    _uiState.value = _uiState.value.copy(error = "Error al obtener token: ${resp.code()}")
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun cancelRewrite() {
        _uiState.value = _uiState.value.copy(awaitingRewrite = false, rewriteToken = null)
    }

    fun clearRewriteState() {
        _uiState.value = _uiState.value.copy(awaitingRewrite = false, rewriteToken = null)
    }

    fun retirePlayer(playerId: Long) {
        val tid = _uiState.value.tournamentId
        if (tid == -1L) return
        viewModelScope.launch {
            try {
                val resp = tournamentRepo.retirePlayer(tid, playerId)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(message = "Jugador retirado")
                    loadData()
                } else {
                    _uiState.value = _uiState.value.copy(error = "Error: ${resp.code()}")
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun clearMessage() { _uiState.value = _uiState.value.copy(message = null) }
    fun clearError()   { _uiState.value = _uiState.value.copy(error   = null) }
}
