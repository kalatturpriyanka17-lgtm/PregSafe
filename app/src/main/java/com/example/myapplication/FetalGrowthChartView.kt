package com.example.myapplication

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View

class FetalGrowthChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var gestationalAge = 24
    private var fetalWeight = 600

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFCCCCCC.toInt()
        strokeWidth = 1f
        style = Paint.Style.STROKE
    }

    private val curvePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 3f
        style = Paint.Style.STROKE
    }

    private val pointPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFE74C3C.toInt()
        style = Paint.Style.FILL
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 28f
        color = 0xFF666666.toInt()
    }

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 32f
        color = 0xFF333333.toInt()
        textAlign = Paint.Align.CENTER
    }

    fun setData(ga: Int, weight: Int) {
        gestationalAge = ga
        fetalWeight = weight
        invalidate()
    }

    companion object {
        // Weeks: 22 to 40
        val WEEKS = floatArrayOf(22f, 24f, 26f, 28f, 30f, 32f, 34f, 36f, 38f, 40f)

        // Percentile weights (g)
        val P3 = floatArrayOf(400f, 520f, 680f, 880f, 1150f, 1480f, 1850f, 2220f, 2550f, 2800f)
        val P10 = floatArrayOf(440f, 580f, 760f, 1000f, 1300f, 1650f, 2050f, 2450f, 2800f, 3100f)
        val P50 = floatArrayOf(480f, 640f, 850f, 1130f, 1480f, 1880f, 2330f, 2810f, 3240f, 3600f)
        val P90 = floatArrayOf(520f, 720f, 980f, 1280f, 1680f, 2150f, 2670f, 3220f, 3740f, 4150f)
        val P97 = floatArrayOf(560f, 780f, 1080f, 1450f, 1950f, 2450f, 3050f, 3650f, 4100f, 4400f)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val padding = 80f
        val chartWidth = width - 2 * padding
        val chartHeight = height - 2 * padding

        // X-axis: 22 to 40 weeks (18 units)
        // Y-axis: 300 to 4600 g (as per user Python code)
        val minGa = 22f
        val maxGa = 40f
        val minWeight = 300f
        val maxWeight = 4600f

        // Draw grid
        for (i in 0..10) {
            val y = padding + (chartHeight / 10) * i
            canvas.drawLine(padding, y, width - padding, y, gridPaint)
        }

        for (i in 0..18) {
            val x = padding + (chartWidth / 18) * i
            canvas.drawLine(x, padding, x, height - padding, gridPaint)
        }

        // Draw percentile curves
        drawPercentileCurve(canvas, padding, chartWidth, chartHeight, minGa, maxGa, minWeight, maxWeight, P97, 0xFFE74C3C.toInt())
        drawPercentileCurve(canvas, padding, chartWidth, chartHeight, minGa, maxGa, minWeight, maxWeight, P90, 0xFF333333.toInt())
        drawPercentileCurve(canvas, padding, chartWidth, chartHeight, minGa, maxGa, minWeight, maxWeight, P50, 0xFF27AE60.toInt())
        drawPercentileCurve(canvas, padding, chartWidth, chartHeight, minGa, maxGa, minWeight, maxWeight, P10, 0xFF333333.toInt())
        drawPercentileCurve(canvas, padding, chartWidth, chartHeight, minGa, maxGa, minWeight, maxWeight, P3, 0xFFE74C3C.toInt())

        // Plot user's data point
        val xPos = padding + ((gestationalAge - minGa) / (maxGa - minGa)) * chartWidth
        val yPos = height - padding - ((fetalWeight - minWeight) / (maxWeight - minWeight)) * chartHeight

        // Constraint check for dot
        if (xPos in padding..(width - padding) && yPos in padding..(height - padding)) {
            canvas.drawCircle(xPos, yPos, 12f, pointPaint)
            canvas.drawCircle(xPos, yPos, 8f, Paint().apply { color = 0xFFFFFFFF.toInt() })
            canvas.drawCircle(xPos, yPos, 5f, pointPaint)
        }

        // Draw axes labels
        canvas.drawText("Gestational Age (weeks)", width / 2f, height - 20f, labelPaint)
        
        canvas.save()
        canvas.rotate(-90f, 30f, height / 2f)
        canvas.drawText("Estimated Fetal Weight (g)", 30f, height / 2f, labelPaint)
        canvas.restore()
    }

    private fun drawPercentileCurve(canvas: Canvas, padding: Float, chartWidth: Float, chartHeight: Float, minGa: Float, maxGa: Float, minWeight: Float, maxWeight: Float, pArray: FloatArray, color: Int) {
        curvePaint.color = color
        val path = Path()
        
        for (i in WEEKS.indices) {
            val ga = WEEKS[i]
            val weight = pArray[i]
            
            val x = padding + ((ga - minGa) / (maxGa - minGa)) * chartWidth
            val y = height - padding - ((weight - minWeight) / (maxWeight - minWeight)) * chartHeight
            
            if (i == 0) {
                path.moveTo(x, y)
            } else {
                path.lineTo(x, y)
            }
        }
        
        canvas.drawPath(path, curvePaint)
    }
}
