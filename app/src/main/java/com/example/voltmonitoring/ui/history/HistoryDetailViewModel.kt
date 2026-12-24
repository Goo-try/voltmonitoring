package com.example.voltmonitoring.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.voltmonitoring.data.HistoryDay
import com.example.voltmonitoring.data.HistoryRepository
import com.example.voltmonitoring.data.OutageEvent
import com.example.voltmonitoring.data.HistoryMinute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.time.LocalDate

data class HistoryDetailUiState(
    val day: HistoryDay,
    val outages: List<OutageEvent> = emptyList(),
    val minutes: List<HistoryMinute> = emptyList()
)

class HistoryDetailViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val date = LocalDate.parse(
        savedStateHandle.get<String>(HistoryDetailFragment.ARG_DATE) ?: LocalDate.now().toString()
    )
    private val repository = HistoryRepository(application)

    private val _uiState = MutableStateFlow(HistoryDetailUiState(day = HistoryDay(date = date)))
    val uiState: StateFlow<HistoryDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                repository.day(date),
                repository.outages(date),
                repository.minutes(date)
            ) { day, outages, minutes ->
                HistoryDetailUiState(day, outages, minutes)
            }.collect { state ->
                _uiState.value = state
            }
        }
        load()
    }

    fun load() {
        viewModelScope.launch {
            repository.refreshEvents()
        }
        viewModelScope.launch {
            repository.refreshDay(date)
        }
    }
}
