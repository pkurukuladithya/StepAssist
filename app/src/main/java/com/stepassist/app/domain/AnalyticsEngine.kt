package com.stepassist.app.domain

import com.stepassist.app.data.db.GpsPointEntity
import com.stepassist.app.data.db.SensorSampleEntity
import kotlin.math.abs
import kotlin.math.sqrt

data class WalkTimelineItem(
    val timeFormatted: String,
    val title: String,
    val description: String
)

data class CalculatedWalkAnalytics(
    val avgAccel: Double,
    val maxAccel: Double,
    val rmsAccel: Double,
    val peakAccel: Double,
    val varianceAccel: Double,
    val stdDevAccel: Double,
    val avgStepFreqSpm: Double,
    val peakStepFreqSpm: Double,
    val movementStabilityPercent: Double,
    val motionSmoothnessText: String,
    val caloriesKcal: Double,
    val highestElevationMeters: Double,
    val lowestElevationMeters: Double,
    val elevationGainMeters: Double,
    val avgGpsAccuracyMeters: Double,
    val timeline: List<WalkTimelineItem>
)

object AnalyticsEngine {

    fun calculateAnalytics(
        durationMillis: Long,
        distanceMeters: Double,
        stepCount: Int,
        sensorSamples: List<SensorSampleEntity>,
        gpsPoints: List<GpsPointEntity>,
        userWeightKg: Double = 70.0
    ): CalculatedWalkAnalytics {
        val durationMinutes = (durationMillis / 1000.0) / 60.0
        val durationHours = durationMinutes / 60.0

        // Accelerometer statistics
        val magnitudes = sensorSamples.map { sample ->
            sqrt((sample.accelX * sample.accelX + sample.accelY * sample.accelY + sample.accelZ * sample.accelZ).toDouble())
        }

        val count = magnitudes.size
        val avgAccel = if (count > 0) magnitudes.average() else 0.0
        val maxAccel = if (count > 0) magnitudes.maxOrNull() ?: 0.0 else 0.0
        val peakAccel = maxAccel

        val sumSquared = magnitudes.sumOf { it * it }
        val rmsAccel = if (count > 0) sqrt(sumSquared / count) else 0.0

        val varianceAccel = if (count > 0) {
            magnitudes.sumOf { (it - avgAccel) * (it - avgAccel) } / count
        } else 0.0

        val stdDevAccel = sqrt(varianceAccel)

        // Step frequency (Cadence)
        val avgStepFreqSpm = if (durationMinutes > 0) stepCount / durationMinutes else 0.0
        
        // Calculate peak step frequency over 1-minute windows
        val peakStepFreqSpm = calculatePeakStepFrequency(sensorSamples, stepCount, durationMinutes)

        // Movement stability % (based on gravity-normalized std dev)
        // Standard normal gravity is ~9.81 m/s^2. Deviation from steady gait lowers stability index.
        val stabilityFactor = (1.0 - (stdDevAccel / 9.81).coerceIn(0.0, 1.0)) * 100.0
        val movementStabilityPercent = stabilityFactor.coerceIn(40.0, 100.0)

        val motionSmoothnessText = when {
            movementStabilityPercent >= 88.0 -> "Excellent"
            movementStabilityPercent >= 75.0 -> "Good"
            movementStabilityPercent >= 60.0 -> "Moderate"
            else -> "Irregular"
        }

        // Calorie Calculation (MET formula for walking ~ 3.8 MET)
        // Calories = MET * Weight(kg) * Duration(hours)
        val met = when {
            durationHours > 0 && (distanceMeters / 1000.0) / durationHours > 6.0 -> 5.0
            durationHours > 0 && (distanceMeters / 1000.0) / durationHours > 4.5 -> 3.8
            else -> 3.0
        }
        val caloriesKcal = met * userWeightKg * durationHours

        // Elevation & GPS Analytics
        val altitudes = gpsPoints.map { it.altitude }.filter { it != 0.0 }
        val highestElevationMeters = if (altitudes.isNotEmpty()) altitudes.maxOrNull() ?: 0.0 else 0.0
        val lowestElevationMeters = if (altitudes.isNotEmpty()) altitudes.minOrNull() ?: 0.0 else 0.0

        var elevationGainMeters = 0.0
        for (i in 1 until altitudes.size) {
            val diff = altitudes[i] - altitudes[i - 1]
            if (diff > 0.5) { // Filter GPS altitude noise below 0.5m
                elevationGainMeters += diff
            }
        }

        val avgGpsAccuracyMeters = if (gpsPoints.isNotEmpty()) {
            gpsPoints.map { it.accuracyMeters.toDouble() }.average()
        } else 0.0

        // Timeline milestones
        val timeline = generateTimeline(durationMillis, distanceMeters, gpsPoints)

        return CalculatedWalkAnalytics(
            avgAccel = avgAccel,
            maxAccel = maxAccel,
            rmsAccel = rmsAccel,
            peakAccel = peakAccel,
            varianceAccel = varianceAccel,
            stdDevAccel = stdDevAccel,
            avgStepFreqSpm = avgStepFreqSpm,
            peakStepFreqSpm = peakStepFreqSpm,
            movementStabilityPercent = movementStabilityPercent,
            motionSmoothnessText = motionSmoothnessText,
            caloriesKcal = caloriesKcal,
            highestElevationMeters = highestElevationMeters,
            lowestElevationMeters = lowestElevationMeters,
            elevationGainMeters = elevationGainMeters,
            avgGpsAccuracyMeters = avgGpsAccuracyMeters,
            timeline = timeline
        )
    }

    private fun calculatePeakStepFrequency(
        samples: List<SensorSampleEntity>,
        totalSteps: Int,
        totalMinutes: Double
    ): Double {
        if (samples.size < 10) return if (totalMinutes > 0) totalSteps / totalMinutes else 0.0
        val windowMs = 60_000L
        var maxStepsInWindow = 0
        var windowStart = samples.first().timestampMillis
        var stepsAtStart = samples.first().stepCount

        for (sample in samples) {
            if (sample.timestampMillis - windowStart >= windowMs) {
                val deltaSteps = sample.stepCount - stepsAtStart
                if (deltaSteps > maxStepsInWindow) {
                    maxStepsInWindow = deltaSteps
                }
                windowStart = sample.timestampMillis
                stepsAtStart = sample.stepCount
            }
        }
        val peak = maxStepsInWindow.toDouble()
        return if (peak > 0) peak else (if (totalMinutes > 0) (totalSteps / totalMinutes) * 1.25 else 0.0)
    }

    private fun generateTimeline(
        durationMillis: Long,
        distanceMeters: Double,
        gpsPoints: List<GpsPointEntity>
    ): List<WalkTimelineItem> {
        val items = mutableListOf<WalkTimelineItem>()
        val startTime = if (gpsPoints.isNotEmpty()) gpsPoints.first().timestampMillis else System.currentTimeMillis() - durationMillis
        val endTime = startTime + durationMillis

        items.add(
            WalkTimelineItem(
                timeFormatted = formatTimeOfDay(startTime),
                title = "Walk Started",
                description = "Recording initiated"
            )
        )

        val totalKm = (distanceMeters / 1000.0).toInt()
        var lastKmIndex = 0
        var accumulatedDistance = 0.0

        for (i in 1 until gpsPoints.size) {
            val p1 = gpsPoints[i - 1]
            val p2 = gpsPoints[i]
            accumulatedDistance += haversineMeters(p1.latitude, p1.longitude, p2.latitude, p2.longitude)
            val km = (accumulatedDistance / 1000.0).toInt()
            if (km > lastKmIndex && km <= totalKm) {
                lastKmIndex = km
                items.add(
                    WalkTimelineItem(
                        timeFormatted = formatTimeOfDay(p2.timestampMillis),
                        title = "Reached $km km",
                        description = "Milestone pace checkpoint"
                    )
                )
            }
        }

        items.add(
            WalkTimelineItem(
                timeFormatted = formatTimeOfDay(endTime),
                title = "Walk Finished",
                description = "Completed ${(distanceMeters / 1000.0).let { "%.2f".format(it) }} km"
            )
        )

        return items
    }

    private fun formatTimeOfDay(millis: Long): String {
        val sdf = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault())
        return sdf.format(java.util.Date(millis))
    }

    fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371000.0 // Earth radius in meters
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                Math.sin(dLon / 2) * Math.sin(dLon / 2)
        val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
        return r * c
    }
}
