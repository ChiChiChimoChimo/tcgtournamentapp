package com.example.buscapelea.api.models

data class PlayerResponse(
    val id: Long,
    val nombre: String,
    val email: String,
    val nfcUid: String?,
    val rol: String,
    val cuentaConfigurada: Boolean,
    val fechaRegistro: String,
    // Nombre del fichero de asset del sprite. Null si el jugador no lo ha configurado aún.
    // Default null para compatibilidad con respuestas del servidor que aún no incluyan este campo.
    val sprite: String? = null
)

// Request para actualizar el sprite de perfil vía PUT /players/me/sprite
data class UpdateSpriteRequest(val sprite: String)
