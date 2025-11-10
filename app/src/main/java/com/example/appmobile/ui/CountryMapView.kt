package com.example.appmobile.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import androidx.annotation.RawRes
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.min

class CountryMapView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private data class GeoPoint(val lon: Double, val lat: Double)
    private data class GeoPolygon(val rings: List<List<GeoPoint>>)

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(70, 0, 132, 255)
    }

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.argb(200, 0, 122, 255)
        strokeWidth = 2f * resources.displayMetrics.density
    }

    private var polygons: List<GeoPolygon> = emptyList()
    private var projectedPaths: List<Path> = emptyList()

    private var minLon: Double = 0.0
    private var maxLon: Double = 0.0
    private var minLat: Double = 0.0
    private var maxLat: Double = 0.0

    fun loadCountryFromGeoJson(@RawRes resId: Int, featureId: String? = null) {
        val geoJsonText = resources.openRawResource(resId)
            .bufferedReader()
            .use { it.readText() }

        val featureCollection = JSONObject(geoJsonText)
        polygons = extractPolygons(featureCollection, featureId)

        updateBounds()
        buildPaths(width, height)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        buildPaths(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (projectedPaths.isEmpty()) return

        projectedPaths.forEach { path ->
            canvas.drawPath(path, fillPaint)
            canvas.drawPath(path, strokePaint)
        }
    }

    private fun extractPolygons(collection: JSONObject, featureId: String?): List<GeoPolygon> {
        val features = collection.optJSONArray("features") ?: return emptyList()
        val polygons = mutableListOf<GeoPolygon>()

        for (i in 0 until features.length()) {
            val feature = features.optJSONObject(i) ?: continue
            if (!featureMatches(feature, featureId)) continue

            val geometry = feature.optJSONObject("geometry") ?: continue
            when (geometry.optString("type")) {
                "Polygon" -> polygons += GeoPolygon(parseRings(geometry.optJSONArray("coordinates")))
                "MultiPolygon" -> {
                    val multi = geometry.optJSONArray("coordinates") ?: continue
                    for (j in 0 until multi.length()) {
                        polygons += GeoPolygon(parseRings(multi.optJSONArray(j)))
                    }
                }
            }

            if (featureId != null && polygons.isNotEmpty()) {
                break
            }
        }

        return polygons
    }

    private fun featureMatches(feature: JSONObject, featureId: String?): Boolean {
        if (featureId == null) return true
        val idMatches = feature.optString("id") == featureId
        val nameMatches = feature.optJSONObject("properties")?.optString("name") == featureId
        return idMatches || nameMatches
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
        if (polygons.isEmpty()) {
            minLon = 0.0
            maxLon = 0.0
            minLat = 0.0
            maxLat = 0.0
            projectedPaths = emptyList()
            return
        }

        var minLonValue = Double.POSITIVE_INFINITY
        var maxLonValue = Double.NEGATIVE_INFINITY
        var minLatValue = Double.POSITIVE_INFINITY
        var maxLatValue = Double.NEGATIVE_INFINITY

        polygons.forEach { polygon ->
            polygon.rings.forEach { ring ->
                ring.forEach { point ->
                    if (point.lon < minLonValue) minLonValue = point.lon
                    if (point.lon > maxLonValue) maxLonValue = point.lon
                    if (point.lat < minLatValue) minLatValue = point.lat
                    if (point.lat > maxLatValue) maxLatValue = point.lat
                }
            }
        }

        minLon = minLonValue
        maxLon = maxLonValue
        minLat = minLatValue
        maxLat = maxLatValue
    }

    private fun buildPaths(width: Int, height: Int) {
        if (width <= 0 || height <= 0 || polygons.isEmpty()) {
            projectedPaths = emptyList()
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

        val paths = mutableListOf<Path>()
        polygons.forEach { polygon ->
            polygon.rings.forEach { ring ->
                if (ring.isEmpty()) return@forEach
                val path = Path()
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
                paths += path
            }
        }

        projectedPaths = paths
        invalidate()
    }
}
