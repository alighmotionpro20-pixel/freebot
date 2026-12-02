package com.nexus.aiwidget

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    private const val PREFS_NAME = "nexus_ai_widget_prefs"

    const val KEY_API_KEY = "api_key"
    const val KEY_BASE_URL = "base_url"
    const val KEY_MODELS = "models"
    const val KEY_WIDGET_ENABLED = "widget_enabled"
    const val KEY_WIDGET_HIDDEN = "widget_hidden"

    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun getApiKey(): String? = prefs?.getString(KEY_API_KEY, null)
    fun saveApiKey(value: String) = prefs?.edit()?.putString(KEY_API_KEY, value)?.apply()

    fun getBaseUrl(): String? = prefs?.getString(KEY_BASE_URL, null)
    fun saveBaseUrl(value: String) = prefs?.edit()?.putString(KEY_BASE_URL, value)?.apply()

    fun getModels(): String? = prefs?.getString(KEY_MODELS, null)
    fun saveModels(value: String) = prefs?.edit()?.putString(KEY_MODELS, value)?.apply()

    fun isWidgetEnabled(): Boolean = prefs?.getBoolean(KEY_WIDGET_ENABLED, false) ?: false
    fun setWidgetEnabled(value: Boolean) = prefs?.edit()?.putBoolean(KEY_WIDGET_ENABLED, value)?.apply()

    fun isWidgetHidden(): Boolean = prefs?.getBoolean(KEY_WIDGET_HIDDEN, false) ?: false
    fun setWidgetHidden(value: Boolean) = prefs?.edit()?.putBoolean(KEY_WIDGET_HIDDEN, value)?.apply()
}
