package com.example.voltmonitoring.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class EspRepository(context: Context) {

    private val appContext = context.applicationContext

    private val client = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    suspend fun checkConnection(): EspStatus? = withContext(Dispatchers.IO) {
        val network = EspNetwork.findEspNetwork(appContext) ?: return@withContext null

        EspNetwork.bind(appContext, network)
        try {
            val request = Request.Builder()
                .url("http://192.168.4.1/api/status")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = response.body?.string() ?: return@withContext null
                val json = JSONObject(body)
                EspStatus(voltage = json.getDouble("voltage"))
            }
        } catch (_: Exception) {
            null
        } finally {
            EspNetwork.unbind(appContext)
        }
    }
}