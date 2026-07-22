package com.stepassist.app.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "walks")
data class WalkEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val destination: String? = null,
    val weather: String? = null,
    val notes: String? = null,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val durationMillis: Long,
    val distanceMeters: Double,
    val stepCount: Int,
    val avgSpeedMps: Double,
    val maxSpeedMps: Double,
    val avgPaceMinPerKm: Double,
    val caloriesKcal: Double,
    
    // Detailed Motion Analysis
    val avgAcceleration: Double = 0.0,
    val maxAcceleration: Double = 0.0,
    val rmsAcceleration: Double = 0.0,
    val peakAcceleration: Double = 0.0,
    val varianceAcceleration: Double = 0.0,
    val stdDevAcceleration: Double = 0.0,
    val avgStepFrequencySpm: Double = 0.0,
    val peakStepFrequencySpm: Double = 0.0,
    val movementStabilityPercent: Double = 100.0,
    
    // Route Analysis
    val gpsPointsCount: Int = 0,
    val highestElevationMeters: Double = 0.0,
    val lowestElevationMeters: Double = 0.0,
    val elevationGainMeters: Double = 0.0,
    val avgGpsAccuracyMeters: Double = 0.0,
    val batteryUsedPercent: Int = 0,
    
    // Start & End coordinates
    val startLat: Double? = null,
    val startLng: Double? = null,
    val endLat: Double? = null,
    val endLng: Double? = null
)
