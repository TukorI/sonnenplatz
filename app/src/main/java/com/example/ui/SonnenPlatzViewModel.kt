package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LiveSensorState
import com.example.data.PreferencesRepository
import com.example.data.SensorTelemetryManager
import com.example.domain.AnnualSunSummary
import com.example.domain.ApartmentVerdict
import com.example.domain.CityPreset
import com.example.domain.DaySunAnalysis
import com.example.domain.DefaultCities
import com.example.domain.DeskGlareAssessment
import com.example.domain.LuxCategory
import com.example.domain.PlantEvaluation
import com.example.domain.PraxisAdvisor
import com.example.domain.PraxisMode
import com.example.domain.SeasonPreset
import com.example.domain.SolarEngine
import com.example.domain.SolarHarvestAssessment
import com.example.domain.SolarPosition
import com.example.domain.SpotSnapshot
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
    val isLiveSensorFollowing: Boolean = false,
    val selectedSeason: SeasonPreset = SeasonPreset.TODAY,
    val scrubbedMinuteOfDay: Int = SolarEngine.currentMinuteOfDay(),
    val praxisMode: PraxisMode = PraxisMode.DESK_GLARE,
    val selectedMonthIndex: Int = (java.util.Calendar.getInstance().get(java.util.Calendar.MONTH)).coerceIn(0, 11),
    val liveSensor: LiveSensorState = LiveSensorState(),
    val simulatedLuxOverride: Float? = null,
    val showCitySheet: Boolean = false,
    val showGuideSheet: Boolean = false,
    val showCameraOverlay: Boolean = false,
    val hideIntroBanner: Boolean = false,
    val spotA: SpotSnapshot? = null,
    val spotB: SpotSnapshot? = null,
    val dayAnalysis: DaySunAnalysis = SolarEngine.analyzeWindowDay(52.52, 13.40, 172, 2.0, 180.0, 14.0),
    val currentSunPosition: SolarPosition = SolarPosition(180.0, 45.0),
    val annualSummary: AnnualSunSummary = SolarEngine.analyzeFullYear(52.52, 13.40, 180.0, 14.0),
    val deskAssessment: DeskGlareAssessment = DeskGlareAssessment("", 0, "", "", ""),
    val plantEvaluations: List<PlantEvaluation> = emptyList(),
    val solarHarvest: SolarHarvestAssessment = SolarHarvestAssessment(0, 0, "", ""),
    val apartmentVerdict: ApartmentVerdict = ApartmentVerdict("", "", "", 70)
) {
    val effectiveLux: Float?
        get() = simulatedLuxOverride ?: liveSensor.liveLux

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
    val isLiveFollowing: Boolean = false,
    val season: SeasonPreset = SeasonPreset.TODAY,
    val scrubbedMinute: Int = SolarEngine.currentMinuteOfDay(),
    val praxisMode: PraxisMode = PraxisMode.DESK_GLARE,
    val selectedMonthIndex: Int = java.util.Calendar.getInstance().get(java.util.Calendar.MONTH).coerceIn(0, 11),
    val simulatedLux: Float? = null,
    val showCitySheet: Boolean = false,
    val showGuideSheet: Boolean = false,
    val showCameraOverlay: Boolean = false,
    val hideIntroBanner: Boolean = false,
    val spotA: SpotSnapshot? = null,
    val spotB: SpotSnapshot? = null
)

@OptIn(FlowPreview::class)
class SonnenPlatzViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = PreferencesRepository(application.applicationContext)
    private val sensorManager = SensorTelemetryManager(application.applicationContext)

    private val configState = MutableStateFlow(WorkingConfig())

    init {
        viewModelScope.launch {
            val saved = prefsRepo.preferences.first()
            val matchedCity = DefaultCities.firstOrNull { it.id == saved.cityId } ?: DefaultCities.first()
            configState.update {
                it.copy(
                    city = matchedCity,
                    customLat = saved.customLatitude,
                    customLon = saved.customLongitude,
                    azimuthDeg = saved.windowAzimuthDeg,
                    horizonDeg = saved.horizonObstructionDeg,
                    praxisMode = saved.praxisMode,
                    hideIntroBanner = saved.hideIntroBanner
                )
            }
        }

        // Persist calibrated window geometry cleanly with debounce
        viewModelScope.launch {
            configState
                .debounce(450)
                .distinctUntilChanged { old, new ->
                    old.azimuthDeg == new.azimuthDeg && old.horizonDeg == new.horizonDeg
                }
                .collect { cfg ->
                    prefsRepo.saveWindowGeometry(cfg.azimuthDeg, cfg.horizonDeg)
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

        val dayOfYear = cfg.season.dayOfYear ?: SolarEngine.currentDayOfYear()
        val utcOffset = when (cfg.season) {
            SeasonPreset.TODAY -> SolarEngine.currentUtcOffsetHours()
            SeasonPreset.SUMMER -> cfg.city.baseUtcOffset + 1.0
            SeasonPreset.EQUINOX -> cfg.city.baseUtcOffset
            SeasonPreset.WINTER -> cfg.city.baseUtcOffset
        }

        val dayAnalysis = SolarEngine.analyzeWindowDay(
            latitudeDeg = cfg.customLat,
            longitudeDeg = cfg.customLon,
            dayOfYear = dayOfYear,
            utcOffsetHours = utcOffset,
            windowAzimuthDeg = activeAzimuth,
            horizonObstructionDeg = activeHorizon
        )

        val sunPos = SolarEngine.calculateSolarPosition(
            latitudeDeg = cfg.customLat,
            longitudeDeg = cfg.customLon,
            dayOfYear = dayOfYear,
            minutesFromMidnight = cfg.scrubbedMinute,
            utcOffsetHours = utcOffset
        )

        val annual = SolarEngine.analyzeFullYear(
            latitudeDeg = cfg.customLat,
            longitudeDeg = cfg.customLon,
            windowAzimuthDeg = activeAzimuth,
            horizonObstructionDeg = activeHorizon,
            baseUtcOffsetHours = cfg.city.baseUtcOffset
        )

        val todayForPraxis = if (cfg.season == SeasonPreset.TODAY) {
            dayAnalysis
        } else {
            SolarEngine.analyzeWindowDay(
                latitudeDeg = cfg.customLat,
                longitudeDeg = cfg.customLon,
                dayOfYear = SolarEngine.currentDayOfYear(),
                utcOffsetHours = SolarEngine.currentUtcOffsetHours(),
                windowAzimuthDeg = activeAzimuth,
                horizonObstructionDeg = activeHorizon
            )
        }

        val desk = PraxisAdvisor.evaluateDeskGlare(activeAzimuth, todayForPraxis, annual)
        val plants = PraxisAdvisor.evaluatePlants(annual, todayForPraxis, activeHorizon)
        val harvest = PraxisAdvisor.evaluateBalconySolar(activeAzimuth, activeHorizon, annual)
        val verdict = PraxisAdvisor.evaluateApartment(activeAzimuth, activeHorizon, annual)

        SonnenPlatzUiState(
            activeTab = cfg.activeTab,
            selectedCity = cfg.city,
            customLatitude = cfg.customLat,
            customLongitude = cfg.customLon,
            windowAzimuthDeg = activeAzimuth,
            horizonDeg = activeHorizon,
            isLiveSensorFollowing = cfg.isLiveFollowing,
            selectedSeason = cfg.season,
            scrubbedMinuteOfDay = cfg.scrubbedMinute,
            praxisMode = cfg.praxisMode,
            selectedMonthIndex = cfg.selectedMonthIndex,
            liveSensor = sensor,
            simulatedLuxOverride = cfg.simulatedLux,
            showCitySheet = cfg.showCitySheet,
            showGuideSheet = cfg.showGuideSheet,
            showCameraOverlay = cfg.showCameraOverlay,
            hideIntroBanner = cfg.hideIntroBanner,
            spotA = cfg.spotA,
            spotB = cfg.spotB,
            dayAnalysis = dayAnalysis,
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

    fun startSensors() {
        sensorManager.start()
    }

    fun stopSensors() {
        sensorManager.stop()
    }

    fun selectTab(tab: AppTab) {
        configState.update { it.copy(activeTab = tab) }
    }

    fun toggleLiveSensorFollowing() {
        val sensor = sensorManager.state.value
        configState.update { cfg ->
            if (!cfg.isLiveFollowing) {
                cfg.copy(isLiveFollowing = true)
            } else {
                // Lock current live reading into manual calibration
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
        configState.update { cfg ->
            cfg.copy(
                isLiveFollowing = false,
                azimuthDeg = sensor.liveAzimuthDeg,
                horizonDeg = if (sensor.isAimingUpright) sensor.liveHorizonDeg else cfg.horizonDeg
            )
        }
    }

    fun setManualAzimuth(deg: Double) {
        val norm = ((deg % 360.0) + 360.0) % 360.0
        configState.update { it.copy(isLiveFollowing = false, azimuthDeg = norm) }
    }

    fun setManualHorizon(deg: Double) {
        configState.update { it.copy(isLiveFollowing = false, horizonDeg = deg.coerceIn(0.0, 65.0)) }
    }

    fun selectSeason(season: SeasonPreset) {
        configState.update { it.copy(season = season) }
    }

    fun setScrubbedMinute(minute: Int) {
        configState.update { it.copy(scrubbedMinute = minute.coerceIn(240, 1320)) }
    }

    fun selectPraxisMode(mode: PraxisMode) {
        configState.update { it.copy(praxisMode = mode) }
        viewModelScope.launch { prefsRepo.savePraxisMode(mode) }
    }

    fun selectMonth(monthIndex: Int) {
        configState.update { it.copy(selectedMonthIndex = monthIndex.coerceIn(0, 11)) }
    }

    fun selectCity(city: CityPreset) {
        configState.update {
            it.copy(
                city = city,
                customLat = city.latitude,
                customLon = city.longitude,
                showCitySheet = false
            )
        }
        viewModelScope.launch { prefsRepo.saveCity(city.id, city.latitude, city.longitude) }
    }

    fun setCustomLatitude(lat: Double) {
        val clamped = lat.coerceIn(35.0, 65.0)
        configState.update { cfg ->
            cfg.copy(customLat = clamped)
        }
        viewModelScope.launch {
            val cfg = configState.value
            prefsRepo.saveCity(cfg.city.id, clamped, cfg.customLon)
        }
    }

    fun setShowCitySheet(show: Boolean) {
        configState.update { it.copy(showCitySheet = show) }
    }

    fun setShowGuideSheet(show: Boolean) {
        configState.update { it.copy(showGuideSheet = show) }
    }

    fun setShowCameraOverlay(show: Boolean) {
        configState.update { it.copy(showCameraOverlay = show) }
    }

    fun applyCameraAim(azimuthDeg: Double, horizonDeg: Double) {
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
        configState.update { it.copy(hideIntroBanner = true) }
        viewModelScope.launch { prefsRepo.dismissIntroBanner() }
    }

    fun captureSpot(isSpotA: Boolean, customLabel: String? = null) {
        val current = uiState.value
        val dirLabel = SolarEngine.cardinalDirectionLabel(current.windowAzimuthDeg)
        val defaultName = if (isSpotA) {
            "Spot A · ${dirLabel}-Fenster (${current.windowAzimuthDeg.roundToInt()}°)"
        } else {
            "Spot B · ${dirLabel}-Fenster (${current.windowAzimuthDeg.roundToInt()}°)"
        }
        val snapshot = SpotSnapshot(
            slotName = if (isSpotA) "A" else "B",
            label = customLabel?.takeIf { it.isNotBlank() } ?: defaultName,
            azimuthDeg = current.windowAzimuthDeg,
            horizonDeg = current.horizonDeg,
            measuredLux = current.effectiveLux,
            todaySunHours = current.dayAnalysis.directSunHours,
            winterSunHours = current.annualSummary.winterAvgHoursPerDay,
            summerSunHours = current.annualSummary.summerAvgHoursPerDay,
            annualDirectHours = current.annualSummary.totalAnnualDirectHours,
            glareHoursToday = current.dayAnalysis.glareHours,
            verdictTitle = current.apartmentVerdict.title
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

    override fun onCleared() {
        super.onCleared()
        sensorManager.stop()
    }
}
