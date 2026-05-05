package com.example.buscapelea.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.buscapelea.api.ApiClient
import com.example.buscapelea.api.SseClient
import com.example.buscapelea.api.getUserId
import com.example.buscapelea.api.models.CurrentRoundResponse
import com.example.buscapelea.api.models.TournamentPlayerResponse
import com.example.buscapelea.api.models.TournamentResponse
import com.example.buscapelea.api.userBearerToken
import com.example.buscapelea.repository.PlayerRepository
import com.example.buscapelea.repository.TournamentRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope

data class ConfirmReportData(
    val opponentName: String,
    val nfcUidPerdedor: String,
    val roundId: Long
)

data class HistoryEntry(
    val participation: TournamentPlayerResponse,
    val rank: Int   // 1-based; 0 = no disponible
)

data class TournamentUiState(
    val tournament: TournamentResponse? = null,
    val standings: List<TournamentPlayerResponse> = emptyList(),
    val currentRound: CurrentRoundResponse? = null,
    val myId: Long = -1L,
    val isLoading: Boolean = false,
    val error: String? = null,
    val confirmReport: ConfirmReportData? = null,
    val myHistory: List<HistoryEntry> = emptyList()
)

class TournamentViewModel(app: Application) : AndroidViewModel(app) {

    private val repo       = TournamentRepository(ApiClient.getService(app)) { app.userBearerToken() }
    private val playerRepo = PlayerRepository(ApiClient.getService(app)) { app.userBearerToken() }
    private val sseClient  = SseClient(app) { loadData() }

    private val _uiState = MutableStateFlow(TournamentUiState(myId = app.getUserId()))
    val uiState: StateFlow<TournamentUiState> = _uiState.asStateFlow()

    init {
        loadData()
        sseClient.start()
    }

    fun loadData() {
        viewModelScope.launch {
            try {
                val tournamentResp = repo.getActive()
                val tournament     = if (tournamentResp.isSuccessful) tournamentResp.body() else null

                val standings = if (tournament != null)
                    repo.getStandings(tournament.id).body() ?: emptyList()
                else emptyList()

                val currentRound = if (tournament?.estado == "EN_CURSO")
                    repo.getCurrentPairings(tournament.id).body()
                else null

                val historyMode = tournament == null || tournament.estado == "FINALIZADO"
                val history = if (historyMode) loadHistory(_uiState.value.myId) else emptyList()

                _uiState.value = _uiState.value.copy(
                    tournament   = tournament,
                    standings    = standings,
                    currentRound = currentRound,
                    myHistory    = history,
                    isLoading    = false,
                    error        = null
                )
            } catch (e: Exception) {
                Log.e("TournamentViewModel", "Error: ${e.message}", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    private suspend fun loadHistory(myId: Long): List<HistoryEntry> {
        val participations = runCatching {
            playerRepo.getTournamentParticipations(myId).body() ?: emptyList()
        }.getOrElse { return emptyList() }

        return supervisorScope {
            participations.map { part ->
                async {
                    val rank = runCatching {
                        val s = repo.getStandings(part.tournament.id).body() ?: emptyList()
                        val idx = s.indexOfFirst { it.player.id == myId }
                        if (idx >= 0) idx + 1 else 0
                    }.getOrElse { 0 }
                    HistoryEntry(part, rank)
                }
            }.map { it.await() }
        }
    }

    /**
     * Llamado desde HomeActivity cuando se escanea un NFC mientras se está en la pestaña de torneo.
     * Si el UID corresponde al rival, muestra el diálogo de confirmación de resultado.
     */
    fun handleNfcScan(uid: String) {
        val state   = _uiState.value
        val round   = state.currentRound ?: return
        val myMatch = round.matches.firstOrNull {
            it.player1.id == state.myId || it.player2.id == state.myId
        } ?: return

        if (myMatch.tipo == "BYE" || myMatch.winner != null) return

        val opponent = if (myMatch.player1.id == state.myId) myMatch.player2 else myMatch.player1

        if (opponent.nfcUid != null && opponent.nfcUid == uid) {
            _uiState.value = state.copy(
                confirmReport = ConfirmReportData(
                    opponentName    = opponent.nombre.ifBlank { "Rival" },
                    nfcUidPerdedor  = uid,
                    roundId         = round.roundId
                )
            )
        } else {
            _uiState.value = state.copy(error = "El tag NFC no corresponde a tu rival actual")
        }
    }

    fun reportResult(nfcUidPerdedor: String, roundId: Long) {
        _uiState.value = _uiState.value.copy(confirmReport = null)
        viewModelScope.launch {
            try {
                val resp = repo.reportResult(nfcUidPerdedor, roundId)
                if (!resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        error = "Error al reportar resultado (${resp.code()})"
                    )
                }
                // SSE notifica automáticamente → loadData() se ejecutará solo
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "Error de conexión: ${e.message}")
            }
        }
    }

    fun dismissConfirmDialog() {
        _uiState.value = _uiState.value.copy(confirmReport = null)
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    override fun onCleared() {
        super.onCleared()
        sseClient.stop()
    }
}
