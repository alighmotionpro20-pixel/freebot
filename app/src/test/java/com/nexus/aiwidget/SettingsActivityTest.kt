package com.nexus.aiwidget

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsActivityTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        Prefs.init(context)
        Prefs.saveApiKey("")
        Prefs.saveBaseUrl("")
        Prefs.saveModels("")
        Prefs.setWidgetEnabled(false)
        Prefs.setWidgetHidden(false)
    }

    @After
    fun tearDown() {
        context.getSharedPreferences("nexus_ai_widget_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun testSaveAndRetrieveApiKey() {
        Prefs.saveApiKey("sk-test-12345")
        assertEquals("sk-test-12345", Prefs.getApiKey())
    }

    @Test
    fun testGetApiKeyWhenNotSet() {
        assertEquals("", Prefs.getApiKey() ?: "")
    }

    @Test
    fun testSaveAndGetBaseUrl() {
        Prefs.saveBaseUrl("https://api.example.com/v1")
        assertEquals("https://api.example.com/v1", Prefs.getBaseUrl())
    }

    @Test
    fun testGetBaseUrlWhenNotSet() {
        assertEquals("", Prefs.getBaseUrl() ?: "")
    }

    @Test
    fun testSaveAndGetModels() {
        Prefs.saveModels("gpt-4o, claude-3, gemini-pro")
        assertEquals("gpt-4o, claude-3, gemini-pro", Prefs.getModels())
    }

    @Test
    fun testGetModelsWhenNotSet() {
        assertEquals("", Prefs.getModels() ?: "")
    }

    @Test
    fun testToggleHideWidgetOn() {
        Prefs.setWidgetHidden(true)
        assertTrue(Prefs.isWidgetHidden())
    }

    @Test
    fun testToggleHideWidgetOff() {
        Prefs.setWidgetHidden(false)
        assertFalse(Prefs.isWidgetHidden())
    }

    @Test
    fun testLaunchWidgetSetsEnabled() {
        Prefs.setWidgetEnabled(true)
        assertTrue(Prefs.isWidgetEnabled())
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
