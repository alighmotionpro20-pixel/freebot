package com.nexus.aiwidget

import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.typeText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isChecked
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsActivityTest {

    @get:Rule
    val activityRule = ActivityScenarioRule(SettingsActivity::class.java)

    @Test
    fun testSettingsActivityLaunchesSuccessfully() {
        // Verify settings activity opens without crash
        onView(withId(R.id.etApiKey)).check(matches(isDisplayed()))
        onView(withId(R.id.etBaseUrl)).check(matches(isDisplayed()))
        onView(withId(R.id.etModels)).check(matches(isDisplayed()))
        onView(withId(R.id.swHideWidget)).check(matches(isDisplayed()))
        onView(withId(R.id.btnSave)).check(matches(isDisplayed()))
        onView(withId(R.id.btnLaunchWidget)).check(matches(isDisplayed()))
    }

    @Test
    fun testSaveApiKey() {
        // Type API key and save
        onView(withId(R.id.etApiKey)).perform(typeText("sk-test-12345"))
        onView(withId(R.id.btnSave)).perform(click())
    }

    @Test
    fun testSaveBaseUrl() {
        // Type base URL and save
        onView(withId(R.id.etBaseUrl)).perform(typeText("https://api.example.com/v1"))
        onView(withId(R.id.btnSave)).perform(click())
    }

    @Test
    fun testSaveModels() {
        // Type models and save
        onView(withId(R.id.etModels)).perform(typeText("gpt-4o, claude-3"))
        onView(withId(R.id.btnSave)).perform(click())
    }

    @Test
    fun testToggleHideWidgetSwitch() {
        // Toggle hide widget switch
        onView(withId(R.id.swHideWidget)).perform(click())
        // Verify switch state changed (toggled)
        onView(withId(R.id.swHideWidget)).check(matches(isChecked()))
    }

    @Test
    fun testAllFieldsCanBeFilled() {
        // Test all input fields can accept text
        onView(withId(R.id.etApiKey)).perform(typeText("sk-test-12345"))
        onView(withId(R.id.etBaseUrl)).perform(typeText("https://api.example.com/v1"))
        onView(withId(R.id.etModels)).perform(typeText("gpt-4o, claude-3"))
    }

    @Test
    fun testLaunchWidgetButtonVisible() {
        // Launch widget button should be visible
        onView(withId(R.id.btnLaunchWidget)).check(matches(isDisplayed()))
    }

    @Test
    fun testLaunchWidgetButtonClickable() {
        // Launch widget button should be clickable
        onView(withId(R.id.btnLaunchWidget)).perform(click())
    }
}
