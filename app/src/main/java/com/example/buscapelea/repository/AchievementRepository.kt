package com.example.buscapelea.repository

import com.example.buscapelea.api.ApiService
import com.example.buscapelea.data.db.dao.AchievementDao
import com.example.buscapelea.data.db.entities.AchievementEntity

/**
 * Repositorio de logros con caché Room.
 *
 * Estrategia: primero intenta sincronizar desde la API; si falla (sin red, token expirado, etc.),
 * devuelve los datos cacheados de Room sin lanzar excepción.
 */
class AchievementRepository(
    private val api: ApiService,
    private val dao: AchievementDao,
    private val getToken: () -> String
) {

    /**
     * Devuelve los logros del jugador autenticado con estado de desbloqueo.
     * Sincroniza con el servidor y actualiza la caché. Si hay error de red, usa caché.
     */
    suspend fun getMyAchievements(): List<AchievementEntity> {
        return try {
            val response = api.getMyAchievements(getToken())
            if (response.isSuccessful) {
                val entities = response.body()?.map { statusResp ->
                    AchievementEntity(
                        id            = statusResp.achievement.id,
                        key           = statusResp.achievement.key,
                        nameEs        = statusResp.achievement.nameEs,
                        descriptionEs = statusResp.achievement.descriptionEs,
                        iconName      = statusResp.achievement.iconName,
                        rewardType    = statusResp.achievement.rewardType,
                        rewardValue   = statusResp.achievement.rewardValue,
                        isActive      = statusResp.achievement.isActive,
                        unlockedAt    = statusResp.unlockedAt
                    )
                } ?: emptyList()
                dao.clear()
                dao.upsertAll(entities)
                entities
            } else {
                dao.getAll()
            }
        } catch (e: Exception) {
            dao.getAll()
        }
    }

    /** Devuelve los logros cacheados (sin red). Útil para el selector de sprites. */
    suspend fun getCached(): List<AchievementEntity> = dao.getAll()
}
