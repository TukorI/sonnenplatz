package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.DefaultCities
import com.example.domain.PlantProfile
import com.example.domain.PraxisMode
import com.example.domain.ReportCustomization
import com.example.domain.SavedSpotRecord
import com.example.domain.SkylinePoint
import com.example.domain.SolarSystemConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore(name = "sonnenplatz_preferences")

data class UserPreferences(
    val cityId: String = DefaultCities.first().id,
    val customLatitude: Double = DefaultCities.first().latitude,
    val customLongitude: Double = DefaultCities.first().longitude,
    val windowAzimuthDeg: Double = 180.0,
    val horizonObstructionDeg: Double = 14.0,
    val overhangElevationDeg: Double = 90.0,
    val praxisMode: PraxisMode = PraxisMode.DESK_GLARE,
    val hideIntroBanner: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
    val appLanguage: String = "system", // "system", "de", "en"
    val debugProPreview: Boolean = false,
    val cachedProEntitled: Boolean = false,
    val fossProUnlocked: Boolean = false,
    val skylineProfile: List<SkylinePoint> = emptyList(),
    val solarConfig: SolarSystemConfig = SolarSystemConfig(),
    val savedSpots: List<SavedSpotRecord> = emptyList(),
    val customPlants: List<PlantProfile> = emptyList(),
    val reportCustomization: ReportCustomization = ReportCustomization()
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val CITY_ID = stringPreferencesKey("city_id")
        val CUSTOM_LAT = doublePreferencesKey("custom_lat")
        val CUSTOM_LON = doublePreferencesKey("custom_lon")
        val WINDOW_AZIMUTH = doublePreferencesKey("window_azimuth")
        val HORIZON_DEG = doublePreferencesKey("horizon_deg")
        val OVERHANG_DEG = doublePreferencesKey("overhang_deg")
        val PRAXIS_MODE = stringPreferencesKey("praxis_mode")
        val HIDE_INTRO = booleanPreferencesKey("hide_intro_banner")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val DEBUG_PRO_PREVIEW = booleanPreferencesKey("debug_pro_preview")
        val CACHED_PRO_ENTITLED = booleanPreferencesKey("cached_pro_entitled")
        val FOSS_PRO_UNLOCKED = booleanPreferencesKey("foss_pro_unlocked")
        val SKYLINE_JSON = stringPreferencesKey("skyline_profile_json")
        val SOLAR_WP = intPreferencesKey("solar_watt_peak")
        val SOLAR_TILT = intPreferencesKey("solar_tilt_deg")
        val SOLAR_PRICE = doublePreferencesKey("solar_price_eur")
        val SAVED_SPOTS_JSON = stringPreferencesKey("saved_spots_json")
        val CUSTOM_PLANTS_JSON = stringPreferencesKey("custom_plants_json")
        val REPORT_TITLE = stringPreferencesKey("report_title")
        val REPORT_ADDRESS = stringPreferencesKey("report_address")
        val REPORT_NOTES = stringPreferencesKey("report_notes")
        val REPORT_INCLUDE_CHECKLIST = booleanPreferencesKey("report_include_checklist")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val modeName = prefs[Keys.PRAXIS_MODE]
        val mode = PraxisMode.entries.firstOrNull { it.name == modeName } ?: PraxisMode.DESK_GLARE
        val rawLat = prefs[Keys.CUSTOM_LAT] ?: DefaultCities.first().latitude
        val rawLon = prefs[Keys.CUSTOM_LON] ?: DefaultCities.first().longitude
        val rawAz = prefs[Keys.WINDOW_AZIMUTH] ?: 180.0
        val rawHor = prefs[Keys.HORIZON_DEG] ?: 14.0
        val rawOverhang = prefs[Keys.OVERHANG_DEG] ?: 90.0
        val rawLang = prefs[Keys.APP_LANGUAGE] ?: "system"
        val safeLang = if (rawLang in setOf("system", "de", "en")) rawLang else "system"

        val safeLat = if (rawLat.isFinite()) rawLat.coerceIn(-89.9, 89.9) else DefaultCities.first().latitude
        val safeLon = if (rawLon.isFinite()) rawLon.coerceIn(-180.0, 180.0) else DefaultCities.first().longitude
        val safeAz = if (rawAz.isFinite()) ((rawAz % 360.0) + 360.0) % 360.0 else 180.0
        val safeHor = if (rawHor.isFinite()) rawHor.coerceIn(0.0, 65.0) else 14.0
        val safeOverhang = if (rawOverhang.isFinite()) rawOverhang.coerceIn(40.0, 90.0) else 90.0

        val rawPrice = prefs[Keys.SOLAR_PRICE] ?: 0.35
        val safePrice = if (rawPrice.isFinite()) rawPrice.coerceIn(0.05, 1.5) else 0.35
        val safeWp = (prefs[Keys.SOLAR_WP] ?: 800).coerceIn(200, 4000)
        val safeTilt = (prefs[Keys.SOLAR_TILT] ?: 30).coerceIn(0, 90)

        UserPreferences(
            cityId = prefs[Keys.CITY_ID] ?: DefaultCities.first().id,
            customLatitude = safeLat,
            customLongitude = safeLon,
            windowAzimuthDeg = safeAz,
            horizonObstructionDeg = safeHor,
            overhangElevationDeg = safeOverhang,
            praxisMode = mode,
            hideIntroBanner = prefs[Keys.HIDE_INTRO] ?: false,
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_DONE] ?: false,
            appLanguage = safeLang,
            debugProPreview = prefs[Keys.DEBUG_PRO_PREVIEW] ?: false,
            cachedProEntitled = prefs[Keys.CACHED_PRO_ENTITLED] ?: false,
            fossProUnlocked = prefs[Keys.FOSS_PRO_UNLOCKED] ?: false,
            skylineProfile = decodeSkyline(prefs[Keys.SKYLINE_JSON]),
            solarConfig = SolarSystemConfig(
                wattPeak = safeWp,
                tiltDeg = safeTilt,
                priceEuroPerKwh = safePrice
            ),
            savedSpots = decodeSavedSpots(prefs[Keys.SAVED_SPOTS_JSON]),
            customPlants = decodeCustomPlants(prefs[Keys.CUSTOM_PLANTS_JSON]),
            reportCustomization = ReportCustomization(
                title = prefs[Keys.REPORT_TITLE].orEmpty().take(80),
                address = prefs[Keys.REPORT_ADDRESS].orEmpty().take(120),
                notes = prefs[Keys.REPORT_NOTES].orEmpty().take(300),
                includeChecklist = prefs[Keys.REPORT_INCLUDE_CHECKLIST] ?: true
            )
        )
    }

    suspend fun saveCity(cityId: String, latitude: Double, longitude: Double) {
        val safeCityId = cityId.trim().ifEmpty { DefaultCities.first().id }
        val safeLat = if (latitude.isFinite()) latitude.coerceIn(-89.9, 89.9) else DefaultCities.first().latitude
        val safeLon = if (longitude.isFinite()) longitude.coerceIn(-180.0, 180.0) else DefaultCities.first().longitude
        context.dataStore.edit { prefs ->
            prefs[Keys.CITY_ID] = safeCityId
            prefs[Keys.CUSTOM_LAT] = safeLat
            prefs[Keys.CUSTOM_LON] = safeLon
        }
    }

    suspend fun saveWindowGeometry(
        azimuthDeg: Double,
        horizonDeg: Double,
        overhangDeg: Double = 90.0
    ) {
        val safeAz = if (azimuthDeg.isFinite()) ((azimuthDeg % 360.0) + 360.0) % 360.0 else 180.0
        val safeHor = if (horizonDeg.isFinite()) horizonDeg.coerceIn(0.0, 65.0) else 14.0
        val safeOverhang = if (overhangDeg.isFinite()) overhangDeg.coerceIn(40.0, 90.0) else 90.0
        context.dataStore.edit { prefs ->
            prefs[Keys.WINDOW_AZIMUTH] = safeAz
            prefs[Keys.HORIZON_DEG] = safeHor
            prefs[Keys.OVERHANG_DEG] = safeOverhang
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

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_DONE] = completed
        }
    }

    suspend fun saveAppLanguage(languageTag: String) {
        val safeLang = if (languageTag in setOf("system", "de", "en")) languageTag else "system"
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE] = safeLang
        }
    }

    suspend fun saveDebugProPreview(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DEBUG_PRO_PREVIEW] = enabled
        }
    }

    suspend fun saveCachedProEntitled(entitled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CACHED_PRO_ENTITLED] = entitled
        }
    }

    suspend fun saveFossProUnlocked(unlocked: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.FOSS_PRO_UNLOCKED] = unlocked
        }
    }

    suspend fun saveSkylineProfile(points: List<SkylinePoint>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SKYLINE_JSON] = encodeSkyline(points)
        }
    }

    suspend fun saveSolarConfig(config: SolarSystemConfig) {
        val safeWp = config.wattPeak.coerceIn(200, 4000)
        val safeTilt = config.tiltDeg.coerceIn(0, 90)
        val safePrice = if (config.priceEuroPerKwh.isFinite()) config.priceEuroPerKwh.coerceIn(0.05, 1.5) else 0.35
        context.dataStore.edit { prefs ->
            prefs[Keys.SOLAR_WP] = safeWp
            prefs[Keys.SOLAR_TILT] = safeTilt
            prefs[Keys.SOLAR_PRICE] = safePrice
        }
    }

    suspend fun saveSavedSpots(spots: List<SavedSpotRecord>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SAVED_SPOTS_JSON] = encodeSavedSpots(spots.take(MAX_SAVED_SPOTS))
        }
    }

    suspend fun saveCustomPlants(plants: List<PlantProfile>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CUSTOM_PLANTS_JSON] = encodeCustomPlants(plants.take(MAX_CUSTOM_PLANTS))
        }
    }

    suspend fun saveReportCustomization(customization: ReportCustomization) {
        context.dataStore.edit { prefs ->
            prefs[Keys.REPORT_TITLE] = customization.title.trim().take(80)
            prefs[Keys.REPORT_ADDRESS] = customization.address.trim().take(120)
            prefs[Keys.REPORT_NOTES] = customization.notes.trim().take(300)
            prefs[Keys.REPORT_INCLUDE_CHECKLIST] = customization.includeChecklist
        }
    }

    suspend fun resetAllData() {
        context.dataStore.edit { prefs ->
            prefs.clear()
        }
    }

    companion object {
        const val MAX_SAVED_SPOTS = 20
        const val MAX_CUSTOM_PLANTS = 30
        private const val MAX_SKYLINE_POINTS = 24

        internal fun encodeSkyline(points: List<SkylinePoint>): String {
            val arr = JSONArray()
            points
                .filter { it.azimuthDeg.isFinite() && it.elevationDeg.isFinite() }
                .take(MAX_SKYLINE_POINTS)
                .forEach { pt ->
                    arr.put(
                        JSONObject()
                            .put("az", ((pt.azimuthDeg % 360.0) + 360.0) % 360.0)
                            .put("el", pt.elevationDeg.coerceIn(0.0, 65.0))
                    )
                }
            return arr.toString()
        }

        internal fun decodeSkyline(json: String?): List<SkylinePoint> {
            if (json.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(json)
                val result = mutableListOf<SkylinePoint>()
                for (i in 0 until arr.length().coerceAtMost(MAX_SKYLINE_POINTS)) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val az = obj.optDouble("az", Double.NaN)
                    val el = obj.optDouble("el", Double.NaN)
                    if (az.isFinite() && el.isFinite()) {
                        val normAz = ((az % 360.0) + 360.0) % 360.0
                        if (result.none { kotlin.math.abs(com.example.domain.SolarEngine.angleDifferenceDeg(it.azimuthDeg, normAz)) < 0.5 }) {
                            result += SkylinePoint(normAz, el.coerceIn(0.0, 65.0))
                        }
                    }
                }
                result
            }.getOrDefault(emptyList())
        }

        private fun finiteNonNegative(value: Float, fallback: Float = 0f): Float =
            if (value.isFinite()) value.coerceAtLeast(0f) else fallback

        private fun finiteNonNegativeDouble(value: Double, fallback: Double = 0.0): Double =
            if (value.isFinite()) value.coerceAtLeast(0.0) else fallback

        internal fun encodeSavedSpots(spots: List<SavedSpotRecord>): String {
            val arr = JSONArray()
            spots.distinctBy { it.id }.take(MAX_SAVED_SPOTS).forEach { spot ->
                val obj = JSONObject()
                    .put("id", spot.id.take(48))
                    .put("label", spot.label.trim().take(80))
                    .put("note", spot.note.trim().take(240))
                    .put("apt", spot.apartmentGroup.trim().take(60))
                    .put("az", if (spot.azimuthDeg.isFinite()) ((spot.azimuthDeg % 360.0) + 360.0) % 360.0 else 180.0)
                    .put("hor", if (spot.horizonDeg.isFinite()) spot.horizonDeg.coerceIn(0.0, 65.0) else 14.0)
                    .put("overhang", if (spot.overhangDeg.isFinite()) spot.overhangDeg.coerceIn(40.0, 90.0) else 90.0)
                    .put("today", finiteNonNegative(spot.todaySunHours).toDouble())
                    .put("winter", finiteNonNegative(spot.winterSunHours).toDouble())
                    .put("summer", finiteNonNegative(spot.summerSunHours).toDouble())
                    .put("annual", spot.annualDirectHours.coerceAtLeast(0))
                    .put("glare", finiteNonNegative(spot.glareHoursToday).toDouble())
                    .put("verdict", spot.verdictTitle.take(80))
                    .put("cDry", spot.checkDryAndMoldFree)
                    .put("cPower", spot.checkPowerSocket)
                    .put("cQuiet", spot.checkQuietSurroundings)
                if (spot.measuredLux != null && spot.measuredLux.isFinite()) {
                    obj.put("lux", spot.measuredLux.coerceAtLeast(0f).toDouble())
                }
                arr.put(obj)
            }
            return arr.toString()
        }

        internal fun decodeSavedSpots(json: String?): List<SavedSpotRecord> {
            if (json.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(json)
                buildList {
                    val seenIds = mutableSetOf<String>()
                    for (i in 0 until arr.length().coerceAtMost(MAX_SAVED_SPOTS)) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val id = obj.optString("id").takeIf { it.isNotBlank() }?.take(48) ?: continue
                        if (!seenIds.add(id)) continue
                        val az = obj.optDouble("az", 180.0)
                        val hor = obj.optDouble("hor", 14.0)
                        val overhang = obj.optDouble("overhang", 90.0)
                        val lux = if (obj.has("lux") && !obj.isNull("lux")) {
                            obj.optDouble("lux", Double.NaN).takeIf { it.isFinite() }?.coerceAtLeast(0.0)?.toFloat()
                        } else null
                        add(
                            SavedSpotRecord(
                                id = id,
                                label = obj.optString("label").take(80).ifBlank { "Spot" },
                                note = obj.optString("note").take(240),
                                apartmentGroup = obj.optString("apt").trim().take(60),
                                azimuthDeg = if (az.isFinite()) ((az % 360.0) + 360.0) % 360.0 else 180.0,
                                horizonDeg = if (hor.isFinite()) hor.coerceIn(0.0, 65.0) else 14.0,
                                overhangDeg = if (overhang.isFinite()) overhang.coerceIn(40.0, 90.0) else 90.0,
                                measuredLux = lux,
                                todaySunHours = finiteNonNegativeDouble(obj.optDouble("today", 0.0)).toFloat(),
                                winterSunHours = finiteNonNegativeDouble(obj.optDouble("winter", 0.0)).toFloat(),
                                summerSunHours = finiteNonNegativeDouble(obj.optDouble("summer", 0.0)).toFloat(),
                                annualDirectHours = obj.optInt("annual", 0).coerceAtLeast(0),
                                glareHoursToday = finiteNonNegativeDouble(obj.optDouble("glare", 0.0)).toFloat(),
                                verdictTitle = obj.optString("verdict").take(80),
                                checkDryAndMoldFree = obj.optBoolean("cDry", false),
                                checkPowerSocket = obj.optBoolean("cPower", false),
                                checkQuietSurroundings = obj.optBoolean("cQuiet", false)
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }

        internal fun encodeCustomPlants(plants: List<PlantProfile>): String {
            val arr = JSONArray()
            plants.distinctBy { it.id }.take(MAX_CUSTOM_PLANTS).forEach { plant ->
                val safeMin = if (plant.minSunHours.isFinite()) plant.minSunHours.coerceIn(0f, 12f) else 1f
                val safeMax = if (plant.maxSunHours.isFinite()) plant.maxSunHours.coerceIn(safeMin + 0.5f, 16f) else (safeMin + 4f).coerceAtMost(16f)
                arr.put(
                    JSONObject()
                        .put("id", plant.id.take(48))
                        .put("name", plant.name.trim().take(60))
                        .put("botanical", plant.botanical.trim().take(60))
                        .put("min", safeMin.toDouble())
                        .put("max", safeMax.toDouble())
                        .put("direct", plant.prefersDirectSun)
                        .put("hint", plant.indoorHint.trim().take(160))
                        .put("pet", plant.isPetSafe)
                        .put("easy", plant.lowMaintenance)
                )
            }
            return arr.toString()
        }

        internal fun decodeCustomPlants(json: String?): List<PlantProfile> {
            if (json.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(json)
                buildList {
                    val seenIds = mutableSetOf<String>()
                    for (i in 0 until arr.length().coerceAtMost(MAX_CUSTOM_PLANTS)) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val name = obj.optString("name").trim().take(60)
                        if (name.isBlank()) continue
                        var id = obj.optString("id").trim().take(48).ifBlank { "custom_$i" }
                        if (!seenIds.add(id)) {
                            id = "${id.take(40)}_$i"
                            if (!seenIds.add(id)) continue
                        }
                        val rawMin = obj.optDouble("min", 1.0)
                        val minH = (if (rawMin.isFinite()) rawMin else 1.0).toFloat().coerceIn(0f, 12f)
                        val rawMax = obj.optDouble("max", 6.0)
                        val maxH = (if (rawMax.isFinite()) rawMax else 6.0).toFloat().coerceIn(minH + 0.5f, 16f)
                        add(
                            PlantProfile(
                                id = id,
                                name = name,
                                botanical = obj.optString("botanical").trim().take(60),
                                minSunHours = minH,
                                maxSunHours = maxH,
                                prefersDirectSun = obj.optBoolean("direct", false),
                                indoorHint = obj.optString("hint").trim().take(160),
                                isPetSafe = obj.optBoolean("pet", false),
                                lowMaintenance = obj.optBoolean("easy", false),
                                isCustom = true
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}
