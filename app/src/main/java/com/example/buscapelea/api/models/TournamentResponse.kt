package com.example.buscapelea.api.models

data class TournamentResponse(
    val id: Long,
    val nombre: String,
    val estado: String,         // ABIERTO | EN_CURSO | FINALIZADO
    val rondasTotales: Int,
    val formato: String,        // BO1 | BO3
    val fechaInicio: String
)

data class TournamentRequest(
    val nombre: String,
    val rondasTotales: Int,
    val formato: String         // "BO1" o "BO3"
)

data class TournamentPlayerResponse(
    val id: Long,
    val tournament: TournamentResponse,
    val player: PlayerResponse,
    val victorias: Int,
    val empates: Int = 0,           // empates por tiempo (1-1 en BO3); default para compatibilidad
    val derrotas: Int,
    val puntosResistencia: Double,  // OWP calculado por el servidor
    val activo: Boolean
)

data class InscribirRequest(
    val tournamentId: Long,
    val playerId: Long
)

data class CurrentRoundResponse(
    val roundNumber: Int = 0,
    val roundId: Long = 0L,
    val matches: List<MatchResponse> = emptyList()
)

data class MatchRequest(
    val nfcUidPerdedor: String,     // NFC del rival (perdedor o contrincante en empate)
    val roundId: Long? = null,
    val juegosGanador: Int? = null,
    val juegosPerdedor: Int? = null,
    val esEmpate: Boolean = false   // true = resultado 1-1 por tiempo en BO3
)

data class MatchResponse(
    val id: Long,
    val player1: PlayerResponse,
    val player2: PlayerResponse,
    val winner: PlayerResponse?,
    val tipo: String,
    val juegosPlayer1: Int?,
    val juegosPlayer2: Int?,
    val fecha: String
)
