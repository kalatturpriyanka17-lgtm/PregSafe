package com.example.myapplication

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

class PieChartView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rectF = RectF()
    private var data: Map<String, Float> = emptyMap()
    private val colors = mapOf(
        "Normal" to 0xFF2ECC71.toInt(),
        "High" to 0xFFE74C3C.toInt(),
        "Low" to 0xFF3498DB.toInt(),
        "Mild" to 0xFFF1C40F.toInt(),
        "Moderate" to 0xFFE67E22.toInt(),
        "Severe" to 0xFFE74C3C.toInt(),
        "Severe High" to 0xFFE74C3C.toInt(),
        // Hypertension Specific
        "Gestational Hypertension" to 0xFFEF6C00.toInt(), // Orange
        "Chronic Hypertension" to 0xFFF9A825.toInt(), // Yellow
        "Severe Hypertension (Eclampsia Risk)" to 0xFFC62828.toInt() // Red
    )

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textSize = 24f
        textAlign = Paint.Align.CENTER
    }

    fun setData(newData: Map<String, Float>) {
        android.util.Log.d("PieChartView", "setData called with: $newData (${newData.size} items)")
        data = newData
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (data.isEmpty()) return

        val width = width.toFloat()
        val height = height.toFloat()
        val radius = (Math.min(width, height) / 2) * 0.9f
        val centerX = width / 2
        val centerY = height / 2
        
        rectF.set(centerX - radius, centerY - radius, centerX + radius, centerY + radius)

        var startAngle = 0f
        val total = data.values.sum()

        data.forEach { (label, value) ->
            val sweepAngle = (value / total) * 360f
            paint.color = colors[label] ?: 0xFFCCCCCC.toInt()
            
            // Draw slice
            canvas.drawArc(rectF, startAngle, sweepAngle, true, paint)
            
            // Draw Percentage Text
            if (sweepAngle > 15) { // Only draw if slice is big enough
                val percentage = (value / total) * 100
                val angleRad = Math.toRadians((startAngle + sweepAngle / 2).toDouble())
                val textRadius = radius * 0.65f // Position text slightly inwards
                val x = (centerX + textRadius * Math.cos(angleRad)).toFloat()
                val y = (centerY + textRadius * Math.sin(angleRad)).toFloat() + 10f // Adjust for vertical center
                
                canvas.drawText("${percentage.toInt()}%", x, y, textPaint)
            }
            
            startAngle += sweepAngle
        }
    }
}
