package com.example.appmobile.ui

import android.content.Context
import android.graphics.Matrix
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.appcompat.widget.AppCompatImageView
import kotlin.math.max
import kotlin.math.min

class ZoomableImageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AppCompatImageView(context, attrs, defStyleAttr) {

    private val matrix = Matrix()
    private val scaleGestureDetector = ScaleGestureDetector(context, ScaleListener())

    private var minScale = 1f
    private var maxScale = 3f
    private var currentScale = 1f
    private var lastTouchX = 0f
    private var lastTouchY = 0f

    init {
        super.setScaleType(ScaleType.MATRIX)
    }

    override fun setImageDrawable(drawable: Drawable?) {
        super.setImageDrawable(drawable)
        configureBounds()
    }

    override fun setImageResource(resId: Int) {
        super.setImageResource(resId)
        configureBounds()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        configureBounds()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (drawable == null) return false

        scaleGestureDetector.onTouchEvent(event)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val (focusX, focusY) = getFocusPoint(event)
                lastTouchX = focusX
                lastTouchY = focusY
            }

            MotionEvent.ACTION_MOVE -> {
                val (focusX, focusY) = getFocusPoint(event)
                val dx = focusX - lastTouchX
                val dy = focusY - lastTouchY
                matrix.postTranslate(dx, dy)
                ensureTranslationBounds()
                imageMatrix = matrix
                lastTouchX = focusX
                lastTouchY = focusY
            }

            MotionEvent.ACTION_POINTER_UP -> {
                val (focusX, focusY) = getFocusPoint(event, event.actionIndex)
                lastTouchX = focusX
                lastTouchY = focusY
            }
        }

        if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
            ensureTranslationBounds()
            imageMatrix = matrix
        }

        parent?.requestDisallowInterceptTouchEvent(true)
        return true
    }

    private fun configureBounds() {
        val drawable = drawable ?: return
        if (width == 0 || height == 0) {
            return
        }

        val drawableWidth = drawable.intrinsicWidth.toFloat()
        val drawableHeight = drawable.intrinsicHeight.toFloat()
        if (drawableWidth <= 0 || drawableHeight <= 0) {
            return
        }

        matrix.reset()

        val viewWidth = width.toFloat()
        val viewHeight = height.toFloat()

        val scaleToFit = min(viewWidth / drawableWidth, viewHeight / drawableHeight)
        val scaleToCover = max(viewWidth / drawableWidth, viewHeight / drawableHeight)

        minScale = scaleToFit
        val baseScale = max(scaleToCover, minScale)
        maxScale = baseScale * 3f

        val initialScale = baseScale
        currentScale = initialScale

        matrix.postScale(initialScale, initialScale)

        val scaledWidth = drawableWidth * initialScale
        val scaledHeight = drawableHeight * initialScale
        val dx = (viewWidth - scaledWidth) / 2f
        val dy = (viewHeight - scaledHeight) / 2f
        matrix.postTranslate(dx, dy)

        imageMatrix = matrix
    }

    private fun getMatrixRect(): RectF {
        val drawable = drawable ?: return RectF()
        val rect = RectF(0f, 0f, drawable.intrinsicWidth.toFloat(), drawable.intrinsicHeight.toFloat())
        matrix.mapRect(rect)
        return rect
    }

    private fun ensureTranslationBounds() {
        val rect = getMatrixRect()
        if (rect.isEmpty) return

        var deltaX = 0f
        var deltaY = 0f

        if (rect.width() <= width) {
            deltaX = width / 2f - rect.centerX()
        } else {
            if (rect.left > 0) {
                deltaX = -rect.left
            } else if (rect.right < width) {
                deltaX = width - rect.right
            }
        }

        if (rect.height() <= height) {
            deltaY = height / 2f - rect.centerY()
        } else {
            if (rect.top > 0) {
                deltaY = -rect.top
            } else if (rect.bottom < height) {
                deltaY = height - rect.bottom
            }
        }

        if (deltaX != 0f || deltaY != 0f) {
            matrix.postTranslate(deltaX, deltaY)
        }
    }

    private fun getFocusPoint(event: MotionEvent, skipIndex: Int = -1): Pair<Float, Float> {
        var sumX = 0f
        var sumY = 0f
        var count = 0
        for (i in 0 until event.pointerCount) {
            if (i == skipIndex) continue
            sumX += event.getX(i)
            sumY += event.getY(i)
            count++
        }
        if (count == 0) {
            return Pair(event.getX(event.actionIndex), event.getY(event.actionIndex))
        }
        return Pair(sumX / count, sumY / count)
    }

    private inner class ScaleListener : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            val scaleFactor = detector.scaleFactor
            val newScale = currentScale * scaleFactor

            var clampedScaleFactor = scaleFactor
            if (newScale > maxScale) {
                clampedScaleFactor = maxScale / currentScale
            } else if (newScale < minScale) {
                clampedScaleFactor = minScale / currentScale
            }

            matrix.postScale(clampedScaleFactor, clampedScaleFactor, detector.focusX, detector.focusY)
            currentScale *= clampedScaleFactor
            ensureTranslationBounds()
            imageMatrix = matrix
            return true
        }
    }
}
