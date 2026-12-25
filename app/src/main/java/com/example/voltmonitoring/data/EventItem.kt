package com.example.voltmonitoring.data

data class EventItem(
    val epoch: Long,
    val startMs: Int,
    val durationMs: Long,
    val note: String?
)
