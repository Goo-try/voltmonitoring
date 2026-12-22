package com.example.voltmonitoring.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.time.LocalDate
import java.util.concurrent.TimeUnit

class HistoryRepository(context: Context) {

    private val appContext = context.applicationContext

    private val client = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    suspend fun loadDays(): Result<List<HistoryDay>> = withContext(Dispatchers.IO) {
        runCatching {
            val network = EspNetwork.findEspNetwork(appContext)
                ?: error("ESP32 network not found")
            EspNetwork.bind(appContext, network)

            val request = Request.Builder()
                .url(DAYS_INFO_URL)
                .build()

            val body = client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("HTTP ${response.code}")
                response.body?.string().orEmpty()
            }

            buildRange(parseDays(body))
        }
    }

    private fun parseDays(json: String): Map<LocalDate, HistoryDay> {
        val array = JSONArray(json)
        val days = mutableMapOf<LocalDate, HistoryDay>()

        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val date = runCatching { LocalDate.parse(item.optString("date")) }.getOrNull() ?: continue

            days[date] = HistoryDay(
                date = date,
                minTenths = item.optInt("min"),
                avgTenths = item.optInt("avg"),
                maxTenths = item.optInt("max"),
                minutes = item.optInt("minutes"),
                outageMs = item.optLong("outage_ms")
            )
        }
        return days
    }

    // Список 30 дней
    fun emptyDays(): List<HistoryDay> = buildRange(emptyMap())

    private fun buildRange(days: Map<LocalDate, HistoryDay>): List<HistoryDay> {
        val today = LocalDate.now()
        return (DAYS_COUNT - 1 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            days[date] ?: HistoryDay(date = date)
        }
    }

    private companion object {
        const val DAYS_INFO_URL = "http://192.168.4.1/api/daysinfo"
        const val DAYS_COUNT = 30
    }
}
