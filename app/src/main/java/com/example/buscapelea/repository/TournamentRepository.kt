package com.example.buscapelea.repository

import com.example.buscapelea.api.ApiService
import com.example.buscapelea.api.models.InscribirRequest
import com.example.buscapelea.api.models.MatchRequest
import com.example.buscapelea.api.models.TournamentRequest

class TournamentRepository(
    private val api: ApiService,
    private val getToken: () -> String
) {
    suspend fun getActive()                            = api.getActiveTournament(getToken())
    suspend fun getHistory()                           = api.getAdminTournamentHistory()
    suspend fun getStandings(id: Long)                 = api.getStandings(getToken(), id)
    suspend fun getCurrentPairings(id: Long)           = api.getCurrentPairings(getToken(), id)
    suspend fun create(request: TournamentRequest)     = api.createTournament(getToken(), request)
    suspend fun start(id: Long)                        = api.startTournament(getToken(), id)
    suspend fun nextRound(id: Long)                    = api.nextRound(getToken(), id)
    suspend fun delete(id: Long)                       = api.deleteTournament(getToken(), id)
    suspend fun enrollPlayer(req: InscribirRequest)    = api.enrollPlayer(getToken(), req)
    suspend fun retirePlayer(tournamentId: Long, playerId: Long) =
        api.retirePlayer(getToken(), tournamentId, playerId)
    suspend fun reportResult(nfcUidPerdedor: String, roundId: Long?) =
        api.reportarResultado(getToken(), MatchRequest(nfcUidPerdedor = nfcUidPerdedor, roundId = roundId))
}
