package com.example.buscapelea.repository

import com.example.buscapelea.api.ApiService
import com.example.buscapelea.api.models.ProvisionRequest
import com.example.buscapelea.api.models.UpdateSpriteRequest

class PlayerRepository(
    private val api: ApiService,
    private val getToken: () -> String
) {
    suspend fun getAll()                               = api.getAllPlayers(getToken())
    suspend fun getById(id: Long)                      = api.getPlayer(getToken(), id)
    suspend fun provision(uid: String)                 = api.provisionPlayer(getToken(), ProvisionRequest(uid))
    suspend fun enrollByNfc(tournamentId: Long, uid: String) =
        api.enrollPlayerByNfc(getToken(), tournamentId, ProvisionRequest(uid))

    // Persiste el sprite seleccionado en el servidor para que otros puedan verlo
    suspend fun updateSprite(sprite: String) =
        api.updateSprite(getToken(), UpdateSpriteRequest(sprite))

    suspend fun getNfcToken(id: Long)                           = api.getPlayerNfcToken(getToken(), id)

    /** Partidas de un jugador; si se indica tournamentId solo devuelve las de ese torneo. */
    suspend fun getMatches(id: Long, tournamentId: Long? = null) =
        api.getPlayerMatches(getToken(), id, tournamentId)

    /** Torneos en los que ha participado el jugador. */
    suspend fun getTournamentParticipations(id: Long) =
        api.getPlayerTournamentParticipations(getToken(), id)
}
