package com.example.voltmonitoring.ui.settings

import android.content.Context
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.voltmonitoring.MainActivity
import com.example.voltmonitoring.R
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsFragmentTest {

    @get:Rule
    val activityRule = ActivityScenarioRule(MainActivity::class.java)

    @Before
    fun clearCalibration() {
        InstrumentationRegistry.getInstrumentation().targetContext
            .getSharedPreferences("settings", Context.MODE_PRIVATE)
            .edit()
            .remove("calibration")
            .commit()
    }

    private fun openSettings() {
        onView(withId(R.id.nav_settings)).perform(click())
    }

    private fun pause() {
        Thread.sleep(STEP_DELAY_MS)
    }

    @Test
    fun settingsOpened_calibrationField_showsDefault() {
        openSettings()
        pause()

        onView(withId(R.id.etCalibration)).check(matches(withText("0.3623")))
        pause()
    }

    @Test
    fun calibrationOutOfRange_showsInvalidMessage() {
        openSettings()
        pause()

        onView(withId(R.id.etCalibration))
            .perform(replaceText("0.05"))
        pause()

        onView(withId(R.id.etCalibration))
            .perform(closeSoftKeyboard())
        pause()

        onView(withId(R.id.btnApplyCalibration)).perform(click())

        onView(withText(R.string.settings_calibration_invalid))
            .check(matches(isDisplayed()))
        pause()
    }

    private companion object {
        const val STEP_DELAY_MS = 1000L
    }
}
