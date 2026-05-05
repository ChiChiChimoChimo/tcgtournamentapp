package com.example.buscapelea

import com.example.buscapelea.BaseActivity

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.buscapelea.api.ApiClient
import com.example.buscapelea.api.models.MatchResponse
import com.example.buscapelea.api.models.TournamentPlayerResponse
import com.example.buscapelea.api.userBearerToken
import com.example.buscapelea.repository.PlayerRepository
import com.example.buscapelea.repository.TournamentRepository
import com.google.android.material.appbar.MaterialToolbar
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

class TournamentHistoryDetailActivity : BaseActivity() {

    companion object {
        const val EXTRA_TOURNAMENT_ID      = "tournamentId"
        const val EXTRA_TOURNAMENT_NAME    = "tournamentName"
        const val EXTRA_FECHA_INICIO       = "fechaInicio"
        const val EXTRA_FORMATO            = "formato"
        const val EXTRA_RONDAS_TOTALES     = "rondasTotales"
        const val EXTRA_VICTORIAS          = "victorias"
        const val EXTRA_EMPATES            = "empates"
        const val EXTRA_DERROTAS           = "derrotas"
        const val EXTRA_PR                 = "pr"
        const val EXTRA_RANK               = "rank"
        const val EXTRA_MY_ID              = "myId"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tournament_history_detail)

        val tournamentId   = intent.getLongExtra(EXTRA_TOURNAMENT_ID, -1L)
        val tournamentName = intent.getStringExtra(EXTRA_TOURNAMENT_NAME) ?: "Torneo"
        val fechaInicio    = intent.getStringExtra(EXTRA_FECHA_INICIO) ?: ""
        val formato        = intent.getStringExtra(EXTRA_FORMATO) ?: ""
        val rondasTotales  = intent.getIntExtra(EXTRA_RONDAS_TOTALES, 0)
        val victorias      = intent.getIntExtra(EXTRA_VICTORIAS, 0)
        val empates        = intent.getIntExtra(EXTRA_EMPATES, 0)
        val derrotas       = intent.getIntExtra(EXTRA_DERROTAS, 0)
        val pr             = intent.getDoubleExtra(EXTRA_PR, 0.0)
        val rank           = intent.getIntExtra(EXTRA_RANK, 0)
        val myId           = intent.getLongExtra(EXTRA_MY_ID, -1L)

        // Toolbar con título y botón atrás
        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        toolbar.title = tournamentName
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        // Datos estáticos del resumen (ya los tenemos desde el intent)
        val dateFormatted = fechaInicio.take(10)   // "2024-03-15T..." → "2024-03-15"
        findViewById<TextView>(R.id.tvDetailDate).text         = dateFormatted
        findViewById<TextView>(R.id.tvDetailFormatRounds).text = "$formato · $rondasTotales rondas"
        findViewById<TextView>(R.id.tvDetailVictorias).text    = victorias.toString()
        findViewById<TextView>(R.id.tvDetailEmpates).text      = empates.toString()
        findViewById<TextView>(R.id.tvDetailDerrotas).text     = derrotas.toString()
        findViewById<TextView>(R.id.tvDetailPr).text           = "%.4f".format(pr)

        val tvRank = findViewById<TextView>(R.id.tvDetailRank)
        tvRank.text = if (rank > 0) "#$rank" else "—"

        // Cargar standings + partidas de forma asíncrona
        if (tournamentId != -1L) {
            val repo       = TournamentRepository(ApiClient.getService(this)) { userBearerToken() }
            val playerRepo = PlayerRepository(ApiClient.getService(this)) { userBearerToken() }

            lifecycleScope.launch {
                val standingsDeferred = async { runCatching { repo.getStandings(tournamentId).body() ?: emptyList<TournamentPlayerResponse>() }.getOrElse { emptyList() } }
                val matchesDeferred   = async { runCatching { playerRepo.getMatches(myId, tournamentId).body() ?: emptyList<MatchResponse>() }.getOrElse { emptyList() } }

                val standings = standingsDeferred.await()
                val matches   = matchesDeferred.await()

                // Actualizar rank desde standings si era 0
                if (rank == 0 && standings.isNotEmpty()) {
                    val computedRank = standings.indexOfFirst { it.player.id == myId } + 1
                    if (computedRank > 0) tvRank.text = "#$computedRank"
                }

                // Standings RecyclerView
                val rvStandings = findViewById<RecyclerView>(R.id.rvDetailStandings)
                rvStandings.layoutManager = LinearLayoutManager(this@TournamentHistoryDetailActivity)
                rvStandings.adapter = StandingsAdapter(standings, myId)

                // Mis partidas RecyclerView
                val rvMatches = findViewById<RecyclerView>(R.id.rvDetailMatches)
                val tvEmpty   = findViewById<TextView>(R.id.tvDetailMatchesEmpty)

                if (matches.isEmpty()) {
                    tvEmpty.visibility  = View.VISIBLE
                    rvMatches.visibility = View.GONE
                } else {
                    tvEmpty.visibility  = View.GONE
                    rvMatches.visibility = View.VISIBLE
                    rvMatches.layoutManager = LinearLayoutManager(this@TournamentHistoryDetailActivity)
                    rvMatches.adapter = MatchAdapter(matches, myId)
                }
            }
        }
    }

    // ── Standings adapter ──────────────────────────────────────────────────────

    private inner class StandingsAdapter(
        private val items: List<TournamentPlayerResponse>,
        private val myId: Long
    ) : RecyclerView.Adapter<StandingsAdapter.VH>() {

        inner class VH(val view: View) : RecyclerView.ViewHolder(view) {
            val tvPos:    TextView = view.findViewById(R.id.tvStandingPos)
            val tvName:   TextView = view.findViewById(R.id.tvStandingName)
            val tvRecord: TextView = view.findViewById(R.id.tvStandingRecord)
            val tvPr:     TextView = view.findViewById(R.id.tvStandingPr)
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
            holder.tvPlaying.visibility = View.GONE

            val highlight = if (isMe) getColor(R.color.dex_yellow) else getColor(R.color.pokeball_white)
            holder.tvName.setTextColor(highlight)
            holder.tvPos.setTextColor(highlight)
            holder.view.setBackgroundColor(
                if (isMe) getColor(R.color.dex_card) else android.graphics.Color.TRANSPARENT
            )
        }

        override fun getItemCount() = items.size
    }

    // ── Match history adapter ──────────────────────────────────────────────────

    private inner class MatchAdapter(
        private val items: List<MatchResponse>,
        private val myId: Long
    ) : RecyclerView.Adapter<MatchAdapter.VH>() {

        inner class VH(val view: View) : RecyclerView.ViewHolder(view) {
            val tvResult: TextView = view.findViewById(R.id.tvMatchResult)
            val tvRival:  TextView = view.findViewById(R.id.tvMatchRival)
            val tvScore:  TextView = view.findViewById(R.id.tvMatchScore)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            VH(LayoutInflater.from(parent.context).inflate(R.layout.item_match_history, parent, false))

        override fun onBindViewHolder(holder: VH, position: Int) {
            val match = items[position]

            if (match.tipo == "BYE") {
                holder.tvResult.text = "BYE"
                holder.tvResult.setBackgroundResource(R.drawable.badge_estado)
                holder.tvRival.text  = "Victoria automática"
                holder.tvScore.text  = ""
                return
            }

            val rival = if (match.player1.id == myId) match.player2 else match.player1
            holder.tvRival.text = "vs ${rival.nombre.ifBlank { "Jugador #${rival.id}" }}"

            val (resultText, resultColor) = when {
                match.tipo == "EMPATE"          -> "EMPATE"  to getColor(R.color.dex_yellow)
                match.winner == null            -> "PEND."   to getColor(R.color.dex_text_secondary)
                match.winner.id == myId         -> "VICTORIA" to getColor(R.color.dex_green)
                else                            -> "DERROTA" to getColor(R.color.pokeball_red)
            }
            holder.tvResult.text = resultText
            holder.tvResult.setTextColor(getColor(R.color.pokeball_white))
            holder.tvResult.backgroundTintList = android.content.res.ColorStateList.valueOf(resultColor)

            val score = if (match.juegosPlayer1 != null && match.juegosPlayer2 != null) {
                val myG    = if (match.player1.id == myId) match.juegosPlayer1 else match.juegosPlayer2
                val rivalG = if (match.player1.id == myId) match.juegosPlayer2 else match.juegosPlayer1
                "$myG - $rivalG"
            } else ""
            holder.tvScore.text = score
        }

        override fun getItemCount() = items.size
    }
}
