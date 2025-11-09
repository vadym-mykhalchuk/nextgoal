package com.example.appmobile.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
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
    private var chartStartX = 0f
    private var chartEndX = 0f
    private var chartTop = 0f
    private var chartBottom = 0f
    private var chartLeft = 0f
    private var chartRight = 0f
    private var yAxisLabelMaxWidth = 0f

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

        val metrics = textPaint.fontMetrics
        val xAxisLabelHeight = metrics.bottom - metrics.top
        val xAxisReservedSpace = xAxisLabelHeight + axisLabelPadding * 3f

        val chartHeight = (usableHeight - xAxisReservedSpace).coerceAtLeast(0f)
        chartTop = paddingTop.toFloat() + axisLabelPadding
        chartBottom = chartTop + chartHeight

        if (chartHeight <= 0f) {
            drawXAxisLabels(canvas)
            return
        }

        val chartValues = dataPoints.map { max(it, 0f) }
        val hasData = chartValues.isNotEmpty()
        var minValue = if (hasData) chartValues.minOrNull() ?: 0f else 0f
        var maxValue = if (hasData) chartValues.maxOrNull() ?: 0f else 0f
        minValue = max(minValue, 0f)
        maxValue = max(maxValue, 0f)
        if (maxValue <= minValue) {
            maxValue = minValue + 1f
        }

        val padding = (maxValue - minValue) * 0.1f
        if (padding > 0f) {
            maxValue += padding
            minValue = max(0f, minValue - padding)
        }

        val segments = 4

        if (hasData) {
            updateYAxisLabels(minValue, maxValue, segments)
        } else {
            setInternalYAxisLabels(emptyList())
        }

        val labelSpace = if (_yAxisLabels.isEmpty()) {
            axisLabelPadding * 2f
        } else {
            yAxisLabelMaxWidth + axisLabelPadding * 3f
        }
        chartLeft = paddingLeft.toFloat() + labelSpace
        chartRight = width - paddingRight.toFloat() - axisLabelPadding
        if (chartRight < chartLeft) {
            chartRight = chartLeft
        }

        drawGrid(canvas, segments)
        drawYAxisLabels(canvas, segments)

        if (hasData) {
            drawLine(canvas, chartValues, minValue, maxValue)
        } else {
            path.reset()
            fillPath.reset()
            chartStartX = chartLeft
            chartEndX = chartRight
        }

        drawXAxisLabels(canvas)
    }

    private fun drawGrid(canvas: Canvas, segments: Int) {
        val left = chartLeft
        val right = chartRight
        val top = chartTop
        val bottom = chartBottom

        for (i in 0..segments) {
            val y = top + (bottom - top) * i / segments
            canvas.drawLine(left, y, right, y, gridPaint)
        }
    }

    private fun drawLine(canvas: Canvas, values: List<Float>, minValue: Float, maxValue: Float) {
        val usableWidth = (chartRight - chartLeft).coerceAtLeast(0f)
        val usableHeight = chartBottom - chartTop
        if (usableWidth <= 0 || usableHeight <= 0) return

        val range = maxValue - minValue

        val density = resources.displayMetrics.density
        val stepXRaw = if (values.size > 1) usableWidth.toFloat() / (values.size - 1) else 0f
        val horizontalPadding = if (values.size > 1) {
            min(stepXRaw / 2f, density * 12f)
        } else {
            0f
        }

        chartStartX = chartLeft + horizontalPadding
        chartEndX = chartRight - horizontalPadding
        val effectiveWidth = (chartEndX - chartStartX).coerceAtLeast(0f)
        val stepX = if (values.size > 1) effectiveWidth / (values.size - 1) else 0f
        val baseline = chartBottom

        val points = values.mapIndexed { index, value ->
            val x = chartStartX + stepX * index
            val normalized = if (range == 0f) 0f else (value - minValue) / range
            val y = baseline - (normalized * usableHeight)
            PointF(x, y)
        }

        if (points.isEmpty()) return

        path.reset()
        fillPath.reset()

        val firstPoint = points.first()
        path.moveTo(firstPoint.x, firstPoint.y)
        fillPath.moveTo(firstPoint.x, baseline)
        fillPath.lineTo(firstPoint.x, firstPoint.y)

        if (points.size == 1) {
            path.lineTo(firstPoint.x, firstPoint.y)
        } else {
            for (i in 0 until points.lastIndex) {
                val current = points[i]
                val next = points[i + 1]
                val previous = if (i == 0) current else points[i - 1]
                val following = if (i + 2 <= points.lastIndex) points[i + 2] else next

                val control1X = current.x + (next.x - previous.x) / 6f
                val control1Y = current.y + (next.y - previous.y) / 6f
                val control2X = next.x - (following.x - current.x) / 6f
                val control2Y = next.y - (following.y - current.y) / 6f

                val minSegmentY = min(current.y, next.y)
                val maxSegmentY = max(current.y, next.y)
                val clampedControl1Y = control1Y.coerceIn(minSegmentY, maxSegmentY)
                val clampedControl2Y = control2Y.coerceIn(minSegmentY, maxSegmentY)

                path.cubicTo(control1X, clampedControl1Y, control2X, clampedControl2Y, next.x, next.y)
                fillPath.cubicTo(control1X, clampedControl1Y, control2X, clampedControl2Y, next.x, next.y)
            }
        }

        val lastPoint = points.last()
        fillPath.lineTo(lastPoint.x, baseline)
        fillPath.close()

        canvas.drawPath(fillPath, fillPaint)
        canvas.drawPath(path, linePaint)
    }

    private fun drawYAxisLabels(canvas: Canvas, segments: Int) {
        if (_yAxisLabels.isEmpty()) return

        val top = chartTop
        val bottom = chartBottom
        val metrics = textPaint.fontMetrics
        val originalAlign = textPaint.textAlign
        textPaint.textAlign = Paint.Align.LEFT

        for (i in 0..segments) {
            val label = _yAxisLabels.getOrNull(i) ?: continue
            val y = top + (bottom - top) * i / segments
            val baseline = y - (metrics.ascent + metrics.descent) / 2f
            canvas.drawText(label, paddingLeft.toFloat() + axisLabelPadding * 0.5f, baseline, textPaint)
        }

        textPaint.textAlign = originalAlign
    }

    private fun drawXAxisLabels(canvas: Canvas) {
        if (_xAxisLabels.isEmpty()) return

        val usableWidth = width - paddingLeft - paddingRight
        if (usableWidth <= 0) return

        val hasCustomRange = chartEndX > chartStartX
        val startX = if (hasCustomRange) chartStartX else paddingLeft.toFloat()
        val endX = if (hasCustomRange) chartEndX else width - paddingRight.toFloat()
        val bottom = chartBottom
        val metrics = textPaint.fontMetrics
        val baseline = bottom + axisLabelPadding - metrics.ascent
        val originalAlign = textPaint.textAlign
        textPaint.textAlign = Paint.Align.CENTER

        val labelCount = _xAxisLabels.size
        val span = (endX - startX).coerceAtLeast(0f)
        val stepX = if (labelCount > 1) span / (labelCount - 1) else 0f

        _xAxisLabels.forEachIndexed { index, label ->
            val rawX = if (labelCount == 1) {
                (startX + endX) / 2f
            } else {
                startX + stepX * index
            }
            val textWidth = textPaint.measureText(label)
            val minX = paddingLeft.toFloat() + axisLabelPadding + textWidth / 2f
            val maxX = width - paddingRight.toFloat() - axisLabelPadding - textWidth / 2f
            val clampedX = if (minX <= maxX) rawX.coerceIn(minX, maxX) else rawX
            canvas.drawText(label, clampedX, baseline, textPaint)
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
        yAxisLabelMaxWidth = labels.maxOfOrNull { textPaint.measureText(it) } ?: 0f
    }
}
