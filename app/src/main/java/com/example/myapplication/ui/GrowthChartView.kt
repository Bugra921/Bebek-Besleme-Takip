package com.example.myapplication.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import com.example.myapplication.logic.GrowthEvaluator
import com.example.myapplication.model.BabyProfile
import com.example.myapplication.model.GrowthRecord

class GrowthChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    enum class ChartMode { WEIGHT, HEIGHT, HEAD }

    private data class RefPoint(val month: Int, val minVal: Float, val maxVal: Float)
    private data class BabyPoint(val ageMonth: Float, val value: Float)

    var currentMode: ChartMode = ChartMode.WEIGHT
        set(value) {
            field = value
            rebuildCachedPoints()
            invalidate()
        }

    private var records: List<GrowthRecord> = emptyList()
    private var profile: BabyProfile? = null
    private val evaluator = GrowthEvaluator()

    private var maxAgeMonths: Float = 12f
    private var cachedRefPoints: List<RefPoint> = emptyList()
    private var cachedBabyPoints: List<BabyPoint> = emptyList()

    private val bandPath = Path()
    private val minPath = Path()
    private val maxPath = Path()
    private val babyPath = Path()

    private fun dp(value: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics)

    private fun sp(value: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, resources.displayMetrics)

    private val bandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#3320BF6B")
        style = Paint.Style.FILL
    }

    private val minMaxLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#20BF6B")
        style = Paint.Style.STROKE
        strokeWidth = dp(1.5f)
        pathEffect = DashPathEffect(floatArrayOf(dp(4f), dp(4f)), 0f)
    }

    private val babyLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF6F91")
        style = Paint.Style.STROKE
        strokeWidth = dp(2.5f)
    }

    private val pointPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E85275")
        style = Paint.Style.FILL
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#6C757D")
        textSize = sp(10f)
    }

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E85275")
        textSize = sp(11f)
        isFakeBoldText = true
    }

    fun setData(profile: BabyProfile, records: List<GrowthRecord>) {
        this.profile = profile
        this.records = records.sortedBy { it.dateMillis }
        rebuildCachedPoints()
        invalidate()
    }

    private fun rebuildCachedPoints() {
        val prof = profile ?: return

        val currentAge = evaluator.calculateAgeInMonths(prof.birthDateMillis, System.currentTimeMillis())
        val maxRecordAge = records.maxOfOrNull {
            evaluator.calculateAgeInMonths(prof.birthDateMillis, it.dateMillis)
        } ?: 0

        val use24Months = currentAge > 12 || maxRecordAge > 12
        maxAgeMonths = if (use24Months) 24f else 12f

        val sampleMonths = if (use24Months) {
            listOf(0, 2, 4, 6, 9, 12, 18, 24)
        } else {
            listOf(0, 1, 2, 3, 4, 5, 6, 9, 12)
        }

        cachedRefPoints = sampleMonths.map { month ->
            val range = evaluator.getReferenceRange(prof.gender, month)
            val (refMin, refMax) = when (currentMode) {
                ChartMode.WEIGHT -> Pair(range.minWeight.toFloat(), range.maxWeight.toFloat())
                ChartMode.HEIGHT -> Pair(range.minHeight.toFloat(), range.maxHeight.toFloat())
                ChartMode.HEAD -> Pair(range.minHead.toFloat(), range.maxHead.toFloat())
            }
            RefPoint(month, refMin, refMax)
        }

        cachedBabyPoints = records.mapNotNull { rec ->
            val valNum = when (currentMode) {
                ChartMode.WEIGHT -> rec.weightKg.toFloat()
                ChartMode.HEIGHT -> rec.heightCm.toFloat()
                ChartMode.HEAD -> rec.headCircumferenceCm.toFloat()
            }
            if (valNum <= 0f) return@mapNotNull null
            val age = evaluator.calculateAgeInMonths(prof.birthDateMillis, rec.dateMillis)
                .toFloat()
                .coerceIn(0f, maxAgeMonths)
            BabyPoint(age, valNum)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        if (profile == null || cachedRefPoints.isEmpty()) return
        val w = width.toFloat()
        val h = height.toFloat()

        if (w <= 0 || h <= 0) return

        val paddingLeft = dp(38f)
        val paddingRight = dp(18f)
        val paddingTop = dp(18f)
        val paddingBottom = dp(24f)

        val graphWidth = w - paddingLeft - paddingRight
        val graphHeight = h - paddingTop - paddingBottom

        val (minVal, maxVal, unit) = when (currentMode) {
            ChartMode.WEIGHT -> Triple(1f, 16f, "kg")
            ChartMode.HEIGHT -> Triple(40f, 95f, "cm")
            ChartMode.HEAD -> Triple(30f, 55f, "cm")
        }

        fun getX(month: Float): Float {
            return paddingLeft + (month / maxAgeMonths) * graphWidth
        }

        fun getY(valNum: Float): Float {
            val ratio = (valNum - minVal) / (maxVal - minVal)
            return paddingTop + graphHeight * (1f - ratio.coerceIn(0f, 1f))
        }

        // Draw Y Axis Labels (Left Scale)
        val steps = 4
        for (i in 0..steps) {
            val v = minVal + (maxVal - minVal) * (i.toFloat() / steps)
            val y = getY(v)
            canvas.drawText("${v.toInt()}$unit", dp(2f), y + dp(3f), textPaint)
        }

        bandPath.reset()
        minPath.reset()
        maxPath.reset()
        babyPath.reset()

        cachedRefPoints.forEachIndexed { i, pt ->
            val x = getX(pt.month.toFloat())
            val yMin = getY(pt.minVal)
            val yMax = getY(pt.maxVal)

            if (i == 0) {
                bandPath.moveTo(x, yMax)
                minPath.moveTo(x, yMin)
                maxPath.moveTo(x, yMax)
            } else {
                bandPath.lineTo(x, yMax)
                minPath.lineTo(x, yMin)
                maxPath.lineTo(x, yMax)
            }
        }

        for (i in cachedRefPoints.indices.reversed()) {
            val pt = cachedRefPoints[i]
            val x = getX(pt.month.toFloat())
            val yMin = getY(pt.minVal)
            bandPath.lineTo(x, yMin)
        }
        bandPath.close()

        canvas.drawPath(bandPath, bandPaint)
        canvas.drawPath(minPath, minMaxLinePaint)
        canvas.drawPath(maxPath, minMaxLinePaint)

        // Draw X Axis month labels
        cachedRefPoints.forEach { pt ->
            val x = getX(pt.month.toFloat())
            canvas.drawText("${pt.month}a", x - dp(6f), h - dp(6f), textPaint)
        }

        // Draw Baby's Actual Measurement Curve
        if (cachedBabyPoints.isNotEmpty()) {
            val pointRadius = dp(4f)
            cachedBabyPoints.forEachIndexed { index, pt ->
                val x = getX(pt.ageMonth)
                val y = getY(pt.value)

                if (index == 0) babyPath.moveTo(x, y) else babyPath.lineTo(x, y)

                canvas.drawCircle(x, y, pointRadius, pointPaint)
                canvas.drawText("${pt.value}$unit", x - dp(10f), y - dp(6f), labelPaint)
            }
            canvas.drawPath(babyPath, babyLinePaint)
        }
    }
}
