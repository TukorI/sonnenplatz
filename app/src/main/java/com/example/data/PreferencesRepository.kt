package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.DefaultCities
import com.example.domain.PraxisMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "sonnenplatz_preferences")

data class UserPreferences(
    val cityId: String = DefaultCities.first().id,
    val customLatitude: Double = DefaultCities.first().latitude,
    val customLongitude: Double = DefaultCities.first().longitude,
    val windowAzimuthDeg: Double = 180.0,
    val horizonObstructionDeg: Double = 14.0,
    val praxisMode: PraxisMode = PraxisMode.DESK_GLARE,
    val hideIntroBanner: Boolean = false
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val CITY_ID = stringPreferencesKey("city_id")
        val CUSTOM_LAT = doublePreferencesKey("custom_lat")
        val CUSTOM_LON = doublePreferencesKey("custom_lon")
        val WINDOW_AZIMUTH = doublePreferencesKey("window_azimuth")
        val HORIZON_DEG = doublePreferencesKey("horizon_deg")
        val PRAXIS_MODE = stringPreferencesKey("praxis_mode")
        val HIDE_INTRO = booleanPreferencesKey("hide_intro_banner")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val modeName = prefs[Keys.PRAXIS_MODE]
        val mode = PraxisMode.entries.firstOrNull { it.name == modeName } ?: PraxisMode.DESK_GLARE
        val rawLat = prefs[Keys.CUSTOM_LAT] ?: DefaultCities.first().latitude
        val rawLon = prefs[Keys.CUSTOM_LON] ?: DefaultCities.first().longitude
        val rawAz = prefs[Keys.WINDOW_AZIMUTH] ?: 180.0
        val rawHor = prefs[Keys.HORIZON_DEG] ?: 14.0

        val safeLat = if (rawLat.isFinite()) rawLat.coerceIn(-89.9, 89.9) else DefaultCities.first().latitude
        val safeLon = if (rawLon.isFinite()) rawLon.coerceIn(-180.0, 180.0) else DefaultCities.first().longitude
        val safeAz = if (rawAz.isFinite()) ((rawAz % 360.0) + 360.0) % 360.0 else 180.0
        val safeHor = if (rawHor.isFinite()) rawHor.coerceIn(0.0, 65.0) else 14.0

        UserPreferences(
            cityId = prefs[Keys.CITY_ID] ?: DefaultCities.first().id,
            customLatitude = safeLat,
            customLongitude = safeLon,
            windowAzimuthDeg = safeAz,
            horizonObstructionDeg = safeHor,
            praxisMode = mode,
            hideIntroBanner = prefs[Keys.HIDE_INTRO] ?: false
        )
    }

    suspend fun saveCity(cityId: String, latitude: Double, longitude: Double) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CITY_ID] = cityId
            prefs[Keys.CUSTOM_LAT] = latitude
            prefs[Keys.CUSTOM_LON] = longitude
        }
    }

    suspend fun saveWindowGeometry(azimuthDeg: Double, horizonDeg: Double) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WINDOW_AZIMUTH] = azimuthDeg
            prefs[Keys.HORIZON_DEG] = horizonDeg
        }
    }

    suspend fun savePraxisMode(mode: PraxisMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PRAXIS_MODE] = mode.name
        }
    }

    suspend fun dismissIntroBanner() {
        context.dataStore.edit { prefs ->
            prefs[Keys.HIDE_INTRO] = true
        }
    }
}
