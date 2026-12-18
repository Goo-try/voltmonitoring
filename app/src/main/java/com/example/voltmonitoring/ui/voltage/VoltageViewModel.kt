package com.example.voltmonitoring.ui.voltage

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.voltmonitoring.data.EspRepository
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
    val voltage: Double? = null
)

class VoltageViewModel(application: Application) : AndroidViewModel(application) {
    //коннект или не коннект + напряжение
    private val repository = EspRepository(application)

    private val _uiState = MutableStateFlow(VoltageUiState())
    val uiState: StateFlow<VoltageUiState> = _uiState.asStateFlow()

    fun checkConnection() {
        viewModelScope.launch {
            val status = repository.checkConnection()
            _uiState.value = if (status == null) {
                VoltageUiState()
            } else {
                VoltageUiState(
                    connection = ConnectionState.CONNECTED,
                    voltage = status.voltage
                )
            }
        }
    }
}