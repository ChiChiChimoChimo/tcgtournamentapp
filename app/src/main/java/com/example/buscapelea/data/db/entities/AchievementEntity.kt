package com.example.buscapelea.data.db.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Caché local de logros para el jugador autenticado.
 *
 * [unlockedAt] es null cuando el logro está bloqueado para este jugador.
 * Se sincroniza con el servidor al cargar el perfil.
 */
@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: Long,
    @ColumnInfo(name = "key") val key: String,
    @ColumnInfo(name = "name_es") val nameEs: String,
    @ColumnInfo(name = "description_es") val descriptionEs: String,
    @ColumnInfo(name = "icon_name") val iconName: String,
    @ColumnInfo(name = "reward_type") val rewardType: String,
    @ColumnInfo(name = "reward_value") val rewardValue: String,
    @ColumnInfo(name = "is_active") val isActive: Boolean,
    /** null = bloqueado; valor ISO-8601 = fecha de desbloqueo */
    @ColumnInfo(name = "unlocked_at") val unlockedAt: String? = null
)
