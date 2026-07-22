package com.stepassist.app.ui.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.CornerPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View

class LiveGraphView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    // Multi-series dataset buffers
    private val seriesData = mutableMapOf<String, MutableList<Float>>()
    private val seriesColors = mutableMapOf<String, Int>()

    private val gridPaint = Paint().apply {
        color = Color.parseColor("#E0E0E0")
        strokeWidth = 1.5f
        style = Paint.Style.STROKE
    }

    private val textPaint = Paint().apply {
        color = Color.GRAY
        textSize = 26f
        isAntiAlias = true
    }

    private val linePaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.STROKE
        strokeWidth = 5f
        pathEffect = CornerPathEffect(12f)
    }

    private val fillPaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.FILL
    }

    private var maxDataPoints = 60
    private var isMultiSeries = false

    fun setSingleSeriesData(values: List<Float>, color: Int = Color.parseColor("#D81B60")) {
        isMultiSeries = false
        seriesData.clear()
        seriesColors.clear()
        seriesData["default"] = values.takeLast(maxDataPoints).toMutableList()
        seriesColors["default"] = color
        invalidate()
    }

    fun setMultiSeriesData(series: Map<String, List<Float>>, colors: Map<String, Int>) {
        isMultiSeries = true
        seriesData.clear()
        seriesColors.clear()
        for ((key, list) in series) {
            seriesData[key] = list.takeLast(maxDataPoints).toMutableList()
            seriesColors[key] = colors[key] ?: Color.MAGENTA
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val width = width.toFloat()
        val height = height.toFloat()
        if (width <= 0 || height <= 0 || seriesData.isEmpty()) return

        val paddingLeft = 40f
        val paddingRight = 30f
        val paddingTop = 30f
        val paddingBottom = 40f

        val graphWidth = width - paddingLeft - paddingRight
        val graphHeight = height - paddingTop - paddingBottom

        // Draw grid lines
        val gridLines = 4
        for (i in 0..gridLines) {
            val y = paddingTop + i * (graphHeight / gridLines)
            canvas.drawLine(paddingLeft, y, width - paddingRight, y, gridPaint)
        }

        // Determine min and max Y bounds across all series
        var minY = Float.MAX_VALUE
        var maxY = Float.MIN_VALUE

        for ((_, list) in seriesData) {
            for (v in list) {
                if (v < minY) minY = v
                if (v > maxY) maxY = v
            }
        }

        if (minY == Float.MAX_VALUE || maxY == Float.MIN_VALUE) {
            minY = 0f
            maxY = 10f
        } else if (maxY == minY) {
            maxY += 1f
            minY -= 1f
        }

        val rangeY = maxY - minY

        // Render each series line & gradient fill
        for ((name, data) in seriesData) {
            if (data.size < 2) continue

            val color = seriesColors[name] ?: Color.parseColor("#D81B60")
            linePaint.color = color

            val path = Path()
            val fillPath = Path()

            val stepX = graphWidth / (maxDataPoints - 1).coerceAtLeast(1)

            val startX = paddingLeft
            val firstY = paddingTop + graphHeight - ((data[0] - minY) / rangeY) * graphHeight
            path.moveTo(startX, firstY)
            fillPath.moveTo(startX, paddingTop + graphHeight)
            fillPath.lineTo(startX, firstY)

            for (i in 1 until data.size) {
                val x = paddingLeft + i * stepX
                val y = paddingTop + graphHeight - ((data[i] - minY) / rangeY) * graphHeight
                path.lineTo(x, y)
                fillPath.lineTo(x, y)
            }

            val lastX = paddingLeft + (data.size - 1) * stepX
            fillPath.lineTo(lastX, paddingTop + graphHeight)
            fillPath.close()

            // Apply gradient fill for single series
            if (!isMultiSeries) {
                fillPaint.shader = LinearGradient(
                    0f, paddingTop, 0f, height - paddingBottom,
                    Color.parseColor("#40D81B60"), Color.TRANSPARENT, Shader.TileMode.CLAMP
                )
                canvas.drawPath(fillPath, fillPaint)
            }

            canvas.drawPath(path, linePaint)
        }

        // Draw Y min/max labels
        canvas.drawText("%.1f".format(maxY), 5f, paddingTop + 20f, textPaint)
        canvas.drawText("%.1f".format(minY), 5f, height - paddingBottom, textPaint)
    }
}
