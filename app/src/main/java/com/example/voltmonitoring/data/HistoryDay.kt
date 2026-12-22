package com.example.voltmonitoring.data

import java.time.LocalDate

data class HistoryDay(
    val date: LocalDate,
    val minTenths: Int = 0,
    val avgTenths: Int = 0,
    val maxTenths: Int = 0,
    val minutes: Int = 0,
    val outageMs: Long = 0
) {
    val hasData: Boolean get() = minutes > 0
}
