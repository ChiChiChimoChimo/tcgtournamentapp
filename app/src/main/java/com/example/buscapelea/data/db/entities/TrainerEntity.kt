package com.example.buscapelea.data.db.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "trainers",
    indices = [Index(value = ["nfc_uid"], unique = true)]
)
data class TrainerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "nfc_uid") val nfcUid: String,
    @ColumnInfo(name = "victories") val victories: Int = 0,
    @ColumnInfo(name = "tournaments_played") val tournamentsPlayed: Int = 0
)
