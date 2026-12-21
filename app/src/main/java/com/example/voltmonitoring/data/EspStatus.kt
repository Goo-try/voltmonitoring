package com.example.voltmonitoring.data

data class EspStatus(
    val voltage: Double,
    val sessionMin: Double,
    val sessionMax: Double,
    val dayMin: Double,
    val dayMax: Double
)