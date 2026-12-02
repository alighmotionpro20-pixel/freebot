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
class PrefsTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        Prefs.init(context)
        context.getSharedPreferences("nexus_ai_widget_prefs", Context.MODE_PRIVATE).edit().clear().apply()
    }

    @After
    fun tearDown() {
        context.getSharedPreferences("nexus_ai_widget_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun testSaveAndGetApiKey() {
        Prefs.saveApiKey("test-api-key-123")
        assertEquals("test-api-key-123", Prefs.getApiKey())
    }

    @Test
    fun testGetApiKeyWhenNotSet() {
        assertNull(Prefs.getApiKey())
    }

    @Test
    fun testSaveAndGetBaseUrl() {
        Prefs.saveBaseUrl("https://api.example.com/v1")
        assertEquals("https://api.example.com/v1", Prefs.getBaseUrl())
    }

    @Test
    fun testGetBaseUrlWhenNotSet() {
        assertNull(Prefs.getBaseUrl())
    }

    @Test
    fun testSaveAndGetModels() {
        Prefs.saveModels("gpt-4o, claude-3, gemini-pro")
        assertEquals("gpt-4o, claude-3, gemini-pro", Prefs.getModels())
    }

    @Test
    fun testGetModelsWhenNotSet() {
        assertNull(Prefs.getModels())
    }

    @Test
    fun testWidgetEnabledDefaultFalse() {
        assertFalse(Prefs.isWidgetEnabled())
    }

    @Test
    fun testSetAndGetWidgetEnabled() {
        Prefs.setWidgetEnabled(true)
        assertTrue(Prefs.isWidgetEnabled())
    }

    @Test
    fun testWidgetHiddenDefaultFalse() {
        assertFalse(Prefs.isWidgetHidden())
    }

    @Test
    fun testSetAndGetWidgetHidden() {
        Prefs.setWidgetHidden(true)
        assertTrue(Prefs.isWidgetHidden())
    }

    @Test
    fun testAllPreferencesPersist() {
        Prefs.saveApiKey("key-1")
        Prefs.saveBaseUrl("https://example.com")
        Prefs.saveModels("gpt-4o")
        Prefs.setWidgetEnabled(true)
        Prefs.setWidgetHidden(false)

        assertEquals("key-1", Prefs.getApiKey())
        assertEquals("https://example.com", Prefs.getBaseUrl())
        assertEquals("gpt-4o", Prefs.getModels())
        assertTrue(Prefs.isWidgetEnabled())
        assertFalse(Prefs.isWidgetHidden())
    }
}
