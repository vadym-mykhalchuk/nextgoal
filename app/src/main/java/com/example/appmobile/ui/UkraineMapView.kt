package com.example.appmobile.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.util.TypedValue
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

    private val polygons = mutableListOf<GeoPolygon>()
    private val paths = mutableListOf<Path>()

    private var mapReadyListener: (() -> Unit)? = null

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
        if (paths.isEmpty()) return

        fillPaint.color = fillColor
        paths.forEach { path ->
            canvas.drawPath(path, fillPaint)
            canvas.drawPath(path, strokePaint)
        }
    }

    private fun loadGeoJson() {
        val inputStream = resources.openRawResource(R.raw.ukraine_outline)
        val json = inputStream.bufferedReader().use { it.readText() }
        val root = JSONObject(json)
        val features = root.optJSONArray("features") ?: return

        for (i in 0 until features.length()) {
            val feature = features.optJSONObject(i) ?: continue
            val geometry = feature.optJSONObject("geometry") ?: continue
            val type = geometry.optString("type")
            val coordinates = geometry.optJSONArray("coordinates") ?: continue

            when (type) {
                "Polygon" -> parsePolygon(coordinates)
                "MultiPolygon" -> parseMultiPolygon(coordinates)
            }
        }
    }

    private fun parseMultiPolygon(coordinates: JSONArray) {
        for (i in 0 until coordinates.length()) {
            val polygonArray = coordinates.optJSONArray(i) ?: continue
            parsePolygon(polygonArray)
        }
    }

    private fun parsePolygon(coordinates: JSONArray) {
        val rings = mutableListOf<List<GeoPoint>>()
        for (i in 0 until coordinates.length()) {
            val ringArray = coordinates.optJSONArray(i) ?: continue
            val ringPoints = mutableListOf<GeoPoint>()
            for (j in 0 until ringArray.length()) {
                val element = ringArray.opt(j)
                addPointsFromElement(element, ringPoints)
            }
            if (ringPoints.isNotEmpty()) {
                rings.add(ringPoints)
            }
        }
        if (rings.isNotEmpty()) {
            polygons.add(GeoPolygon(rings))
        }
    }

    private fun addPointsFromElement(element: Any?, ringPoints: MutableList<GeoPoint>) {
        if (element !is JSONArray || element.length() == 0) return

        val firstEntry = element.opt(0)
        if (firstEntry is JSONArray) {
            for (k in 0 until element.length()) {
                val nestedArray = element.optJSONArray(k) ?: continue
                addPointIfValid(nestedArray, ringPoints)
            }
        } else {
            addPointIfValid(element, ringPoints)
        }
    }

    private fun addPointIfValid(pointArray: JSONArray, ringPoints: MutableList<GeoPoint>) {
        if (pointArray.length() < 2) return
        val longitude = pointArray.optDouble(0, Double.NaN)
        val latitude = pointArray.optDouble(1, Double.NaN)
        if (!longitude.isFinite() || !latitude.isFinite()) return

        ringPoints.add(GeoPoint(longitude, latitude))
        updateBounds(longitude, latitude)
    }

    private fun updateBounds(longitude: Double, latitude: Double) {
        if (longitude < minLongitude) minLongitude = longitude
        if (longitude > maxLongitude) maxLongitude = longitude
        if (latitude < minLatitude) minLatitude = latitude
        if (latitude > maxLatitude) maxLatitude = latitude
    }

    private fun buildPaths(viewWidth: Int, viewHeight: Int) {
        if (polygons.isEmpty()) return
        if (!boundsAreValid()) return

        val longitudeRange = maxLongitude - minLongitude
        val latitudeRange = maxLatitude - minLatitude
        if (longitudeRange == 0.0 || latitudeRange == 0.0) return

        val width = viewWidth.toDouble()
        val height = viewHeight.toDouble()
        val scale = min(width / longitudeRange, height / latitudeRange)

        val offsetX = (width - longitudeRange * scale) / 2.0
        val offsetY = (height - latitudeRange * scale) / 2.0

        paths.clear()
        var hasPaths = false
        polygons.forEach { polygon ->
            val path = Path().apply {
                fillType = Path.FillType.EVEN_ODD
            }
            polygon.rings.forEachIndexed { ringIndex, ring ->
                ring.forEachIndexed { pointIndex, point ->
                    val x = ((point.longitude - minLongitude) * scale + offsetX).toFloat()
                    val y = ((maxLatitude - point.latitude) * scale + offsetY).toFloat()
                    if (pointIndex == 0) {
                        if (ringIndex == 0) {
                            path.moveTo(x, y)
                        } else {
                            path.moveTo(x, y)
                        }
                    } else {
                        path.lineTo(x, y)
                    }
                }
                path.close()
            }
            paths.add(path)
            hasPaths = true
        }
        invalidate()
        if (hasPaths) {
            mapReadyListener?.invoke()
        }
    }

    fun setOnMapReadyListener(listener: (() -> Unit)?) {
        mapReadyListener = listener
        if (paths.isNotEmpty() && listener != null) {
            listener.invoke()
        }
    }

    private fun boundsAreValid(): Boolean {
        return minLongitude != Double.POSITIVE_INFINITY &&
            maxLongitude != Double.NEGATIVE_INFINITY &&
            minLatitude != Double.POSITIVE_INFINITY &&
            maxLatitude != Double.NEGATIVE_INFINITY
    }

    private data class GeoPoint(val longitude: Double, val latitude: Double)

    private data class GeoPolygon(val rings: List<List<GeoPoint>>)
}
