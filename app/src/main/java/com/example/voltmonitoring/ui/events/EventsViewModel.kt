package com.example.voltmonitoring.ui.events

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.voltmonitoring.data.EventItem
import com.example.voltmonitoring.data.HistoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EventsUiState(
    val events: List<EventItem> = emptyList()
)

class EventsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = HistoryRepository(application)

    private val _uiState = MutableStateFlow(EventsUiState())
    val uiState: StateFlow<EventsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.events.collect { events ->
                _uiState.update { it.copy(events = events) }
            }
        }
    }

    fun load() {
        viewModelScope.launch {
            repository.refreshEvents()
        }
    }

    fun saveNote(event: EventItem, text: String) {
        viewModelScope.launch {
            repository.saveNote(event.epoch, event.startMs, text)
        }
    }

    fun deleteNote(event: EventItem) {
        viewModelScope.launch {
            repository.deleteNote(event.epoch, event.startMs)
        }
    }
}
