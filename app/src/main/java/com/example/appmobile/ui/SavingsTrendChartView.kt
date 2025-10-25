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
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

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

    var xAxisLabels: List<String>
        get() = _xAxisLabels
        set(value) {
            if (_xAxisLabels != value) {
                _xAxisLabels = value
                invalidate()
            }
        }

    var yAxisLabels: List<String>
        get() = _yAxisLabels
        set(value) {
            if (_yAxisLabels != value) {
                _yAxisLabels = value
                invalidate()
            }
        }

    private var _xAxisLabels: List<String> = emptyList()
    private var _yAxisLabels: List<String> = emptyList()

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

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.text_secondary)
        textSize = resources.displayMetrics.scaledDensity * 12f
    }

    private val axisLabelPadding = resources.displayMetrics.density * 4f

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

        if (width == 0 || height == 0) {
            return
        }

        val usableWidth = width - paddingLeft - paddingRight
        val usableHeight = height - paddingTop - paddingBottom
        if (usableWidth <= 0 || usableHeight <= 0) return

        val hasEnoughPoints = dataPoints.size >= 2
        val minValue = if (hasEnoughPoints) min(dataPoints.minOrNull() ?: 0f, 0f) else 0f
        val rawMaxValue = if (hasEnoughPoints) dataPoints.maxOrNull() ?: 0f else 0f
        var maxValue = max(rawMaxValue, 0f)
        if (maxValue <= minValue) {
            maxValue = minValue + 1f
        }

        val segments = 4

        drawGrid(canvas, segments)
        if (hasEnoughPoints) {
            updateYAxisLabels(minValue, maxValue, segments)
        } else {
            setInternalYAxisLabels(emptyList())
        }
        drawYAxisLabels(canvas, segments)

        if (hasEnoughPoints) {
            drawLine(canvas, minValue, maxValue)
        } else {
            path.reset()
            fillPath.reset()
        }

        drawXAxisLabels(canvas)
    }

    private fun drawGrid(canvas: Canvas, segments: Int) {
        val left = paddingLeft.toFloat()
        val right = width - paddingRight.toFloat()
        val top = paddingTop.toFloat()
        val bottom = height - paddingBottom.toFloat()

        for (i in 0..segments) {
            val y = top + (bottom - top) * i / segments
            canvas.drawLine(left, y, right, y, gridPaint)
        }
    }

    private fun drawLine(canvas: Canvas, minValue: Float, maxValue: Float) {
        val usableWidth = width - paddingLeft - paddingRight
        val usableHeight = height - paddingTop - paddingBottom
        if (usableWidth <= 0 || usableHeight <= 0) return

        val range = maxValue - minValue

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

    private fun drawYAxisLabels(canvas: Canvas, segments: Int) {
        if (_yAxisLabels.isEmpty()) return

        val top = paddingTop.toFloat()
        val bottom = height - paddingBottom.toFloat()
        val metrics = textPaint.fontMetrics
        val originalAlign = textPaint.textAlign
        textPaint.textAlign = Paint.Align.LEFT

        for (i in 0..segments) {
            val label = _yAxisLabels.getOrNull(i) ?: continue
            val y = top + (bottom - top) * i / segments
            val baseline = y - (metrics.ascent + metrics.descent) / 2f
            canvas.drawText(label, paddingLeft.toFloat() + axisLabelPadding, baseline, textPaint)
        }

        textPaint.textAlign = originalAlign
    }

    private fun drawXAxisLabels(canvas: Canvas) {
        if (_xAxisLabels.isEmpty()) return

        val usableWidth = width - paddingLeft - paddingRight
        if (usableWidth <= 0) return

        val startX = paddingLeft.toFloat()
        val bottom = height - paddingBottom.toFloat()
        val metrics = textPaint.fontMetrics
        val baseline = bottom - metrics.descent - axisLabelPadding
        val originalAlign = textPaint.textAlign
        textPaint.textAlign = Paint.Align.CENTER

        val labelCount = _xAxisLabels.size
        val stepX = if (labelCount > 1) usableWidth.toFloat() / (labelCount - 1) else 0f

        _xAxisLabels.forEachIndexed { index, label ->
            val x = if (labelCount == 1) {
                startX + usableWidth / 2f
            } else {
                startX + stepX * index
            }
            canvas.drawText(label, x, baseline, textPaint)
        }

        textPaint.textAlign = originalAlign
    }

    private fun updateYAxisLabels(minValue: Float, maxValue: Float, segments: Int) {
        val maxAbs = max(abs(minValue), abs(maxValue))
        val (divisor, suffix) = when {
            maxAbs >= 1_000_000f -> 1_000_000f to "M"
            maxAbs >= 1_000f -> 1_000f to "k"
            else -> 1f to ""
        }

        val range = maxValue - minValue
        val step = range / segments

        val labels = buildList(segments + 1) {
            for (index in 0..segments) {
                val value = maxValue - step * index
                val scaled = value / divisor
                val formatted = if (divisor == 1f) {
                    scaled.roundToInt().toString()
                } else {
                    val absScaled = abs(scaled)
                    if (abs(absScaled - absScaled.roundToInt()) < 0.05f) {
                        scaled.roundToInt().toString()
                    } else {
                        String.format(Locale.getDefault(), "%.1f", scaled)
                    }
                }
                val label = if (formatted == "0" && suffix.isNotEmpty()) {
                    "0$suffix"
                } else {
                    formatted + suffix
                }
                add(label)
            }
        }

        setInternalYAxisLabels(labels)
    }

    private fun setInternalYAxisLabels(labels: List<String>) {
        if (_yAxisLabels != labels) {
            _yAxisLabels = labels
        }
    }
}
