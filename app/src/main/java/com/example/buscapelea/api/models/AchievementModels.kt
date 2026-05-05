package com.example.buscapelea.api.models

/**
 * Definición de un logro tal como la devuelve el servidor.
 */
data class AchievementResponse(
    val id: Long,
    val key: String,
    val nameEs: String,
    val descriptionEs: String,
    val iconName: String,
    val rewardType: String,   // "SPRITE" | "THEME" | "ANIMATION"
    val rewardValue: String,
    val isActive: Boolean
)

/**
 * Logro con estado de desbloqueo para el jugador autenticado.
 * [unlockedAt] es null si el logro aún no ha sido desbloqueado.
 */
data class AchievementWithStatusResponse(
    val achievement: AchievementResponse,
    val unlockedAt: String?
)

/** Cuerpo del PUT /admin/achievements/{id}. Campos nulos = sin cambio (patch semántico). */
data class UpdateAchievementRequest(
    val nameEs: String? = null,
    val descriptionEs: String? = null,
    val iconName: String? = null,
    val rewardType: String? = null,
    val rewardValue: String? = null,
    val isActive: Boolean? = null
)
