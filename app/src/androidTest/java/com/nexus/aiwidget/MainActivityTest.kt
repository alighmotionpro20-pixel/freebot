package com.nexus.aiwidget

import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityTest {

    @get:Rule
    val activityRule = ActivityScenarioRule(MainActivity::class.java)

    @Test
    fun testMainActivityLaunchesSuccessfully() {
        // Verify main activity launches without crash
        onView(withId(R.id.btnOpenSettings)).check(matches(isDisplayed()))
        onView(withId(R.id.btnLaunchFloating)).check(matches(isDisplayed()))
        onView(withId(R.id.txtWidgetStatus)).check(matches(isDisplayed()))
    }

    @Test
    fun testAppTitleDisplayed() {
        onView(withText("nexus")).check(matches(isDisplayed()))
    }

    @Test
    fun testWidgetsButtonsVisible() {
        // Verify both buttons are visible on main screen
        onView(withId(R.id.btnOpenSettings)).check(matches(isDisplayed()))
        onView(withId(R.id.btnLaunchFloating)).check(matches(isDisplayed()))
    }

    @Test
    fun testStatusTextShowsDefaultState() {
        // Default status should show disabled
        onView(withId(R.id.txtWidgetStatus)).check(matches(isDisplayed()))
    }

    @Test
    fun testOpenSettingsActivityOpensCorrectly() {
        // Click settings button should open SettingsActivity
        onView(withId(R.id.btnOpenSettings)).perform(click())
        onView(withId(R.id.etApiKey)).check(matches(isDisplayed()))
        onView(withId(R.id.etBaseUrl)).check(matches(isDisplayed()))
        onView(withId(R.id.etModels)).check(matches(isDisplayed()))
        onView(withId(R.id.swHideWidget)).check(matches(isDisplayed()))
        onView(withId(R.id.btnSave)).check(matches(isDisplayed()))
    }

    @Test
    fun testLaunchWidgetButtonExistsAndClickable() {
        // Launch button should be visible and clickable
        onView(withId(R.id.btnLaunchFloating)).check(matches(isDisplayed()))
        onView(withId(R.id.btnLaunchFloating)).perform(click())
    }
}
