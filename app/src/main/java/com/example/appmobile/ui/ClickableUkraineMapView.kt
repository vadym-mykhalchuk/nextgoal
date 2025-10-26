package com.example.appmobile.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Region
import android.util.AttributeSet
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import androidx.annotation.ColorInt
import androidx.core.content.ContextCompat
import androidx.core.graphics.PathParser
import com.example.appmobile.R
import org.json.JSONObject
import kotlin.math.ceil
import kotlin.math.floor

class ClickableUkraineMapView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var onRegionSelected: ((UkraineRegion) -> Unit)? = null

    private val originalPaths = mutableListOf<RegionPath>()
    private val scaledPaths = mutableListOf<RegionShape>()
    private val mapBounds = RectF()

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            1.5f,
            resources.displayMetrics
        )
    }

    private var selectedRegion: UkraineRegion? = null

    @ColorInt
    private val defaultFill = ContextCompat.getColor(context, R.color.map_region_default)

    @ColorInt
    private val selectedFill = ContextCompat.getColor(context, R.color.map_region_selected)

    @ColorInt
    private val strokeColor = ContextCompat.getColor(context, R.color.map_region_stroke)

    init {
        isClickable = true
        strokePaint.color = strokeColor
        loadRegionPaths()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desiredHeight = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            320f,
            resources.displayMetrics
        ).toInt()
        val resolvedWidth = MeasureSpec.getSize(widthMeasureSpec)
        val resolvedHeight = when (MeasureSpec.getMode(heightMeasureSpec)) {
            MeasureSpec.EXACTLY -> MeasureSpec.getSize(heightMeasureSpec)
            MeasureSpec.AT_MOST -> MeasureSpec.getSize(heightMeasureSpec)
            else -> desiredHeight
        }
        setMeasuredDimension(resolvedWidth, resolvedHeight)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateScaledPaths(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (scaledPaths.isEmpty()) return

        scaledPaths.forEach { regionShape ->
            fillPaint.color = if (regionShape.region == selectedRegion) selectedFill else defaultFill
            canvas.drawPath(regionShape.path, fillPaint)
            canvas.drawPath(regionShape.path, strokePaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val handled = when (event.action) {
            MotionEvent.ACTION_DOWN -> true
            MotionEvent.ACTION_UP -> {
                val tappedRegion = findRegionForPoint(event.x.toInt(), event.y.toInt())
                tappedRegion?.let { region ->
                    if (selectedRegion != region) {
                        selectedRegion = region
                        invalidate()
                    }
                    onRegionSelected?.invoke(region)
                    performClick()
                }
                true
            }

            else -> super.onTouchEvent(event)
        }
        return handled
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun loadRegionPaths() {
        val inputStream = resources.openRawResource(R.raw.ukraine_regions_paths)
        val json = inputStream.bufferedReader().use { it.readText() }
        val root = JSONObject(json)
        val regionsArray = root.optJSONArray("regions") ?: return

        for (index in 0 until regionsArray.length()) {
            val regionObject = regionsArray.getJSONObject(index)
            val id = regionObject.getString("id")
            val region = UkraineRegion.fromId(id) ?: continue

            val pathStrings = buildList {
                val pathsArray = regionObject.optJSONArray("paths")
                if (pathsArray != null) {
                    for (i in 0 until pathsArray.length()) {
                        val value = pathsArray.optString(i)
                        if (!value.isNullOrBlank()) add(value)
                    }
                } else {
                    val singlePath = regionObject.optString("pathData")
                    if (!singlePath.isNullOrBlank()) add(singlePath)
                }
            }

            if (pathStrings.isEmpty()) continue

            val regionPath = Path()
            pathStrings.forEach { data ->
                val parsed = PathParser.createPathFromPathData(data)
                regionPath.addPath(parsed)
            }

            originalPaths.add(RegionPath(region, regionPath))

            val bounds = RectF()
            regionPath.computeBounds(bounds, true)
            if (mapBounds.isEmpty) {
                mapBounds.set(bounds)
            } else {
                mapBounds.union(bounds)
            }
        }
    }

    private fun updateScaledPaths(viewWidth: Int, viewHeight: Int) {
        if (mapBounds.width() == 0f || mapBounds.height() == 0f) return

        val matrix = Matrix()
        val scale = minOf(
            viewWidth / mapBounds.width(),
            viewHeight / mapBounds.height()
        )
        val scaledWidth = mapBounds.width() * scale
        val scaledHeight = mapBounds.height() * scale
        val dx = (viewWidth - scaledWidth) / 2f - mapBounds.left * scale
        val dy = (viewHeight - scaledHeight) / 2f - mapBounds.top * scale
        matrix.setScale(scale, scale)
        matrix.postTranslate(dx, dy)

        scaledPaths.clear()
        originalPaths.forEach { original ->
            val transformedPath = Path(original.path)
            transformedPath.transform(matrix)
            val pathBounds = RectF()
            transformedPath.computeBounds(pathBounds, true)
            val clipRegion = Region()
            clipRegion.setPath(transformedPath, Region(pathBounds.toRect()))
            scaledPaths.add(RegionShape(original.region, transformedPath, clipRegion))
        }
        invalidate()
    }

    private fun findRegionForPoint(x: Int, y: Int): UkraineRegion? {
        return scaledPaths.firstOrNull { it.touchRegion.contains(x, y) }?.region
    }

    private fun RectF.toRect(): Rect {
        return Rect(
            floor(left).toInt(),
            floor(top).toInt(),
            ceil(right).toInt(),
            ceil(bottom).toInt()
        )
    }

    private data class RegionPath(
        val region: UkraineRegion,
        val path: Path
    )

    private data class RegionShape(
        val region: UkraineRegion,
        val path: Path,
        val touchRegion: Region
    )
}
