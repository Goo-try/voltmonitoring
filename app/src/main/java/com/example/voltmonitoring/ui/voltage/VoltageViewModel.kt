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
import android.os.SystemClock
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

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
    private val waveFrames = MutableSharedFlow<FloatArray>(extraBufferCapacity = 8)
    private val firstStatus = MutableSharedFlow<Unit>(replay = 1)

    private var introAnimationPending = true

    fun takeIntroAnimation(): Boolean {
        val play = introAnimationPending
        introAnimationPending = false
        return play
    }

    private var voltageJob: Job? = null
    private var appSessionMin: Double? = null
    private var appSessionMax: Double? = null

    fun checkConnection() {
        if (connectionJob?.isActive == true) return

        // напряжение из потока кадров: RMS раз в секунду
        voltageJob = viewModelScope.launch {
            waveFrames
                .skipUntil(firstStatus)
                .rmsPerSecond()
                .collect { volts ->
                    appSessionMin = appSessionMin?.let { minOf(it, volts) } ?: volts
                    appSessionMax = appSessionMax?.let { maxOf(it, volts) } ?: volts
                    _uiState.update {
                        it.copy(
                            voltage = volts,
                            sessionMin = appSessionMin,
                            sessionMax = appSessionMax
                        )
                    }
                }
        }

        // корутина
        connectionJob = viewModelScope.launch {
            repository.observeStatus { samples ->
                _wave.value = samples
                waveFrames.tryEmit(samples)
            }.collect { status ->
                if (status == null) {
                    _wave.value = null
                    _uiState.value = VoltageUiState(
                        sessionMin = appSessionMin,
                        sessionMax = appSessionMax
                    )
                } else {
                    firstStatus.tryEmit(Unit)
                    _uiState.update { state ->
                        state.copy(
                            connection = ConnectionState.CONNECTED,
                            voltage = state.voltage ?: status.voltage,
                            dayMin = status.dayMin,
                            dayMax = status.dayMax
                        )
                    }
                }
            }
        }
    }

    fun stopConnection() {
        connectionJob?.cancel()
        connectionJob = null
        voltageJob?.cancel()
        voltageJob = null
        appSessionMin = null
        appSessionMax = null
        _uiState.value = VoltageUiState()
        _wave.value = null
    }

    override fun onCleared() {
        stopConnection()
        super.onCleared()
    }
}

private const val WINDOW_MS = 1000L
private const val OUTAGE_V = 30.0

private fun <T> Flow<T>.skipUntil(notifier: Flow<Any?>): Flow<T> = flow {
    coroutineScope {
        val shouldEmit = AtomicBoolean(false)
        launch {
            notifier.take(1).collect { }
            shouldEmit.set(true)
        }
        collect { value ->
            if (shouldEmit.get()) emit(value)
        }
    }
}

private fun Flow<FloatArray>.rmsPerSecond(): Flow<Double> = flow {
    var sumSq = 0.0
    var count = 0L
    var windowStart = 0L

    collect { samples ->
        val now = SystemClock.elapsedRealtime()

        if (windowStart == 0L || now - windowStart >= WINDOW_MS) {
            if (count > 0L && now - windowStart <= WINDOW_MS * 2) {
                var rms = sqrt(sumSq / count)
                if (rms < OUTAGE_V) rms = 0.0
                emit(rms)
            }
            sumSq = 0.0
            count = 0L
            windowStart = now
        }

        for (v in samples) {
            sumSq += v * v
            count++
        }
    }
}