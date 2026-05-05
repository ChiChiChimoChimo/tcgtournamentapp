package com.example.buscapelea

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.buscapelea.api.models.TournamentResponse
import com.example.buscapelea.viewmodel.TournamentsViewModel
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class TournamentsActivity : BaseActivity() {

    private val viewModel: TournamentsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tournaments)

        setSupportActionBar(findViewById<MaterialToolbar>(R.id.toolbar))
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        observeViewModel()
        viewModel.loadTournament()

        findViewById<FloatingActionButton>(R.id.fabAddTournament).setOnClickListener {
            showCreateTournamentDialog()
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadTournament()
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    val rv = findViewById<RecyclerView>(R.id.rvTournaments)
                    rv.layoutManager = rv.layoutManager ?: LinearLayoutManager(this@TournamentsActivity)

                    // Lista unificada: activo primero, luego historial
                    val all = buildList {
                        state.tournament?.let { add(it) }
                        addAll(state.history)
                    }
                    rv.adapter = if (all.isNotEmpty()) TournamentsAdapter(all) else null

                    state.message?.let { msg ->
                        Snackbar.make(findViewById(android.R.id.content), msg, Snackbar.LENGTH_SHORT).show()
                        viewModel.clearMessage()
                    }
                    state.error?.let { err ->
                        Toast.makeText(this@TournamentsActivity, err, Toast.LENGTH_LONG).show()
                        viewModel.clearError()
                    }
                }
            }
        }
    }

    inner class TournamentsAdapter(
        private val items: List<TournamentResponse>
    ) : RecyclerView.Adapter<TournamentsAdapter.VH>() {

        inner class VH(view: View) : RecyclerView.ViewHolder(view) {
            val tvName:  TextView = view.findViewById(R.id.tvTournamentName)
            val tvDate:  TextView = view.findViewById(R.id.tvTournamentDate)
            val tvCount: TextView = view.findViewById(R.id.tvParticipantCount)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val view = layoutInflater.inflate(R.layout.item_tournament, parent, false)
            return VH(view)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val t = items[position]
            val estadoLabel = when (t.estado) {
                "ABIERTO"    -> "ABIERTO"
                "EN_CURSO"   -> "EN CURSO"
                "FINALIZADO" -> "FINALIZADO"
                else         -> t.estado
            }
            holder.tvName.text  = "${t.nombre}  [$estadoLabel]"
            holder.tvDate.text  = "${t.rondasTotales} rondas · ${t.formato}"
            holder.tvCount.text = t.fechaInicio.take(10)
            holder.itemView.setOnClickListener {
                startActivity(
                    Intent(this@TournamentsActivity, TournamentDetailActivity::class.java)
                        .putExtra("tournament_id",   t.id)
                        .putExtra("tournament_name", t.nombre)
                )
            }
        }

        override fun getItemCount() = items.size
    }

    private fun showCreateTournamentDialog() {
        val nameEdit   = EditText(this).apply { hint = "Nombre del torneo" }
        val roundsEdit = EditText(this).apply {
            hint      = "Número de rondas"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val formatoSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@TournamentsActivity,
                android.R.layout.simple_spinner_dropdown_item,
                arrayOf("BO3", "BO1")
            )
        }
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 16, 48, 0)
            addView(nameEdit)
            addView(roundsEdit)
            addView(TextView(context).apply { text = "Formato:" })
            addView(formatoSpinner)
        }
        MaterialAlertDialogBuilder(this)
            .setTitle("Nuevo torneo")
            .setView(container)
            .setPositiveButton("Crear") { _, _ ->
                val name   = nameEdit.text.toString().trim()
                val rounds = roundsEdit.text.toString().toIntOrNull() ?: 0
                val format = formatoSpinner.selectedItem.toString()
                if (name.isNotEmpty() && rounds > 0)
                    viewModel.createTournament(name, rounds, format)
                else
                    Toast.makeText(this, "Rellena todos los campos", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}
