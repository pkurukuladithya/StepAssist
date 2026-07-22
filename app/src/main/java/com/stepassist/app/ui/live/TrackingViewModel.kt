package com.stepassist.app.ui.live

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.stepassist.app.StepAssistApp
import com.stepassist.app.data.db.WalkEntity
import com.stepassist.app.data.repository.WalkRepository
import com.stepassist.app.domain.AnalyticsEngine
import com.stepassist.app.service.LiveTrackingState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TrackingViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: WalkRepository

    init {
        val db = (application as StepAssistApp).database
        repository = WalkRepository(db.walkDao(), db.gpsPointDao(), db.sensorSampleDao())
    }

    fun saveCompletedWalk(state: LiveTrackingState, onSaved: (Long) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val analytics = AnalyticsEngine.calculateAnalytics(
                durationMillis = state.durationMillis,
                distanceMeters = state.distanceMeters,
                stepCount = state.stepCount,
                sensorSamples = state.sensorSamples,
                gpsPoints = state.gpsPoints
            )

            val walkEntity = WalkEntity(
                name = state.walkName,
                destination = state.destination,
                weather = state.weather,
                notes = state.notes,
                startTimeMillis = System.currentTimeMillis() - state.durationMillis,
                endTimeMillis = System.currentTimeMillis(),
                durationMillis = state.durationMillis,
                distanceMeters = state.distanceMeters,
                stepCount = state.stepCount,
                avgSpeedMps = if (state.durationMillis > 0) state.distanceMeters / (state.durationMillis / 1000.0) else 0.0,
                maxSpeedMps = (state.gpsPoints.maxOfOrNull { it.speedMps } ?: state.currentSpeedMps).toDouble(),
                avgPaceMinPerKm = state.currentPaceMinPerKm,
                caloriesKcal = analytics.caloriesKcal,
                avgAcceleration = analytics.avgAccel,
                maxAcceleration = analytics.maxAccel,
                rmsAcceleration = analytics.rmsAccel,
                peakAcceleration = analytics.peakAccel,
                varianceAcceleration = analytics.varianceAccel,
                stdDevAcceleration = analytics.stdDevAccel,
                avgStepFrequencySpm = analytics.avgStepFreqSpm,
                peakStepFrequencySpm = analytics.peakStepFreqSpm,
                movementStabilityPercent = analytics.movementStabilityPercent,
                gpsPointsCount = state.gpsPoints.size,
                highestElevationMeters = analytics.highestElevationMeters,
                lowestElevationMeters = analytics.lowestElevationMeters,
                elevationGainMeters = analytics.elevationGainMeters,
                avgGpsAccuracyMeters = analytics.avgGpsAccuracyMeters,
                batteryUsedPercent = state.batteryPercent,
                startLat = state.gpsPoints.firstOrNull()?.latitude,
                startLng = state.gpsPoints.firstOrNull()?.longitude,
                endLat = state.gpsPoints.lastOrNull()?.latitude,
                endLng = state.gpsPoints.lastOrNull()?.longitude
            )

            val walkId = repository.saveCompletedWalk(walkEntity, state.gpsPoints, state.sensorSamples)
            withContext(Dispatchers.Main) {
                onSaved(walkId)
            }
        }
    }
}
