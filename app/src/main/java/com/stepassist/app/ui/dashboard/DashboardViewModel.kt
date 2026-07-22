package com.stepassist.app.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.stepassist.app.StepAssistApp
import com.stepassist.app.data.db.WalkEntity
import com.stepassist.app.data.repository.WalkRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar

data class DashboardUiState(
    val todayWalksCount: Int = 0,
    val todayTotalDistanceMeters: Double = 0.0,
    val todayTotalSteps: Int = 0,
    val todayTotalCaloriesKcal: Double = 0.0,
    val recentWalks: List<WalkEntity> = emptyList(),
    val dailyGoalSteps: Int = 10000
)

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: WalkRepository
    private val prefs = (application as StepAssistApp).userPreferences

    init {
        val db = (application as StepAssistApp).database
        repository = WalkRepository(db.walkDao(), db.gpsPointDao(), db.sensorSampleDao())
    }

    private fun getStartOfDayMillis(): Long {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return calendar.timeInMillis
    }

    val uiState: StateFlow<DashboardUiState> = repository.getAllWalks().map { allWalks ->
        val startOfDay = getStartOfDayMillis()
        val todayWalks = allWalks.filter { it.startTimeMillis >= startOfDay }

        DashboardUiState(
            todayWalksCount = todayWalks.size,
            todayTotalDistanceMeters = todayWalks.sumOf { it.distanceMeters },
            todayTotalSteps = todayWalks.sumOf { it.stepCount },
            todayTotalCaloriesKcal = todayWalks.sumOf { it.caloriesKcal },
            recentWalks = allWalks.take(5),
            dailyGoalSteps = prefs.dailyStepGoal
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = DashboardUiState()
    )
}
