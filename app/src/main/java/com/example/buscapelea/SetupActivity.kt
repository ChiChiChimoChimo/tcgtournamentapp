package com.example.buscapelea

import com.example.buscapelea.BaseActivity

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.buscapelea.api.saveUserSession
import com.example.buscapelea.viewmodel.SetupViewModel
import kotlinx.coroutines.launch

class SetupActivity : BaseActivity() {

    private val viewModel: SetupViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_setup)

        val playerId = intent.getLongExtra("playerId", -1L)
        if (playerId == -1L) { finish(); return }

        val etNombre    = findViewById<EditText>(R.id.etSetupNombre)
        val etEmail     = findViewById<EditText>(R.id.etSetupEmail)
        val etPassword  = findViewById<EditText>(R.id.etSetupPassword)
        val etPassword2 = findViewById<EditText>(R.id.etSetupPassword2)
        val btnGuardar  = findViewById<Button>(R.id.btnSetupGuardar)
        val progress    = findViewById<ProgressBar>(R.id.setupProgress)

        observeViewModel(btnGuardar, progress)

        btnGuardar.setOnClickListener {
            val nombre = etNombre.text.toString().trim()
            val email  = etEmail.text.toString().trim()
            val pass   = etPassword.text.toString()
            val pass2  = etPassword2.text.toString()

            if (nombre.isBlank()) { etNombre.error  = "Introduce tu nombre";         return@setOnClickListener }
            if (email.isBlank())  { etEmail.error   = "Introduce tu email";          return@setOnClickListener }
            if (pass.length < 6)  { etPassword.error = "Mínimo 6 caracteres";        return@setOnClickListener }
            if (pass != pass2)    { etPassword2.error = "Las contraseñas no coinciden"; return@setOnClickListener }

            viewModel.setup(playerId, nombre, email, pass)
        }
    }

    private fun observeViewModel(btnGuardar: Button, progress: ProgressBar) {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    btnGuardar.isEnabled    = !state.isLoading
                    progress.visibility     = if (state.isLoading) View.VISIBLE else View.GONE

                    state.success?.let { (token, playerId, nombre) ->
                        saveUserSession(token, playerId, nombre)
                        startActivity(
                            Intent(this@SetupActivity, HomeActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                    state.error?.let { err ->
                        Toast.makeText(this@SetupActivity, "Error: $err", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }
}
