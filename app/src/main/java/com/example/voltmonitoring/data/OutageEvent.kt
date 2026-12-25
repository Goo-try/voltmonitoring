package com.example.voltmonitoring.data

data class OutageEvent(
    val epoch: Long,
    val durationMs: Long,
    val startMs: Int
)
