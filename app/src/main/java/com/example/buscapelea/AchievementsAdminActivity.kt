package com.example.buscapelea

import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.buscapelea.adapter.AchievementAdminAdapter
import com.example.buscapelea.api.models.AchievementResponse
import com.example.buscapelea.viewmodel.AchievementsAdminViewModel
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class AchievementsAdminActivity : BaseActivity() {

    private val viewModel: AchievementsAdminViewModel by viewModels()
    private lateinit var adapter: AchievementAdminAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_achievements_admin)

        setSupportActionBar(findViewById<MaterialToolbar>(R.id.toolbar))
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        setupRecyclerView()
        observeViewModel()
        viewModel.loadAchievements()
    }

    private fun setupRecyclerView() {
        adapter = AchievementAdminAdapter(
            items          = emptyList(),
            onToggleActive = { id, isActive -> viewModel.toggleActive(id, isActive) },
            onEdit         = { achievement  -> showEditDialog(achievement) }
        )
        val rv = findViewById<RecyclerView>(R.id.rvAchievements)
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    adapter.updateItems(state.achievements)

                    state.successMessage?.let { msg ->
                        Snackbar.make(findViewById(android.R.id.content), msg, Snackbar.LENGTH_SHORT).show()
                        viewModel.clearSuccessMessage()
                    }
                    state.error?.let { err ->
                        Toast.makeText(this@AchievementsAdminActivity, "Error: $err", Toast.LENGTH_LONG).show()
                        viewModel.clearError()
                    }
                }
            }
        }
    }

    private fun showEditDialog(a: AchievementResponse) {
        val nameEdit   = EditText(this).apply { setText(a.nameEs);        hint = "Nombre" }
        val descEdit   = EditText(this).apply { setText(a.descriptionEs); hint = "Descripción" }
        val iconEdit   = EditText(this).apply { setText(a.iconName);      hint = "Icono" }
        val typeEdit   = EditText(this).apply { setText(a.rewardType);    hint = "Tipo recompensa (SPRITE/THEME/ANIMATION)" }
        val valueEdit  = EditText(this).apply { setText(a.rewardValue);   hint = "Valor recompensa" }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 16, 48, 0)
            addView(nameEdit)
            addView(descEdit)
            addView(iconEdit)
            addView(typeEdit)
            addView(valueEdit)
        }

        MaterialAlertDialogBuilder(this)
            .setTitle("Editar logro")
            .setView(container)
            .setPositiveButton("Guardar") { _, _ ->
                viewModel.updateAchievement(
                    id            = a.id,
                    nameEs        = nameEdit.text.toString().trim().ifBlank { null },
                    descriptionEs = descEdit.text.toString().trim().ifBlank { null },
                    iconName      = iconEdit.text.toString().trim().ifBlank { null },
                    rewardType    = typeEdit.text.toString().trim().uppercase().ifBlank { null },
                    rewardValue   = valueEdit.text.toString().trim().ifBlank { null }
                )
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}
