package com.example.buscapelea.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.buscapelea.R
import com.example.buscapelea.data.db.entities.AchievementEntity

/**
 * Adapter horizontal para mostrar logros en el Bento Grid del perfil.
 *
 * Logros desbloqueados: colores normales, muestra fecha de desbloqueo.
 * Logros bloqueados: overlay oscuro visible, texto "BLOQUEADO".
 */
class AchievementAdapter : ListAdapter<AchievementEntity, AchievementAdapter.ViewHolder>(DIFF) {

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<AchievementEntity>() {
            override fun areItemsTheSame(old: AchievementEntity, new: AchievementEntity) =
                old.id == new.id
            override fun areContentsTheSame(old: AchievementEntity, new: AchievementEntity) =
                old == new
        }
    }

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivIcon: ImageView    = view.findViewById(R.id.ivAchievementIcon)
        val tvName: TextView     = view.findViewById(R.id.tvAchievementName)
        val tvDesc: TextView     = view.findViewById(R.id.tvAchievementDescription)
        val tvStatus: TextView   = view.findViewById(R.id.tvAchievementStatus)
        val overlay: View        = view.findViewById(R.id.viewLockedOverlay)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_achievement, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val achievement = getItem(position)
        holder.tvName.text = achievement.nameEs
        holder.tvDesc.text = achievement.descriptionEs

        if (achievement.unlockedAt != null) {
            // Desbloqueado: mostrar fecha formateada
            holder.overlay.visibility = View.GONE
            val dateShort = achievement.unlockedAt.take(10) // "YYYY-MM-DD"
            holder.tvStatus.text = dateShort
            holder.tvStatus.setTextColor(
                holder.itemView.context.getColor(R.color.dex_green)
            )
            holder.tvName.setTextColor(
                holder.itemView.context.getColor(R.color.dex_yellow)
            )
            holder.ivIcon.alpha = 1f
        } else {
            // Bloqueado: overlay oscuro + texto BLOQUEADO
            holder.overlay.visibility = View.VISIBLE
            holder.tvStatus.text = "BLOQUEADO"
            holder.tvStatus.setTextColor(
                holder.itemView.context.getColor(R.color.dex_text_secondary)
            )
            holder.tvName.setTextColor(
                holder.itemView.context.getColor(R.color.dex_text_secondary)
            )
            holder.ivIcon.alpha = 0.4f
        }
    }
}
