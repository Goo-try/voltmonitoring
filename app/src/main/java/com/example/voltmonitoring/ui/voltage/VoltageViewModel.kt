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

class VoltageViewModel(application: Application) : AndroidViewModel(application) {
//коннект или не коннект
    private val repository = EspRepository(application)

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    fun checkConnection() {
        viewModelScope.launch {
            val connected = repository.checkConnection()
            _connectionState.value =
                if (connected) ConnectionState.CONNECTED else ConnectionState.DISCONNECTED
        }
    }
}