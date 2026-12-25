package com.example.voltmonitoring.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import java.time.ZoneOffset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.roundToInt

class HistoryRepository(context: Context) {

    private val appContext = context.applicationContext
    private val dao = AppDatabase.getInstance(appContext).historyDao()

    private val client = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    val days: Flow<List<HistoryDay>> = dao.observeDays().map { entities ->
        val daysByDate = entities.associate { entity ->
            LocalDate.parse(entity.date) to entity.toHistoryDay()
        }
        buildRange(daysByDate)
    }

    val events: Flow<List<EventItem>> = dao.observeEvents()

    fun day(date: LocalDate): Flow<HistoryDay> =
        dao.observeDay(date.toString()).map { entity ->
            entity?.toHistoryDay() ?: HistoryDay(date = date)
        }

    fun outages(date: LocalDate): Flow<List<OutageEvent>> {
        val (start, end) = dayBounds(date)

        return dao.observeOutages(start, end).map { entities ->
            entities.map {
                OutageEvent(epoch = it.epoch, startMs = it.startMs, durationMs = it.durationMs)
            }
        }
    }

    suspend fun saveNote(epoch: Long, startMs: Int, text: String) {
        dao.upsertNote(EventNoteEntity(epoch = epoch, startMs = startMs, text = text))
    }

    suspend fun deleteNote(epoch: Long, startMs: Int) {
        dao.deleteNote(epoch, startMs)
    }

    fun minutes(date: LocalDate): Flow<List<HistoryMinute>> {
        val (start, end) = dayBounds(date)

        return dao.observeMinutes(start, end).map { entities ->
            entities.map { HistoryMinute(epoch = it.epoch, avgTenths = it.avgTenths) }
        }
    }

    suspend fun refreshDays(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val body = fetch(DAYS_INFO_URL)
            val days = parseDays(body)
            dao.replaceDays(days.values.map { it.toEntity() })
        }
    }

    suspend fun refreshEvents(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val body = fetch(EVENTS_URL)
            dao.replaceEvents(parseEvents(body))
        }
    }

    suspend fun refreshDay(date: LocalDate): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val body = fetch("$DAY_URL?date=$date")
            val (start, end) = dayBounds(date)
            dao.replaceMinutes(start, end, parseMinutes(body))
        }
    }

    private fun fetch(url: String): String {
        val network = EspNetwork.findEspNetwork(appContext)
            ?: error("ESP32 network not found")
        EspNetwork.bind(appContext, network)

        val request = Request.Builder()
            .url(url)
            .build()

        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code}")
            response.body?.string().orEmpty()
        }
    }

    private fun dayBounds(date: LocalDate): Pair<Long, Long> {
        val start = date.atStartOfDay(ZoneOffset.UTC).toEpochSecond()
        val end = date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toEpochSecond()
        return start to end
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

    private fun parseEvents(csv: String): List<OutageEventEntity> {
        val events = mutableListOf<OutageEventEntity>()

        for (line in csv.lineSequence()) {
            val parts = line.trim().split(';')
            if (parts.size < 6) continue

            val type = parts[0].toIntOrNull() ?: continue
            if (type != 0) continue
            val epoch = parts[1].toLongOrNull() ?: continue
            val startMs = parts[2].toIntOrNull() ?: continue
            val durationMs = parts[3].toLongOrNull() ?: continue
            val minTenths = parts[4].toTenths() ?: 0
            val maxTenths = parts[5].toTenths() ?: 0

            events += OutageEventEntity(
                type = type,
                epoch = epoch,
                startMs = startMs,
                durationMs = durationMs,
                minTenths = minTenths,
                maxTenths = maxTenths
            )
        }
        return events
    }

    private fun parseMinutes(csv: String): List<HistoryMinuteEntity> {
        val minutes = mutableListOf<HistoryMinuteEntity>()

        for (line in csv.lineSequence()) {
            val parts = line.trim().split(';')
            if (parts.size < 5) continue

            val epoch = parts[0].toLongOrNull() ?: continue
            val avgTenths = parts[1].toTenths() ?: continue
            val minTenths = parts[2].toTenths() ?: 0
            val maxTenths = parts[3].toTenths() ?: 0
            val outageMs = parts[4].toIntOrNull() ?: 0

            minutes += HistoryMinuteEntity(
                epoch = epoch,
                avgTenths = avgTenths,
                minTenths = minTenths,
                maxTenths = maxTenths,
                outageMs = outageMs
            )
        }
        return minutes
    }

    private fun String.toTenths(): Int? =
        toDoubleOrNull()?.let { (it * 10).roundToInt() }

    // Список 30 дней
    fun emptyDays(): List<HistoryDay> = buildRange(emptyMap())

    private fun HistoryDay.toEntity() = HistoryDayEntity(
        date = date.toString(),
        minTenths = minTenths,
        avgTenths = avgTenths,
        maxTenths = maxTenths,
        minutes = minutes,
        outageMs = outageMs
    )

    private fun HistoryDayEntity.toHistoryDay() = HistoryDay(
        date = LocalDate.parse(date),
        minTenths = minTenths,
        avgTenths = avgTenths,
        maxTenths = maxTenths,
        minutes = minutes,
        outageMs = outageMs
    )

    private fun buildRange(days: Map<LocalDate, HistoryDay>): List<HistoryDay> {
        val today = LocalDate.now()
        return (DAYS_COUNT - 1 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            days[date] ?: HistoryDay(date = date)
        }
    }

    private companion object {
        const val DAYS_INFO_URL = "http://192.168.4.1/api/daysinfo"
        const val EVENTS_URL = "http://192.168.4.1/api/events"
        const val DAY_URL = "http://192.168.4.1/api/day"
        const val DAYS_COUNT = 30
    }
}
