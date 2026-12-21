package com.example.voltmonitoring.ui.voltage

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.voltmonitoring.data.EspRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class ConnectionState {
    CONNECTED,
    DISCONNECTED
}

data class VoltageUiState(
    val connection: ConnectionState = ConnectionState.DISCONNECTED,
    val voltage: Double? = null,
    val sessionMin: Double? = null,
    val sessionMax: Double? = null,
    val dayMin: Double? = null,
    val dayMax: Double? = null
)

class VoltageViewModel(application: Application) : AndroidViewModel(application) {
    //коннект или не коннект + напряжение
    private val repository = EspRepository(application)

    private val _uiState = MutableStateFlow(VoltageUiState())
    val uiState: StateFlow<VoltageUiState> = _uiState.asStateFlow()

    private val _wave = MutableStateFlow<FloatArray?>(null)
    val wave: StateFlow<FloatArray?> = _wave.asStateFlow()

    private var connectionJob: Job? = null

    fun checkConnection() {
        if (connectionJob?.isActive == true) return
        // корутина
        connectionJob = viewModelScope.launch {
            repository.observeStatus { samples ->
                _wave.value = samples
            }.collect { status ->
                _uiState.value = if (status == null) {
                    _wave.value = null
                    VoltageUiState()
                } else {
                    VoltageUiState(
                        connection = ConnectionState.CONNECTED,
                        voltage = status.voltage,
                        sessionMin = status.sessionMin,
                        sessionMax = status.sessionMax,
                        dayMin = status.dayMin,
                        dayMax = status.dayMax
                    )
                }
            }
        }
    }

    fun stopConnection() {
        connectionJob?.cancel()
        connectionJob = null
        _uiState.value = VoltageUiState()
        _wave.value = null
    }

    override fun onCleared() {
        stopConnection()
        super.onCleared()
    }
}
