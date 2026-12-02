package com.nexus.aiwidget

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        Prefs.init(context)
        Prefs.setWidgetEnabled(false)
        Prefs.setWidgetHidden(false)
    }

    @After
    fun tearDown() {
        context.getSharedPreferences("nexus_ai_widget_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun testWidgetEnabledDefaultFalse() {
        assertFalse(Prefs.isWidgetEnabled())
    }

    @Test
    fun testWidgetHiddenDefaultFalse() {
        assertFalse(Prefs.isWidgetHidden())
    }

    @Test
    fun testSetAndGetWidgetEnabled() {
        Prefs.setWidgetEnabled(true)
        assertTrue(Prefs.isWidgetEnabled())
    }

    @Test
    fun testSetAndGetWidgetHidden() {
        Prefs.setWidgetHidden(true)
        assertTrue(Prefs.isWidgetHidden())
    }

    @Test
    fun testStatusShowsNotEnabledInitially() {
        assertFalse(Prefs.isWidgetEnabled())
    }

    @Test
    fun testStatusShowsEnabled() {
        Prefs.setWidgetEnabled(true)
        Prefs.setWidgetHidden(false)
        assertTrue(Prefs.isWidgetEnabled())
        assertFalse(Prefs.isWidgetHidden())
    }

    @Test
    fun testStatusShowsHidden() {
        Prefs.setWidgetEnabled(true)
        Prefs.setWidgetHidden(true)
        assertTrue(Prefs.isWidgetEnabled())
        assertTrue(Prefs.isWidgetHidden())
    }

    @Test
    fun testAllSettingsPersist() {
        Prefs.saveApiKey("sk-test-12345")
        Prefs.saveBaseUrl("https://api.example.com/v1")
        Prefs.saveModels("gpt-4o, claude-3")
        Prefs.setWidgetEnabled(true)
        Prefs.setWidgetHidden(false)

        assertEquals("sk-test-12345", Prefs.getApiKey())
        assertEquals("https://api.example.com/v1", Prefs.getBaseUrl())
        assertEquals("gpt-4o, claude-3", Prefs.getModels())
        assertTrue(Prefs.isWidgetEnabled())
        assertFalse(Prefs.isWidgetHidden())
    }
}
