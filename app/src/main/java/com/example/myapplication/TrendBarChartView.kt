package com.example.myapplication

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

class TrendBarChartView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF666666.toInt()
        textSize = 30f
        textAlign = Paint.Align.CENTER
    }

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFEEEEEE.toInt()
        strokeWidth = 2f
    }

    private var data: List<HbData> = emptyList()

    data class HbData(val label: String, val value: Float, val severity: String)

    fun setData(newData: List<HbData>) {
        data = newData
        requestLayout()
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val minHeight = 400
        val padding = 120f
        val barWidth = 100f
        val spacing = 80f
        
        val desiredWidth = if (data.isEmpty()) {
            suggestedMinimumWidth
        } else {
            (padding * 2 + data.size * barWidth + (data.size - 1) * spacing).toInt()
        }
        
        val width = resolveSize(desiredWidth, widthMeasureSpec)
        val height = resolveSize(minHeight, heightMeasureSpec)
        setMeasuredDimension(width, height)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (data.isEmpty()) return

        val paddingSides = 60f
        val paddingTop = 40f
        val paddingBottom = 60f
        
        val chartHeight = height - paddingTop - paddingBottom
        val barWidth = 100f
        val spacing = 80f
        val maxHb = 15f

        // Draw baseline
        canvas.drawLine(paddingSides, height - paddingBottom, width - paddingSides, height - paddingBottom, linePaint)

        data.forEachIndexed { index, hbData ->
            val left = paddingSides + index * (barWidth + spacing)
            val top = height - paddingBottom - (hbData.value / maxHb) * chartHeight
            val right = left + barWidth
            val bottom = height - paddingBottom

            barPaint.color = getSeverityColor(hbData.severity)
            canvas.drawRoundRect(RectF(left, top, right, bottom), 12f, 12f, barPaint)

            // Draw Label
            canvas.drawText(hbData.label, left + barWidth / 2, height - paddingBottom / 2 + 10f, textPaint)
            
            // Draw Value
            canvas.drawText(String.format("%.1f", hbData.value), left + barWidth / 2, top - 15f, textPaint)
        }
    }

    private fun getSeverityColor(severity: String): Int {
        return when (severity) {
            "Normal" -> 0xFF2ECC71.toInt()
            "Mild" -> 0xFFF1C40F.toInt()
            "Moderate" -> 0xFFE67E22.toInt()
            "Severe", "Severe High" -> 0xFFE74C3C.toInt()
            else -> 0xFFCCCCCC.toInt()
        }
    }
}
