package com.example.buscapelea.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.buscapelea.R
import com.example.buscapelea.data.db.entities.TrainerEntity

class TrainerAdapter(
    private var trainers: List<TrainerEntity>,
    private val onLongClick: (TrainerEntity) -> Unit
) : RecyclerView.Adapter<TrainerAdapter.TrainerViewHolder>() {

    inner class TrainerViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView        = view.findViewById(R.id.tvTrainerName)
        val tvUid: TextView         = view.findViewById(R.id.tvTrainerUid)
        val tvVictories: TextView   = view.findViewById(R.id.tvTrainerVictories)
        val tvTournaments: TextView = view.findViewById(R.id.tvTrainerTournaments)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TrainerViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_trainer, parent, false)
        return TrainerViewHolder(view)
    }

    override fun onBindViewHolder(holder: TrainerViewHolder, position: Int) {
        val t = trainers[position]
        holder.tvName.text        = t.name
        holder.tvUid.text         = t.nfcUid
        holder.tvVictories.text   = "Victorias: ${t.victories}"
        holder.tvTournaments.text = "Torneos: ${t.tournamentsPlayed}"
        holder.itemView.setOnLongClickListener { onLongClick(t); true }
    }

    override fun getItemCount() = trainers.size

    fun updateData(newList: List<TrainerEntity>) {
        trainers = newList
        notifyDataSetChanged()
    }
}
