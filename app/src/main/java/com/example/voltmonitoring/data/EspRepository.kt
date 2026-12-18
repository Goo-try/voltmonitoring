package com.example.voltmonitoring.data

import android.content.Context
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject

class EspRepository(context: Context) {

    private val appContext = context.applicationContext

    fun observeStatus(): Flow<EspStatus?> = callbackFlow {
        val network = EspNetwork.findEspNetwork(appContext)
        if (network == null) {
            trySend(null)
            close()
            return@callbackFlow
        }

        val client = OkHttpClient.Builder()
            .socketFactory(network.socketFactory)
            .build()

        val request = Request.Builder()
            .url("ws://192.168.4.1:81/")
            .build()

        // подписка на есп32)
        val webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val json = JSONObject(text)
                    if (json.optString("type") == "status") {
                        // напряжение
                        trySend(EspStatus(voltage = json.getDouble("voltage")))
                    }
                } catch (_: Exception) {
                    // игнорируем битое сообщение
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                trySend(null)
                close()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                trySend(null)
                close()
            }
        })

        awaitClose {
            webSocket.cancel()
            client.dispatcher.executorService.shutdown()
            client.connectionPool.evictAll()
        }
    }
}