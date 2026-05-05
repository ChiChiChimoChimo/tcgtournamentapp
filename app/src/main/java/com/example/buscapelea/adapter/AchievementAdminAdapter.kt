package com.example.buscapelea.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.buscapelea.R
import com.example.buscapelea.api.models.AchievementResponse
import com.google.android.material.button.MaterialButton
import com.google.android.material.switchmaterial.SwitchMaterial

class AchievementAdminAdapter(
    private var items: List<AchievementResponse>,
    private val onToggleActive: (id: Long, isActive: Boolean) -> Unit,
    private val onEdit: (achievement: AchievementResponse) -> Unit
) : RecyclerView.Adapter<AchievementAdminAdapter.VH>() {

    inner class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView         = view.findViewById(R.id.tvAchievementName)
        val tvDesc: TextView         = view.findViewById(R.id.tvAchievementDesc)
        val switchActive: SwitchMaterial = view.findViewById(R.id.switchAchievementActive)
        val btnEdit: MaterialButton  = view.findViewById(R.id.btnEditAchievement)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_achievement_admin, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val a = items[position]
        holder.tvName.text = a.nameEs
        holder.tvDesc.text = a.descriptionEs

        // Actualizar el switch sin disparar el listener anterior
        holder.switchActive.setOnCheckedChangeListener(null)
        holder.switchActive.isChecked = a.isActive
        holder.switchActive.setOnCheckedChangeListener { _, checked ->
            onToggleActive(a.id, checked)
        }

        holder.btnEdit.setOnClickListener { onEdit(a) }
    }

    override fun getItemCount() = items.size

    fun updateItems(newItems: List<AchievementResponse>) {
        items = newItems
        notifyDataSetChanged()
    }
}
