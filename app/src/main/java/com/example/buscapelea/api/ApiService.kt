package com.example.buscapelea.api

import com.example.buscapelea.api.models.*
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    // ── Auth ──────────────────────────────────────────────────────────────────

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @GET("auth/nfc/{nfcUid}")
    suspend fun loginWithNfc(
        @Path("nfcUid") nfcUid: String
    ): Response<NfcLoginResponse>

    @POST("auth/setup/{playerId}")
    suspend fun setupAccount(
        @Path("playerId") playerId: Long,
        @Body request: SetupRequest
    ): Response<SetupResponse>

    // ── Players ───────────────────────────────────────────────────────────────

    @GET("players/{id}")
    suspend fun getPlayer(
        @Header("Authorization") bearer: String,
        @Path("id") id: Long
    ): Response<PlayerResponse>

    // Actualiza el sprite de perfil del jugador autenticado
    @PUT("players/me/sprite")
    suspend fun updateSprite(
        @Header("Authorization") bearer: String,
        @Body request: UpdateSpriteRequest
    ): Response<Map<String, String?>>

    @GET("players/{id}/stats")
    suspend fun getPlayerStats(
        @Header("Authorization") bearer: String,
        @Path("id") id: Long
    ): Response<PlayerResponse>

    // ── Admin ─────────────────────────────────────────────────────────────────

    @GET("admin/players")
    suspend fun getAllPlayers(
        @Header("Authorization") bearer: String
    ): Response<List<PlayerResponse>>

    @POST("admin/players/provision")
    suspend fun provisionPlayer(
        @Header("Authorization") bearer: String,
        @Body request: ProvisionRequest
    ): Response<ProvisionResponse>

    @POST("admin/tournament/{id}/players/nfc")
    suspend fun enrollPlayerByNfc(
        @Header("Authorization") bearer: String,
        @Path("id") tournamentId: Long,
        @Body request: ProvisionRequest
    ): Response<TournamentPlayerResponse>

    // ── Tournament ────────────────────────────────────────────────────────────

    @POST("tournament")
    suspend fun createTournament(
        @Header("Authorization") bearer: String,
        @Body request: TournamentRequest
    ): Response<TournamentResponse>

    // Lista de torneos finalizados (solo admin)
    @GET("tournament/history")
    suspend fun getTournamentHistory(
        @Header("Authorization") bearer: String
    ): Response<List<TournamentResponse>>

    @GET("tournament")
    suspend fun getActiveTournament(
        @Header("Authorization") bearer: String
    ): Response<TournamentResponse>

    @POST("tournament/players")
    suspend fun enrollPlayer(
        @Header("Authorization") bearer: String,
        @Body request: InscribirRequest
    ): Response<TournamentPlayerResponse>

    @POST("tournament/{id}/start")
    suspend fun startTournament(
        @Header("Authorization") bearer: String,
        @Path("id") id: Long
    ): Response<List<MatchResponse>>

    @POST("tournament/{id}/next-round")
    suspend fun nextRound(
        @Header("Authorization") bearer: String,
        @Path("id") id: Long
    ): Response<Any>

    @DELETE("tournament/{id}")
    suspend fun deleteTournament(
        @Header("Authorization") bearer: String,
        @Path("id") id: Long
    ): Response<Any>

    @POST("tournament/{id}/retire/{playerId}")
    suspend fun retirePlayer(
        @Header("Authorization") bearer: String,
        @Path("id") tournamentId: Long,
        @Path("playerId") playerId: Long
    ): Response<Any>

    @GET("tournament/{id}/current-pairings")
    suspend fun getCurrentPairings(
        @Header("Authorization") bearer: String,
        @Path("id") id: Long
    ): Response<CurrentRoundResponse>

    @GET("tournament/{id}/standings")
    suspend fun getStandings(
        @Header("Authorization") bearer: String,
        @Path("id") id: Long
    ): Response<List<TournamentPlayerResponse>>

    /** Historial de partidas del jugador. tournamentId opcional para filtrar por torneo. */
    @GET("players/{id}/matches")
    suspend fun getPlayerMatches(
        @Header("Authorization") bearer: String,
        @Path("id") id: Long,
        @Query("tournamentId") tournamentId: Long? = null
    ): Response<List<MatchResponse>>

    /** Torneos en los que ha participado el jugador, del más reciente al más antiguo. */
    @GET("players/{id}/tournament-participations")
    suspend fun getPlayerTournamentParticipations(
        @Header("Authorization") bearer: String,
        @Path("id") id: Long
    ): Response<List<TournamentPlayerResponse>>

    @POST("matches")
    suspend fun reportarResultado(
        @Header("Authorization") bearer: String,
        @Body request: MatchRequest
    ): Response<Any>

    @GET("tournament/rounds/{roundId}")
    suspend fun getRoundPairings(
        @Header("Authorization") bearer: String,
        @Path("roundId") roundId: Long
    ): Response<List<MatchResponse>>

    // ── Admin Achievements ────────────────────────────────────────────────────

    // Torneos finalizados — solo admin. Ruta publica bajo /admin/**.
    @GET("admin/tournaments")
    suspend fun getAdminTournamentHistory(): Response<List<TournamentResponse>>

    /** Todos los logros (activos e inactivos) — solo admin. */
    @GET("admin/achievements")
    suspend fun getAdminAchievements(
        @Header("Authorization") bearer: String
    ): Response<List<AchievementResponse>>

    /** Actualiza campos editables de un logro (patch semántico). */
    @PUT("admin/achievements/{id}")
    suspend fun updateAchievement(
        @Header("Authorization") bearer: String,
        @Path("id") id: Long,
        @Body request: UpdateAchievementRequest
    ): Response<AchievementResponse>

    // ── Achievements ──────────────────────────────────────────────────────────

    /** Logros propios con estado bloqueado/desbloqueado. Requiere JWT. */
    @GET("achievements")
    suspend fun getMyAchievements(
        @Header("Authorization") bearer: String
    ): Response<List<AchievementWithStatusResponse>>

    /** Logros desbloqueados de cualquier jugador (público). */
    @GET("players/{id}/achievements")
    suspend fun getPlayerAchievements(
        @Header("Authorization") bearer: String,
        @Path("id") id: Long
    ): Response<List<AchievementWithStatusResponse>>

    // Devuelve el nfcToken de un jugador para que el admin pueda reescribir una tarjeta perdida.
    @GET("admin/players/{id}/nfc-token")
    suspend fun getPlayerNfcToken(
        @Header("Authorization") bearer: String,
        @Path("id") id: Long
    ): Response<Map<String, String>>
}
