package com.stepassist.app.ui.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.CornerPathEffect
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import com.stepassist.app.data.db.GpsPointEntity
import com.stepassist.app.domain.AnalyticsEngine

class RouteMapView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var gpsPoints: List<GpsPointEntity> = emptyList()
    private var replayProgressPercent: Float = 1.0f // 0.0 to 1.0

    private val bgPaint = Paint().apply {
        color = Color.parseColor("#FDF7F9")
    }

    private val gridPaint = Paint().apply {
        color = Color.parseColor("#EAEAEA")
        strokeWidth = 2f
        style = Paint.Style.STROKE
        pathEffect = DashPathEffect(floatArrayOf(10f, 10f), 0f)
    }

    private val routePaint = Paint().apply {
        color = Color.parseColor("#D81B60")
        strokeWidth = 8f
        style = Paint.Style.STROKE
        isAntiAlias = true
        pathEffect = CornerPathEffect(15f)
    }

    private val startPinPaint = Paint().apply {
        color = Color.parseColor("#4CAF50")
        isAntiAlias = true
        style = Paint.Style.FILL
    }

    private val endPinPaint = Paint().apply {
        color = Color.parseColor("#E91E63")
        isAntiAlias = true
        style = Paint.Style.FILL
    }

    private val pinTextPaint = Paint().apply {
        color = Color.WHITE
        textSize = 28f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
    }

    private val badgeBgPaint = Paint().apply {
        color = Color.parseColor("#9C27B0")
        isAntiAlias = true
        style = Paint.Style.FILL
    }

    private val badgeTextPaint = Paint().apply {
        color = Color.WHITE
        textSize = 22f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
    }

    private val replayCursorPaint = Paint().apply {
        color = Color.parseColor("#00BCD4")
        isAntiAlias = true
        style = Paint.Style.FILL
    }

    fun setRoutePoints(points: List<GpsPointEntity>) {
        this.gpsPoints = points
        invalidate()
    }

    fun setReplayProgress(progress: Float) {
        this.replayProgressPercent = progress.coerceIn(0f, 1f)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0) return

        // Draw Map Canvas Background
        canvas.drawRoundRect(RectF(0f, 0f, w, h), 24f, 24f, bgPaint)

        // Draw Map Grid Lines
        val gridCols = 5
        for (i in 1 until gridCols) {
            val x = i * (w / gridCols)
            canvas.drawLine(x, 0f, x, h, gridPaint)
        }
        val gridRows = 5
        for (i in 1 until gridRows) {
            val y = i * (h / gridRows)
            canvas.drawLine(0f, y, w, y, gridPaint)
        }

        if (gpsPoints.isEmpty()) return

        val padding = 60f
        val mapWidth = w - (padding * 2)
        val mapHeight = h - (padding * 2)

        val minLat = gpsPoints.minOf { it.latitude }
        val maxLat = gpsPoints.maxOf { it.latitude }
        val minLng = gpsPoints.minOf { it.longitude }
        val maxLng = gpsPoints.maxOf { it.longitude }

        val latSpan = (maxLat - minLat).let { if (it == 0.0) 0.0001 else it }
        val lngSpan = (maxLng - minLng).let { if (it == 0.0) 0.0001 else it }

        fun projectPoint(lat: Double, lng: Double): Pair<Float, Float> {
            val x = padding + ((lng - minLng) / lngSpan * mapWidth).toFloat()
            val y = padding + (mapHeight - ((lat - minLat) / latSpan * mapHeight)).toFloat()
            return Pair(x, y)
        }

        val visibleCount = (gpsPoints.size * replayProgressPercent).toInt().coerceIn(1, gpsPoints.size)
        val visiblePoints = gpsPoints.take(visibleCount)

        if (visiblePoints.size >= 2) {
            val path = Path()
            val (startX, startY) = projectPoint(visiblePoints.first().latitude, visiblePoints.first().longitude)
            path.moveTo(startX, startY)

            for (i in 1 until visiblePoints.size) {
                val (x, y) = projectPoint(visiblePoints[i].latitude, visiblePoints[i].longitude)
                path.lineTo(x, y)
            }
            canvas.drawPath(path, routePaint)
        }

        // Draw Start Pin
        val (firstX, firstY) = projectPoint(gpsPoints.first().latitude, gpsPoints.first().longitude)
        canvas.drawCircle(firstX, firstY, 22f, startPinPaint)
        canvas.drawText("S", firstX, firstY + 9f, pinTextPaint)

        // Draw Distance Milestone Badges (1km, 2km...)
        var accumDist = 0.0
        var lastKmMarked = 0
        for (i in 1 until gpsPoints.size) {
            val p1 = gpsPoints[i - 1]
            val p2 = gpsPoints[i]
            accumDist += AnalyticsEngine.haversineMeters(p1.latitude, p1.longitude, p2.latitude, p2.longitude)
            val km = (accumDist / 1000.0).toInt()
            if (km > lastKmMarked) {
                lastKmMarked = km
                val (mx, my) = projectPoint(p2.latitude, p2.longitude)
                canvas.drawCircle(mx, my, 18f, badgeBgPaint)
                canvas.drawText("${km}k", mx, my + 7f, badgeTextPaint)
            }
        }

        // Draw End Pin if full route rendered
        if (gpsPoints.size >= 2) {
            val (lastX, lastY) = projectPoint(gpsPoints.last().latitude, gpsPoints.last().longitude)
            canvas.drawCircle(lastX, lastY, 22f, endPinPaint)
            canvas.drawText("E", lastX, lastY + 9f, pinTextPaint)
        }

        // Draw Interactive Replay Cursor
        if (visiblePoints.isNotEmpty() && replayProgressPercent < 1.0f) {
            val currentPt = visiblePoints.last()
            val (cx, cy) = projectPoint(currentPt.latitude, currentPt.longitude)
            canvas.drawCircle(cx, cy, 26f, replayCursorPaint)
            canvas.drawCircle(cx, cy, 14f, startPinPaint)
        }
    }
}
