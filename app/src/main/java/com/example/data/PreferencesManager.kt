package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.smsDataStore by preferencesDataStore(name = "sms_preferences")

class PreferencesManager(private val context: Context) {
    private val darkModeKey = booleanPreferencesKey("dark_mode_override")
    private val demoBannerKey = booleanPreferencesKey("demo_banner_visible")

    val darkModeFlow: Flow<Boolean> = context.smsDataStore.data.map { prefs ->
        prefs[darkModeKey] ?: false
    }

    val demoBannerFlow: Flow<Boolean> = context.smsDataStore.data.map { prefs ->
        prefs[demoBannerKey] ?: true
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.smsDataStore.edit { it[darkModeKey] = enabled }
    }

    suspend fun setDemoBannerVisible(visible: Boolean) {
        context.smsDataStore.edit { it[demoBannerKey] = visible }
    }
}
