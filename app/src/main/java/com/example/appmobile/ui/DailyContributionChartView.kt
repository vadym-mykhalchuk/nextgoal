package com.example.appmobile.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.example.appmobile.R

class DailyContributionChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var values: List<Float> = emptyList()
        set(value) {
            field = value
            invalidate()
        }

    var labels: List<String> = emptyList()
        set(value) {
            field = value
            updateBarGradient()
            invalidate()
        }

    private val density = resources.displayMetrics.density
    private val scaledDensity = resources.displayMetrics.scaledDensity

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.divider_dark)
        strokeWidth = density
    }

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val barOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.accent_yellow_dark)
        strokeWidth = density
        style = Paint.Style.STROKE
    }

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.text_secondary)
        textSize = 12f * scaledDensity
        textAlign = Paint.Align.CENTER
    }

    private val barRect = RectF()
    private val dashEffect = DashPathEffect(floatArrayOf(density * 2, density * 2), 0f)

    private val labelPadding = 8f * density
    private val barCornerRadius = 6f * density
    private val barWidthRatio = 0.6f

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateBarGradient()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        if (width == 0 || height == 0 || values.isEmpty()) return

        val chartTop = paddingTop.toFloat()
        val chartBottom = height - paddingBottom.toFloat() - labelAreaHeight()
        val chartLeft = paddingLeft.toFloat()
        val chartRight = width - paddingRight.toFloat()

        if (chartBottom <= chartTop || chartRight <= chartLeft) return

        drawGrid(canvas, chartLeft, chartTop, chartRight, chartBottom)
        drawBars(canvas, chartLeft, chartTop, chartRight, chartBottom)
    }

    private fun drawGrid(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float) {
        val segments = 4
        val step = (bottom - top) / segments

        for (i in 0..segments) {
            val y = bottom - step * i
            gridPaint.pathEffect = if (i == 0) null else dashEffect
            canvas.drawLine(left, y, right, y, gridPaint)
        }
        gridPaint.pathEffect = null
    }

    private fun drawBars(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float) {
        val usableWidth = right - left
        val usableHeight = bottom - top
        if (usableWidth <= 0f || usableHeight <= 0f) return

        val maxValue = values.maxOrNull() ?: 0f
        val positiveMax = if (maxValue <= 0f) 1f else maxValue

        val step = usableWidth / values.size
        val barWidth = step * barWidthRatio
        val centerOffset = step / 2f

        val labelMetrics = labelPaint.fontMetrics
        val labelBaseline = height - paddingBottom.toFloat() - labelPadding

        values.forEachIndexed { index, value ->
            val normalized = (value / positiveMax).coerceAtLeast(0f)
            val barLeft = left + step * index + centerOffset - barWidth / 2f
            val barRight = barLeft + barWidth
            val barTop = bottom - usableHeight * normalized

            barRect.set(barLeft, barTop, barRight, bottom)
            canvas.drawRoundRect(barRect, barCornerRadius, barCornerRadius, barPaint)
            canvas.drawRoundRect(barRect, barCornerRadius, barCornerRadius, barOutlinePaint)

            labels.getOrNull(index)?.let { label ->
                canvas.drawText(label, barLeft + barWidth / 2f, labelBaseline - labelMetrics.bottom, labelPaint)
            }
        }
    }

    private fun labelAreaHeight(): Float {
        if (labels.isEmpty()) return 0f
        val metrics = labelPaint.fontMetrics
        return (metrics.bottom - metrics.top) + labelPadding * 2
    }

    private fun updateBarGradient() {
        if (width == 0 || height == 0) return
        val startColor = ContextCompat.getColor(context, R.color.accent_yellow)
        val endColor = ColorUtils.setAlphaComponent(startColor, 180)
        val chartBottom = height - paddingBottom.toFloat() - labelAreaHeight()
        val chartTop = paddingTop.toFloat()
        if (chartBottom <= chartTop) {
            barPaint.shader = null
        } else {
            barPaint.shader = LinearGradient(
                0f,
                chartTop,
                0f,
                chartBottom,
                startColor,
                endColor,
                Shader.TileMode.CLAMP
            )
        }
    }
}
