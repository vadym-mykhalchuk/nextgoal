package com.example.appmobile.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.example.appmobile.R
import kotlin.math.max
import kotlin.math.min

open class SavingsTrendChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var dataPoints: List<Float> = emptyList()
        set(value) {
            field = value
            invalidate()
        }

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.accent_yellow)
        strokeWidth = resources.displayMetrics.density * 2.5f
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.divider_dark)
        strokeWidth = resources.displayMetrics.density
    }

    private val path = Path()
    private val fillPath = Path()

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateGradient()
    }

    private fun updateGradient() {
        val startColor = ContextCompat.getColor(context, R.color.accent_yellow)
        val endColor = ContextCompat.getColor(context, R.color.bg_surface)
        fillPaint.shader = LinearGradient(
            0f,
            paddingTop.toFloat(),
            0f,
            height.toFloat() - paddingBottom,
            startColor,
            endColor,
            Shader.TileMode.CLAMP
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        if (width == 0 || height == 0 || dataPoints.size < 2) {
            return
        }

        drawGrid(canvas)
        drawLine(canvas)
    }

    private fun drawGrid(canvas: Canvas) {
        val left = paddingLeft.toFloat()
        val right = width - paddingRight.toFloat()
        val top = paddingTop.toFloat()
        val bottom = height - paddingBottom.toFloat()
        val segments = 4

        for (i in 0..segments) {
            val y = top + (bottom - top) * i / segments
            canvas.drawLine(left, y, right, y, gridPaint)
        }
    }

    private fun drawLine(canvas: Canvas) {
        val usableWidth = width - paddingLeft - paddingRight
        val usableHeight = height - paddingTop - paddingBottom
        if (usableWidth <= 0 || usableHeight <= 0) return

        val minValue = min(dataPoints.minOrNull() ?: 0f, 0f)
        val maxValue = max(dataPoints.maxOrNull() ?: 0f, 1f)
        val range = (maxValue - minValue).takeIf { it > 0f } ?: maxValue

        val stepX = usableWidth.toFloat() / (dataPoints.size - 1)
        val startX = paddingLeft.toFloat()
        val startY = paddingTop + usableHeight.toFloat()

        path.reset()
        fillPath.reset()

        dataPoints.forEachIndexed { index, value ->
            val x = startX + stepX * index
            val normalized = if (range == 0f) 0f else (value - minValue) / range
            val y = startY - (normalized * usableHeight)

            if (index == 0) {
                path.moveTo(x, y)
                fillPath.moveTo(x, startY)
                fillPath.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }

        val lastX = startX + stepX * (dataPoints.size - 1)
        fillPath.lineTo(lastX, startY)
        fillPath.close()

        canvas.drawPath(fillPath, fillPaint)
        canvas.drawPath(path, linePaint)
    }
}
