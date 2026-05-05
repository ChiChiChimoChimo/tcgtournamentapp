package com.example.buscapelea.data.db.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "tournament_participants",
    primaryKeys = ["trainer_id", "tournament_id"],
    foreignKeys = [
        ForeignKey(
            entity = TrainerEntity::class,
            parentColumns = ["id"],
            childColumns = ["trainer_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TournamentEntity::class,
            parentColumns = ["id"],
            childColumns = ["tournament_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("trainer_id"), Index("tournament_id")]
)
data class TournamentParticipant(
    @ColumnInfo(name = "trainer_id") val trainerId: Long,
    @ColumnInfo(name = "tournament_id") val tournamentId: Long
)
