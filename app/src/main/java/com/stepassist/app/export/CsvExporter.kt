package com.stepassist.app.export

import android.content.Context
import com.stepassist.app.data.db.GpsPointEntity
import com.stepassist.app.data.db.SensorSampleEntity
import com.stepassist.app.data.db.WalkEntity
import java.io.File
import java.io.FileWriter

object CsvExporter {

    fun exportToCsv(
        context: Context,
        walk: WalkEntity,
        sensorSamples: List<SensorSampleEntity>,
        gpsPoints: List<GpsPointEntity>
    ): File {
        val exportsDir = File(context.getExternalFilesDir(null), "exports").apply { mkdirs() }
        val csvFile = File(exportsDir, "StepAssist_Walk_${walk.id}_${System.currentTimeMillis()}.csv")

        FileWriter(csvFile).use { writer ->
            // Walk Metadata Summary Header
            writer.append("--- STEPASSIST WALK SESSION METADATA ---\n")
            writer.append("Walk ID,Name,StartTimeMillis,EndTimeMillis,DurationMillis,DistanceMeters,StepCount,AvgSpeedMps,MaxSpeedMps,AvgPaceMinPerKm,CaloriesKcal\n")
            writer.append("${walk.id},\"${walk.name}\",${walk.startTimeMillis},${walk.endTimeMillis},${walk.durationMillis},${walk.distanceMeters},${walk.stepCount},${walk.avgSpeedMps},${walk.maxSpeedMps},${walk.avgPaceMinPerKm},${walk.caloriesKcal}\n\n")

            // Sensor Readings Table
            writer.append("--- SENSOR DATA READINGS ---\n")
            writer.append("TimestampMillis,AccelX,AccelY,AccelZ,LinAccelX,LinAccelY,LinAccelZ,GravityX,GravityY,GravityZ,GyroX,GyroY,GyroZ,StepCount,BatteryPercent,SpeedMps\n")

            for (sample in sensorSamples) {
                writer.append("${sample.timestampMillis},${sample.accelX},${sample.accelY},${sample.accelZ},")
                writer.append("${sample.linAccelX},${sample.linAccelY},${sample.linAccelZ},")
                writer.append("${sample.gravityX},${sample.gravityY},${sample.gravityZ},")
                writer.append("${sample.gyroX},${sample.gyroY},${sample.gyroZ},")
                writer.append("${sample.stepCount},${sample.batteryPercent},${sample.speedMps}\n")
            }

            writer.append("\n--- GPS TRACKING POINTS ---\n")
            writer.append("TimestampMillis,Latitude,Longitude,Altitude,SpeedMps,Bearing,AccuracyMeters\n")
            for (p in gpsPoints) {
                writer.append("${p.timestampMillis},${p.latitude},${p.longitude},${p.altitude},${p.speedMps},${p.bearing},${p.accuracyMeters}\n")
            }
        }

        return csvFile
    }
}
