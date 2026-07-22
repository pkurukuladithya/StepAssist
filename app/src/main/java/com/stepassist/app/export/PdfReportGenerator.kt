package com.stepassist.app.export

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.stepassist.app.data.db.GpsPointEntity
import com.stepassist.app.data.db.SensorSampleEntity
import com.stepassist.app.data.db.WalkEntity
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportGenerator {

    @Suppress("UNUSED_PARAMETER")
    fun generatePdfReport(
        context: Context,
        walk: WalkEntity,
        sensorSamples: List<SensorSampleEntity>,
        gpsPoints: List<GpsPointEntity>
    ): File {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 Size: 595 x 842 pt
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        val paint = Paint().apply {
            isAntiAlias = true
        }

        // Header Background Banner (Fuchsia)
        paint.color = Color.parseColor("#D81B60")
        canvas.drawRect(0f, 0f, 595f, 100f, paint)

        // Title
        paint.color = Color.WHITE
        paint.textSize = 24f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("StepAssist - Walk Summary Report", 30f, 45f, paint)

        paint.textSize = 12f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val dateFormat = SimpleDateFormat("EEEE, d MMMM yyyy - hh:mm a", Locale.getDefault())
        canvas.drawText("Recorded on: ${dateFormat.format(Date(walk.startTimeMillis))}", 30f, 70f, paint)
        canvas.drawText("App Version 1.0 (Offline Sensor Platform)", 300f, 70f, paint)

        // Section 1: Walk Information Card
        var y = 130f
        paint.color = Color.parseColor("#FCE4EC")
        canvas.drawRoundRect(30f, y, 565f, y + 60f, 12f, 12f, paint)

        paint.color = Color.parseColor("#C2185B")
        paint.textSize = 16f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(walk.name, 45f, y + 28f, paint)

        paint.color = Color.DKGRAY
        paint.textSize = 11f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val destText = if (!walk.destination.isNull_or_blank()) "Destination: ${walk.destination}" else "Destination: N/A"
        val notesText = if (!walk.notes.isNull_or_blank()) "Notes: ${walk.notes}" else ""
        canvas.drawText("$destText   $notesText", 45f, y + 48f, paint)

        // Section 2: Summary Metrics Grid
        y += 80f
        paint.color = Color.parseColor("#212121")
        paint.textSize = 14f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("Key Metrics Summary", 30f, y, paint)

        y += 15f
        val boxWidth = 125f
        val boxHeight = 55f

        val metrics = listOf(
            Pair("Duration", formatDuration(walk.durationMillis)),
            Pair("Distance", "%.2f km".format(walk.distanceMeters / 1000.0)),
            Pair("Steps", "${walk.stepCount}"),
            Pair("Avg Speed", "%.2f km/h".format(walk.avgSpeedMps * 3.6)),
            Pair("Max Speed", "%.2f km/h".format(walk.maxSpeedMps * 3.6)),
            Pair("Avg Pace", "%.2f min/km".format(walk.avgPaceMinPerKm)),
            Pair("Calories", "%.0f kcal".format(walk.caloriesKcal)),
            Pair("Elev Gain", "%.1f m".format(walk.elevationGainMeters))
        )

        for (i in metrics.indices) {
            val col = i % 4
            val row = i / 4
            val left = 30f + col * (boxWidth + 10f)
            val top = y + row * (boxHeight + 10f)

            paint.color = Color.parseColor("#FAFAFA")
            canvas.drawRoundRect(left, top, left + boxWidth, top + boxHeight, 8f, 8f, paint)
            paint.color = Color.parseColor("#E0E0E0")
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1f
            canvas.drawRoundRect(left, top, left + boxWidth, top + boxHeight, 8f, 8f, paint)
            paint.style = Paint.Style.FILL

            paint.color = Color.GRAY
            paint.textSize = 9f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText(metrics[i].first, left + 10f, top + 20f, paint)

            paint.color = Color.parseColor("#D81B60")
            paint.textSize = 13f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(metrics[i].second, left + 10f, top + 42f, paint)
        }

        // Section 3: Detailed Motion Analysis Table
        y += 2 * (boxHeight + 10f) + 25f
        paint.color = Color.parseColor("#212121")
        paint.textSize = 14f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("Comprehensive Motion & Biomechanical Analysis", 30f, y, paint)

        y += 15f
        val tableTop = y
        paint.color = Color.parseColor("#F8BBD0")
        canvas.drawRect(30f, tableTop, 565f, tableTop + 25f, paint)

        paint.color = Color.parseColor("#880E4F")
        paint.textSize = 10f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("Parameter", 40f, tableTop + 16f, paint)
        canvas.drawText("Measured Value", 250f, tableTop + 16f, paint)
        canvas.drawText("Interpretation / Status", 400f, tableTop + 16f, paint)

        val tableRows = listOf(
            Triple("Average Acceleration", "%.2f g".format(walk.avgAcceleration / 9.81), "Baseline Earth Gravity Norm"),
            Triple("Max Acceleration", "%.2f g".format(walk.maxAcceleration / 9.81), "Peak Dynamic Impact"),
            Triple("RMS Acceleration", "%.2f m/s²".format(walk.rmsAcceleration), "Root Mean Square Energy"),
            Triple("Variance / Std Dev", "%.2f / %.2f".format(walk.varianceAcceleration, walk.stdDevAcceleration), "Gait Variability Index"),
            Triple("Avg Step Frequency", "%.0f steps/min".format(walk.avgStepFrequencySpm), "Cadence Rate"),
            Triple("Peak Step Frequency", "%.0f steps/min".format(walk.peakStepFrequencySpm), "Maximum Cadence Burst"),
            Triple("Movement Stability", "%.1f %%".format(walk.movementStabilityPercent), "Smoothness: High Stability"),
            Triple("GPS Tracked Points", "${walk.gpsPointsCount} points", "Sampling Accuracy: ${"%.1f".format(walk.avgGpsAccuracyMeters)} m")
        )

        var rowY = tableTop + 25f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textSize = 9.5f

        for ((idx, row) in tableRows.withIndex()) {
            paint.color = if (idx % 2 == 0) Color.WHITE else Color.parseColor("#FAFAFA")
            canvas.drawRect(30f, rowY, 565f, rowY + 22f, paint)

            paint.color = Color.parseColor("#333333")
            canvas.drawText(row.first, 40f, rowY + 15f, paint)
            canvas.drawText(row.second, 250f, rowY + 15f, paint)
            paint.color = Color.parseColor("#757575")
            canvas.drawText(row.third, 400f, rowY + 15f, paint)

            rowY += 22f
        }

        // Footer
        paint.color = Color.LTGRAY
        canvas.drawLine(30f, 800f, 565f, 800f, paint)

        paint.color = Color.GRAY
        paint.textSize = 9f
        canvas.drawText("Generated locally by StepAssist App • 100% Offline Platform", 30f, 818f, paint)
        canvas.drawText("Page 1 of 1", 500f, 818f, paint)

        pdfDocument.finishPage(page)

        // Save PDF to file
        val exportsDir = File(context.getExternalFilesDir(null), "exports").apply { mkdirs() }
        val pdfFile = File(exportsDir, "StepAssist_Walk_${walk.id}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(pdfFile).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()

        return pdfFile
    }

    private fun String?.isNull_or_blank(): Boolean = this == null || this.trim().isEmpty()

    private fun formatDuration(millis: Long): String {
        val seconds = (millis / 1000) % 60
        val minutes = (millis / (1000 * 60)) % 60
        val hours = millis / (1000 * 60 * 60)
        return if (hours > 0) {
            String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
        }
    }
}
