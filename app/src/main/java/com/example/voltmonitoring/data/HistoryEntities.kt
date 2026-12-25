package com.example.voltmonitoring.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Index

@Entity(tableName = "history_days")
data class HistoryDayEntity(
    @PrimaryKey val date: String,
    val minTenths: Int,
    val avgTenths: Int,
    val maxTenths: Int,
    val minutes: Int,
    val outageMs: Long
)

@Entity(tableName = "history_minutes")
data class HistoryMinuteEntity(
    @PrimaryKey val epoch: Long,
    val avgTenths: Int,
    val minTenths: Int,
    val maxTenths: Int,
    val outageMs: Int
)

@Entity(
    tableName = "outage_events",
    primaryKeys = ["type", "epoch", "startMs"],
    indices = [Index("epoch")]
)
data class OutageEventEntity(
    val type: Int,
    val epoch: Long,
    val startMs: Int,
    val durationMs: Long,
    val minTenths: Int,
    val maxTenths: Int
)

@Entity(
    tableName = "event_notes",
    primaryKeys = ["epoch", "startMs"]
)
data class EventNoteEntity(
    val epoch: Long,
    val startMs: Int,
    val text: String
)
