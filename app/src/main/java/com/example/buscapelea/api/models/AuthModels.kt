package com.example.buscapelea.api.models

data class LoginRequest(
    val email: String,
    val password: String
)

data class LoginResponse(
    val token: String,
    val playerId: Long,
    val nombre: String
)

data class ProvisionRequest(
    val nfcUid: String
)

data class ProvisionResponse(
    val playerId: Long,
    val nfcToken: String,
    val message: String
)

data class NfcLoginResponse(
    val token: String,
    val playerId: Long,
    val nombre: String,
    val setupRequired: Boolean = false
)

data class SetupRequest(
    val nombre: String,
    val email: String,
    val password: String
)

data class SetupResponse(
    val token: String,
    val playerId: Long,
    val nombre: String
)
