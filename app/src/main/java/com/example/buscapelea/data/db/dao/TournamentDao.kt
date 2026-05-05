package com.example.buscapelea.data.db.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import com.example.buscapelea.data.db.entities.TournamentEntity
import com.example.buscapelea.data.db.entities.TournamentParticipant
import com.example.buscapelea.data.db.entities.TrainerEntity

@Dao
interface TournamentDao {

    @Query("SELECT * FROM tournaments ORDER BY date DESC")
    fun getAllTournaments(): LiveData<List<TournamentEntity>>

    @Query("SELECT * FROM tournaments ORDER BY date DESC")
    suspend fun getAllTournamentsOnce(): List<TournamentEntity>

    @Query("SELECT COUNT(*) FROM tournaments")
    suspend fun getTournamentCount(): Int

    @Query("SELECT COUNT(*) FROM tournament_participants WHERE tournament_id = :tournamentId")
    suspend fun getParticipantCount(tournamentId: Long): Int

    @Query("""
        SELECT t.* FROM trainers t
        INNER JOIN tournament_participants tp ON t.id = tp.trainer_id
        WHERE tp.tournament_id = :tournamentId
    """)
    suspend fun getParticipantsForTournament(tournamentId: Long): List<TrainerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTournament(tournament: TournamentEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addParticipant(participant: TournamentParticipant)

    @Query("DELETE FROM tournament_participants WHERE tournament_id = :tournamentId AND trainer_id = :trainerId")
    suspend fun removeParticipant(tournamentId: Long, trainerId: Long)

    @Update
    suspend fun updateTournament(tournament: TournamentEntity)

    @Delete
    suspend fun deleteTournament(tournament: TournamentEntity)
}
