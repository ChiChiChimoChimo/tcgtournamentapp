package com.example.buscapelea.data.db.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import com.example.buscapelea.data.db.entities.TrainerEntity

@Dao
interface TrainerDao {

    @Query("SELECT * FROM trainers ORDER BY name ASC")
    fun getAllTrainers(): LiveData<List<TrainerEntity>>

    @Query("SELECT * FROM trainers ORDER BY name ASC")
    suspend fun getAllTrainersOnce(): List<TrainerEntity>

    @Query("SELECT * FROM trainers WHERE id = :id")
    suspend fun getTrainerById(id: Long): TrainerEntity?

    @Query("SELECT * FROM trainers WHERE nfc_uid = :uid")
    suspend fun getTrainerByNfcUid(uid: String): TrainerEntity?

    @Query("SELECT COUNT(*) FROM trainers")
    suspend fun getTrainerCount(): Int

    @Query("SELECT COALESCE(SUM(victories), 0) FROM trainers")
    suspend fun getTotalVictories(): Int

    @Query("SELECT * FROM trainers ORDER BY victories DESC LIMIT 1")
    suspend fun getMostActiveTrainer(): TrainerEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTrainer(trainer: TrainerEntity): Long

    @Update
    suspend fun updateTrainer(trainer: TrainerEntity)

    @Delete
    suspend fun deleteTrainer(trainer: TrainerEntity)
}
