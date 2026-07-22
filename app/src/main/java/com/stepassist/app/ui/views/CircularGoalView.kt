package com.stepassist.app.ui.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View

class CircularGoalView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var currentSteps: Int = 0
    private var goalSteps: Int = 10000

    private val bgRingPaint = Paint().apply {
        color = Color.parseColor("#FCE4EC")
        strokeWidth = 24f
        style = Paint.Style.STROKE
        isAntiAlias = true
    }

    private val progressRingPaint = Paint().apply {
        color = Color.parseColor("#D81B60")
        strokeWidth = 24f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        isAntiAlias = true
    }

    private val percentTextPaint = Paint().apply {
        color = Color.parseColor("#C2185B")
        textSize = 54f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
    }

    private val labelTextPaint = Paint().apply {
        color = Color.GRAY
        textSize = 26f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
    }

    fun setGoalProgress(steps: Int, goal: Int) {
        this.currentSteps = steps
        this.goalSteps = if (goal > 0) goal else 10000
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0) return

        val size = Math.min(w, h)
        val padding = 30f
        val stroke = 24f
        val rect = RectF(
            (w - size) / 2 + padding + stroke / 2,
            (h - size) / 2 + padding + stroke / 2,
            (w + size) / 2 - padding - stroke / 2,
            (h + size) / 2 - padding - stroke / 2
        )

        // Background Track Ring
        canvas.drawArc(rect, 0f, 360f, false, bgRingPaint)

        // Progress Arc
        val ratio = (currentSteps.toFloat() / goalSteps.toFloat()).coerceIn(0f, 1f)
        val sweepAngle = ratio * 360f
        canvas.drawArc(rect, -90f, sweepAngle, false, progressRingPaint)

        // Percent Text inside ring
        val percent = (ratio * 100).toInt()
        val cx = w / 2f
        val cy = h / 2f

        canvas.drawText("$percent%", cx, cy - 5f, percentTextPaint)
        canvas.drawText("Daily Goal", cx, cy + 32f, labelTextPaint)
    }
}
