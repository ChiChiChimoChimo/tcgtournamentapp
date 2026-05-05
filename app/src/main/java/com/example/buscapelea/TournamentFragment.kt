package com.example.buscapelea

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.buscapelea.api.ApiClient
import com.example.buscapelea.api.models.CurrentRoundResponse
import com.example.buscapelea.api.models.TournamentPlayerResponse
import com.example.buscapelea.api.userBearerToken
import com.example.buscapelea.repository.PlayerRepository
import com.example.buscapelea.viewmodel.HistoryEntry
import com.example.buscapelea.viewmodel.TournamentUiState
import com.example.buscapelea.viewmodel.TournamentViewModel
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class TournamentFragment : Fragment() {

    // Compartido con HomeActivity para recibir eventos NFC
    private val viewModel: TournamentViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.fragment_tournament, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        observeViewModel(view)
    }

    private fun observeViewModel(view: View) {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    render(view, state)

                    state.confirmReport?.let { data ->
                        MaterialAlertDialogBuilder(requireContext())
                            .setTitle("Reportar victoria")
                            .setMessage("¿Has ganado contra ${data.opponentName}?")
                            .setPositiveButton("Sí, he ganado") { _, _ ->
                                viewModel.reportResult(data.nfcUidPerdedor, data.roundId)
                                Snackbar.make(view, "Resultado reportado", Snackbar.LENGTH_SHORT).show()
                            }
                            .setNegativeButton("Cancelar") { _, _ -> viewModel.dismissConfirmDialog() }
                            .setOnCancelListener { viewModel.dismissConfirmDialog() }
                            .show()
                    }

                    state.error?.let { err ->
                        Snackbar.make(view, err, Snackbar.LENGTH_LONG).show()
                        viewModel.clearError()
                    }
                }
            }
        }
    }

    private fun render(view: View, state: TournamentUiState) {
        if (!isAdded) return
        val tournament  = state.tournament
        val historyMode = tournament == null || tournament.estado == "FINALIZADO"

        // ── Info del torneo ────────────────────────────────────────────────────
        if (tournament != null) {
            view.findViewById<TextView>(R.id.tvTorneoNombre).text = tournament.nombre
            view.findViewById<TextView>(R.id.tvTorneoEstado).text = when (tournament.estado) {
                "ABIERTO"    -> "ABIERTO"
                "EN_CURSO"   -> "EN CURSO"
                "FINALIZADO" -> "FINALIZADO"
                else         -> tournament.estado
            }
            view.findViewById<TextView>(R.id.tvTorneoFormato).text = "· ${tournament.formato}"
            view.findViewById<TextView>(R.id.tvTorneoRonda).text = when {
                state.currentRound != null && state.currentRound.roundNumber > 0 ->
                    "Ronda ${state.currentRound.roundNumber}/${tournament.rondasTotales}"
                tournament.estado == "ABIERTO" -> "Inscripciones abiertas"
                else -> ""
            }
        } else {
            view.findViewById<TextView>(R.id.tvTorneoNombre).text  = "Sin torneo activo"
            view.findViewById<TextView>(R.id.tvTorneoEstado).text  = ""
            view.findViewById<TextView>(R.id.tvTorneoRonda).text   = ""
            view.findViewById<TextView>(R.id.tvTorneoFormato).text = ""
        }

        // ── Sección torneo activo vs historial ────────────────────────────────
        val cardRival       = view.findViewById<MaterialCardView>(R.id.cardRival)
        val tvStandingsLabel = view.findViewById<TextView>(R.id.tvStandingsLabel)
        val rvStandings     = view.findViewById<RecyclerView>(R.id.rvStandings)
        val layoutHistory   = view.findViewById<LinearLayout>(R.id.layoutHistory)

        if (historyMode) {
            cardRival.visibility       = View.GONE
            tvStandingsLabel.visibility = View.GONE
            rvStandings.visibility     = View.GONE
            layoutHistory.visibility   = View.VISIBLE
            renderHistory(view, state)
        } else {
            cardRival.visibility       = View.VISIBLE
            tvStandingsLabel.visibility = View.VISIBLE
            rvStandings.visibility     = View.VISIBLE
            layoutHistory.visibility   = View.GONE
            renderRival(view, state, cardRival)
            rvStandings.layoutManager = rvStandings.layoutManager ?: LinearLayoutManager(requireContext())
            rvStandings.adapter = StandingsAdapter(
                items         = state.standings,
                myId          = state.myId,
                currentRound  = state.currentRound,
                tournamentId  = state.tournament?.id,
                onPlayerClick = { tp -> showPlayerHistory(tp, state.tournament?.id) }
            )
        }
    }

    private fun renderRival(view: View, state: TournamentUiState, cardRival: MaterialCardView) {
        val tournament = state.tournament ?: return
        val myMatch = state.currentRound?.matches?.firstOrNull {
            it.player1.id == state.myId || it.player2.id == state.myId
        }
        when {
            tournament.estado == "ABIERTO" -> {
                view.findViewById<TextView>(R.id.tvRivalNombre).text = "Torneo no iniciado"
                view.findViewById<TextView>(R.id.tvRivalRecord).text = "Espera a que el admin inicie el torneo"
            }
            myMatch == null -> {
                view.findViewById<TextView>(R.id.tvRivalNombre).text = "Sin enfrentamiento"
                view.findViewById<TextView>(R.id.tvRivalRecord).text = "No estás inscrito o tienes un bye"
            }
            myMatch.tipo == "BYE" -> {
                view.findViewById<TextView>(R.id.tvRivalNombre).text = "BYE"
                view.findViewById<TextView>(R.id.tvRivalRecord).text = "Tienes un bye esta ronda. Victoria automática."
            }
            else -> {
                val rival         = if (myMatch.player1.id == state.myId) myMatch.player2 else myMatch.player1
                val rivalStanding = state.standings.firstOrNull { it.player.id == rival.id }
                view.findViewById<TextView>(R.id.tvRivalNombre).text = rival.nombre
                view.findViewById<TextView>(R.id.tvRivalRecord).text =
                    if (rivalStanding != null)
                        "V: ${rivalStanding.victorias}  D: ${rivalStanding.derrotas}  ·  PR: ${"%.4f".format(rivalStanding.puntosResistencia)}"
                    else ""
            }
        }
    }

    private fun renderHistory(view: View, state: TournamentUiState) {
        val rvHistory  = view.findViewById<RecyclerView>(R.id.rvHistory)
        val tvEmpty    = view.findViewById<TextView>(R.id.tvHistoryEmpty)

        if (state.myHistory.isEmpty()) {
            tvEmpty.visibility   = View.VISIBLE
            rvHistory.visibility = View.GONE
            return
        }

        tvEmpty.visibility   = View.GONE
        rvHistory.visibility = View.VISIBLE
        rvHistory.layoutManager = rvHistory.layoutManager ?: LinearLayoutManager(requireContext())
        rvHistory.adapter = HistoryAdapter(state.myHistory, state.myId)
    }

    /**
     * Muestra un diálogo con el historial de torneos del jugador y sus partidas en el torneo actual.
     * Hace las llamadas de red en el scope del fragmento para evitar fugas de contexto.
     */
    private fun showPlayerHistory(tp: TournamentPlayerResponse, tournamentId: Long?) {
        val ctx = context ?: return
        val playerRepo = PlayerRepository(ApiClient.getService(ctx)) { ctx.userBearerToken() }

        viewLifecycleOwner.lifecycleScope.launch {
            // Obtener historial de torneos y partidas del torneo actual en paralelo
            val participations = runCatching {
                playerRepo.getTournamentParticipations(tp.player.id).body() ?: emptyList()
            }.getOrElse { emptyList() }

            val currentMatches = if (tournamentId != null) {
                runCatching {
                    playerRepo.getMatches(tp.player.id, tournamentId).body() ?: emptyList()
                }.getOrElse { emptyList() }
            } else emptyList()

            if (!isAdded) return@launch

            val sb = StringBuilder()

            // ── Sección: torneos ────────────────────────────────────────────────
            if (participations.isNotEmpty()) {
                sb.appendLine("── Torneos participados ──")
                participations.forEach { part ->
                    val estado = when (part.tournament.estado) {
                        "FINALIZADO" -> "✓ Finalizado"
                        "EN_CURSO"   -> "▶ En curso"
                        else         -> part.tournament.estado
                    }
                    sb.appendLine(part.tournament.nombre)
                    sb.appendLine("   $estado  ·  ${part.victorias}V ${part.empates}E ${part.derrotas}D")
                    sb.appendLine("   PR: ${"%.4f".format(part.puntosResistencia)}")
                    sb.appendLine()
                }
            }

            // ── Sección: partidas en el torneo actual ────────────────────────────
            val partidas = currentMatches.filter { it.tipo != "BYE" }
            val byes     = currentMatches.count  { it.tipo == "BYE" }
            if (partidas.isNotEmpty() || byes > 0) {
                sb.appendLine("── Partidas (torneo actual) ──")
                val playerId = tp.player.id
                partidas.forEach { match ->
                    val rival = if (match.player1.id == playerId) match.player2 else match.player1
                    val resultado = when {
                        match.tipo == "EMPATE"               -> "Empate"
                        match.winner == null                 -> "Pendiente"
                        match.winner.id == playerId          -> "Victoria"
                        else                                 -> "Derrota"
                    }
                    val marcador = if (match.juegosPlayer1 != null && match.juegosPlayer2 != null) {
                        val myG    = if (match.player1.id == playerId) match.juegosPlayer1 else match.juegosPlayer2
                        val rivalG = if (match.player1.id == playerId) match.juegosPlayer2 else match.juegosPlayer1
                        " ($myG-$rivalG)"
                    } else ""
                    sb.appendLine("vs ${rival.nombre.ifBlank { "Jugador" }}: $resultado$marcador")
                }
                if (byes > 0) sb.appendLine("Bye: $byes victoria(s) automática(s)")
            }

            val mensaje = if (sb.isEmpty()) "Sin historial registrado" else sb.toString().trimEnd()

            MaterialAlertDialogBuilder(ctx)
                .setTitle(tp.player.nombre.ifBlank { "Jugador #${tp.player.id}" })
                .setMessage(mensaje)
                .setPositiveButton("Cerrar", null)
                .show()
        }
    }

    inner class StandingsAdapter(
        private val items:        List<TournamentPlayerResponse>,
        private val myId:         Long,
        private val currentRound: CurrentRoundResponse?,
        private val tournamentId: Long?,
        private val onPlayerClick: (TournamentPlayerResponse) -> Unit
    ) : RecyclerView.Adapter<StandingsAdapter.VH>() {

        inner class VH(val view: View) : RecyclerView.ViewHolder(view) {
            val tvPos:     TextView = view.findViewById(R.id.tvStandingPos)
            val tvName:    TextView = view.findViewById(R.id.tvStandingName)
            val tvRecord:  TextView = view.findViewById(R.id.tvStandingRecord)
            val tvPr:      TextView = view.findViewById(R.id.tvStandingPr)
            val tvPlaying: TextView = view.findViewById(R.id.tvStandingPlaying)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            VH(LayoutInflater.from(parent.context).inflate(R.layout.item_standing, parent, false))

        override fun onBindViewHolder(holder: VH, position: Int) {
            val tp   = items[position]
            val isMe = tp.player.id == myId

            holder.tvPos.text    = "#${position + 1}"
            holder.tvName.text   = tp.player.nombre.ifBlank { "Jugador #${tp.player.id}" }
            holder.tvRecord.text = "${tp.victorias}V - ${tp.derrotas}D"
            holder.tvPr.text     = "PR: ${"%.4f".format(tp.puntosResistencia)}"

            // Mostrar "▶ Jugando" si el jugador tiene una partida activa sin reportar
            val isPlaying = currentRound?.matches?.any { match ->
                (match.player1.id == tp.player.id || match.player2.id == tp.player.id) &&
                match.winner == null &&
                match.tipo != "BYE" &&
                match.tipo != "EMPATE"
            } == true
            holder.tvPlaying.visibility = if (isPlaying) View.VISIBLE else View.GONE

            // Abrir historial al tocar la fila
            holder.view.setOnClickListener { onPlayerClick(tp) }

            val highlightColor = if (isMe) requireContext().getColor(R.color.dex_yellow)
                                 else requireContext().getColor(R.color.pokeball_white)
            holder.tvName.setTextColor(highlightColor)
            holder.tvPos.setTextColor(highlightColor)
            holder.view.setBackgroundColor(
                if (isMe) requireContext().getColor(R.color.dex_card)
                else android.graphics.Color.TRANSPARENT
            )
        }

        override fun getItemCount() = items.size
    }

    inner class HistoryAdapter(
        private val items: List<HistoryEntry>,
        private val myId: Long
    ) : RecyclerView.Adapter<HistoryAdapter.VH>() {

        inner class VH(val view: View) : RecyclerView.ViewHolder(view) {
            val tvName:   TextView = view.findViewById(R.id.tvHistoryTournamentName)
            val tvDate:   TextView = view.findViewById(R.id.tvHistoryDate)
            val tvFormat: TextView = view.findViewById(R.id.tvHistoryFormat)
            val tvRecord: TextView = view.findViewById(R.id.tvHistoryRecord)
            val tvRank:   TextView = view.findViewById(R.id.tvHistoryRank)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            VH(LayoutInflater.from(parent.context).inflate(R.layout.item_history_tournament, parent, false))

        override fun onBindViewHolder(holder: VH, position: Int) {
            val entry = items[position]
            val part  = entry.participation
            val t     = part.tournament

            holder.tvName.text   = t.nombre
            holder.tvDate.text   = t.fechaInicio.take(10)
            holder.tvFormat.text = "· ${t.formato} · ${t.rondasTotales}R"
            holder.tvRecord.text = buildString {
                append("${part.victorias}V")
                if (part.empates > 0) append(" ${part.empates}E")
                append(" ${part.derrotas}D")
                append("  ·  PR: ${"%.4f".format(part.puntosResistencia)}")
            }
            holder.tvRank.text = if (entry.rank > 0) "#${entry.rank}" else "—"

            holder.view.setOnClickListener {
                val intent = Intent(requireContext(), TournamentHistoryDetailActivity::class.java).apply {
                    putExtra(TournamentHistoryDetailActivity.EXTRA_TOURNAMENT_ID,   t.id)
                    putExtra(TournamentHistoryDetailActivity.EXTRA_TOURNAMENT_NAME, t.nombre)
                    putExtra(TournamentHistoryDetailActivity.EXTRA_FECHA_INICIO,    t.fechaInicio)
                    putExtra(TournamentHistoryDetailActivity.EXTRA_FORMATO,         t.formato)
                    putExtra(TournamentHistoryDetailActivity.EXTRA_RONDAS_TOTALES,  t.rondasTotales)
                    putExtra(TournamentHistoryDetailActivity.EXTRA_VICTORIAS,       part.victorias)
                    putExtra(TournamentHistoryDetailActivity.EXTRA_EMPATES,         part.empates)
                    putExtra(TournamentHistoryDetailActivity.EXTRA_DERROTAS,        part.derrotas)
                    putExtra(TournamentHistoryDetailActivity.EXTRA_PR,              part.puntosResistencia)
                    putExtra(TournamentHistoryDetailActivity.EXTRA_RANK,            entry.rank)
                    putExtra(TournamentHistoryDetailActivity.EXTRA_MY_ID,           myId)
                }
                startActivity(intent)
            }
        }

        override fun getItemCount() = items.size
    }
}
