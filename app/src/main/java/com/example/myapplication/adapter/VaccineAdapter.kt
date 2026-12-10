package com.example.myapplication.adapter

import android.content.res.Configuration
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.R
import com.example.myapplication.model.VaccineItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class VaccineAdapter(
    private var vaccines: List<VaccineItem>,
    private val onVaccineCheckChanged: (VaccineItem, Boolean) -> Unit,
    private val onDeleteVaccineClick: (VaccineItem) -> Unit,
    private val onEditVaccineNoteClick: (VaccineItem) -> Unit
) : RecyclerView.Adapter<VaccineAdapter.VaccineViewHolder>() {

    private val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale("tr"))

    class VaccineViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val cbDone: CheckBox = itemView.findViewById(R.id.cbVaccineDone)
        val tvName: TextView = itemView.findViewById(R.id.tvVaccineName)
        val tvDate: TextView = itemView.findViewById(R.id.tvVaccineDate)
        val tvBadge: TextView = itemView.findViewById(R.id.tvVaccineStatusBadge)
        val tvDesc: TextView = itemView.findViewById(R.id.tvVaccineDesc)
        val btnEdit: ImageButton = itemView.findViewById(R.id.btnEditVaccine)
        val btnDelete: ImageButton = itemView.findViewById(R.id.btnDeleteVaccine)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VaccineViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_vaccine, parent, false)
        return VaccineViewHolder(view)
    }

    override fun onBindViewHolder(holder: VaccineViewHolder, position: Int) {
        val item = vaccines[position]

        val customTag = if (item.isCustom) " [Özel Aşı]" else ""
        holder.tvName.text = "${item.name}$customTag"

        val targetDateStr = dateFormat.format(Date(item.calculatedDateMillis))
        val monthText = if (item.targetMonth == 0) "Belirtilen Tarih" else "${item.targetMonth}. Ay"
        holder.tvDate.text = "Tarih: $monthText ($targetDateStr)"
        holder.tvDesc.text = item.description

        holder.cbDone.setOnCheckedChangeListener(null)
        holder.cbDone.isChecked = item.isCompleted

        val isNightMode = (holder.itemView.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

        if (item.isCompleted) {
            holder.tvBadge.text = "✅ Yapıldı"
            holder.tvBadge.setBackgroundColor(Color.parseColor(if (isNightMode) "#1B3E20" else "#E8F5E9"))
            holder.tvBadge.setTextColor(Color.parseColor(if (isNightMode) "#81C784" else "#2E7D32"))
        } else {
            val now = System.currentTimeMillis()
            if (now > item.calculatedDateMillis) {
                holder.tvBadge.text = "⚠️ Zamanı Geldi / Geçti"
                holder.tvBadge.setBackgroundColor(Color.parseColor(if (isNightMode) "#3E1A1A" else "#FFEBEE"))
                holder.tvBadge.setTextColor(Color.parseColor(if (isNightMode) "#EF9A9A" else "#C62828"))
            } else {
                holder.tvBadge.text = "⏳ Bekliyor"
                holder.tvBadge.setBackgroundColor(Color.parseColor(if (isNightMode) "#3E2723" else "#FFF3CD"))
                holder.tvBadge.setTextColor(Color.parseColor(if (isNightMode) "#FFB74D" else "#856404"))
            }
        }

        holder.cbDone.setOnCheckedChangeListener { _, isChecked ->
            onVaccineCheckChanged(item, isChecked)
        }

        holder.btnEdit.setOnClickListener {
            onEditVaccineNoteClick(item)
        }

        holder.btnDelete.setOnClickListener {
            onDeleteVaccineClick(item)
        }
    }

    override fun getItemCount(): Int = vaccines.size

    fun updateData(newVaccines: List<VaccineItem>) {
        vaccines = newVaccines
        notifyDataSetChanged()
    }
}
