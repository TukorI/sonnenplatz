package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SonnenPlatzApplication
import com.example.data.LiveSensorState
import com.example.data.PreferencesRepository
import com.example.data.SensorTelemetryManager
import com.example.data.UserPreferences
import com.example.domain.AnnualPanelYield
import com.example.domain.AnnualSunSummary
import com.example.domain.ApartmentVerdict
import com.example.domain.CityPreset
import com.example.domain.DaySunAnalysis
import com.example.domain.DefaultCities
import com.example.domain.DeskGlareAssessment
import com.example.domain.LuxCategory
import com.example.domain.PlantEvaluation
import com.example.domain.PlantProfile
import com.example.domain.PraxisAdvisor
import com.example.domain.PraxisMode
import com.example.domain.ReportCustomization
import com.example.domain.SavedSpotRecord
import com.example.domain.SeasonPreset
import com.example.domain.SkylinePoint
import com.example.domain.SolarEngine
import com.example.domain.SolarHarvestAssessment
import com.example.domain.SolarPosition
import com.example.domain.SolarSystemConfig
import com.example.domain.SpotSnapshot
import com.example.widget.SonnenPlatzWidgetProvider
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

enum class AppTab {
    SCANNER, PRAXIS, COMPARE
}

data class SonnenPlatzUiState(
    val activeTab: AppTab = AppTab.SCANNER,
    val selectedCity: CityPreset = DefaultCities.first(),
    val customLatitude: Double = DefaultCities.first().latitude,
    val customLongitude: Double = DefaultCities.first().longitude,
    val windowAzimuthDeg: Double = 180.0,
    val horizonDeg: Double = 14.0,
    val overhangDeg: Double = 90.0,
    val skylineProfile: List<SkylinePoint> = emptyList(),
    val isLiveSensorFollowing: Boolean = false,
    val selectedSeason: SeasonPreset = SeasonPreset.TODAY,
    val scrubbedMinuteOfDay: Int = SolarEngine.currentMinuteOfDay().coerceIn(240, 1320),
    val praxisMode: PraxisMode = PraxisMode.DESK_GLARE,
    val selectedMonthIndex: Int = java.util.Calendar.getInstance().get(java.util.Calendar.MONTH).coerceIn(0, 11),
    val liveSensor: LiveSensorState = LiveSensorState(),
    val showCitySheet: Boolean = false,
    val showGuideSheet: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val showOnboarding: Boolean = false,
    val showCameraOverlay: Boolean = false,
    val hideIntroBanner: Boolean = false,
    val appLanguage: String = "system",
    val solarConfig: SolarSystemConfig = SolarSystemConfig(),
    val savedSpots: List<SavedSpotRecord> = emptyList(),
    val customPlants: List<PlantProfile> = emptyList(),
    val reportCustomization: ReportCustomization = ReportCustomization(),
    val spotA: SpotSnapshot? = null,
    val spotB: SpotSnapshot? = null,
    val attachedArSnapshotPath: String? = null,
    val dayAnalysis: DaySunAnalysis = SolarEngine.analyzeWindowDay(52.52, 13.40, 172, 2.0, 180.0, 14.0),
    val todayAnalysis: DaySunAnalysis = SolarEngine.analyzeWindowDay(52.52, 13.40, 172, 2.0, 180.0, 14.0),
    val currentSunPosition: SolarPosition = SolarPosition(180.0, 45.0),
    val annualSummary: AnnualSunSummary = SolarEngine.analyzeFullYear(52.52, 13.40, 180.0, 14.0),
    val deskAssessment: DeskGlareAssessment = DeskGlareAssessment(),
    val plantEvaluations: List<PlantEvaluation> = emptyList(),
    val solarHarvest: SolarHarvestAssessment = SolarHarvestAssessment(0, 0),
    val apartmentVerdict: ApartmentVerdict = ApartmentVerdict()
) {
    val effectiveLux: Float?
        get() = liveSensor.liveLux

    val luxCategory: LuxCategory?
        get() = effectiveLux?.let { LuxCategory.fromLux(it) }
}

private data class WorkingConfig(
    val activeTab: AppTab = AppTab.SCANNER,
    val city: CityPreset = DefaultCities.first(),
    val customLat: Double = DefaultCities.first().latitude,
    val customLon: Double = DefaultCities.first().longitude,
    val azimuthDeg: Double = 180.0,
    val horizonDeg: Double = 14.0,
    val overhangDeg: Double = 90.0,
    val skylineProfile: List<SkylinePoint> = emptyList(),
    val isLiveFollowing: Boolean = false,
    val season: SeasonPreset = SeasonPreset.TODAY,
    val scrubbedMinute: Int = SolarEngine.currentMinuteOfDay().coerceIn(240, 1320),
    val praxisMode: PraxisMode = PraxisMode.DESK_GLARE,
    val selectedMonthIndex: Int = java.util.Calendar.getInstance().get(java.util.Calendar.MONTH).coerceIn(0, 11),
    val showCitySheet: Boolean = false,
    val showGuideSheet: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val showOnboarding: Boolean = false,
    val showCameraOverlay: Boolean = false,
    val hideIntroBanner: Boolean = false,
    val appLanguage: String = "system",
    val solarConfig: SolarSystemConfig = SolarSystemConfig(),
    val savedSpots: List<SavedSpotRecord> = emptyList(),
    val customPlants: List<PlantProfile> = emptyList(),
    val reportCustomization: ReportCustomization = ReportCustomization(),
    val spotA: SpotSnapshot? = null,
    val spotB: SpotSnapshot? = null,
    val attachedArSnapshotPath: String? = null
)

private data class AnnualCalcKey(
    val latQ: Int,
    val lonQ: Int,
    val azQ: Int,
    val horQ: Int,
    val overhangQ: Int,
    val skyline: List<SkylinePoint>,
    val baseUtcOffset: Double,
    val observesDst: Boolean,
    val zoneId: String?
)

private data class DayCalcKey(
    val latQ: Int,
    val lonQ: Int,
    val dayOfYear: Int,
    val utcOffsetQ: Int,
    val azQ: Int,
    val horQ: Int,
    val overhangQ: Int,
    val skyline: List<SkylinePoint>
)

private data class PanelCalcKey(
    val latQ: Int,
    val lonQ: Int,
    val azQ: Int,
    val tiltDeg: Int,
    val horQ: Int,
    val overhangQ: Int,
    val skyline: List<SkylinePoint>,
    val baseUtcOffset: Double,
    val observesDst: Boolean,
    val zoneId: String?
)

@OptIn(FlowPreview::class)
class SonnenPlatzViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo: PreferencesRepository =
        (application as? SonnenPlatzApplication)?.preferencesRepository
            ?: PreferencesRepository(application.applicationContext)

    private val sensorManager = SensorTelemetryManager(application.applicationContext)

    private val configState = MutableStateFlow(WorkingConfig())
    private val hasLoadedPrefs = MutableStateFlow(false)
    @Volatile private var userTouchedAzimuth = false
    @Volatile private var userTouchedHorizon = false
    @Volatile private var userTouchedOverhang = false
    @Volatile private var userTouchedSkyline = false
    @Volatile private var userTouchedCity = false
    @Volatile private var userTouchedPraxisMode = false
    @Volatile private var userTouchedIntroBanner = false
    @Volatile private var userTouchedOnboarding = false
    @Volatile private var userTouchedLanguage = false
    @Volatile private var userTouchedSolarConfig = false
    @Volatile private var userTouchedSavedSpots = false
    @Volatile private var userTouchedCustomPlants = false
    @Volatile private var userTouchedReportCustomization = false

    // Memoized caches so 60 Hz sensor/lux ticks never re-run 2,304-slot annual solar physics unnecessarily
    private var cachedAnnualKey: AnnualCalcKey? = null
    private var cachedAnnualSummary: AnnualSunSummary? = null
    private var cachedDayKey: DayCalcKey? = null
    private var cachedDayAnalysis: DaySunAnalysis? = null
    private var cachedTodayKey: DayCalcKey? = null
    private var cachedTodayAnalysis: DaySunAnalysis? = null
    private var cachedPanelKey: PanelCalcKey? = null
    private var cachedPanelYield: AnnualPanelYield? = null

    init {
        viewModelScope.launch {
            val saved = prefsRepo.preferences.first()
            val matchedCity = DefaultCities.firstOrNull { it.id == saved.cityId } ?: DefaultCities.first()
            configState.update { current ->
                current.copy(
                    city = if (userTouchedCity) current.city else matchedCity,
                    customLat = if (userTouchedCity) current.customLat else saved.customLatitude,
                    customLon = if (userTouchedCity) current.customLon else saved.customLongitude,
                    azimuthDeg = if (userTouchedAzimuth) current.azimuthDeg else saved.windowAzimuthDeg,
                    horizonDeg = if (userTouchedHorizon) current.horizonDeg else saved.horizonObstructionDeg,
                    overhangDeg = if (userTouchedOverhang) current.overhangDeg else saved.overhangElevationDeg,
                    skylineProfile = if (userTouchedSkyline) current.skylineProfile else saved.skylineProfile,
                    praxisMode = if (userTouchedPraxisMode) current.praxisMode else saved.praxisMode,
                    hideIntroBanner = if (userTouchedIntroBanner) current.hideIntroBanner else saved.hideIntroBanner,
                    showOnboarding = if (userTouchedOnboarding) current.showOnboarding else !saved.hasCompletedOnboarding,
                    appLanguage = if (userTouchedLanguage) current.appLanguage else saved.appLanguage,
                    solarConfig = if (userTouchedSolarConfig) current.solarConfig else saved.solarConfig,
                    savedSpots = if (userTouchedSavedSpots) current.savedSpots else saved.savedSpots,
                    customPlants = if (userTouchedCustomPlants) current.customPlants else saved.customPlants,
                    reportCustomization = if (userTouchedReportCustomization) current.reportCustomization else saved.reportCustomization
                )
            }
            hasLoadedPrefs.value = true
            SonnenPlatzWidgetProvider.requestRefresh(getApplication())
        }

        // Persist calibrated window geometry cleanly with debounce only after initial prefs load
        viewModelScope.launch {
            combine(hasLoadedPrefs, configState) { loaded, cfg -> loaded to cfg }
                .debounce(450)
                .distinctUntilChanged { old, new ->
                    old.first == new.first &&
                        old.second.azimuthDeg == new.second.azimuthDeg &&
                        old.second.horizonDeg == new.second.horizonDeg &&
                        old.second.overhangDeg == new.second.overhangDeg
                }
                .collect { (loaded, cfg) ->
                    if (loaded) {
                        prefsRepo.saveWindowGeometry(cfg.azimuthDeg, cfg.horizonDeg, cfg.overhangDeg)
                        SonnenPlatzWidgetProvider.requestRefresh(getApplication())
                    }
                }
        }

        // Debounce custom latitude slider writes to avoid hammering DataStore on drag
        viewModelScope.launch {
            combine(hasLoadedPrefs, configState) { loaded, cfg -> loaded to cfg }
                .debounce(450)
                .distinctUntilChanged { old, new ->
                    old.first == new.first &&
                        old.second.city.id == new.second.city.id &&
                        old.second.customLat == new.second.customLat &&
                        old.second.customLon == new.second.customLon
                }
                .collect { (loaded, cfg) ->
                    if (loaded) {
                        prefsRepo.saveCity(cfg.city.id, cfg.customLat, cfg.customLon)
                        SonnenPlatzWidgetProvider.requestRefresh(getApplication())
                    }
                }
        }

        // Debounce solar config changes
        viewModelScope.launch {
            combine(hasLoadedPrefs, configState) { loaded, cfg -> loaded to cfg }
                .debounce(400)
                .distinctUntilChanged { old, new ->
                    old.first == new.first && old.second.solarConfig == new.second.solarConfig
                }
                .collect { (loaded, cfg) ->
                    if (loaded) {
                        prefsRepo.saveSolarConfig(cfg.solarConfig)
                    }
                }
        }

        // Debounce skyline profile edits (especially during slider drags)
        viewModelScope.launch {
            combine(hasLoadedPrefs, configState) { loaded, cfg -> loaded to cfg.skylineProfile }
                .debounce(300)
                .distinctUntilChanged()
                .collect { (loaded, skyline) ->
                    if (loaded) {
                        prefsRepo.saveSkylineProfile(skyline)
                        SonnenPlatzWidgetProvider.requestRefresh(getApplication())
                    }
                }
        }

        // Keep offline true-north geomagnetic declination in sync with selected city/coordinates
        viewModelScope.launch {
            configState
                .distinctUntilChanged { old, new ->
                    old.customLat == new.customLat && old.customLon == new.customLon
                }
                .collect { cfg ->
                    sensorManager.updateLocation(cfg.customLat, cfg.customLon)
                }
        }
    }

    val uiState: StateFlow<SonnenPlatzUiState> = combine(
        configState,
        sensorManager.state
    ) { cfg, sensor ->
        val activeAzimuth = if (cfg.isLiveFollowing && sensor.hasOrientationSensor) {
            sensor.liveAzimuthDeg
        } else {
            cfg.azimuthDeg
        }
        val activeHorizon = if (cfg.isLiveFollowing && sensor.hasOrientationSensor && sensor.isAimingUpright) {
            sensor.liveHorizonDeg
        } else {
            cfg.horizonDeg
        }

        // If user dragged longitude far from the selected city's timezone band (> 7.5°),
        // estimate local solar UTC offset automatically so sunrise/sunset stay plausible.
        val isLonCustom = abs(cfg.customLon - cfg.city.longitude) > 7.5
        val effectiveZoneId = if (isLonCustom) null else cfg.city.zoneId
        val effectiveBaseUtcOffset = if (isLonCustom) {
            (cfg.customLon / 15.0).roundToInt().toDouble().coerceIn(-12.0, 14.0)
        } else {
            cfg.city.baseUtcOffset
        }
        val effectiveObservesDst = if (isLonCustom) abs(cfg.customLat) >= 20.0 else cfg.city.observesDst

        val todayDoy = SolarEngine.currentDayOfYear(effectiveZoneId)
        val dayOfYear = cfg.season.dayOfYear ?: todayDoy
        val isSouthern = cfg.customLat < 0.0
        val utcOffset = SolarEngine.utcOffsetForDay(
            baseUtcOffsetHours = effectiveBaseUtcOffset,
            observesDst = effectiveObservesDst,
            latitudeDeg = cfg.customLat,
            dayOfYear = dayOfYear,
            zoneId = effectiveZoneId
        )

        // Quantize geometry for memoized heavy solar loops (0.5° step avoids thrashing during live sensor jitter)
        val latQ = (cfg.customLat * 100.0).roundToInt()
        val lonQ = (cfg.customLon * 100.0).roundToInt()
        val azQ = if (cfg.isLiveFollowing) (activeAzimuth * 2.0).roundToInt() else (activeAzimuth * 10.0).roundToInt()
        val horQ = if (cfg.isLiveFollowing) (activeHorizon * 2.0).roundToInt() else (activeHorizon * 10.0).roundToInt()
        val overhangQ = (cfg.overhangDeg * 10.0).roundToInt()
        val calcAz = if (cfg.isLiveFollowing) azQ / 2.0 else activeAzimuth
        val calcHor = if (cfg.isLiveFollowing) horQ / 2.0 else activeHorizon

        val dayKey = DayCalcKey(
            latQ = latQ,
            lonQ = lonQ,
            dayOfYear = dayOfYear,
            utcOffsetQ = (utcOffset * 4.0).roundToInt(),
            azQ = azQ,
            horQ = horQ,
            overhangQ = overhangQ,
            skyline = cfg.skylineProfile
        )
        val dayAnalysis = if (cachedDayKey == dayKey && cachedDayAnalysis != null) {
            cachedDayAnalysis!!
        } else {
            SolarEngine.analyzeWindowDay(
                latitudeDeg = cfg.customLat,
                longitudeDeg = cfg.customLon,
                dayOfYear = dayOfYear,
                utcOffsetHours = utcOffset,
                windowAzimuthDeg = calcAz,
                horizonObstructionDeg = calcHor,
                horizonProfile = cfg.skylineProfile,
                overhangElevationDeg = cfg.overhangDeg
            ).also {
                cachedDayKey = dayKey
                cachedDayAnalysis = it
            }
        }

        val sunPos = SolarEngine.calculateSolarPosition(
            latitudeDeg = cfg.customLat,
            longitudeDeg = cfg.customLon,
            dayOfYear = dayOfYear,
            minutesFromMidnight = cfg.scrubbedMinute,
            utcOffsetHours = utcOffset
        )

        val annualKey = AnnualCalcKey(
            latQ = latQ,
            lonQ = lonQ,
            azQ = azQ,
            horQ = horQ,
            overhangQ = overhangQ,
            skyline = cfg.skylineProfile,
            baseUtcOffset = effectiveBaseUtcOffset,
            observesDst = effectiveObservesDst,
            zoneId = effectiveZoneId
        )
        val annual = if (cachedAnnualKey == annualKey && cachedAnnualSummary != null) {
            cachedAnnualSummary!!
        } else {
            SolarEngine.analyzeFullYear(
                latitudeDeg = cfg.customLat,
                longitudeDeg = cfg.customLon,
                windowAzimuthDeg = calcAz,
                horizonObstructionDeg = calcHor,
                baseUtcOffsetHours = effectiveBaseUtcOffset,
                horizonProfile = cfg.skylineProfile,
                observesDst = effectiveObservesDst,
                overhangElevationDeg = cfg.overhangDeg,
                zoneId = effectiveZoneId
            ).also {
                cachedAnnualKey = annualKey
                cachedAnnualSummary = it
            }
        }

        val todayForPraxis = if (cfg.season == SeasonPreset.TODAY) {
            dayAnalysis
        } else {
            val todayOffset = SolarEngine.utcOffsetForDay(
                baseUtcOffsetHours = effectiveBaseUtcOffset,
                observesDst = effectiveObservesDst,
                latitudeDeg = cfg.customLat,
                dayOfYear = todayDoy,
                zoneId = effectiveZoneId
            )
            val todayKey = DayCalcKey(
                latQ = latQ,
                lonQ = lonQ,
                dayOfYear = todayDoy,
                utcOffsetQ = (todayOffset * 4.0).roundToInt(),
                azQ = azQ,
                horQ = horQ,
                overhangQ = overhangQ,
                skyline = cfg.skylineProfile
            )
            if (cachedTodayKey == todayKey && cachedTodayAnalysis != null) {
                cachedTodayAnalysis!!
            } else {
                SolarEngine.analyzeWindowDay(
                    latitudeDeg = cfg.customLat,
                    longitudeDeg = cfg.customLon,
                    dayOfYear = todayDoy,
                    utcOffsetHours = todayOffset,
                    windowAzimuthDeg = calcAz,
                    horizonObstructionDeg = calcHor,
                    horizonProfile = cfg.skylineProfile,
                    overhangElevationDeg = cfg.overhangDeg
                ).also {
                    cachedTodayKey = todayKey
                    cachedTodayAnalysis = it
                }
            }
        }

        val panelKey = PanelCalcKey(
            latQ = latQ,
            lonQ = lonQ,
            azQ = azQ,
            tiltDeg = cfg.solarConfig.tiltDeg,
            horQ = horQ,
            overhangQ = overhangQ,
            skyline = cfg.skylineProfile,
            baseUtcOffset = effectiveBaseUtcOffset,
            observesDst = effectiveObservesDst,
            zoneId = effectiveZoneId
        )
        val panelYield = if (cachedPanelKey == panelKey && cachedPanelYield != null) {
            cachedPanelYield!!
        } else {
            SolarEngine.calculateAnnualPanelYield(
                latitudeDeg = cfg.customLat,
                longitudeDeg = cfg.customLon,
                panelAzimuthDeg = calcAz,
                panelTiltDeg = cfg.solarConfig.tiltDeg,
                horizonObstructionDeg = calcHor,
                horizonProfile = cfg.skylineProfile,
                overhangElevationDeg = cfg.overhangDeg,
                baseUtcOffsetHours = effectiveBaseUtcOffset,
                observesDst = effectiveObservesDst,
                zoneId = effectiveZoneId
            ).also {
                cachedPanelKey = panelKey
                cachedPanelYield = it
            }
        }

        val desk = PraxisAdvisor.evaluateDeskGlare(activeAzimuth, todayForPraxis, annual, isSouthern)
        val plants = PraxisAdvisor.evaluatePlants(annual, todayForPraxis, activeHorizon, cfg.customPlants)
        val harvest = PraxisAdvisor.evaluateBalconySolar(
            windowAzimuthDeg = activeAzimuth,
            horizonDeg = activeHorizon,
            annualSummary = annual,
            systemConfig = cfg.solarConfig,
            isSouthernHemisphere = isSouthern,
            latitudeDeg = cfg.customLat,
            panelYield = panelYield
        )
        val verdict = PraxisAdvisor.evaluateApartment(activeAzimuth, activeHorizon, annual, isSouthern)

        SonnenPlatzUiState(
            activeTab = cfg.activeTab,
            selectedCity = cfg.city,
            customLatitude = cfg.customLat,
            customLongitude = cfg.customLon,
            windowAzimuthDeg = activeAzimuth,
            horizonDeg = activeHorizon,
            overhangDeg = cfg.overhangDeg,
            skylineProfile = cfg.skylineProfile,
            isLiveSensorFollowing = cfg.isLiveFollowing,
            selectedSeason = cfg.season,
            scrubbedMinuteOfDay = cfg.scrubbedMinute,
            praxisMode = cfg.praxisMode,
            selectedMonthIndex = cfg.selectedMonthIndex,
            liveSensor = sensor,
            showCitySheet = cfg.showCitySheet,
            showGuideSheet = cfg.showGuideSheet,
            showSettingsSheet = cfg.showSettingsSheet,
            showOnboarding = cfg.showOnboarding,
            showCameraOverlay = cfg.showCameraOverlay,
            hideIntroBanner = cfg.hideIntroBanner,
            appLanguage = cfg.appLanguage,
            solarConfig = cfg.solarConfig,
            savedSpots = cfg.savedSpots,
            customPlants = cfg.customPlants,
            reportCustomization = cfg.reportCustomization,
            spotA = cfg.spotA,
            spotB = cfg.spotB,
            attachedArSnapshotPath = cfg.attachedArSnapshotPath,
            dayAnalysis = dayAnalysis,
            todayAnalysis = todayForPraxis,
            currentSunPosition = sunPos,
            annualSummary = annual,
            deskAssessment = desk,
            plantEvaluations = plants,
            solarHarvest = harvest,
            apartmentVerdict = verdict
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SonnenPlatzUiState()
    )

    fun startSensors() = sensorManager.start()

    fun stopSensors() = sensorManager.stop()

    fun selectTab(tab: AppTab) {
        configState.update { it.copy(activeTab = tab) }
    }

    fun toggleLiveSensorFollowing() {
        val sensor = sensorManager.state.value
        if (configState.value.isLiveFollowing) {
            if (sensor.hasOrientationSensor) {
                userTouchedAzimuth = true
                if (sensor.isAimingUpright) userTouchedHorizon = true
            }
        }
        configState.update { cfg ->
            if (!cfg.isLiveFollowing) {
                cfg.copy(isLiveFollowing = true)
            } else {
                val lockedAz = if (sensor.hasOrientationSensor) sensor.liveAzimuthDeg else cfg.azimuthDeg
                val lockedHor = if (sensor.hasOrientationSensor && sensor.isAimingUpright) sensor.liveHorizonDeg else cfg.horizonDeg
                cfg.copy(
                    isLiveFollowing = false,
                    azimuthDeg = lockedAz,
                    horizonDeg = lockedHor
                )
            }
        }
    }

    fun lockLiveReadingNow() {
        val sensor = sensorManager.state.value
        if (!sensor.hasOrientationSensor) return
        userTouchedAzimuth = true
        if (sensor.isAimingUpright) userTouchedHorizon = true
        configState.update { cfg ->
            cfg.copy(
                isLiveFollowing = false,
                azimuthDeg = sensor.liveAzimuthDeg,
                horizonDeg = if (sensor.isAimingUpright) sensor.liveHorizonDeg else cfg.horizonDeg
            )
        }
    }

    fun setManualAzimuth(deg: Double) {
        if (!deg.isFinite()) return
        userTouchedAzimuth = true
        val norm = ((deg % 360.0) + 360.0) % 360.0
        configState.update { it.copy(isLiveFollowing = false, azimuthDeg = norm) }
    }

    fun setManualHorizon(deg: Double) {
        if (!deg.isFinite()) return
        userTouchedHorizon = true
        configState.update { it.copy(isLiveFollowing = false, horizonDeg = deg.coerceIn(0.0, 65.0)) }
    }

    fun setManualOverhang(deg: Double) {
        if (!deg.isFinite()) return
        userTouchedOverhang = true
        configState.update { it.copy(overhangDeg = deg.coerceIn(40.0, 90.0)) }
    }

    fun addSkylinePoint(azimuthDeg: Double, elevationDeg: Double) {
        if (!azimuthDeg.isFinite() || !elevationDeg.isFinite()) return
        userTouchedSkyline = true
        val normAz = ((azimuthDeg % 360.0) + 360.0) % 360.0
        val clampedEl = elevationDeg.coerceIn(0.0, 65.0)
        configState.update { cfg ->
            val filtered = cfg.skylineProfile.filter {
                abs(SolarEngine.angleDifferenceDeg(it.azimuthDeg, normAz)) >= 8.0
            }
            val updated = (filtered + SkylinePoint(normAz, clampedEl))
                .sortedBy { it.azimuthDeg }
                .take(PreferencesRepository.MAX_SKYLINE_POINTS)
            cfg.copy(skylineProfile = updated)
        }
    }

    fun updateSkylinePointElevation(azimuthDeg: Double, newElevationDeg: Double) {
        if (!azimuthDeg.isFinite() || !newElevationDeg.isFinite()) return
        userTouchedSkyline = true
        val clampedEl = newElevationDeg.coerceIn(0.0, 65.0)
        configState.update { cfg ->
            val updated = cfg.skylineProfile.map { pt ->
                if (abs(SolarEngine.angleDifferenceDeg(pt.azimuthDeg, azimuthDeg)) < 0.5) {
                    pt.copy(elevationDeg = clampedEl)
                } else {
                    pt
                }
            }
            cfg.copy(skylineProfile = updated)
        }
    }

    fun removeSkylinePoint(azimuthDeg: Double) {
        userTouchedSkyline = true
        configState.update { cfg ->
            val updated = cfg.skylineProfile.filterNot {
                abs(SolarEngine.angleDifferenceDeg(it.azimuthDeg, azimuthDeg)) < 0.5
            }
            cfg.copy(skylineProfile = updated)
        }
    }

    fun clearSkylineProfile() {
        userTouchedSkyline = true
        configState.update { it.copy(skylineProfile = emptyList()) }
    }

    fun selectSeason(season: SeasonPreset) {
        configState.update { it.copy(season = season) }
    }

    fun setScrubbedMinute(minute: Int) {
        configState.update { it.copy(scrubbedMinute = minute.coerceIn(240, 1320)) }
    }

    fun selectPraxisMode(mode: PraxisMode) {
        userTouchedPraxisMode = true
        configState.update { it.copy(praxisMode = mode) }
        viewModelScope.launch { prefsRepo.savePraxisMode(mode) }
    }

    fun selectMonth(monthIndex: Int) {
        configState.update { it.copy(selectedMonthIndex = monthIndex.coerceIn(0, 11)) }
    }

    fun selectCity(city: CityPreset) {
        userTouchedCity = true
        configState.update {
            it.copy(
                city = city,
                customLat = city.latitude,
                customLon = city.longitude,
                showCitySheet = false
            )
        }
        viewModelScope.launch {
            prefsRepo.saveCity(city.id, city.latitude, city.longitude)
            SonnenPlatzWidgetProvider.requestRefresh(getApplication())
        }
    }

    fun setCustomLatitude(lat: Double) {
        if (!lat.isFinite()) return
        userTouchedCity = true
        val clamped = lat.coerceIn(-60.0, 70.0)
        configState.update { it.copy(customLat = clamped) }
    }

    fun setCustomLongitude(lon: Double) {
        if (!lon.isFinite()) return
        userTouchedCity = true
        val clamped = lon.coerceIn(-180.0, 180.0)
        configState.update { it.copy(customLon = clamped) }
    }

    fun setShowCitySheet(show: Boolean) {
        configState.update { it.copy(showCitySheet = show) }
    }

    fun setShowGuideSheet(show: Boolean) {
        configState.update { it.copy(showGuideSheet = show) }
    }

    fun setShowSettingsSheet(show: Boolean) {
        configState.update { it.copy(showSettingsSheet = show) }
    }

    fun reopenOnboarding() {
        userTouchedOnboarding = true
        configState.update { it.copy(showSettingsSheet = false, showOnboarding = true) }
    }

    fun completeOnboarding() {
        userTouchedOnboarding = true
        configState.update { it.copy(showOnboarding = false) }
        viewModelScope.launch { prefsRepo.setOnboardingCompleted(true) }
    }

    fun setAppLanguage(languageTag: String) {
        userTouchedLanguage = true
        val safeTag = if (languageTag in setOf("system", "de", "en")) languageTag else "system"
        configState.update { it.copy(appLanguage = safeTag) }
        LocaleHelper.applyLanguage(getApplication(), safeTag)
        viewModelScope.launch { prefsRepo.saveAppLanguage(safeTag) }
    }

    fun setShowCameraOverlay(show: Boolean) {
        configState.update { it.copy(showCameraOverlay = show) }
    }

    fun setAttachedArSnapshot(path: String?) {
        configState.update { it.copy(attachedArSnapshotPath = path) }
    }

    fun applyCameraAim(azimuthDeg: Double, horizonDeg: Double) {
        if (!azimuthDeg.isFinite() || !horizonDeg.isFinite()) return
        userTouchedAzimuth = true
        userTouchedHorizon = true
        val normAz = ((azimuthDeg % 360.0) + 360.0) % 360.0
        val clampedHor = horizonDeg.coerceIn(0.0, 65.0)
        configState.update {
            it.copy(
                isLiveFollowing = false,
                azimuthDeg = normAz,
                horizonDeg = clampedHor,
                showCameraOverlay = false
            )
        }
    }

    fun dismissIntroBanner() {
        userTouchedIntroBanner = true
        configState.update { it.copy(hideIntroBanner = true) }
        viewModelScope.launch { prefsRepo.dismissIntroBanner() }
    }

    fun updateSolarConfig(config: SolarSystemConfig) {
        userTouchedSolarConfig = true
        val sanitized = SolarSystemConfig(
            wattPeak = config.wattPeak.coerceIn(200, 4000),
            tiltDeg = config.tiltDeg.coerceIn(0, 90),
            priceEuroPerKwh = if (config.priceEuroPerKwh.isFinite()) config.priceEuroPerKwh.coerceIn(0.05, 1.5) else 0.35
        )
        configState.update { it.copy(solarConfig = sanitized) }
    }

    fun updateReportCustomization(customization: ReportCustomization) {
        userTouchedReportCustomization = true
        configState.update { it.copy(reportCustomization = customization) }
        viewModelScope.launch { prefsRepo.saveReportCustomization(customization) }
    }

    fun addCustomPlant(plant: PlantProfile) {
        userTouchedCustomPlants = true
        val safeMin = if (plant.minSunHours.isFinite()) plant.minSunHours.coerceIn(0f, 12f) else 1f
        val safeMax = if (plant.maxSunHours.isFinite()) plant.maxSunHours.coerceIn(safeMin + 0.5f, 14f) else (safeMin + 3f).coerceAtMost(14f)
        val cleaned = plant.copy(
            id = UUID.randomUUID().toString().take(12),
            name = plant.name.trim().take(60),
            botanical = plant.botanical.trim().take(60),
            minSunHours = safeMin,
            maxSunHours = safeMax,
            indoorHint = plant.indoorHint.trim().take(160),
            isCustom = true
        )
        if (cleaned.name.isBlank()) return
        var latestPlants: List<PlantProfile> = emptyList()
        configState.update { cfg ->
            val updated = (cfg.customPlants + cleaned).take(PreferencesRepository.MAX_CUSTOM_PLANTS)
            latestPlants = updated
            cfg.copy(customPlants = updated)
        }
        viewModelScope.launch { prefsRepo.saveCustomPlants(latestPlants) }
    }

    fun deleteCustomPlant(plantId: String) {
        userTouchedCustomPlants = true
        var latestPlants: List<PlantProfile> = emptyList()
        configState.update { cfg ->
            val updated = cfg.customPlants.filterNot { it.id == plantId }
            latestPlants = updated
            cfg.copy(customPlants = updated)
        }
        viewModelScope.launch { prefsRepo.saveCustomPlants(latestPlants) }
    }

    fun saveCurrentSpotToVault(
        label: String,
        note: String,
        apartmentGroup: String,
        checkDryAndMoldFree: Boolean,
        checkPowerSocket: Boolean,
        checkQuietSurroundings: Boolean
    ) {
        userTouchedSavedSpots = true
        val current = uiState.value
        val displayAz = ((current.windowAzimuthDeg.roundToInt() % 360) + 360) % 360
        val record = SavedSpotRecord(
            id = UUID.randomUUID().toString().take(12),
            label = label.trim().ifBlank {
                "${SolarEngine.cardinalDirectionLabel(current.windowAzimuthDeg)} (${displayAz}°)"
            }.take(80),
            note = note.trim().take(240),
            apartmentGroup = apartmentGroup.trim().take(60),
            azimuthDeg = current.windowAzimuthDeg,
            horizonDeg = current.horizonDeg,
            overhangDeg = current.overhangDeg,
            measuredLux = current.effectiveLux,
            todaySunHours = current.todayAnalysis.directSunHours,
            winterSunHours = current.annualSummary.winterAvgHoursPerDay,
            summerSunHours = current.annualSummary.summerAvgHoursPerDay,
            annualDirectHours = current.annualSummary.totalAnnualDirectHours,
            glareHoursToday = current.todayAnalysis.glareHours,
            verdictTitle = current.apartmentVerdict.verdictKey.name,
            checkDryAndMoldFree = checkDryAndMoldFree,
            checkPowerSocket = checkPowerSocket,
            checkQuietSurroundings = checkQuietSurroundings,
            skylineProfile = current.skylineProfile
        )
        var latestSpots: List<SavedSpotRecord> = emptyList()
        configState.update { cfg ->
            val updated = (listOf(record) + cfg.savedSpots).take(PreferencesRepository.MAX_SAVED_SPOTS)
            latestSpots = updated
            cfg.copy(savedSpots = updated)
        }
        viewModelScope.launch { prefsRepo.saveSavedSpots(latestSpots) }
    }

    fun deleteSavedSpot(spotId: String) {
        userTouchedSavedSpots = true
        var latestSpots: List<SavedSpotRecord> = emptyList()
        configState.update { cfg ->
            val updated = cfg.savedSpots.filterNot { it.id == spotId }
            latestSpots = updated
            cfg.copy(savedSpots = updated)
        }
        viewModelScope.launch { prefsRepo.saveSavedSpots(latestSpots) }
    }

    fun loadSavedSpotIntoComparison(record: SavedSpotRecord, isSpotA: Boolean) {
        val snap = record.toSnapshot(if (isSpotA) "A" else "B")
        configState.update { cfg ->
            if (isSpotA) cfg.copy(spotA = snap) else cfg.copy(spotB = snap)
        }
    }

    fun captureSpot(isSpotA: Boolean, customLabel: String? = null) {
        val current = uiState.value
        val dirLabel = SolarEngine.cardinalDirectionLabel(current.windowAzimuthDeg)
        val displayAz = ((current.windowAzimuthDeg.roundToInt() % 360) + 360) % 360
        val defaultName = if (isSpotA) {
            "Spot A · ${dirLabel}-Fenster (${displayAz}°)"
        } else {
            "Spot B · ${dirLabel}-Fenster (${displayAz}°)"
        }
        val snapshot = SpotSnapshot(
            slotName = if (isSpotA) "A" else "B",
            label = customLabel?.takeIf { it.isNotBlank() } ?: defaultName,
            azimuthDeg = current.windowAzimuthDeg,
            horizonDeg = current.horizonDeg,
            measuredLux = current.effectiveLux,
            todaySunHours = current.todayAnalysis.directSunHours,
            winterSunHours = current.annualSummary.winterAvgHoursPerDay,
            summerSunHours = current.annualSummary.summerAvgHoursPerDay,
            annualDirectHours = current.annualSummary.totalAnnualDirectHours,
            glareHoursToday = current.todayAnalysis.glareHours,
            verdictTitle = current.apartmentVerdict.verdictKey.name,
            overhangDeg = current.overhangDeg,
            skylineProfile = current.skylineProfile
        )
        configState.update { cfg ->
            if (isSpotA) cfg.copy(spotA = snapshot) else cfg.copy(spotB = snapshot)
        }
    }

    fun clearSpot(isSpotA: Boolean) {
        configState.update { cfg ->
            if (isSpotA) cfg.copy(spotA = null) else cfg.copy(spotB = null)
        }
    }

    suspend fun buildBackupJson(): String {
        val cfg = configState.value
        val prefs = UserPreferences(
            cityId = cfg.city.id,
            customLatitude = cfg.customLat,
            customLongitude = cfg.customLon,
            windowAzimuthDeg = cfg.azimuthDeg,
            horizonObstructionDeg = cfg.horizonDeg,
            overhangElevationDeg = cfg.overhangDeg,
            praxisMode = cfg.praxisMode,
            hideIntroBanner = cfg.hideIntroBanner,
            hasCompletedOnboarding = true,
            appLanguage = cfg.appLanguage,
            skylineProfile = cfg.skylineProfile,
            solarConfig = cfg.solarConfig,
            savedSpots = cfg.savedSpots,
            customPlants = cfg.customPlants,
            reportCustomization = cfg.reportCustomization
        )
        return PreferencesRepository.exportBackupJson(prefs)
    }

    suspend fun importBackupJson(json: String): UserPreferences? {
        val parsed = PreferencesRepository.parseBackupJson(json) ?: return null
        userTouchedAzimuth = true
        userTouchedHorizon = true
        userTouchedOverhang = true
        userTouchedSkyline = true
        userTouchedCity = true
        userTouchedPraxisMode = true
        userTouchedLanguage = true
        userTouchedSolarConfig = true
        userTouchedSavedSpots = true
        userTouchedCustomPlants = true
        userTouchedReportCustomization = true
        userTouchedOnboarding = true

        val matchedCity = DefaultCities.firstOrNull { it.id == parsed.cityId } ?: DefaultCities.first()
        prefsRepo.restoreBackup(parsed)
        LocaleHelper.applyLanguage(getApplication(), parsed.appLanguage)
        configState.update { current ->
            current.copy(
                city = matchedCity,
                customLat = parsed.customLatitude,
                customLon = parsed.customLongitude,
                azimuthDeg = parsed.windowAzimuthDeg,
                horizonDeg = parsed.horizonObstructionDeg,
                overhangDeg = parsed.overhangElevationDeg,
                skylineProfile = parsed.skylineProfile,
                praxisMode = parsed.praxisMode,
                appLanguage = parsed.appLanguage,
                solarConfig = parsed.solarConfig,
                savedSpots = parsed.savedSpots,
                customPlants = parsed.customPlants,
                reportCustomization = parsed.reportCustomization,
                isLiveFollowing = false,
                showOnboarding = false
            )
        }
        SonnenPlatzWidgetProvider.requestRefresh(getApplication())
        return parsed
    }

    fun resetAllData() {
        userTouchedAzimuth = true
        userTouchedHorizon = true
        userTouchedOverhang = true
        userTouchedSkyline = true
        userTouchedCity = true
        userTouchedPraxisMode = true
        userTouchedIntroBanner = true
        userTouchedOnboarding = true
        userTouchedLanguage = true
        userTouchedSolarConfig = true
        userTouchedSavedSpots = true
        userTouchedCustomPlants = true
        userTouchedReportCustomization = true
        LocaleHelper.applyLanguage(getApplication(), "system")
        configState.value = WorkingConfig(showOnboarding = true)
        viewModelScope.launch {
            prefsRepo.resetAllData()
            SonnenPlatzWidgetProvider.requestRefresh(getApplication())
        }
    }

    override fun onCleared() {
        super.onCleared()
        sensorManager.stop()
    }
}
