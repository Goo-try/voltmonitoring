package com.example.voltmonitoring.data

import android.content.Context
import android.os.SystemClock
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.TimeUnit

class EspRepository(context: Context) {

    private val appContext = context.applicationContext

    @Volatile
    private var calFactor = DEFAULT_CAL

    fun observeStatus(onWave: (FloatArray) -> Unit = {}): Flow<EspStatus?> = callbackFlow {
        var watchdogJob: Job? = null
        var closeActiveConnection: (() -> Unit)? = null

        fun cleanupCurrent() {
            watchdogJob?.cancel()
            watchdogJob = null
            closeActiveConnection?.invoke()
            closeActiveConnection = null
        }

        val client = OkHttpClient.Builder()
            .connectTimeout(2, TimeUnit.SECONDS)
            .readTimeout(3, TimeUnit.SECONDS)
            .writeTimeout(3, TimeUnit.SECONDS)
            .pingInterval(20, TimeUnit.SECONDS)
            .build()

        val job = launch {
            try {
                while (isActive) {
                    val network = EspNetwork.findEspNetwork(appContext)
                    if (network == null) {
                        trySend(null)
                        delay(RECONNECT_DELAY_MS)
                        continue
                    }

                    EspNetwork.bind(appContext, network)

                    val request = Request.Builder()
                        .url("ws://192.168.4.1:81/")
                        .build()

                    val lastPacketAt = AtomicLong(SystemClock.elapsedRealtime())
                    val closed = AtomicBoolean(false)
                    var webSocket: WebSocket? = null

                    fun markPacket() {
                        lastPacketAt.set(SystemClock.elapsedRealtime())
                    }

                    fun closeConnection() {
                        if (!closed.compareAndSet(false, true)) return
                        webSocket?.cancel()
                    }

                    closeActiveConnection = ::closeConnection

                    // подписка на есп32)
                    webSocket = client.newWebSocket(request, object : WebSocketListener() {
                        override fun onOpen(webSocket: WebSocket, response: Response) {
                            markPacket()
                        }

                        override fun onMessage(webSocket: WebSocket, text: String) {
                            markPacket()
                            try {
                                val json = JSONObject(text)
                                if (json.optString("type") == "status") {
                                    val cal = json.optDouble("cal", DEFAULT_CAL.toDouble()).toFloat()
                                    if (cal in CAL_MIN..CAL_MAX) calFactor = cal

                                    // напряжение и минимумы/максимумы
                                    trySend(
                                        EspStatus(
                                            voltage = json.optDouble("voltage", 0.0),
                                            sessionMin = json.optDouble("session_min", 0.0),
                                            sessionMax = json.optDouble("session_max", 0.0),
                                            dayMin = json.optDouble("day_min", 0.0),
                                            dayMax = json.optDouble("day_max", 0.0)
                                        )
                                    )
                                }
                            } catch (_: Exception) {
                                // игнорируем битое сообщение
                            }
                        }

                        override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                            markPacket()
                            val data = bytes.toByteArray()
                            if (data.size < WAVE_SAMPLES * 2) return

                            val raw = IntArray(WAVE_SAMPLES) { i ->
                                (data[i * 2].toInt() and 0xFF) or
                                        ((data[i * 2 + 1].toInt() and 0xFF) shl 8)
                            }
                            val mean = raw.average()
                            val cal = calFactor
                            val wave = FloatArray(WAVE_SAMPLES) { i ->
                                ((raw[i] - mean) * cal).toFloat()
                            }
                            onWave(wave)
                        }

                        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                            trySend(null)
                            closeConnection()
                        }

                        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                            trySend(null)
                            closeConnection()
                        }
                    })
                    if (closed.get()) webSocket?.cancel()

                    watchdogJob = launch {
                        while (isActive && !closed.get()) {
                            delay(WATCHDOG_PERIOD_MS)
                            if (!closed.get() &&
                                SystemClock.elapsedRealtime() - lastPacketAt.get() > NO_DATA_TIMEOUT_MS
                            ) {
                                trySend(null)
                                closeConnection()
                            }
                        }
                    }

                    while (isActive && !closed.get()) {
                        delay(WATCHDOG_PERIOD_MS)
                    }

                    cleanupCurrent()

                    if (isActive) {
                        delay(RECONNECT_DELAY_MS)
                    }
                }
            } finally {
                cleanupCurrent()
            }
        }

        awaitClose {
            job.cancel()
            client.dispatcher.executorService.shutdown()
            client.connectionPool.evictAll()
        }
    }

    private companion object {
        const val WAVE_SAMPLES = 200
        const val DEFAULT_CAL = 0.3623f
        const val CAL_MIN = 0.10f
        const val CAL_MAX = 1.00f
        const val NO_DATA_TIMEOUT_MS = 2_500L
        const val WATCHDOG_PERIOD_MS = 500L
        const val RECONNECT_DELAY_MS = 5_000L
    }
}
