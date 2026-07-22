package com.stepassist.app.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.stepassist.app.StepAssistApp
import com.stepassist.app.data.db.WalkEntity
import com.stepassist.app.data.repository.WalkRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class HistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: WalkRepository
    val searchQuery = MutableStateFlow("")

    init {
        val db = (application as StepAssistApp).database
        repository = WalkRepository(db.walkDao(), db.gpsPointDao(), db.sensorSampleDao())
    }

    val walksList: StateFlow<List<WalkEntity>> = searchQuery.flatMapLatest { query ->
        if (query.isBlank()) {
            repository.getAllWalks()
        } else {
            repository.searchWalks(query)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    fun renameWalk(walkId: Long, newName: String) {
        viewModelScope.launch {
            repository.renameWalk(walkId, newName)
        }
    }

    fun deleteWalk(walkId: Long) {
        viewModelScope.launch {
            repository.deleteWalk(walkId)
        }
    }
}
