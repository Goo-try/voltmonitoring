package com.example.voltmonitoring.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {

    @Query("SELECT * FROM history_days ORDER BY date")
    fun observeDays(): Flow<List<HistoryDayEntity>>

    @Query("SELECT * FROM history_days WHERE date = :date")
    fun observeDay(date: String): Flow<HistoryDayEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDays(days: List<HistoryDayEntity>)

    @Query("DELETE FROM history_days")
    suspend fun clearDays()

    @Transaction
    suspend fun replaceDays(days: List<HistoryDayEntity>) {
        clearDays()
        insertDays(days)
    }

    @Query("SELECT * FROM outage_events WHERE type = 0 AND epoch >= :startEpoch AND epoch < :endEpoch ORDER BY epoch")
    fun observeOutages(startEpoch: Long, endEpoch: Long): Flow<List<OutageEventEntity>>

    @Query(
        """
        SELECT e.epoch, e.startMs, e.durationMs, n.text AS note
        FROM outage_events e
        LEFT JOIN event_notes n
            ON n.epoch = e.epoch AND n.startMs = e.startMs
        WHERE e.type = 0
        ORDER BY e.epoch, e.startMs
        """
    )
    fun observeEvents(): Flow<List<EventItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: EventNoteEntity)

    @Query("DELETE FROM event_notes WHERE epoch = :epoch AND startMs = :startMs")
    suspend fun deleteNote(epoch: Long, startMs: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvents(events: List<OutageEventEntity>)

    @Query("DELETE FROM outage_events")
    suspend fun clearEvents()

    @Transaction
    suspend fun replaceEvents(events: List<OutageEventEntity>) {
        clearEvents()
        insertEvents(events)
    }

    @Query("SELECT * FROM history_minutes WHERE epoch >= :startEpoch AND epoch < :endEpoch ORDER BY epoch")
    fun observeMinutes(startEpoch: Long, endEpoch: Long): Flow<List<HistoryMinuteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMinutes(minutes: List<HistoryMinuteEntity>)

    @Query("DELETE FROM history_minutes WHERE epoch >= :startEpoch AND epoch < :endEpoch")
    suspend fun clearMinutes(startEpoch: Long, endEpoch: Long)

    @Transaction
    suspend fun replaceMinutes(
        startEpoch: Long,
        endEpoch: Long,
        minutes: List<HistoryMinuteEntity>
    ) {
        clearMinutes(startEpoch, endEpoch)
        insertMinutes(minutes)
    }
}
