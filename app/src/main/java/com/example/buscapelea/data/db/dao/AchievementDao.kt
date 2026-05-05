package com.example.buscapelea.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.buscapelea.data.db.entities.AchievementEntity

@Dao
interface AchievementDao {

    /** Devuelve todos los logros cacheados, primero los desbloqueados. */
    @Query("SELECT * FROM achievements ORDER BY unlocked_at DESC, id ASC")
    suspend fun getAll(): List<AchievementEntity>

    /**
     * Inserta o reemplaza logros (sincronización desde API).
     * REPLACE actualiza el estado de desbloqueo si cambia.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(achievements: List<AchievementEntity>)

    /** Limpia la caché completa (antes de una sincronización fresca). */
    @Query("DELETE FROM achievements")
    suspend fun clear()
}
