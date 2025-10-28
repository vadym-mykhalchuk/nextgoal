package com.example.appmobile.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Region
import android.util.AttributeSet
import android.util.TypedValue
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import androidx.annotation.ColorInt
import androidx.annotation.RawRes
import androidx.core.content.ContextCompat
import com.example.appmobile.R
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.min

/**
 * A reusable map view capable of rendering arbitrary GeoJSON polygons.
 * World map polygons can be loaded later via [loadGeoJsonData] or [loadGeoJsonResource].
 */
class WorldMapView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val regions = mutableListOf<GeoRegion>()
    private val regionShapes = mutableListOf<RegionShape>()

    private var mapReadyListener: (() -> Unit)? = null
    private var regionClickListener: ((MapRegion) -> Unit)? = null
    private var pressedRegion: RegionShape? = null

    private val scaleGestureDetector = ScaleGestureDetector(context, ScaleListener())
    private var scaleFactor = 1f
    private var scalePivotX = 0f
    private var scalePivotY = 0f
    private var isScaling = false

    private var minLongitude = Double.POSITIVE_INFINITY
    private var maxLongitude = Double.NEGATIVE_INFINITY
    private var minLatitude = Double.POSITIVE_INFINITY
    private var maxLatitude = Double.NEGATIVE_INFINITY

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

    @ColorInt
    private val fillColor = ContextCompat.getColor(context, R.color.map_region_default)

    @ColorInt
    private val strokeColor = ContextCompat.getColor(context, R.color.map_region_stroke)

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        isClickable = true
        strokePaint.color = strokeColor
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) {
            scalePivotX = w / 2f
            scalePivotY = h / 2f
            rebuildPaths()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (regionShapes.isEmpty()) return

        fillPaint.color = fillColor
        canvas.save()
        canvas.scale(scaleFactor, scaleFactor, scalePivotX, scalePivotY)
        regionShapes.forEach { shape ->
            canvas.drawPath(shape.path, fillPaint)
            canvas.drawPath(shape.path, strokePaint)
        }
        canvas.restore()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (regionShapes.isEmpty()) return super.onTouchEvent(event)

        scaleGestureDetector.onTouchEvent(event)
        if (isScaling || event.pointerCount > 1) {
            return true
        }

        val (mappedX, mappedY) = mapToOriginalCoordinates(event.x, event.y)
        val mappedXInt = mappedX.toInt()
        val mappedYInt = mappedY.toInt()

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                val region = findRegionAt(mappedXInt, mappedYInt)
                pressedRegion = region
                return region != null
            }

            MotionEvent.ACTION_UP -> {
                val region = findRegionAt(mappedXInt, mappedYInt)
                val consumed = region != null && region == pressedRegion
                pressedRegion = null
                if (consumed) {
                    performClick()
                    regionClickListener?.invoke(region!!.region)
                    return true
                }
            }

            MotionEvent.ACTION_CANCEL -> pressedRegion = null
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    /**
     * Clears all loaded polygons and resets the current state of the map.
     */
    fun clearMap() {
        regions.clear()
        regionShapes.clear()
        resetBounds()
        invalidate()
    }

    /**
     * Loads map data from a raw resource containing GeoJSON polygons.
     */
    fun loadGeoJsonResource(@RawRes rawResId: Int) {
        val geoJson = resources.openRawResource(rawResId).bufferedReader().use { it.readText() }
        loadGeoJsonData(geoJson)
    }

    /**
     * Loads map data from a GeoJSON string. Expected geometry types: Polygon and MultiPolygon.
     */
    fun loadGeoJsonData(geoJson: String) {
        clearMap()
        val root = JSONObject(geoJson)
        val features = root.optJSONArray("features") ?: return

        for (i in 0 until features.length()) {
            val feature = features.optJSONObject(i) ?: continue
            val properties = feature.optJSONObject("properties")
            val id = resolveRegionId(properties, i)
            val name = resolveRegionName(properties, id)
            val geometry = feature.optJSONObject("geometry") ?: continue
            val type = geometry.optString("type")
            val coordinates = geometry.optJSONArray("coordinates") ?: continue

            val region = GeoRegion(id, name)
            when (type) {
                "Polygon" -> parsePolygon(region, coordinates)
                "MultiPolygon" -> parseMultiPolygon(region, coordinates)
            }
            if (region.polygons.isNotEmpty()) {
                regions.add(region)
            }
        }

        rebuildPaths()
    }

    private fun resolveRegionId(properties: JSONObject?, index: Int): String {
        if (properties == null) return "region_$index"
        for (key in REGION_ID_KEYS) {
            val id = properties.optString(key)
            if (id.isNotBlank()) {
                return id.trim()
            }
        }
        return "region_$index"
    }

    private fun resolveRegionName(properties: JSONObject?, fallbackId: String): String {
        if (properties == null) return fallbackId
        for (key in REGION_NAME_KEYS) {
            val name = properties.optString(key)
            if (name.isNotBlank()) {
                return name.trim()
            }
        }
        return fallbackId
    }

    fun setOnMapReadyListener(listener: (() -> Unit)?) {
        mapReadyListener = listener
        if (regionShapes.isNotEmpty() && listener != null) {
            listener.invoke()
        }
    }

    fun setOnRegionClickListener(listener: ((MapRegion) -> Unit)?) {
        regionClickListener = listener
    }

    private fun rebuildPaths() {
        if (width <= 0 || height <= 0) return
        buildPaths(width, height)
    }

    private fun parseMultiPolygon(region: GeoRegion, coordinates: JSONArray) {
        for (i in 0 until coordinates.length()) {
            val polygonArray = coordinates.optJSONArray(i) ?: continue
            parsePolygon(region, polygonArray)
        }
    }

    private fun parsePolygon(region: GeoRegion, coordinates: JSONArray) {
        val rings = mutableListOf<List<GeoPoint>>()
        collectRings(coordinates, rings)
        if (rings.isNotEmpty()) {
            region.polygons.add(GeoPolygon(rings))
        }
    }

    private fun collectRings(array: JSONArray, rings: MutableList<List<GeoPoint>>) {
        if (array.length() == 0) return

        val firstElement = array.opt(0)
        if (firstElement is JSONArray && isCoordinatePair(firstElement)) {
            val ringPoints = mutableListOf<GeoPoint>()
            for (i in 0 until array.length()) {
                val pointArray = array.optJSONArray(i) ?: continue
                val longitude = pointArray.optDouble(0)
                val latitude = pointArray.optDouble(1)
                if (longitude.isNaN() || latitude.isNaN()) continue
                ringPoints.add(GeoPoint(longitude, latitude))
                updateBounds(longitude, latitude)
            }
            if (ringPoints.isNotEmpty()) {
                rings.add(ringPoints)
            }
        } else {
            for (i in 0 until array.length()) {
                val childArray = array.optJSONArray(i) ?: continue
                collectRings(childArray, rings)
            }
        }
    }

    private fun isCoordinatePair(array: JSONArray): Boolean {
        if (array.length() < 2) return false
        val longitude = array.optDouble(0)
        val latitude = array.optDouble(1)
        return !longitude.isNaN() && !latitude.isNaN()
    }

    private fun resetBounds() {
        minLongitude = Double.POSITIVE_INFINITY
        maxLongitude = Double.NEGATIVE_INFINITY
        minLatitude = Double.POSITIVE_INFINITY
        maxLatitude = Double.NEGATIVE_INFINITY
    }

    private fun updateBounds(longitude: Double, latitude: Double) {
        if (longitude < minLongitude) minLongitude = longitude
        if (longitude > maxLongitude) maxLongitude = longitude
        if (latitude < minLatitude) minLatitude = latitude
        if (latitude > maxLatitude) maxLatitude = latitude
    }

    private fun buildPaths(viewWidth: Int, viewHeight: Int) {
        if (regions.isEmpty()) return
        if (!boundsAreValid()) return

        val longitudeRange = maxLongitude - minLongitude
        val latitudeRange = maxLatitude - minLatitude
        if (longitudeRange == 0.0 || latitudeRange == 0.0) return

        val width = viewWidth.toDouble()
        val height = viewHeight.toDouble()
        val scale = min(width / longitudeRange, height / latitudeRange)

        val offsetX = (width - longitudeRange * scale) / 2.0
        val offsetY = (height - latitudeRange * scale) / 2.0

        regionShapes.clear()
        var hasPaths = false
        regions.forEach { region ->
            val path = Path().apply {
                fillType = Path.FillType.EVEN_ODD
            }
            region.polygons.forEach { polygon ->
                polygon.rings.forEach { ring ->
                    ring.forEachIndexed { index, point ->
                        val x = ((point.longitude - minLongitude) * scale + offsetX).toFloat()
                        val y = ((maxLatitude - point.latitude) * scale + offsetY).toFloat()
                        if (index == 0) {
                            path.moveTo(x, y)
                        } else {
                            path.lineTo(x, y)
                        }
                    }
                    path.close()
                }
            }

            if (!path.isEmpty) {
                val bounds = RectF()
                path.computeBounds(bounds, true)
                if (!bounds.isEmpty) {
                    val clipRect = Rect()
                    bounds.roundOut(clipRect)
                    if (clipRect.width() == 0) {
                        clipRect.right = clipRect.left + 1
                    }
                    if (clipRect.height() == 0) {
                        clipRect.bottom = clipRect.top + 1
                    }
                    if (!clipRect.isEmpty) {
                        val clipRegion = Region(clipRect)
                        val touchRegion = Region()
                        touchRegion.setPath(path, clipRegion)
                        regionShapes.add(RegionShape(region.toMapRegion(), path, touchRegion))
                        hasPaths = true
                    }
                }
            }
        }
        invalidate()
        if (hasPaths) {
            mapReadyListener?.invoke()
        }
    }

    private fun findRegionAt(x: Int, y: Int): RegionShape? {
        return regionShapes.firstOrNull { shape -> shape.touchRegion.contains(x, y) }
    }

    private fun boundsAreValid(): Boolean {
        return minLongitude != Double.POSITIVE_INFINITY &&
            maxLongitude != Double.NEGATIVE_INFINITY &&
            minLatitude != Double.POSITIVE_INFINITY &&
            maxLatitude != Double.NEGATIVE_INFINITY
    }

    private data class GeoPoint(val longitude: Double, val latitude: Double)

    private data class GeoPolygon(val rings: List<List<GeoPoint>>)

    private data class GeoRegion(val id: String, val name: String, val polygons: MutableList<GeoPolygon> = mutableListOf())

    private data class RegionShape(val region: MapRegion, val path: Path, val touchRegion: Region)

    private fun GeoRegion.toMapRegion() = MapRegion(id, name)

    private fun mapToOriginalCoordinates(x: Float, y: Float): Pair<Float, Float> {
        if (scaleFactor == 1f) return Pair(x, y)
        val originalX = (x - scalePivotX) / scaleFactor + scalePivotX
        val originalY = (y - scalePivotY) / scaleFactor + scalePivotY
        return Pair(originalX, originalY)
    }

    private inner class ScaleListener : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
            isScaling = true
            scalePivotX = detector.focusX
            scalePivotY = detector.focusY
            pressedRegion = null
            return true
        }

        override fun onScale(detector: ScaleGestureDetector): Boolean {
            val previousScale = scaleFactor
            val previousPivotX = scalePivotX
            val previousPivotY = scalePivotY
            val newScale = (scaleFactor * detector.scaleFactor).coerceIn(MIN_SCALE, MAX_SCALE)
            scaleFactor = newScale
            scalePivotX = detector.focusX
            scalePivotY = detector.focusY
            if (newScale != previousScale || previousPivotX != scalePivotX || previousPivotY != scalePivotY) {
                invalidate()
            }
            return true
        }

        override fun onScaleEnd(detector: ScaleGestureDetector) {
            isScaling = false
        }
    }

    companion object {
        private const val MIN_SCALE = 0.8f
        private const val MAX_SCALE = 1.2f
        private val REGION_ID_KEYS = listOf(
            "id",
            "ID",
            "iso_a3",
            "ISO_A3",
            "iso_a2",
            "ISO_A2",
            "adm0_a3",
            "ADM0_A3"
        )
        private val REGION_NAME_KEYS = listOf(
            "name",
            "NAME",
            "name_en",
            "NAME_EN",
            "name_long",
            "NAME_LONG",
            "formal_en",
            "FORMAL_EN"
        )
    }
}

/**
 * Represents a region on the rendered map.
 */
data class MapRegion(val id: String, val name: String)
