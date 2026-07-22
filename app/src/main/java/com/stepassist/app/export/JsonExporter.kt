package com.stepassist.app.export

import android.content.Context
import com.stepassist.app.data.db.GpsPointEntity
import com.stepassist.app.data.db.SensorSampleEntity
import com.stepassist.app.data.db.WalkEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileWriter

object JsonExporter {

    fun exportToJson(
        context: Context,
        walk: WalkEntity,
        sensorSamples: List<SensorSampleEntity>,
        gpsPoints: List<GpsPointEntity>
    ): File {
        val exportsDir = File(context.getExternalFilesDir(null), "exports").apply { mkdirs() }
        val jsonFile = File(exportsDir, "StepAssist_Walk_${walk.id}_${System.currentTimeMillis()}.json")

        val root = JSONObject()
        val walkObj = JSONObject().apply {
            put("id", walk.id)
            put("name", walk.name)
            put("destination", walk.destination ?: "")
            put("weather", walk.weather ?: "")
            put("notes", walk.notes ?: "")
            put("startTimeMillis", walk.startTimeMillis)
            put("endTimeMillis", walk.endTimeMillis)
            put("durationMillis", walk.durationMillis)
            put("distanceMeters", walk.distanceMeters)
            put("stepCount", walk.stepCount)
            put("avgSpeedMps", walk.avgSpeedMps)
            put("maxSpeedMps", walk.maxSpeedMps)
            put("avgPaceMinPerKm", walk.avgPaceMinPerKm)
            put("caloriesKcal", walk.caloriesKcal)
            put("avgAcceleration", walk.avgAcceleration)
            put("maxAcceleration", walk.maxAcceleration)
            put("rmsAcceleration", walk.rmsAcceleration)
            put("movementStabilityPercent", walk.movementStabilityPercent)
            put("highestElevationMeters", walk.highestElevationMeters)
            put("lowestElevationMeters", walk.lowestElevationMeters)
            put("elevationGainMeters", walk.elevationGainMeters)
        }
        root.put("walkSummary", walkObj)

        val samplesArray = JSONArray()
        for (s in sensorSamples) {
            val sampleObj = JSONObject().apply {
                put("timestampMillis", s.timestampMillis)
                put("accelX", s.accelX)
                put("accelY", s.accelY)
                put("accelZ", s.accelZ)
                put("linAccelX", s.linAccelX)
                put("linAccelY", s.linAccelY)
                put("linAccelZ", s.linAccelZ)
                put("gyroX", s.gyroX)
                put("gyroY", s.gyroY)
                put("gyroZ", s.gyroZ)
                put("stepCount", s.stepCount)
                put("batteryPercent", s.batteryPercent)
            }
            samplesArray.put(sampleObj)
        }
        root.put("sensorSamples", samplesArray)

        val gpsArray = JSONArray()
        for (g in gpsPoints) {
            val gpsObj = JSONObject().apply {
                put("timestampMillis", g.timestampMillis)
                put("latitude", g.latitude)
                put("longitude", g.longitude)
                put("altitude", g.altitude)
                put("speedMps", g.speedMps)
                put("bearing", g.bearing)
                put("accuracyMeters", g.accuracyMeters)
            }
            gpsArray.put(gpsObj)
        }
        root.put("gpsPoints", gpsArray)

        FileWriter(jsonFile).use { writer ->
            writer.write(root.toString(2))
        }

        return jsonFile
    }
}
