package com.example.buscapelea.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.buscapelea.api.ApiClient
import com.example.buscapelea.api.models.PlayerResponse
import com.example.buscapelea.api.models.TournamentPlayerResponse
import com.example.buscapelea.api.models.TournamentResponse
import com.example.buscapelea.api.userBearerToken
import com.example.buscapelea.data.db.AppDatabase
import com.example.buscapelea.data.db.entities.AchievementEntity
import com.example.buscapelea.repository.AchievementRepository
import com.example.buscapelea.repository.PlayerRepository
import com.example.buscapelea.repository.TournamentRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProfileUiState(
    val player: PlayerResponse? = null,
    val myStanding: TournamentPlayerResponse? = null,
    val myRank: Int = -1,
    val tournament: TournamentResponse? = null,
    val achievements: List<AchievementEntity> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

class ProfileViewModel(app: Application) : AndroidViewModel(app) {

    private val api = ApiClient.getService(app)
    private val tournamentRepo    = TournamentRepository(api) { app.userBearerToken() }
    private val playerRepo        = PlayerRepository(api) { app.userBearerToken() }
    private val achievementRepo   = AchievementRepository(
        api = api,
        dao = AppDatabase.getInstance(app).achievementDao(),
        getToken = { app.userBearerToken() }
    )

    private val _uiState = MutableStateFlow(ProfileUiState(isLoading = true))
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    fun loadData(playerId: Long) {
        _uiState.value = _uiState.value.copy(isLoading = true)
        viewModelScope.launch {
            try {
                // Cargar en paralelo: player, torneo activo y logros
                val playerDeferred      = async { playerRepo.getById(playerId) }
                val tournamentDeferred  = async { tournamentRepo.getActive() }
                val achievementsDeferred = async { achievementRepo.getMyAchievements() }

                val playerResp     = playerDeferred.await()
                val tournamentResp = tournamentDeferred.await()
                val achievements   = achievementsDeferred.await()

                val tournament = if (tournamentResp.isSuccessful) tournamentResp.body() else null

                val standings = if (tournament != null)
                    tournamentRepo.getStandings(tournament.id).body() ?: emptyList()
                else emptyList()

                val myIndex = standings.indexOfFirst { it.player.id == playerId }

                _uiState.value = ProfileUiState(
                    player        = if (playerResp.isSuccessful) playerResp.body() else null,
                    myStanding    = standings.getOrNull(myIndex),
                    myRank        = myIndex,
                    tournament    = tournament,
                    achievements  = achievements,
                    isLoading     = false
                )
            } catch (e: Exception) {
                _uiState.value = ProfileUiState(isLoading = false, error = e.message)
            }
        }
    }
}
