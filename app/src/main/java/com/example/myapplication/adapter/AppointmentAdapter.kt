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
import com.example.myapplication.model.AppointmentItem
import com.google.android.material.button.MaterialButton
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AppointmentAdapter(
    private var appointments: List<AppointmentItem>,
    private val onAppointmentCheckChanged: (AppointmentItem, Boolean) -> Unit,
    private val onDeleteAppointmentClick: (AppointmentItem) -> Unit,
    private val onEditAppointmentNoteClick: (AppointmentItem) -> Unit,
    private val onViewAttachmentClick: (AppointmentItem) -> Unit,
    private val onAddAttachmentClick: (AppointmentItem) -> Unit
) : RecyclerView.Adapter<AppointmentAdapter.AppointmentViewHolder>() {

    private val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale("tr"))

    class AppointmentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val cbDone: CheckBox = itemView.findViewById(R.id.cbAppDone)
        val tvName: TextView = itemView.findViewById(R.id.tvAppName)
        val tvDate: TextView = itemView.findViewById(R.id.tvAppDate)
        val tvBadge: TextView = itemView.findViewById(R.id.tvAppStatusBadge)
        val tvDesc: TextView = itemView.findViewById(R.id.tvAppDesc)
        val btnEdit: ImageButton = itemView.findViewById(R.id.btnEditApp)
        val btnDelete: ImageButton = itemView.findViewById(R.id.btnDeleteApp)
        val btnViewAttachment: MaterialButton = itemView.findViewById(R.id.btnViewAttachment)
        val btnAddAttachment: MaterialButton = itemView.findViewById(R.id.btnAddAttachment)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppointmentViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_appointment, parent, false)
        return AppointmentViewHolder(view)
    }

    override fun onBindViewHolder(holder: AppointmentViewHolder, position: Int) {
        val item = appointments[position]

        val customTag = if (item.isCustom) " [Özel Randevu]" else ""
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

        // Attachments
        if (!item.attachmentPath.isNullOrEmpty() && File(item.attachmentPath).exists()) {
            holder.btnViewAttachment.visibility = View.VISIBLE
            holder.btnAddAttachment.text = "✏️ Raporu Değiştir"
        } else {
            holder.btnViewAttachment.visibility = View.GONE
            holder.btnAddAttachment.text = "➕ Ultrason / PDF Ekle"
        }

        holder.cbDone.setOnCheckedChangeListener { _, isChecked ->
            onAppointmentCheckChanged(item, isChecked)
        }

        holder.btnEdit.setOnClickListener {
            onEditAppointmentNoteClick(item)
        }

        holder.btnDelete.setOnClickListener {
            onDeleteAppointmentClick(item)
        }

        holder.btnViewAttachment.setOnClickListener {
            onViewAttachmentClick(item)
        }

        holder.btnAddAttachment.setOnClickListener {
            onAddAttachmentClick(item)
        }
    }

    override fun getItemCount(): Int = appointments.size

    fun updateData(newAppointments: List<AppointmentItem>) {
        appointments = newAppointments
        notifyDataSetChanged()
    }
}
