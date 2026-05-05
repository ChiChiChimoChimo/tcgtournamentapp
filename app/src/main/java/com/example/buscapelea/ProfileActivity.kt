package com.example.buscapelea

import com.example.buscapelea.BaseActivity

import android.os.Bundle
import android.util.Log
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.buscapelea.api.ApiClient
import com.example.buscapelea.api.getUserId
import com.example.buscapelea.api.getUserNombre
import com.example.buscapelea.api.userBearerToken
import com.google.android.material.switchmaterial.SwitchMaterial
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProfileActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        val sharedPref  = getSharedPreferences("loginPrefs", MODE_PRIVATE)
        val switchRemember = findViewById<SwitchMaterial>(R.id.tvRememberSwitch)

        switchRemember.isChecked = sharedPref.getBoolean("remember_login", false)
        switchRemember.setOnCheckedChangeListener { _, isChecked ->
            sharedPref.edit().putBoolean("remember_login", isChecked).apply()
        }

        // Datos básicos desde SharedPreferences (disponibles sin red)
        val nombre   = getUserNombre()
        val playerId = getUserId()

        findViewById<TextView>(R.id.tvUserName).text   = nombre.uppercase().ifBlank { "ENTRENADOR" }
        findViewById<TextView>(R.id.tvPlayerId).text   = if (playerId > 0) "No.%03d".format(playerId) else "No.—"

        // Cargar stats desde la API
        loadStats(playerId)
    }

    private fun loadStats(playerId: Long) {
        if (playerId < 0) return
        val api    = ApiClient.getService(this)
        val bearer = userBearerToken()

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                // Obtener jugador para email
                val playerResp = api.getPlayer(bearer, playerId)

                // Obtener torneo activo y standings
                val tournamentResp = api.getActiveTournament(bearer)
                val tournament     = if (tournamentResp.isSuccessful) tournamentResp.body() else null

                val standings = if (tournament != null) {
                    api.getStandings(bearer, tournament.id).body() ?: emptyList()
                } else emptyList()

                val myRecord = standings.indexOfFirst { it.player.id == playerId }
                val ranking  = if (myRecord >= 0) myRecord + 1 else -1
                val myStats  = standings.getOrNull(myRecord)

                withContext(Dispatchers.Main) {
                    if (playerResp.isSuccessful) {
                        val player = playerResp.body()!!
                        findViewById<TextView>(R.id.tvUserEmail).text = player.email
                        if (player.nombre.isNotBlank()) {
                            findViewById<TextView>(R.id.tvUserName).text = player.nombre.uppercase()
                        }
                    }

                    // Stats
                    findViewById<TextView>(R.id.tvVictorias).text =
                        myStats?.victorias?.toString() ?: "0"
                    findViewById<TextView>(R.id.tvDerrotas).text  =
                        myStats?.derrotas?.toString()  ?: "0"
                    findViewById<TextView>(R.id.tvRanking).text   =
                        if (ranking > 0) "#$ranking" else "#—"

                    // Torneo
                    if (tournament != null) {
                        findViewById<TextView>(R.id.tvTorneoNombre).text  = tournament.nombre
                        val estado = when (tournament.estado) {
                            "ABIERTO"    -> "Inscripciones abiertas"
                            "EN_CURSO"   -> "En curso · ${tournament.rondasTotales} rondas"
                            "FINALIZADO" -> "Finalizado"
                            else         -> tournament.estado
                        }
                        findViewById<TextView>(R.id.tvTorneoEstado).text = estado
                    }
                }
            } catch (e: Exception) {
                Log.e("Profile", "Error cargando stats: ${e.message}", e)
            }
        }
    }
}
