package com.example.buscapelea.api

import android.content.Context
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object ApiClient {

    /** URL por defecto: IP del PC en la red local */
    const val DEFAULT_BASE_URL = "http://10.114.51.182:8080/"

    private var retrofit: Retrofit? = null
    private var currentBaseUrl: String = DEFAULT_BASE_URL

    fun getService(context: Context): ApiService {
        val savedUrl = context.getSharedPreferences("loginPrefs", Context.MODE_PRIVATE)
            .getString("api_base_url", DEFAULT_BASE_URL) ?: DEFAULT_BASE_URL

        if (retrofit == null || savedUrl != currentBaseUrl) {
            currentBaseUrl = savedUrl
            retrofit = buildRetrofit(savedUrl)
        }
        return retrofit!!.create(ApiService::class.java)
    }

    /** Llama esto para forzar nueva URL (por ejemplo desde el diálogo de configuración) */
    fun reset() {
        retrofit = null
    }

    private fun buildRetrofit(baseUrl: String): Retrofit {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(logging)
            .build()

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
}

/** Devuelve el header "Bearer <token>" o lanza si no hay token */
fun Context.bearerToken(): String {
    val token = getSharedPreferences("loginPrefs", Context.MODE_PRIVATE)
        .getString("admin_jwt", null)
    return "Bearer $token"
}

/** Guarda el JWT del admin */
fun Context.saveAdminJwt(token: String) {
    getSharedPreferences("loginPrefs", Context.MODE_PRIVATE)
        .edit().putString("admin_jwt", token).apply()
}

/** Comprueba si hay JWT guardado */
fun Context.hasAdminJwt(): Boolean {
    return getSharedPreferences("loginPrefs", Context.MODE_PRIVATE)
        .getString("admin_jwt", null) != null
}

/** Borra el JWT (logout) */
fun Context.clearAdminJwt() {
    getSharedPreferences("loginPrefs", Context.MODE_PRIVATE)
        .edit().remove("admin_jwt").apply()
}

// ── User session ─────────────────────────────────────────────────────────────

fun Context.userBearerToken(): String {
    val token = getSharedPreferences("loginPrefs", Context.MODE_PRIVATE)
        .getString("user_jwt", null)
    return "Bearer $token"
}

fun Context.saveUserSession(token: String, playerId: Long, nombre: String) {
    getSharedPreferences("loginPrefs", Context.MODE_PRIVATE).edit()
        .putString("user_jwt", token)
        .putLong("user_id", playerId)
        .putString("user_nombre", nombre)
        .apply()
}

fun Context.getUserId(): Long =
    getSharedPreferences("loginPrefs", Context.MODE_PRIVATE).getLong("user_id", -1L)

fun Context.getUserNombre(): String =
    getSharedPreferences("loginPrefs", Context.MODE_PRIVATE).getString("user_nombre", "") ?: ""

fun Context.hasUserSession(): Boolean =
    getSharedPreferences("loginPrefs", Context.MODE_PRIVATE).getString("user_jwt", null) != null

fun Context.clearUserSession() {
    getSharedPreferences("loginPrefs", Context.MODE_PRIVATE).edit()
        .remove("user_jwt").remove("user_id").remove("user_nombre").apply()
}
