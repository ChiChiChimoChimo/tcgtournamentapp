package com.example.buscapelea

import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.buscapelea.viewmodel.StatsViewModel
import com.google.android.material.appbar.MaterialToolbar
import kotlinx.coroutines.launch

class StatsActivity : BaseActivity() {

    private val viewModel: StatsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_stats)

        setSupportActionBar(findViewById<MaterialToolbar>(R.id.toolbar))
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        observeViewModel()
        viewModel.loadStats()
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    findViewById<TextView>(R.id.tvStatTrainerCount).text    = state.trainerCount.toString()
                    findViewById<TextView>(R.id.tvStatTournamentCount).text = state.tournamentCount.toString()
                    findViewById<TextView>(R.id.tvStatVictoriesTotal).text  = state.totalVictories.toString()
                    findViewById<TextView>(R.id.tvStatMostActive).text      = state.mostActivePlayer

                    state.error?.let { err ->
                        Toast.makeText(this@StatsActivity, "Error: $err", Toast.LENGTH_LONG).show()
                        viewModel.clearError()
                    }
                }
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
