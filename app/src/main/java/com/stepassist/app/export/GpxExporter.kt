package com.stepassist.app.export

import android.content.Context
import com.stepassist.app.data.db.GpsPointEntity
import com.stepassist.app.data.db.WalkEntity
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object GpxExporter {

    fun exportToGpx(
        context: Context,
        walk: WalkEntity,
        gpsPoints: List<GpsPointEntity>
    ): File {
        val exportsDir = File(context.getExternalFilesDir(null), "exports").apply { mkdirs() }
        val gpxFile = File(exportsDir, "StepAssist_Walk_${walk.id}_${System.currentTimeMillis()}.gpx")

        val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

        FileWriter(gpxFile).use { writer ->
            writer.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
            writer.append("<gpx version=\"1.1\" creator=\"StepAssist Android App\"\n")
            writer.append("  xmlns=\"http://www.topografix.com/GPX/1/1\"\n")
            writer.append("  xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\n")
            writer.append("  xsi:schemaLocation=\"http://www.topografix.com/GPX/1/1 http://www.topografix.com/GPX/1/1/gpx.xsd\">\n")

            writer.append("  <metadata>\n")
            writer.append("    <name>${escapeXml(walk.name)}</name>\n")
            writer.append("    <time>${isoFormat.format(Date(walk.startTimeMillis))}</time>\n")
            writer.append("  </metadata>\n")

            writer.append("  <trk>\n")
            writer.append("    <name>${escapeXml(walk.name)}</name>\n")
            writer.append("    <trkseg>\n")

            for (p in gpsPoints) {
                writer.append("      <trkpt lat=\"${p.latitude}\" lon=\"${p.longitude}\">\n")
                writer.append("        <ele>${p.altitude}</ele>\n")
                writer.append("        <time>${isoFormat.format(Date(p.timestampMillis))}</time>\n")
                writer.append("        <speed>${p.speedMps}</speed>\n")
                writer.append("      </trkpt>\n")
            }

            writer.append("    </trkseg>\n")
            writer.append("  </trk>\n")
            writer.append("</gpx>\n")
        }

        return gpxFile
    }

    private fun escapeXml(str: String): String {
        return str.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }
}
