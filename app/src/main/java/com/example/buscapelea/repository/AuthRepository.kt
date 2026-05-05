package com.example.buscapelea.repository

import android.app.Application
import com.example.buscapelea.api.ApiClient
import com.example.buscapelea.api.models.LoginRequest
import com.example.buscapelea.api.models.SetupRequest

class AuthRepository(private val app: Application) {
    private val api get() = ApiClient.getService(app)

    suspend fun loginWithNfc(nfcUid: String) = api.loginWithNfc(nfcUid)
    suspend fun login(email: String, password: String) = api.login(LoginRequest(email, password))
    suspend fun setupAccount(playerId: Long, request: SetupRequest) = api.setupAccount(playerId, request)
}
