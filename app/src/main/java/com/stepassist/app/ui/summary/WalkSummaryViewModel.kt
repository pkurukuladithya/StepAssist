package com.stepassist.app.ui.summary

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.stepassist.app.StepAssistApp
import com.stepassist.app.data.db.GpsPointEntity
import com.stepassist.app.data.db.SensorSampleEntity
import com.stepassist.app.data.db.WalkEntity
import com.stepassist.app.data.repository.WalkRepository
import com.stepassist.app.domain.AnalyticsEngine
import com.stepassist.app.domain.CalculatedWalkAnalytics
import com.stepassist.app.export.CsvExporter
import com.stepassist.app.export.GpxExporter
import com.stepassist.app.export.JsonExporter
import com.stepassist.app.export.PdfReportGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class WalkSummaryUiState(
    val isLoading: Boolean = true,
    val walk: WalkEntity? = null,
    val gpsPoints: List<GpsPointEntity> = emptyList(),
    val sensorSamples: List<SensorSampleEntity> = emptyList(),
    val analytics: CalculatedWalkAnalytics? = null
)

class WalkSummaryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: WalkRepository

    private val _uiState = MutableStateFlow(WalkSummaryUiState())
    val uiState: StateFlow<WalkSummaryUiState> = _uiState.asStateFlow()

    init {
        val db = (application as StepAssistApp).database
        repository = WalkRepository(db.walkDao(), db.gpsPointDao(), db.sensorSampleDao())
    }

    fun loadWalkSummary(walkId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val walk = repository.getWalkById(walkId)
            val gpsPoints = repository.getGpsPointsForWalk(walkId)
            val samples = repository.getSensorSamplesForWalk(walkId)

            if (walk != null) {
                val analytics = AnalyticsEngine.calculateAnalytics(
                    durationMillis = walk.durationMillis,
                    distanceMeters = walk.distanceMeters,
                    stepCount = walk.stepCount,
                    sensorSamples = samples,
                    gpsPoints = gpsPoints
                )

                _uiState.value = WalkSummaryUiState(
                    isLoading = false,
                    walk = walk,
                    gpsPoints = gpsPoints,
                    sensorSamples = samples,
                    analytics = analytics
                )
            }
        }
    }

    fun exportPdf(context: Context, onFileReady: (File) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val state = _uiState.value
            if (state.walk != null) {
                val file = PdfReportGenerator.generatePdfReport(context, state.walk, state.sensorSamples, state.gpsPoints)
                withContext(Dispatchers.Main) { onFileReady(file) }
            }
        }
    }

    fun exportCsv(context: Context, onFileReady: (File) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val state = _uiState.value
            if (state.walk != null) {
                val file = CsvExporter.exportToCsv(context, state.walk, state.sensorSamples, state.gpsPoints)
                withContext(Dispatchers.Main) { onFileReady(file) }
            }
        }
    }

    fun exportGpx(context: Context, onFileReady: (File) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val state = _uiState.value
            if (state.walk != null) {
                val file = GpxExporter.exportToGpx(context, state.walk, state.gpsPoints)
                withContext(Dispatchers.Main) { onFileReady(file) }
            }
        }
    }

    fun exportJson(context: Context, onFileReady: (File) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val state = _uiState.value
            if (state.walk != null) {
                val file = JsonExporter.exportToJson(context, state.walk, state.sensorSamples, state.gpsPoints)
                withContext(Dispatchers.Main) { onFileReady(file) }
            }
        }
    }

    fun shareExportFile(context: Context, file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, "com.stepassist.app.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Export File"))
    }
}
