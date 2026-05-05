package com.example.buscapelea

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.buscapelea.api.ApiClient
import com.example.buscapelea.api.clearUserSession
import com.example.buscapelea.api.getUserNombre
import com.example.buscapelea.api.userBearerToken
import com.example.buscapelea.data.db.AppDatabase
import com.example.buscapelea.repository.AchievementRepository
import com.example.buscapelea.repository.PlayerRepository
import kotlinx.coroutines.launch
import com.example.buscapelea.util.ThemeManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.switchmaterial.SwitchMaterial

class SettingsFragment : Fragment() {

    /**
     * Sprites que requieren un logro para desbloquearse.
     * Mantener sincronizado con SpriteDefinition.kt en el backend.
     */
    private val LOCKED_SPRITES = mapOf(
        "trainer_master.png"   to "WINS_25",
        "trainer_champion.png" to "WINS_50"
    )

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.fragment_settings, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val ctx       = requireContext()
        val sharedPref = ctx.getSharedPreferences("loginPrefs", android.content.Context.MODE_PRIVATE)

        // Cuenta
        view.findViewById<TextView>(R.id.tvSettingsNombre).text = ctx.getUserNombre().uppercase()
        val email = sharedPref.getString("user_email", "") ?: ""
        view.findViewById<TextView>(R.id.tvSettingsEmail).text  = email

        // Remember switch
        val switchRemember = view.findViewById<SwitchMaterial>(R.id.switchRemember)
        switchRemember.isChecked = sharedPref.getBoolean("remember_login", false)
        switchRemember.setOnCheckedChangeListener { _, isChecked ->
            sharedPref.edit().putBoolean("remember_login", isChecked).apply()
        }

        // URL servidor
        val currentUrl = sharedPref.getString("api_base_url", ApiClient.DEFAULT_BASE_URL) ?: ApiClient.DEFAULT_BASE_URL
        view.findViewById<TextView>(R.id.tvServerUrl).text = currentUrl

        view.findViewById<MaterialButton>(R.id.btnChangeUrl).setOnClickListener {
            showUrlDialog(view)
        }

        // Sprite de perfil
        val sprites = ctx.assets.list("")?.filter { it.endsWith(".gif") || it.endsWith(".png") } ?: emptyList()
        val currentSprite = sharedPref.getString("profile_sprite", sprites.firstOrNull()) ?: ""
        view.findViewById<TextView>(R.id.tvCurrentSprite).text = currentSprite
        view.findViewById<MaterialButton>(R.id.btnChangeSprite).setOnClickListener {
            showSpritePicker(view, sprites, sharedPref)
        }

        // Tema visual
        val currentTheme = ThemeManager.getTheme(ctx)
        view.findViewById<TextView>(R.id.tvCurrentTheme).text = ctx.getString(currentTheme.nameRes)
        view.findViewById<MaterialButton>(R.id.btnChangeTheme).setOnClickListener {
            showThemePicker(view)
        }

        // Cerrar sesión
        view.findViewById<MaterialButton>(R.id.btnLogout).setOnClickListener {
            MaterialAlertDialogBuilder(ctx)
                .setTitle("Cerrar sesión")
                .setMessage("¿Cerrar sesión? Necesitarás volver a escanear tu NFC para entrar.")
                .setPositiveButton("Cerrar sesión") { _, _ ->
                    ctx.clearUserSession()
                    sharedPref.edit().putBoolean("remember_login", false).apply()
                    startActivity(
                        Intent(ctx, MainActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    )
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }
    }

    private fun showSpritePicker(
        view: View,
        sprites: List<String>,
        sharedPref: android.content.SharedPreferences
    ) {
        if (sprites.isEmpty()) return
        val ctx = requireContext()

        lifecycleScope.launch {
            // Cargar logros desbloqueados desde caché Room (sin red)
            val achievementRepo = AchievementRepository(
                api      = ApiClient.getService(ctx),
                dao      = AppDatabase.getInstance(ctx).achievementDao(),
                getToken = { ctx.userBearerToken() }
            )
            val unlockedKeys = achievementRepo.getCached()
                .filter { it.unlockedAt != null }
                .map { it.key }
                .toSet()

            // Anotar sprites bloqueados en la lista
            val displayNames = sprites.map { sprite ->
                val requiredKey = LOCKED_SPRITES[sprite]
                if (requiredKey != null && requiredKey !in unlockedKeys) {
                    "$sprite  [BLOQUEADO]"
                } else {
                    sprite
                }
            }

            val current  = sharedPref.getString("profile_sprite", sprites[0]) ?: sprites[0]
            val selected = intArrayOf(sprites.indexOf(current).coerceAtLeast(0))

            MaterialAlertDialogBuilder(ctx)
                .setTitle("Sprite de perfil")
                .setSingleChoiceItems(displayNames.toTypedArray(), selected[0]) { _, which ->
                    selected[0] = which
                }
                .setPositiveButton("Guardar") { _, _ ->
                    val chosen = sprites[selected[0]]
                    val playerRepo = PlayerRepository(ApiClient.getService(ctx)) { ctx.userBearerToken() }
                    lifecycleScope.launch {
                        val result = runCatching { playerRepo.updateSprite(chosen) }
                        val response = result.getOrNull()
                        if (response?.isSuccessful == true) {
                            // Éxito: guardar localmente
                            sharedPref.edit().putString("profile_sprite", chosen).apply()
                            view.findViewById<TextView>(R.id.tvCurrentSprite).text = chosen
                        } else if (response?.code() == 400) {
                            // Sprite bloqueado por el servidor
                            val requiredKey = LOCKED_SPRITES[chosen] ?: "desconocido"
                            Snackbar.make(
                                view,
                                "Sprite bloqueado. Necesitas el logro: $requiredKey",
                                Snackbar.LENGTH_LONG
                            ).show()
                        } else {
                            // Error de red: guardar igualmente en local como caché
                            sharedPref.edit().putString("profile_sprite", chosen).apply()
                            view.findViewById<TextView>(R.id.tvCurrentSprite).text = chosen
                        }
                    }
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }
    }

    private fun showThemePicker(view: View) {
        val ctx = requireContext()
        val themes = ThemeManager.THEMES
        val names = themes.map { ctx.getString(it.nameRes) }.toTypedArray()
        val currentKey = ThemeManager.getTheme(ctx).key
        val selected = intArrayOf(themes.indexOfFirst { it.key == currentKey }.coerceAtLeast(0))

        MaterialAlertDialogBuilder(ctx)
            .setTitle("Tema visual")
            .setSingleChoiceItems(names, selected[0]) { _, which -> selected[0] = which }
            .setPositiveButton("Aplicar") { _, _ ->
                val chosen = themes[selected[0]]
                if (chosen.key != currentKey) {
                    ThemeManager.saveTheme(ctx, chosen.key)
                    requireActivity().recreate()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun showUrlDialog(view: View) {
        val ctx       = requireContext()
        val sharedPref = ctx.getSharedPreferences("loginPrefs", android.content.Context.MODE_PRIVATE)
        val current   = sharedPref.getString("api_base_url", ApiClient.DEFAULT_BASE_URL) ?: ApiClient.DEFAULT_BASE_URL
        val edit      = EditText(ctx).apply { setText(current) }
        val container = LinearLayout(ctx).apply {
            setPadding(48, 16, 48, 0)
            addView(edit)
        }

        MaterialAlertDialogBuilder(ctx)
            .setTitle("URL del servidor")
            .setMessage("Ejemplo: http://192.168.1.108:8080/")
            .setView(container)
            .setPositiveButton("Guardar") { _, _ ->
                val newUrl = edit.text.toString().trim().let {
                    if (it.endsWith("/")) it else "$it/"
                }
                sharedPref.edit().putString("api_base_url", newUrl).apply()
                ApiClient.reset()
                view.findViewById<TextView>(R.id.tvServerUrl).text = newUrl
                Toast.makeText(ctx, "URL actualizada", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}
