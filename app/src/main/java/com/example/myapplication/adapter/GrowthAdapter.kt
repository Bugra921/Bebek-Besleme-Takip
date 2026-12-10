package com.example.myapplication.adapter

import android.content.res.Configuration
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.R
import com.example.myapplication.logic.GrowthEvaluator
import com.example.myapplication.model.BabyProfile
import com.example.myapplication.model.GrowthRecord
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GrowthAdapter(
    private var records: List<GrowthRecord>,
    private val profile: BabyProfile,
    private val onDeleteClick: (GrowthRecord) -> Unit
) : RecyclerView.Adapter<GrowthAdapter.GrowthViewHolder>() {

    private val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale("tr"))
    private val evaluator = GrowthEvaluator()

    class GrowthViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvDate: TextView = itemView.findViewById(R.id.tvGrowthDate)
        val tvWeight: TextView = itemView.findViewById(R.id.tvWeight)
        val tvHeight: TextView = itemView.findViewById(R.id.tvHeight)
        val tvHead: TextView = itemView.findViewById(R.id.tvHead)
        val tvEval: TextView = itemView.findViewById(R.id.tvEvaluation)
        val btnDelete: ImageButton = itemView.findViewById(R.id.btnDeleteGrowth)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GrowthViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_growth, parent, false)
        return GrowthViewHolder(view)
    }

    override fun onBindViewHolder(holder: GrowthViewHolder, position: Int) {
        val rec = records[position]
        val ageMonths = evaluator.calculateAgeInMonths(profile.birthDateMillis, rec.dateMillis)
        val eval = evaluator.evaluate(profile, rec)

        holder.tvDate.text = "${dateFormat.format(Date(rec.dateMillis))} ($ageMonths. Ay Ölçümü)"
        holder.tvWeight.text = "⚖️ Kilo: ${rec.weightKg} kg"
        holder.tvHeight.text = "📏 Boy: ${rec.heightCm} cm"
        holder.tvHead.text = if (rec.headCircumferenceCm > 0.0) {
            "🧢 Kafa: ${rec.headCircumferenceCm} cm"
        } else {
            "🧢 Kafa: -"
        }

        fun statusLabel(status: GrowthEvaluator.EvaluationStatus): String = when (status) {
            GrowthEvaluator.EvaluationStatus.NORMAL -> "Normal"
            GrowthEvaluator.EvaluationStatus.LOW -> "Düşük"
            GrowthEvaluator.EvaluationStatus.HIGH -> "Yüksek"
        }

        val lines = mutableListOf<String>()
        lines.add("Kilo: ${statusLabel(eval.weightStatus)} (${eval.referenceRange.minWeight}-${eval.referenceRange.maxWeight} kg)")
        lines.add("Boy: ${statusLabel(eval.heightStatus)} (${eval.referenceRange.minHeight}-${eval.referenceRange.maxHeight} cm)")
        if (rec.headCircumferenceCm > 0.0) {
            lines.add("Kafa: ${statusLabel(eval.headStatus)} (${eval.referenceRange.minHead}-${eval.referenceRange.maxHead} cm)")
        }

        val allNormal = eval.weightStatus == GrowthEvaluator.EvaluationStatus.NORMAL &&
                eval.heightStatus == GrowthEvaluator.EvaluationStatus.NORMAL &&
                (rec.headCircumferenceCm <= 0.0 || eval.headStatus == GrowthEvaluator.EvaluationStatus.NORMAL)

        holder.tvEval.text = (if (allNormal) "✅ " else "⚠️ ") + lines.joinToString("\n")

        val isNightMode = (holder.itemView.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

        if (allNormal) {
            if (isNightMode) {
                holder.tvEval.setBackgroundColor(Color.parseColor("#1B3E20"))
                holder.tvEval.setTextColor(Color.parseColor("#81C784"))
            } else {
                holder.tvEval.setBackgroundColor(Color.parseColor("#E8F5E9"))
                holder.tvEval.setTextColor(Color.parseColor("#2E7D32"))
            }
        } else {
            if (isNightMode) {
                holder.tvEval.setBackgroundColor(Color.parseColor("#3E2723"))
                holder.tvEval.setTextColor(Color.parseColor("#FFB74D"))
            } else {
                holder.tvEval.setBackgroundColor(Color.parseColor("#FFF3CD"))
                holder.tvEval.setTextColor(Color.parseColor("#856404"))
            }
        }

        holder.btnDelete.setOnClickListener {
            onDeleteClick(rec)
        }
    }

    override fun getItemCount(): Int = records.size

    fun updateData(newRecords: List<GrowthRecord>) {
        records = newRecords
        notifyDataSetChanged()
    }
}
