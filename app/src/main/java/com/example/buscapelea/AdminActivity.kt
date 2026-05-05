package com.example.buscapelea

import com.example.buscapelea.BaseActivity

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.buscapelea.api.ApiClient
import com.example.buscapelea.api.clearAdminJwt
import com.example.buscapelea.api.hasAdminJwt
import com.example.buscapelea.viewmodel.AdminViewModel
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class AdminActivity : BaseActivity() {

    private val viewModel: AdminViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin)

        setSupportActionBar(findViewById<MaterialToolbar>(R.id.toolbar))
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        observeViewModel()
        setupTileNavigation()

        if (!hasAdminJwt()) showLoginDialog()
        else viewModel.loadCounts()
    }

    override fun onResume() {
        super.onResume()
        if (hasAdminJwt()) viewModel.loadCounts()
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    findViewById<TextView>(R.id.tvTrainerCount).text     = state.playerCount.toString()
                    findViewById<TextView>(R.id.tvTournamentCount).text  = state.tournamentCount.toString()
                    findViewById<TextView>(R.id.tvAchievementCount).text = state.achievementCount.toString()

                    state.welcomeName?.let { name ->
                        Toast.makeText(this@AdminActivity, "Bienvenido, $name", Toast.LENGTH_SHORT).show()
                        viewModel.clearWelcomeName()
                    }
                    state.loginError?.let { err ->
                        Toast.makeText(this@AdminActivity, err, Toast.LENGTH_LONG).show()
                        viewModel.clearLoginError()
                        showLoginDialog()
                    }
                    state.error?.let { err ->
                        Toast.makeText(this@AdminActivity, "Error: $err", Toast.LENGTH_SHORT).show()
                        viewModel.clearError()
                    }
                }
            }
        }
    }

    private fun showLoginDialog() {
        val emailEdit    = EditText(this).apply { hint = "Email del administrador" }
        val passwordEdit = EditText(this).apply {
            hint      = "Contraseña"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                        android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 16, 48, 0)
            addView(emailEdit)
            addView(passwordEdit)
        }
        MaterialAlertDialogBuilder(this)
            .setTitle("Acceso de administrador")
            .setMessage("Inicia sesión con tu cuenta de PokeTournament")
            .setView(container)
            .setCancelable(false)
            .setPositiveButton("Entrar") { _, _ ->
                val email    = emailEdit.text.toString().trim()
                val password = passwordEdit.text.toString()
                if (email.isEmpty() || password.isEmpty()) showLoginDialog()
                else viewModel.login(email, password)
            }
            .setNegativeButton("Cancelar") { _, _ -> finish() }
            .show()
    }

    private fun setupTileNavigation() {
        findViewById<MaterialCardView>(R.id.cardTrainers).setOnClickListener {
            startActivity(Intent(this, TrainersActivity::class.java))
        }
        findViewById<MaterialCardView>(R.id.cardTournaments).setOnClickListener {
            startActivity(Intent(this, TournamentsActivity::class.java))
        }
        findViewById<MaterialCardView>(R.id.cardLogros).setOnClickListener {
            startActivity(Intent(this, AchievementsAdminActivity::class.java))
        }
        findViewById<MaterialCardView>(R.id.cardStats).setOnClickListener {
            startActivity(Intent(this, StatsActivity::class.java))
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menu.add(0, MENU_LOGOUT, 0, "Cerrar sesión")
        menu.add(0, MENU_URL,    1, "Cambiar URL servidor")
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            MENU_LOGOUT -> { clearAdminJwt(); finish(); true }
            MENU_URL    -> { showUrlDialog(); true }
            else        -> super.onOptionsItemSelected(item)
        }
    }

    private fun showUrlDialog() {
        val prefs   = getSharedPreferences("loginPrefs", MODE_PRIVATE)
        val current = prefs.getString("api_base_url", ApiClient.DEFAULT_BASE_URL) ?: ApiClient.DEFAULT_BASE_URL
        val edit    = EditText(this).apply { setText(current) }
        val container = LinearLayout(this).apply {
            setPadding(48, 16, 48, 0)
            addView(edit)
        }
        MaterialAlertDialogBuilder(this)
            .setTitle("URL del servidor")
            .setMessage("Ejemplo: http://10.0.2.2:8080/")
            .setView(container)
            .setPositiveButton("Guardar") { _, _ ->
                val newUrl = edit.text.toString().trim().let { if (it.endsWith("/")) it else "$it/" }
                prefs.edit().putString("api_base_url", newUrl).apply()
                ApiClient.reset()
                Toast.makeText(this, "URL actualizada", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }

    companion object {
        private const val MENU_LOGOUT = 1
        private const val MENU_URL    = 2
    }
}
