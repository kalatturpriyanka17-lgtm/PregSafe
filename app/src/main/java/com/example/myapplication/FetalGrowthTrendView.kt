package com.example.myapplication

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

class FetalGrowthTrendView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    data class GrowthData(
        val label: String,
        val weight: Float,
        val classification: String
    )

    private var dataPoints = listOf<GrowthData>()
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 28f
        color = 0xFF666666.toInt()
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 32f
        color = 0xFF333333.toInt()
        textAlign = Paint.Align.CENTER
    }

    fun setData(data: List<GrowthData>) {
        dataPoints = data
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (dataPoints.isEmpty()) return

        val barWidth = width / (dataPoints.size * 2f)
        val maxWeight = dataPoints.maxOfOrNull { it.weight } ?: 1f
        val chartHeight = height - 100f

        dataPoints.forEachIndexed { index, data ->
            val barHeight = (data.weight / maxWeight) * chartHeight
            val left = (index * 2 + 0.5f) * barWidth
            val top = height - 80f - barHeight
            val right = left + barWidth
            val bottom = height - 80f

            // Color based on classification
            barPaint.color = when (data.classification) {
                "Normal" -> 0xFF2ECC71.toInt()
                "IUGR" -> 0xFFF39C12.toInt()
                "LGA" -> 0xFFE74C3C.toInt()
                else -> 0xFF95A5A6.toInt()
            }

            canvas.drawRoundRect(RectF(left, top, right, bottom), 12f, 12f, barPaint)

            // Draw weight value on top of bar
            val weightText = "${data.weight.toInt()}g"
            canvas.drawText(weightText, left + barWidth / 2, top - 10f, textPaint)

            // Draw label below bar
            canvas.drawText(data.label, left + barWidth / 2, height - 40f, labelPaint)
        }
    }
}
