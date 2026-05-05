package com.example.buscapelea.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.buscapelea.R
import com.example.buscapelea.data.db.entities.TournamentEntity

class TournamentAdapter(
    private var tournaments: List<TournamentEntity>,
    private var participantCounts: Map<Long, Int> = emptyMap(),
    private val onItemClick: (TournamentEntity) -> Unit,
    private val onLongClick: (TournamentEntity) -> Unit
) : RecyclerView.Adapter<TournamentAdapter.TournamentViewHolder>() {

    inner class TournamentViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView             = view.findViewById(R.id.tvTournamentName)
        val tvDate: TextView             = view.findViewById(R.id.tvTournamentDate)
        val tvParticipantCount: TextView = view.findViewById(R.id.tvParticipantCount)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TournamentViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_tournament, parent, false)
        return TournamentViewHolder(view)
    }

    override fun onBindViewHolder(holder: TournamentViewHolder, position: Int) {
        val t = tournaments[position]
        val count = participantCounts[t.id] ?: 0
        holder.tvName.text             = t.name
        holder.tvDate.text             = t.date
        holder.tvParticipantCount.text = "$count participantes"
        holder.itemView.setOnClickListener { onItemClick(t) }
        holder.itemView.setOnLongClickListener { onLongClick(t); true }
    }

    override fun getItemCount() = tournaments.size

    fun updateData(newList: List<TournamentEntity>, counts: Map<Long, Int>) {
        tournaments = newList
        participantCounts = counts
        notifyDataSetChanged()
    }
}
