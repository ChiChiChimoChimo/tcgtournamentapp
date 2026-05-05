package com.example.buscapelea

import com.example.buscapelea.BaseActivity

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.buscapelea.api.models.TournamentPlayerResponse
import com.example.buscapelea.api.models.TournamentResponse
import com.example.buscapelea.viewmodel.TournamentDetailViewModel
import com.example.buscapelea.viewmodel.TournamentDetailUiState
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class TournamentDetailActivity : BaseActivity() {

    private val viewModel: TournamentDetailViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tournament_detail)

        val tournamentId   = intent.getLongExtra("tournament_id", -1)
        val tournamentName = intent.getStringExtra("tournament_name") ?: "Torneo"

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        toolbar.title = tournamentName
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        findViewById<RecyclerView>(R.id.rvParticipants).layoutManager = LinearLayoutManager(this)

        observeViewModel()
        viewModel.init(tournamentId)
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    if (state.shouldFinish) { finish(); return@collect }
                    renderUI(state)

                    state.message?.let { msg ->
                        Snackbar.make(findViewById(android.R.id.content), msg, Snackbar.LENGTH_SHORT).show()
                        viewModel.clearMessage()
                    }
                    state.error?.let { err ->
                        Toast.makeText(this@TournamentDetailActivity, err, Toast.LENGTH_LONG).show()
                        viewModel.clearError()
                    }
                    state.startPairings?.let { pairings ->
                        val sb = StringBuilder()
                        pairings.forEachIndexed { i, m ->
                            sb.append("${i + 1}. ${m.player1.nombre}  vs  ${m.player2.nombre}")
                            if (m.tipo == "BYE") sb.append(" (BYE)")
                            sb.append("\n")
                        }
                        MaterialAlertDialogBuilder(this@TournamentDetailActivity)
                            .setTitle("Ronda 1 — Enfrentamientos")
                            .setMessage(sb.toString().ifBlank { "Sin enfrentamientos" })
                            .setPositiveButton("OK", null)
                            .show()
                        viewModel.clearStartPairings()
                    }
                }
            }
        }
    }

    private fun renderUI(state: TournamentDetailUiState) {
        val t = state.tournament ?: return

        val estadoColor = when (t.estado) {
            "EN_CURSO"   -> getColor(R.color.pokeball_red)
            "FINALIZADO" -> getColor(R.color.pokeball_gray)
            else         -> getColor(R.color.pokeball_red)
        }
        val tvEstado = findViewById<TextView>(R.id.tvTorneoEstado)
        tvEstado.text = when (t.estado) {
            "ABIERTO"    -> "ABIERTO"; "EN_CURSO" -> "EN CURSO"; "FINALIZADO" -> "FINALIZADO"; else -> t.estado
        }
        tvEstado.backgroundTintList = android.content.res.ColorStateList.valueOf(estadoColor)

        findViewById<TextView>(R.id.tvFormato).text     = t.formato
        findViewById<TextView>(R.id.tvRondas).text      = "${t.rondasTotales} rondas"
        findViewById<TextView>(R.id.tvPlayerCount).text = state.standings.size.toString()

        val btnAction1 = findViewById<MaterialButton>(R.id.btnAction1)
        val btnAction2 = findViewById<MaterialButton>(R.id.btnAction2)
        val fab        = findViewById<FloatingActionButton>(R.id.fabAddParticipant)

        when (t.estado) {
            "ABIERTO" -> {
                btnAction1.visibility = View.VISIBLE
                btnAction1.text = "Iniciar torneo"
                btnAction1.setOnClickListener { confirmStart(t) }

                btnAction2.visibility = View.VISIBLE
                btnAction2.text = "Eliminar"
                btnAction2.setOnClickListener { confirmDelete(t) }

                fab.visibility = View.VISIBLE
                fab.setOnClickListener { showEnrollDialog(state) }
            }
            "EN_CURSO" -> {
                btnAction1.visibility = View.VISIBLE
                btnAction1.text = "Siguiente ronda"
                btnAction1.setOnClickListener { confirmNextRound() }

                btnAction2.visibility = View.GONE
                fab.visibility = View.GONE
            }
            else -> {
                btnAction1.visibility = View.GONE
                btnAction2.visibility = View.GONE
                fab.visibility = View.GONE
            }
        }

        val rv = findViewById<RecyclerView>(R.id.rvParticipants)
        rv.adapter = ParticipantAdapter(state.standings, t.estado) { tp ->
            confirmRetire(tp)
        }
    }

    private fun showEnrollDialog(state: TournamentDetailUiState) {
        val enrolledIds = state.standings.map { it.player.id }.toSet()
        val available   = state.allPlayers.filter { it.id !in enrolledIds && it.cuentaConfigurada }

        if (available.isEmpty()) {
            MaterialAlertDialogBuilder(this)
                .setTitle("Inscribir jugador")
                .setMessage("No hay jugadores disponibles para inscribir.")
                .setPositiveButton("OK", null).show()
            return
        }

        val names = available.map { "${it.nombre}  (${it.nfcUid ?: "Sin NFC"})" }.toTypedArray()
        MaterialAlertDialogBuilder(this)
            .setTitle("Inscribir jugador")
            .setItems(names) { _, idx -> viewModel.enrollPlayer(available[idx].id) }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun confirmStart(t: TournamentResponse) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Iniciar torneo")
            .setMessage("¿Iniciar \"${t.nombre}\"?\nSe generarán los enfrentamientos de la ronda 1.")
            .setPositiveButton("Iniciar") { _, _ -> viewModel.startTournament() }
            .setNegativeButton("Cancelar", null).show()
    }

    private fun confirmNextRound() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Siguiente ronda")
            .setMessage("¿Generar la siguiente ronda del torneo?")
            .setPositiveButton("Generar") { _, _ -> viewModel.nextRound() }
            .setNegativeButton("Cancelar", null).show()
    }

    private fun confirmDelete(t: TournamentResponse) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Eliminar torneo")
            .setMessage("¿Eliminar \"${t.nombre}\"? Esta acción no se puede deshacer.")
            .setPositiveButton("Eliminar") { _, _ -> viewModel.deleteTournament() }
            .setNegativeButton("Cancelar", null).show()
    }

    private fun confirmRetire(tp: TournamentPlayerResponse) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Retirar jugador")
            .setMessage("¿Retirar a ${tp.player.nombre} del torneo?")
            .setPositiveButton("Retirar") { _, _ -> viewModel.retirePlayer(tp.player.id) }
            .setNegativeButton("Cancelar", null).show()
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }

    inner class ParticipantAdapter(
        private val items: List<TournamentPlayerResponse>,
        private val estado: String,
        private val onLongClick: (TournamentPlayerResponse) -> Unit
    ) : RecyclerView.Adapter<ParticipantAdapter.VH>() {

        inner class VH(view: View) : RecyclerView.ViewHolder(view) {
            val tvName: TextView      = view.findViewById(R.id.tvTrainerName)
            val tvUid: TextView       = view.findViewById(R.id.tvTrainerUid)
            val tvVictories: TextView = view.findViewById(R.id.tvTrainerVictories)
            val tvExtra: TextView     = view.findViewById(R.id.tvTrainerTournaments)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val view = layoutInflater.inflate(R.layout.item_trainer, parent, false)
            return VH(view)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val tp = items[position]
            holder.tvName.text      = tp.player.nombre.ifBlank { "Jugador #${tp.player.id}" }
            holder.tvUid.text       = tp.player.nfcUid ?: "Sin NFC"
            holder.tvVictories.text = "V: ${tp.victorias}  D: ${tp.derrotas}"
            holder.tvExtra.text     = "PR: ${"%.4f".format(tp.puntosResistencia)}" +
                if (!tp.activo) "  · RETIRADO" else ""
            holder.itemView.setOnLongClickListener {
                if (estado == "EN_CURSO") onLongClick(tp)
                true
            }
        }

        override fun getItemCount() = items.size
    }
}
