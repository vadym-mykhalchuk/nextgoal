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
import android.view.View
import androidx.annotation.ColorInt
import androidx.core.content.ContextCompat
import com.example.appmobile.R
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.min

class UkraineMapView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val regions = mutableListOf<GeoRegion>()
    private val regionShapes = mutableListOf<RegionShape>()

    private var mapReadyListener: (() -> Unit)? = null
    private var regionClickListener: ((UkraineMapRegion) -> Unit)? = null
    private var pressedRegion: RegionShape? = null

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
        loadGeoJson()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) {
            buildPaths(w, h)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (regionShapes.isEmpty()) return

        fillPaint.color = fillColor
        regionShapes.forEach { shape ->
            canvas.drawPath(shape.path, fillPaint)
            canvas.drawPath(shape.path, strokePaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (regionShapes.isEmpty()) return super.onTouchEvent(event)

        val x = event.x.toInt()
        val y = event.y.toInt()

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                val region = findRegionAt(x, y)
                pressedRegion = region
                return region != null
            }

            MotionEvent.ACTION_UP -> {
                val region = findRegionAt(x, y)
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

    fun setOnMapReadyListener(listener: (() -> Unit)?) {
        mapReadyListener = listener
        if (regionShapes.isNotEmpty() && listener != null) {
            listener.invoke()
        }
    }

    fun setOnRegionClickListener(listener: ((UkraineMapRegion) -> Unit)?) {
        regionClickListener = listener
    }

    private fun loadGeoJson() {
        regions.clear()
        minLongitude = Double.POSITIVE_INFINITY
        maxLongitude = Double.NEGATIVE_INFINITY
        minLatitude = Double.POSITIVE_INFINITY
        maxLatitude = Double.NEGATIVE_INFINITY
        val inputStream = resources.openRawResource(R.raw.ukraine_outline)
        val json = inputStream.bufferedReader().use { it.readText() }
        val root = JSONObject(json)
        val features = root.optJSONArray("features") ?: return

        for (i in 0 until features.length()) {
            val feature = features.optJSONObject(i) ?: continue
            val properties = feature.optJSONObject("properties")
            val id = properties?.optString("id")?.takeIf { it.isNotBlank() } ?: "region_$i"
            val name = properties?.optString("name")?.takeIf { it.isNotBlank() } ?: id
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

    private data class RegionShape(val region: UkraineMapRegion, val path: Path, val touchRegion: Region)

    private fun GeoRegion.toMapRegion() = UkraineMapRegion(id, name)
}

data class UkraineMapRegion(val id: String, val name: String)
