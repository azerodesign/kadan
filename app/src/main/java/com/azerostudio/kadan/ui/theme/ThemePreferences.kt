package com.azerostudio.kadan.ui.theme

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/*
 * Theme mode persistence for Kadan v1.2 (DataStore, no new dependency:
 * androidx.datastore.preferences was already in the version catalog).
 *
 * SYSTEM is the default: follow the phone. LIGHT / DARK are manual
 * overrides chosen from the Tema chips on the Home screen. An unknown
 * stored value falls back to SYSTEM instead of crashing.
 */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    MONOCHROME
}

internal val Context.kadanDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "kadan_settings"
)

object ThemePreferences {
    private val THEME_MODE_KEY = stringPreferencesKey("theme_mode")

    fun startup(context: Context) = context.kadanDataStore.data.map {
        val mode = ThemeMode.entries.firstOrNull { mode -> mode.name == it[THEME_MODE_KEY] } ?: ThemeMode.SYSTEM
        mode to (it[REDUCE_MOTION_KEY] ?: false)
    }.distinctUntilChanged()

    fun themeModeFlow(context: Context): Flow<ThemeMode> =
        context.kadanDataStore.data.map { preferences ->
            when (preferences[THEME_MODE_KEY]) {
                ThemeMode.MONOCHROME.name -> ThemeMode.MONOCHROME
                ThemeMode.LIGHT.name -> ThemeMode.LIGHT
                ThemeMode.DARK.name -> ThemeMode.DARK
                else -> ThemeMode.SYSTEM
            }
        }

    suspend fun setThemeMode(context: Context, mode: ThemeMode) {
        context.kadanDataStore.edit { preferences ->
            preferences[THEME_MODE_KEY] = mode.name
        }
    }

    // Kurangi animasi (v1.9.0): transisi/press-scale/pulse dimatikan
    // atau dipersingkat. Default mati (animasi penuh).
    private val REDUCE_MOTION_KEY = booleanPreferencesKey("reduce_motion")

    fun reduceMotionFlow(context: Context): Flow<Boolean> =
        context.kadanDataStore.data.map { it[REDUCE_MOTION_KEY] ?: false }

    suspend fun setReduceMotion(context: Context, reduce: Boolean) {
        context.kadanDataStore.edit { it[REDUCE_MOTION_KEY] = reduce }
    }
}
