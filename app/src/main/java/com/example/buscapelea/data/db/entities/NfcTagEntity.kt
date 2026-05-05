package com.example.buscapelea.data.db.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "nfc_tags",
    foreignKeys = [
        ForeignKey(
            entity = TrainerEntity::class,
            parentColumns = ["id"],
            childColumns = ["trainer_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("trainer_id")]
)
data class NfcTagEntity(
    @PrimaryKey @ColumnInfo(name = "uid") val uid: String,
    @ColumnInfo(name = "trainer_id") val trainerId: Long?,
    @ColumnInfo(name = "label") val label: String = ""
)
