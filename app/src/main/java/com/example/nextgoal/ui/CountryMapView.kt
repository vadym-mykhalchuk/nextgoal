package com.example.nextgoal.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Region
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.SoundEffectConstants
import android.view.View
import android.view.ScaleGestureDetector
import android.view.ViewConfiguration
import android.view.animation.DecelerateInterpolator
import androidx.annotation.RawRes
import androidx.core.content.ContextCompat
import com.example.nextgoal.R
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.min

class CountryMapView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    data class Feature(
        val id: String?,
        val name: String?,
        val properties: Map<String, String>
    )

    data class FeatureStyle(
        val fillColor: Int,
        val strokeColor: Int
    )

    private data class GeoPoint(val lon: Double, val lat: Double)
    private data class GeoPolygon(val rings: List<List<GeoPoint>>)
    private data class GeoFeature(
        val id: String?,
        val name: String?,
        val properties: Map<String, String>,
        val polygons: List<GeoPolygon>
    )

    private data class ProjectedFeature(
        val feature: Feature,
        val paths: List<Path>,
        val regions: List<Region>,
        val bounds: RectF
    )

    private companion object {
        private const val INITIAL_SCALE = 5f
        private const val MIN_SCALE = 2.5f
        private const val MAX_SCALE = 30f
        private const val FOCUS_ANIMATION_DURATION = 800L
        private const val FOCUS_SAFE_SCALE_FACTOR = 0.9f
    }

    private val defaultFillColor = ContextCompat.getColor(context, R.color.map_locked_fill)
    private val defaultStrokeColor = ContextCompat.getColor(context, R.color.map_locked_stroke)

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = defaultFillColor
    }

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = defaultStrokeColor
        strokeWidth = resources.getDimension(R.dimen.map_outline_width)
    }

    private var geoFeatures: List<GeoFeature> = emptyList()
    private var projectedFeatures: List<ProjectedFeature> = emptyList()
    private var featureStyles: Map<String, FeatureStyle> = emptyMap()

    private val contentBounds = RectF()
    private val transformedBounds = RectF()

    private var minLon: Double = 0.0
    private var maxLon: Double = 0.0
    private var minLat: Double = 0.0
    private var maxLat: Double = 0.0

    private val drawMatrix = Matrix()
    private val inverseMatrix = Matrix()
    private var currentScale = INITIAL_SCALE
    private var focusAnimator: ValueAnimator? = null
    private val scaleGestureDetector = ScaleGestureDetector(context, ScaleListener())
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var isDragging = false
    private var lastTouchX = 0f
    private var lastTouchY = 0f

    private val startMatrixValues = FloatArray(9)
    private val endMatrixValues = FloatArray(9)
    private val animatedMatrixValues = FloatArray(9)

    var interactionsEnabled: Boolean = true
        set(value) {
            field = value
            if (!value) {
                parent?.requestDisallowInterceptTouchEvent(false)
            }
        }

    private var featureClickListener: ((Feature?) -> Unit)? = null

    init {
        isClickable = true
    }

    fun setFeatureStyles(styles: Map<String, FeatureStyle>) {
        featureStyles = styles.mapKeys { entry ->
            entry.key.uppercase(Locale.ROOT)
        }
        invalidate()
    }

    fun loadCountryFromGeoJson(
        @RawRes resId: Int,
        featureId: String? = null,
        featureIds: Set<String>? = null
    ) {
        val geoJsonText = resources.openRawResource(resId)
            .bufferedReader()
            .use { it.readText() }

        val featureCollection = JSONObject(geoJsonText)
        val normalizedIds = when {
            featureIds != null -> featureIds
            !featureId.isNullOrBlank() -> setOf(featureId)
            else -> null
        }?.mapNotNull { id ->
            val trimmed = id.trim()
            trimmed.takeIf { it.isNotEmpty() }?.uppercase(Locale.ROOT)
        }?.toSet()

        geoFeatures = extractFeatures(featureCollection, normalizedIds)

        updateBounds()
        buildPaths(width, height)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        buildPaths(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (projectedFeatures.isEmpty()) return

        val viewWidth = width.toFloat()
        val scaledWrapWidth = (contentBounds.width() * currentScale)
            .takeIf { it.isFinite() && it > 0f }
            ?: 0f

        if (scaledWrapWidth <= 0f) {
            canvas.save()
            canvas.concat(drawMatrix)
            drawProjectedFeatures(canvas)
            canvas.restore()
            return
        }

        val copiesEachSide = ceil(viewWidth / scaledWrapWidth).toInt() + 1
        val baseMatrix = Matrix(drawMatrix)

        for (i in -copiesEachSide..copiesEachSide) {
            canvas.save()
            val tiledMatrix = Matrix(baseMatrix)
            tiledMatrix.postTranslate(i * scaledWrapWidth, 0f)
            canvas.concat(tiledMatrix)
            drawProjectedFeatures(canvas)
            canvas.restore()
        }
    }

    fun setOnFeatureClickListener(listener: ((Feature?) -> Unit)?) {
        featureClickListener = listener
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!interactionsEnabled) {
            return false
        }

        if (projectedFeatures.isEmpty()) {
            return super.onTouchEvent(event)
        }

        scaleGestureDetector.onTouchEvent(event)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                lastTouchX = event.x
                lastTouchY = event.y
                isDragging = false
                return true
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                isDragging = true
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (!scaleGestureDetector.isInProgress && event.pointerCount == 1) {
                    val dx = event.x - lastTouchX
                    val dy = event.y - lastTouchY
                    if (!isDragging) {
                        val distance = hypot(dx.toDouble(), dy.toDouble()).toFloat()
                        if (distance > touchSlop) {
                            isDragging = true
                        }
                    }

                    if (isDragging) {
                        drawMatrix.postTranslate(dx, dy)
                        constrainTranslation()
                        invalidate()
                    }
                    lastTouchX = event.x
                    lastTouchY = event.y
                }
                return true
            }

            MotionEvent.ACTION_POINTER_UP -> {
                if (event.pointerCount - 1 == 1) {
                    val index = if (event.actionIndex == 0) 1 else 0
                    lastTouchX = event.getX(index)
                    lastTouchY = event.getY(index)
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                if (!isDragging && !scaleGestureDetector.isInProgress) {
                    val tappedFeature = findFeatureAt(event.x, event.y)
                    if (tappedFeature != null) {
                        playSoundEffect(SoundEffectConstants.CLICK)
                        featureClickListener?.invoke(tappedFeature)
                        performClick()
                    } else {
                        featureClickListener?.invoke(null)
                    }
                }
                isDragging = false
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                isDragging = false
                return super.onTouchEvent(event)
            }
        }

        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun extractFeatures(collection: JSONObject, featureIds: Set<String>?): List<GeoFeature> {
        val features = collection.optJSONArray("features") ?: return emptyList()
        val geoFeatures = mutableListOf<GeoFeature>()

        for (i in 0 until features.length()) {
            val feature = features.optJSONObject(i) ?: continue
            if (!featureMatches(feature, featureIds)) continue

            val geometry = feature.optJSONObject("geometry") ?: continue
            val polygons = mutableListOf<GeoPolygon>()
            when (geometry.optString("type")) {
                "Polygon" -> polygons += GeoPolygon(parseRings(geometry.optJSONArray("coordinates")))
                "MultiPolygon" -> {
                    val multi = geometry.optJSONArray("coordinates") ?: continue
                    for (j in 0 until multi.length()) {
                        polygons += GeoPolygon(parseRings(multi.optJSONArray(j)))
                    }
                }
            }

            if (polygons.isEmpty()) continue

            val propertiesObject = feature.optJSONObject("properties")
            val properties = parseProperties(propertiesObject)
            val name = properties["name"] ?: feature.optString("id").takeIf { it.isNotBlank() }

            geoFeatures += GeoFeature(
                id = feature.optString("id").takeIf { it.isNotBlank() },
                name = name,
                properties = properties,
                polygons = polygons
            )

            if (featureIds != null && featureIds.size == geoFeatures.size) break
        }

        return geoFeatures
    }

    private fun featureMatches(feature: JSONObject, featureIds: Set<String>?): Boolean {
        if (featureIds.isNullOrEmpty()) return true

        val id = feature.optString("id")
            .takeIf { it.isNotBlank() }
            ?.uppercase(Locale.ROOT)
        if (id != null && featureIds.contains(id)) {
            return true
        }

        val name = feature.optJSONObject("properties")
            ?.optString("name")
            ?.takeIf { it.isNotBlank() }
            ?.uppercase(Locale.ROOT)

        return name != null && featureIds.contains(name)
    }

    private fun parseRings(ringsArray: JSONArray?): List<List<GeoPoint>> {
        if (ringsArray == null) return emptyList()
        val rings = mutableListOf<List<GeoPoint>>()

        for (i in 0 until ringsArray.length()) {
            val ring = ringsArray.optJSONArray(i) ?: continue
            val points = mutableListOf<GeoPoint>()

            for (j in 0 until ring.length()) {
                val coordinate = ring.optJSONArray(j) ?: continue
                if (coordinate.length() < 2) continue
                val lon = coordinate.optDouble(0)
                val lat = coordinate.optDouble(1)
                points += GeoPoint(lon, lat)
            }

            if (points.isNotEmpty()) {
                rings += points
            }
        }

        return rings
    }

    private fun updateBounds() {
        if (geoFeatures.isEmpty()) {
            minLon = 0.0
            maxLon = 0.0
            minLat = 0.0
            maxLat = 0.0
            projectedFeatures = emptyList()
            return
        }

        var minLonValue = Double.POSITIVE_INFINITY
        var maxLonValue = Double.NEGATIVE_INFINITY
        var minLatValue = Double.POSITIVE_INFINITY
        var maxLatValue = Double.NEGATIVE_INFINITY

        geoFeatures.forEach { feature ->
            feature.polygons.forEach { polygon ->
                polygon.rings.forEach { ring ->
                    ring.forEach { point ->
                        if (point.lon < minLonValue) minLonValue = point.lon
                        if (point.lon > maxLonValue) maxLonValue = point.lon
                        if (point.lat < minLatValue) minLatValue = point.lat
                        if (point.lat > maxLatValue) maxLatValue = point.lat
                    }
                }
            }
        }

        minLon = minLonValue
        maxLon = maxLonValue
        minLat = minLatValue
        maxLat = maxLatValue
    }

    private fun buildPaths(width: Int, height: Int) {
        if (width <= 0 || height <= 0 || geoFeatures.isEmpty()) {
            projectedFeatures = emptyList()
            invalidate()
            return
        }

        val lonRange = (maxLon - minLon).takeIf { it != 0.0 } ?: 1.0
        val latRange = (maxLat - minLat).takeIf { it != 0.0 } ?: 1.0

        val padding = 16f * resources.displayMetrics.density
        val availableWidth = (width.toFloat() - padding * 2).coerceAtLeast(1f)
        val availableHeight = (height.toFloat() - padding * 2).coerceAtLeast(1f)
        val scale = min(availableWidth / lonRange.toFloat(), availableHeight / latRange.toFloat())

        val offsetX = padding + (availableWidth - lonRange.toFloat() * scale) / 2f
        val offsetY = padding + (availableHeight - latRange.toFloat() * scale) / 2f

        val maxLatValue = maxLat

        val projected = mutableListOf<ProjectedFeature>()
        contentBounds.setEmpty()

        geoFeatures.forEach { geoFeature ->
            val paths = mutableListOf<Path>()
            val regions = mutableListOf<Region>()

            geoFeature.polygons.forEach { polygon ->
                if (polygon.rings.isEmpty()) return@forEach

                val path = Path().apply {
                    fillType = Path.FillType.EVEN_ODD
                }

                polygon.rings.forEach { ring ->
                    if (ring.isEmpty()) return@forEach
                    ring.forEachIndexed { index, point ->
                        val x = offsetX + ((point.lon - minLon) * scale).toFloat()
                        val y = offsetY + ((maxLatValue - point.lat) * scale).toFloat()
                        if (index == 0) {
                            path.moveTo(x, y)
                        } else {
                            path.lineTo(x, y)
                        }
                    }
                    path.close()
                }

                val bounds = RectF()
                path.computeBounds(bounds, true)
                if (!bounds.isEmpty) {
                    val region = Region().apply {
                        val clip = Region(
                            bounds.left.toInt(),
                            bounds.top.toInt(),
                            ceil(bounds.right).toInt(),
                            ceil(bounds.bottom).toInt()
                        )
                        setPath(path, clip)
                    }
                    if (contentBounds.isEmpty) {
                        contentBounds.set(bounds)
                    } else {
                        contentBounds.union(bounds)
                    }
                    paths += path
                    regions += region
                }
            }

            if (paths.isNotEmpty()) {
                val featureBounds = RectF()
                paths.forEach { path ->
                    val pathBounds = RectF()
                    path.computeBounds(pathBounds, true)
                    if (!pathBounds.isEmpty) {
                        if (featureBounds.isEmpty) {
                            featureBounds.set(pathBounds)
                        } else {
                            featureBounds.union(pathBounds)
                        }
                    }
                }
                projected += ProjectedFeature(
                    feature = Feature(
                        id = geoFeature.id,
                        name = geoFeature.name,
                        properties = geoFeature.properties
                    ),
                    paths = paths,
                    regions = regions,
                    bounds = RectF(featureBounds)
                )
            }
        }

        projectedFeatures = projected
        resetTransform()
        invalidate()
    }

    private fun parseProperties(properties: JSONObject?): Map<String, String> {
        if (properties == null) return emptyMap()
        val map = mutableMapOf<String, String>()
        val keys = properties.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = properties.optString(key)
            if (value.isNotEmpty()) {
                map[key] = value
            }
        }
        return map
    }

    private fun findFeatureAt(x: Float, y: Float): Feature? {
        val mappedPoint = floatArrayOf(x, y)
        inverseMatrix.mapPoints(mappedPoint)
        val wrapWidth = contentBounds.width()
        val wrappedX = if (wrapWidth > 0f) {
            val relativeX = mappedPoint[0] - contentBounds.left
            val normalized = ((relativeX % wrapWidth) + wrapWidth) % wrapWidth
            contentBounds.left + normalized
        } else {
            mappedPoint[0]
        }
        val mappedX = wrappedX.toInt()
        val mappedY = mappedPoint[1].toInt()
        projectedFeatures.forEach { projectedFeature ->
            projectedFeature.regions.forEach { region ->
                if (region.contains(mappedX, mappedY)) {
                    return projectedFeature.feature
                }
            }
        }
        return null
    }

    private fun resetTransform() {
        drawMatrix.reset()
        currentScale = INITIAL_SCALE
        if (width > 0 && height > 0) {
            drawMatrix.postScale(currentScale, currentScale, width / 2f, height / 2f)
            constrainTranslation()
        } else {
            drawMatrix.invert(inverseMatrix)
        }
        invalidate()
    }

    private fun constrainTranslation() {
        if (width <= 0 || height <= 0) {
            drawMatrix.invert(inverseMatrix)
            return
        }

        if (contentBounds.isEmpty) {
            drawMatrix.invert(inverseMatrix)
            return
        }

        transformedBounds.set(contentBounds)
        drawMatrix.mapRect(transformedBounds)

        var dy = 0f

        val viewWidth = width.toFloat()
        val viewHeight = height.toFloat()

        if (transformedBounds.height() <= viewHeight) {
            dy = viewHeight / 2f - transformedBounds.centerY()
        } else {
            if (transformedBounds.top > 0f) {
                dy = -transformedBounds.top
            } else if (transformedBounds.bottom < viewHeight) {
                dy = viewHeight - transformedBounds.bottom
            }
        }

        if (dy != 0f) {
            drawMatrix.postTranslate(0f, dy)
            drawMatrix.mapRect(transformedBounds)
        }

        val wrapWidth = contentBounds.width() * currentScale
        if (wrapWidth > 0f) {
            while (transformedBounds.right < 0f) {
                drawMatrix.postTranslate(wrapWidth, 0f)
                transformedBounds.offset(wrapWidth, 0f)
            }
            while (transformedBounds.left > viewWidth) {
                drawMatrix.postTranslate(-wrapWidth, 0f)
                transformedBounds.offset(-wrapWidth, 0f)
            }
        }

        drawMatrix.invert(inverseMatrix)
    }

    private fun drawProjectedFeatures(canvas: Canvas) {
        projectedFeatures.forEach { projected ->
            val style = projected.feature.id
                ?.uppercase(Locale.ROOT)
                ?.let { featureStyles[it] }

            fillPaint.color = style?.fillColor ?: defaultFillColor
            strokePaint.color = style?.strokeColor ?: defaultStrokeColor

            projected.paths.forEach { path ->
                canvas.drawPath(path, fillPaint)
                canvas.drawPath(path, strokePaint)
            }
        }
    }

    fun focusOnCountry(isoCode: String, animate: Boolean = true) {
        val normalizedIso = isoCode.trim().uppercase(Locale.ROOT)
        if (normalizedIso.isEmpty()) return
        if (!isReadyForFocus()) {
            post { focusOnCountry(normalizedIso, animate) }
            return
        }
        val feature = projectedFeatures.firstOrNull { projected ->
            projected.feature.id?.uppercase(Locale.ROOT) == normalizedIso
        } ?: return
        val bounds = feature.bounds
        if (bounds.isEmpty) return
        val viewWidth = width.toFloat()
        val viewHeight = height.toFloat()
        if (viewWidth <= 0f || viewHeight <= 0f) return

        val padding = resources.getDimension(R.dimen.map_focus_padding)
        val availableWidth = (viewWidth - padding * 2f).coerceAtLeast(1f)
        val availableHeight = (viewHeight - padding * 2f).coerceAtLeast(1f)
        val featureWidth = bounds.width().coerceAtLeast(1f)
        val featureHeight = bounds.height().coerceAtLeast(1f)
        val scale = min(availableWidth / featureWidth, availableHeight / featureHeight)
        val targetScale = (scale * FOCUS_SAFE_SCALE_FACTOR).coerceIn(MIN_SCALE, MAX_SCALE)

        animateToBounds(bounds, targetScale, animate)
    }

    private fun isReadyForFocus(): Boolean {
        return width > 0 && height > 0 && projectedFeatures.isNotEmpty()
    }

    private fun animateToBounds(bounds: RectF, targetScale: Float, animate: Boolean) {
        val startScale = currentScale
        val endMatrix = buildFocusedMatrix(bounds, targetScale, startScale)
        focusAnimator?.cancel()
        if (!animate) {
            drawMatrix.set(endMatrix)
            currentScale = targetScale
            constrainTranslation()
            invalidate()
            return
        }

        val startMatrix = Matrix(drawMatrix)
        focusAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = FOCUS_ANIMATION_DURATION
            interpolator = DecelerateInterpolator()
            addUpdateListener { animator ->
                val fraction = animator.animatedFraction
                interpolateMatrix(startMatrix, endMatrix, fraction)
                currentScale = startScale + (targetScale - startScale) * fraction
                updateInverseMatrixOnly()
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    drawMatrix.set(endMatrix)
                    currentScale = targetScale
                    constrainTranslation()
                    invalidate()
                }

                override fun onAnimationCancel(animation: Animator) {
                    constrainTranslation()
                }
            })
            start()
        }
    }

    private fun buildFocusedMatrix(bounds: RectF, targetScale: Float, startScale: Float): Matrix {
        val matrix = Matrix(drawMatrix)
        val scaleFactor = (targetScale / startScale).takeIf { it.isFinite() && it > 0f } ?: 1f
        val pivotX = bounds.centerX()
        val pivotY = bounds.centerY()
        matrix.postScale(scaleFactor, scaleFactor, pivotX, pivotY)
        val mappedCenter = floatArrayOf(pivotX, pivotY)
        matrix.mapPoints(mappedCenter)
        val dx = width / 2f - mappedCenter[0]
        val dy = height / 2f - mappedCenter[1]
        matrix.postTranslate(dx, dy)
        return matrix
    }

    private fun interpolateMatrix(start: Matrix, end: Matrix, fraction: Float) {
        start.getValues(startMatrixValues)
        end.getValues(endMatrixValues)
        for (i in 0 until 9) {
            animatedMatrixValues[i] = startMatrixValues[i] +
                (endMatrixValues[i] - startMatrixValues[i]) * fraction
        }
        drawMatrix.setValues(animatedMatrixValues)
    }

    private fun updateInverseMatrixOnly() {
        drawMatrix.invert(inverseMatrix)
    }

    override fun onDetachedFromWindow() {
        focusAnimator?.cancel()
        super.onDetachedFromWindow()
    }

    private inner class ScaleListener : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            val newScale = (currentScale * detector.scaleFactor).coerceIn(MIN_SCALE, MAX_SCALE)
            val scaleDelta = newScale / currentScale
            if (!scaleDelta.isFinite() || scaleDelta == 1f) {
                return true
            }
            currentScale = newScale
            drawMatrix.postScale(scaleDelta, scaleDelta, detector.focusX, detector.focusY)
            constrainTranslation()
            invalidate()
            return true
        }

        override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
            return true
        }

        override fun onScaleEnd(detector: ScaleGestureDetector) {
            super.onScaleEnd(detector)
        }
    }
}
