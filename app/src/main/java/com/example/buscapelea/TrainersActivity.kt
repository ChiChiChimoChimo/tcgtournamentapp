package com.example.buscapelea

import com.example.buscapelea.BaseActivity

import android.app.PendingIntent
import android.content.Intent
import android.content.IntentFilter
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Build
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
import com.example.buscapelea.api.models.PlayerResponse
import com.example.buscapelea.api.models.TournamentPlayerResponse
import com.example.buscapelea.util.NfcUtils
import com.example.buscapelea.viewmodel.TrainersViewModel
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TrainersActivity : BaseActivity() {

    private val viewModel: TrainersViewModel by viewModels()

    private var nfcAdapter: NfcAdapter? = null
    private var pendingIntent: PendingIntent? = null
    private var lastTag: Tag? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_trainers)

        setSupportActionBar(findViewById<MaterialToolbar>(R.id.toolbar))
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        setupNfc()
        observeViewModel()
        viewModel.loadData()

        findViewById<FloatingActionButton>(R.id.fabAddTrainer).setOnClickListener {
            showProvisionDialog()
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    supportActionBar?.title =
                        if (state.tournamentName != null) "Jugadores — ${state.tournamentName}"
                        else "Jugadores"

                    setupRecyclerView(state.players, state.standings)

                    // Escribir token en la tarjeta tras provisioning exitoso
                    if (state.pendingNfcToken != null) {
                        val tag = lastTag
                        viewModel.clearPendingNfcToken()
                        if (tag != null) {
                            writeTokenToTag(tag, state.pendingNfcToken, isRewrite = false)
                        } else {
                            showSnackbar("Jugador creado, pero la tarjeta ya se alejó — vuelve a acercarla para escribir")
                        }
                    }

                    state.message?.let { msg ->
                        showSnackbar(msg)
                        viewModel.clearMessage()
                    }
                    state.error?.let { err ->
                        Toast.makeText(this@TrainersActivity, err, Toast.LENGTH_LONG).show()
                        viewModel.clearError()
                    }
                }
            }
        }
    }

    private fun writeTokenToTag(tag: Tag, token: String, isRewrite: Boolean) {
        lifecycleScope.launch {
            val error = withContext(Dispatchers.IO) {
                NfcUtils.writeNdefToken(tag, token)
            }
            if (error == null) {
                lastTag = null
                if (isRewrite) {
                    viewModel.clearRewriteState()
                    showSnackbar("Tarjeta reescrita correctamente")
                } else {
                    showSnackbar("Tarjeta NFC escrita correctamente")
                }
            } else {
                showSnackbar("Error al escribir tarjeta: $error")
                if (isRewrite) {
                    showSnackbar("Acerca la tarjeta de nuevo para reintentar")
                }
            }
        }
    }

    private fun showSnackbar(msg: String) {
        Snackbar.make(findViewById(android.R.id.content), msg, Snackbar.LENGTH_LONG).show()
    }

    private fun setupRecyclerView(
        players: List<PlayerResponse>,
        standings: List<TournamentPlayerResponse>
    ) {
        val standingsMap = standings.associateBy { it.player.id }
        val rv           = findViewById<RecyclerView>(R.id.rvTrainers)
        rv.layoutManager = rv.layoutManager ?: LinearLayoutManager(this)
        rv.adapter = PlayersAdapter(players, standingsMap) { p -> showPlayerOptions(p, standingsMap[p.id]) }
    }

    inner class PlayersAdapter(
        private val items: List<PlayerResponse>,
        private val standingsMap: Map<Long, TournamentPlayerResponse>,
        private val onLongClick: (PlayerResponse) -> Unit
    ) : RecyclerView.Adapter<PlayersAdapter.VH>() {

        inner class VH(view: View) : RecyclerView.ViewHolder(view) {
            val tvName: TextView        = view.findViewById(R.id.tvTrainerName)
            val tvUid: TextView         = view.findViewById(R.id.tvTrainerUid)
            val tvVictories: TextView   = view.findViewById(R.id.tvTrainerVictories)
            val tvTournaments: TextView = view.findViewById(R.id.tvTrainerTournaments)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val view = layoutInflater.inflate(R.layout.item_trainer, parent, false)
            return VH(view)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val p  = items[position]
            val tp = standingsMap[p.id]
            holder.tvName.text      = if (p.nombre.isBlank()) "(Sin configurar)" else p.nombre
            holder.tvUid.text       = p.nfcUid ?: "Sin NFC"
            holder.tvVictories.text = if (tp != null) "V: ${tp.victorias}  D: ${tp.derrotas}" else "Sin torneo"
            holder.tvTournaments.text = if (tp != null) "PR: ${"%.2f".format(tp.puntosResistencia)}"
                                        else if (!p.cuentaConfigurada) "Cuenta pendiente" else ""
            holder.itemView.setOnLongClickListener { onLongClick(p); true }
        }

        override fun getItemCount() = items.size
    }

    private fun showProvisionDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Provisionar jugador")
            .setMessage("Acerca la tarjeta NFC del nuevo jugador para registrarla en el sistema.")
            .setPositiveButton("Listo para escanear") { _, _ ->
                viewModel.setAwaitingNfc(true)
                showSnackbar("Acerca ahora la tarjeta NFC del jugador")
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun showPlayerOptions(p: PlayerResponse, tp: TournamentPlayerResponse?) {
        val nombre  = p.nombre.ifBlank { "Jugador #${p.id}" }
        val options = buildList {
            add("Ver detalles")
            if (p.nfcUid != null) add("Reescribir tarjeta NFC")
            if (tp != null && viewModel.uiState.value.tournamentId != -1L) add("Retirar del torneo")
        }.toTypedArray()

        MaterialAlertDialogBuilder(this)
            .setTitle(nombre)
            .setItems(options) { _, which ->
                when (options[which]) {
                    "Ver detalles"         -> showPlayerDetails(p, tp)
                    "Reescribir tarjeta NFC" -> confirmRewrite(p)
                    "Retirar del torneo"   -> confirmRetire(p)
                }
            }
            .show()
    }

    private fun confirmRewrite(p: PlayerResponse) {
        val nombre = p.nombre.ifBlank { "Jugador #${p.id}" }
        MaterialAlertDialogBuilder(this)
            .setTitle("Reescribir tarjeta")
            .setMessage("¿Reescribir la tarjeta NFC de $nombre?\n\nAcerca la tarjeta nueva o de reemplazo cuando se indique.")
            .setPositiveButton("Continuar") { _, _ ->
                viewModel.startRewrite(p.id)
                showSnackbar("Acerca la tarjeta NFC de reemplazo para $nombre")
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun showPlayerDetails(p: PlayerResponse, tp: TournamentPlayerResponse?) {
        val msg = buildString {
            append("Email: ${p.email}\n")
            append("NFC UID: ${p.nfcUid ?: "Sin asignar"}\n")
            append("Cuenta configurada: ${if (p.cuentaConfigurada) "Sí" else "No"}\n")
            if (tp != null) {
                append("\nEn torneo:\n")
                append("  Victorias: ${tp.victorias}\n  Derrotas: ${tp.derrotas}\n")
                append("  PR: ${"%.4f".format(tp.puntosResistencia)}\n")
                append("  Activo: ${if (tp.activo) "Sí" else "No"}")
            } else append("\nNo inscrito en torneo activo")
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(p.nombre.ifBlank { "Jugador #${p.id}" })
            .setMessage(msg)
            .setPositiveButton("Cerrar", null)
            .show()
    }

    private fun confirmRetire(p: PlayerResponse) {
        val nombre = p.nombre.ifBlank { "Jugador #${p.id}" }
        MaterialAlertDialogBuilder(this)
            .setTitle("Retirar jugador")
            .setMessage("¿Retirar a $nombre del torneo?")
            .setPositiveButton("Retirar") { _, _ -> viewModel.retirePlayer(p.id) }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    // ── NFC ───────────────────────────────────────────────────────────────────

    private fun setupNfc() {
        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        val intent = Intent(this, javaClass).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        pendingIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        else
            PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT)
    }

    override fun onResume() {
        super.onResume()
        nfcAdapter?.enableForegroundDispatch(
            this, pendingIntent,
            arrayOf(IntentFilter(NfcAdapter.ACTION_TAG_DISCOVERED)),
            arrayOf(arrayOf(android.nfc.tech.NfcA::class.java.name))
        )
    }

    override fun onPause() {
        super.onPause()
        nfcAdapter?.disableForegroundDispatch(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action !in listOf(
                NfcAdapter.ACTION_TAG_DISCOVERED,
                NfcAdapter.ACTION_TECH_DISCOVERED,
                NfcAdapter.ACTION_NDEF_DISCOVERED)) return

        val tag: Tag = intent.getParcelableExtra(NfcAdapter.EXTRA_TAG) ?: return
        val state = viewModel.uiState.value

        when {
            state.awaitingNfc -> {
                // Guardar referencia para que observeViewModel() la use al recibir el token
                lastTag = tag
                viewModel.provisionWithNfc(NfcUtils.byteArrayToHexString(tag.id))
            }
            state.awaitingRewrite && state.rewriteToken != null -> {
                writeTokenToTag(tag, state.rewriteToken, isRewrite = true)
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}
