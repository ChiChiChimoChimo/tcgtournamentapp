package com.example.buscapelea.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.buscapelea.api.ApiClient
import com.example.buscapelea.api.bearerToken
import com.example.buscapelea.api.models.AchievementResponse
import com.example.buscapelea.api.models.UpdateAchievementRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AchievementsAdminUiState(
    val achievements: List<AchievementResponse> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val successMessage: String? = null
)

class AchievementsAdminViewModel(app: Application) : AndroidViewModel(app) {

    private val api = ApiClient.getService(app)

    private val _uiState = MutableStateFlow(AchievementsAdminUiState(isLoading = true))
    val uiState: StateFlow<AchievementsAdminUiState> = _uiState.asStateFlow()

    fun loadAchievements() {
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            try {
                val resp = api.getAdminAchievements(getApplication<Application>().bearerToken())
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        achievements = resp.body() ?: emptyList(),
                        isLoading    = false
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error     = "Error ${resp.code()}"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun toggleActive(id: Long, isActive: Boolean) {
        viewModelScope.launch {
            try {
                val resp = api.updateAchievement(
                    getApplication<Application>().bearerToken(),
                    id,
                    UpdateAchievementRequest(isActive = isActive)
                )
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        achievements = _uiState.value.achievements.map {
                            if (it.id == id) resp.body()!! else it
                        },
                        successMessage = if (isActive) "Logro activado" else "Logro desactivado"
                    )
                } else {
                    _uiState.value = _uiState.value.copy(error = "Error ${resp.code()}")
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun updateAchievement(
        id: Long,
        nameEs: String?,
        descriptionEs: String?,
        iconName: String?,
        rewardType: String?,
        rewardValue: String?
    ) {
        viewModelScope.launch {
            try {
                val resp = api.updateAchievement(
                    getApplication<Application>().bearerToken(),
                    id,
                    UpdateAchievementRequest(
                        nameEs        = nameEs,
                        descriptionEs = descriptionEs,
                        iconName      = iconName,
                        rewardType    = rewardType,
                        rewardValue   = rewardValue
                    )
                )
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        achievements = _uiState.value.achievements.map {
                            if (it.id == id) resp.body()!! else it
                        },
                        successMessage = "Logro actualizado"
                    )
                } else {
                    _uiState.value = _uiState.value.copy(error = "Error ${resp.code()}")
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun clearSuccessMessage() { _uiState.value = _uiState.value.copy(successMessage = null) }
    fun clearError()          { _uiState.value = _uiState.value.copy(error          = null) }
}
