package com.example.buscapelea.data.db.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import com.example.buscapelea.data.db.entities.NfcTagEntity

@Dao
interface NfcTagDao {

    @Query("SELECT * FROM nfc_tags ORDER BY uid ASC")
    fun getAllTags(): LiveData<List<NfcTagEntity>>

    @Query("SELECT * FROM nfc_tags ORDER BY uid ASC")
    suspend fun getAllTagsOnce(): List<NfcTagEntity>

    @Query("SELECT COUNT(*) FROM nfc_tags")
    suspend fun getTagCount(): Int

    @Query("SELECT * FROM nfc_tags WHERE uid = :uid")
    suspend fun getTagByUid(uid: String): NfcTagEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateTag(tag: NfcTagEntity)

    @Query("UPDATE nfc_tags SET trainer_id = :trainerId WHERE uid = :uid")
    suspend fun linkTagToTrainer(uid: String, trainerId: Long?)

    @Delete
    suspend fun deleteTag(tag: NfcTagEntity)
}
