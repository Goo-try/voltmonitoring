package com.example.voltmonitoring.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeModeTest {

    @Test
    fun fromValue_dark_returnsDark() {
        assertEquals(ThemeMode.DARK, ThemeMode.fromValue("dark"))
    }

    @Test
    fun fromValue_light_returnsLight() {
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromValue("light"))
    }

    @Test
    fun fromValue_unknownOrNull_returnsSystem() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromValue("unknown"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromValue(null))
    }
}
