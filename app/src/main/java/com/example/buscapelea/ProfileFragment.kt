package com.example.buscapelea

import android.graphics.Matrix
import com.github.penfeizhou.animation.apng.APNGDrawable
import com.github.penfeizhou.animation.loader.AssetStreamLoader
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.buscapelea.adapter.AchievementAdapter
import com.example.buscapelea.api.getUserId
import com.example.buscapelea.viewmodel.ProfileViewModel
import com.google.android.material.switchmaterial.SwitchMaterial
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {

    private val viewModel: ProfileViewModel by viewModels()
    private lateinit var ivSprite: ImageView
    private lateinit var achievementAdapter: AchievementAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.activity_profile, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        ivSprite = view.findViewById(R.id.pfp)

        val ctx        = requireContext()
        val sharedPref = ctx.getSharedPreferences("loginPrefs", android.content.Context.MODE_PRIVATE)
        val playerId   = ctx.getUserId()

        // RecyclerView horizontal de logros
        achievementAdapter = AchievementAdapter()
        view.findViewById<RecyclerView>(R.id.rvAchievements).apply {
            layoutManager = LinearLayoutManager(ctx, LinearLayoutManager.HORIZONTAL, false)
            adapter = achievementAdapter
        }

        view.findViewById<SwitchMaterial>(R.id.tvRememberSwitch).apply {
            isChecked = sharedPref.getBoolean("remember_login", false)
            setOnCheckedChangeListener { _, checked ->
                sharedPref.edit().putBoolean("remember_login", checked).apply()
            }
        }

        playSpriteAnimation()
        observeViewModel(view)
        if (playerId > 0) viewModel.loadData(playerId)
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden) {
            val pid = requireContext().getUserId()
            if (pid > 0) viewModel.loadData(pid)
            playSpriteAnimation()
        }
    }

    private fun playSpriteAnimation() {
        val context = context ?: return
        val sharedPref = context.getSharedPreferences("loginPrefs", android.content.Context.MODE_PRIVATE)
        // Prioridad: caché local (SharedPreferences) > BD > primer asset disponible
        val spriteName = sharedPref.getString("profile_sprite", null)
            ?: viewModel.uiState.value.player?.sprite  // sprite guardado en el servidor
            ?: context.assets.list("")?.firstOrNull { it.endsWith(".gif") || it.endsWith(".png") }
            ?: return

        val apngDrawable = APNGDrawable(AssetStreamLoader(context, spriteName))
        apngDrawable.setLoopLimit(1)
        ivSprite.setImageDrawable(apngDrawable)
        ivSprite.post { applyMatrix() }
    }

    private fun applyMatrix() {
        val drawable = ivSprite.drawable ?: return
        val dw = drawable.intrinsicWidth.takeIf  { it > 0 } ?: return
        val dh = drawable.intrinsicHeight.takeIf { it > 0 } ?: return

        val maxHeightPx = (160 * resources.displayMetrics.density).toInt()
        val scale = (maxHeightPx / dh).coerceAtLeast(1)

        ivSprite.updateLayoutParams {
            width  = dw * scale
            height = dh * scale
        }
        val matrix = Matrix()
        matrix.setScale(scale.toFloat(), scale.toFloat())
        ivSprite.scaleType = ImageView.ScaleType.MATRIX
        ivSprite.imageMatrix = matrix
    }

    private fun observeViewModel(view: View) {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    if (!isAdded) return@collect

                    state.player?.let { p ->
                        view.findViewById<TextView>(R.id.tvUserEmail).text = p.email
                    }
                    val playerId = requireContext().getUserId()
                    view.findViewById<TextView>(R.id.tvUserName).text =
                        (state.player?.nombre ?: "").uppercase().ifBlank { "ENTRENADOR" }
                    view.findViewById<TextView>(R.id.tvPlayerId).text =
                        if (playerId > 0) "No.%03d".format(playerId) else "No.—"

                    view.findViewById<TextView>(R.id.tvVictorias).text = state.myStanding?.victorias?.toString() ?: "0"
                    view.findViewById<TextView>(R.id.tvDerrotas).text  = state.myStanding?.derrotas?.toString()  ?: "0"
                    view.findViewById<TextView>(R.id.tvRanking).text   =
                        if (state.myRank >= 0) "#${state.myRank + 1}" else "#—"

                    state.tournament?.let { t ->
                        view.findViewById<TextView>(R.id.tvTorneoNombre).text = t.nombre
                        view.findViewById<TextView>(R.id.tvTorneoEstado).text = when (t.estado) {
                            "ABIERTO"    -> "Inscripciones abiertas"
                            "EN_CURSO"   -> "En curso · ${t.rondasTotales} rondas"
                            "FINALIZADO" -> "Finalizado"
                            else         -> t.estado
                        }
                    }

                    // Logros: actualizar adapter y mostrar/ocultar estado vacío
                    achievementAdapter.submitList(state.achievements)
                    val rvAchievements = view.findViewById<RecyclerView>(R.id.rvAchievements)
                    val tvEmpty = view.findViewById<TextView>(R.id.tvAchievementsEmpty)
                    if (state.achievements.isEmpty()) {
                        rvAchievements.visibility = View.GONE
                        tvEmpty.visibility = View.VISIBLE
                    } else {
                        rvAchievements.visibility = View.VISIBLE
                        tvEmpty.visibility = View.GONE
                    }
                }
            }
        }
    }
}
