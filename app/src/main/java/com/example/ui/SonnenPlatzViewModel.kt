package com.example.ui

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.SonnenPlatzApplication
import com.example.data.LiveSensorState
import com.example.data.PlatformSubscriptionGatewayFactory
import com.example.data.PreferencesRepository
import com.example.data.SensorTelemetryManager
import com.example.data.SubscriptionGateway
import com.example.domain.AnnualSunSummary
import com.example.domain.ApartmentVerdict
import com.example.domain.BillingInterval
import com.example.domain.CityPreset
import com.example.domain.DaySunAnalysis
import com.example.domain.DefaultCities
import com.example.domain.DeskGlareAssessment
import com.example.domain.LuxCategory
import com.example.domain.PaywallTrigger
import com.example.domain.PendingProAction
import com.example.domain.PlantEvaluation
import com.example.domain.PlantProfile
import com.example.domain.PraxisAdvisor
import com.example.domain.PraxisMode
import com.example.domain.ProFeatures
import com.example.domain.PurchaseFeedback
import com.example.domain.ReportCustomization
import com.example.domain.SavedSpotRecord
import com.example.domain.SeasonPreset
import com.example.domain.SkylinePoint
import com.example.domain.SolarEngine
import com.example.domain.SolarHarvestAssessment
import com.example.domain.SolarPosition
import com.example.domain.SolarSystemConfig
import com.example.domain.SpotSnapshot
import com.example.domain.SubscriptionState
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
    val simulatedLuxOverride: Float? = null,
    val showCitySheet: Boolean = false,
    val showGuideSheet: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val showOnboarding: Boolean = false,
    val showCameraOverlay: Boolean = false,
    val hideIntroBanner: Boolean = false,
    val appLanguage: String = "system",
    val debugProPreview: Boolean = false,
    val proFeatures: ProFeatures = ProFeatures.Disabled,
    val subscriptionState: SubscriptionState = SubscriptionState(),
    val showPaywallSheet: Boolean = false,
    val paywallTrigger: PaywallTrigger = PaywallTrigger.GENERAL,
    val purchaseFeedback: PurchaseFeedback? = null,
    val readyProAction: PendingProAction? = null,
    val solarConfig: SolarSystemConfig = SolarSystemConfig(),
    val savedSpots: List<SavedSpotRecord> = emptyList(),
    val customPlants: List<PlantProfile> = emptyList(),
    val reportCustomization: ReportCustomization = ReportCustomization(),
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
    val overhangDeg: Double = 90.0,
    val skylineProfile: List<SkylinePoint> = emptyList(),
    val isLiveFollowing: Boolean = false,
    val season: SeasonPreset = SeasonPreset.TODAY,
    val scrubbedMinute: Int = SolarEngine.currentMinuteOfDay().coerceIn(240, 1320),
    val praxisMode: PraxisMode = PraxisMode.DESK_GLARE,
    val selectedMonthIndex: Int = java.util.Calendar.getInstance().get(java.util.Calendar.MONTH).coerceIn(0, 11),
    val simulatedLux: Float? = null,
    val showCitySheet: Boolean = false,
    val showGuideSheet: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val showOnboarding: Boolean = false,
    val showCameraOverlay: Boolean = false,
    val hideIntroBanner: Boolean = false,
    val appLanguage: String = "system",
    val debugProPreview: Boolean = false,
    val showPaywallSheet: Boolean = false,
    val paywallTrigger: PaywallTrigger = PaywallTrigger.GENERAL,
    val pendingProAction: PendingProAction? = null,
    val purchaseFeedback: PurchaseFeedback? = null,
    val readyProAction: PendingProAction? = null,
    val solarConfig: SolarSystemConfig = SolarSystemConfig(),
    val savedSpots: List<SavedSpotRecord> = emptyList(),
    val customPlants: List<PlantProfile> = emptyList(),
    val reportCustomization: ReportCustomization = ReportCustomization(),
    val spotA: SpotSnapshot? = null,
    val spotB: SpotSnapshot? = null
)

@OptIn(FlowPreview::class)
class SonnenPlatzViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo: PreferencesRepository =
        (application as? SonnenPlatzApplication)?.preferencesRepository
            ?: PreferencesRepository(application.applicationContext)

    private val subscriptionGateway: SubscriptionGateway =
        (application as? SonnenPlatzApplication)?.subscriptionGateway
            ?: PlatformSubscriptionGatewayFactory.create(application.applicationContext, prefsRepo).also {
                it.initialize()
            }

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
                    debugProPreview = if (BuildConfig.DEBUG) saved.debugProPreview else false,
                    solarConfig = saved.solarConfig,
                    savedSpots = saved.savedSpots,
                    customPlants = saved.customPlants,
                    reportCustomization = saved.reportCustomization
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
        sensorManager.state,
        subscriptionGateway.state
    ) { cfg, sensor, subState ->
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

        val proFeatures = ProFeatures.resolve(
            entitledByStore = subState.isProEntitled,
            buildFlagEnabled = BuildConfig.PRO_FEATURES_ENABLED,
            isDebugBuild = BuildConfig.DEBUG,
            debugPreviewEnabled = cfg.debugProPreview
        )

        val dayOfYear = cfg.season.dayOfYear ?: SolarEngine.currentDayOfYear()
        val isSouthern = cfg.customLat < 0.0
        val utcOffset = SolarEngine.utcOffsetForDay(
            baseUtcOffsetHours = cfg.city.baseUtcOffset,
            observesDst = cfg.city.observesDst,
            latitudeDeg = cfg.customLat,
            dayOfYear = dayOfYear,
            zoneId = cfg.city.zoneId
        )

        val dayAnalysis = SolarEngine.analyzeWindowDay(
            latitudeDeg = cfg.customLat,
            longitudeDeg = cfg.customLon,
            dayOfYear = dayOfYear,
            utcOffsetHours = utcOffset,
            windowAzimuthDeg = activeAzimuth,
            horizonObstructionDeg = activeHorizon,
            horizonProfile = cfg.skylineProfile,
            overhangElevationDeg = cfg.overhangDeg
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
            baseUtcOffsetHours = cfg.city.baseUtcOffset,
            horizonProfile = cfg.skylineProfile,
            observesDst = cfg.city.observesDst,
            overhangElevationDeg = cfg.overhangDeg,
            zoneId = cfg.city.zoneId
        )

        val todayDoy = SolarEngine.currentDayOfYear()
        val todayOffset = SolarEngine.utcOffsetForDay(
            baseUtcOffsetHours = cfg.city.baseUtcOffset,
            observesDst = cfg.city.observesDst,
            latitudeDeg = cfg.customLat,
            dayOfYear = todayDoy,
            zoneId = cfg.city.zoneId
        )
        val todayForPraxis = if (cfg.season == SeasonPreset.TODAY) {
            dayAnalysis
        } else {
            SolarEngine.analyzeWindowDay(
                latitudeDeg = cfg.customLat,
                longitudeDeg = cfg.customLon,
                dayOfYear = todayDoy,
                utcOffsetHours = todayOffset,
                windowAzimuthDeg = activeAzimuth,
                horizonObstructionDeg = activeHorizon,
                horizonProfile = cfg.skylineProfile,
                overhangElevationDeg = cfg.overhangDeg
            )
        }

        val activeSolarConfig = if (proFeatures.customSolarCalculator) cfg.solarConfig else SolarSystemConfig()
        // Preserve already-created custom plants even if Pro expires (read/delete-only above free tier)
        val activeCustomPlants = cfg.customPlants

        val desk = PraxisAdvisor.evaluateDeskGlare(activeAzimuth, todayForPraxis, annual, isSouthern)
        val plants = PraxisAdvisor.evaluatePlants(annual, todayForPraxis, activeHorizon, activeCustomPlants)
        val harvest = PraxisAdvisor.evaluateBalconySolar(activeAzimuth, activeHorizon, annual, activeSolarConfig, isSouthern)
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
            simulatedLuxOverride = cfg.simulatedLux,
            showCitySheet = cfg.showCitySheet,
            showGuideSheet = cfg.showGuideSheet,
            showSettingsSheet = cfg.showSettingsSheet,
            showOnboarding = cfg.showOnboarding,
            showCameraOverlay = cfg.showCameraOverlay,
            hideIntroBanner = cfg.hideIntroBanner,
            appLanguage = cfg.appLanguage,
            debugProPreview = cfg.debugProPreview,
            proFeatures = proFeatures,
            subscriptionState = subState,
            showPaywallSheet = cfg.showPaywallSheet,
            paywallTrigger = cfg.paywallTrigger,
            purchaseFeedback = cfg.purchaseFeedback,
            readyProAction = cfg.readyProAction,
            solarConfig = cfg.solarConfig,
            savedSpots = cfg.savedSpots,
            customPlants = cfg.customPlants,
            reportCustomization = cfg.reportCustomization,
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
            val updated = (filtered + SkylinePoint(normAz, clampedEl)).sortedBy { it.azimuthDeg }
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

    fun setDebugProPreview(enabled: Boolean) {
        if (!BuildConfig.DEBUG) return
        configState.update { it.copy(debugProPreview = enabled) }
        viewModelScope.launch { prefsRepo.saveDebugProPreview(enabled) }
    }

    fun openPaywall(
        trigger: PaywallTrigger = PaywallTrigger.GENERAL,
        pendingAction: PendingProAction? = null
    ) {
        if (!subscriptionGateway.state.value.hasDynamicPlans) {
            subscriptionGateway.refresh(forceOfferings = true)
        }
        configState.update {
            it.copy(
                showSettingsSheet = false,
                showPaywallSheet = true,
                paywallTrigger = trigger,
                pendingProAction = pendingAction,
                purchaseFeedback = null
            )
        }
    }

    fun dismissPaywall() {
        configState.update {
            it.copy(
                showPaywallSheet = false,
                pendingProAction = null
            )
        }
    }

    fun retryLoadOfferings() {
        subscriptionGateway.refresh(forceOfferings = true)
    }

    fun purchasePlan(activity: Activity?, interval: BillingInterval) {
        viewModelScope.launch {
            val isPlayDebugSimulation = !subscriptionGateway.state.value.isFossDistribution &&
                !subscriptionGateway.state.value.isSdkConfigured &&
                BuildConfig.DEBUG
            val feedback = subscriptionGateway.purchase(activity, interval) ?: return@launch
            if (isPlayDebugSimulation && feedback == PurchaseFeedback.PurchaseSuccess) {
                prefsRepo.saveDebugProPreview(true)
            }
            if (feedback == PurchaseFeedback.PurchaseSuccess) {
                var resumedAction: PendingProAction? = null
                configState.update { cfg ->
                    resumedAction = cfg.pendingProAction
                    cfg.copy(
                        debugProPreview = if (isPlayDebugSimulation) true else cfg.debugProPreview,
                        showPaywallSheet = false,
                        pendingProAction = null,
                        readyProAction = resumedAction,
                        purchaseFeedback = feedback
                    )
                }
            } else {
                configState.update { it.copy(purchaseFeedback = feedback) }
            }
        }
    }

    fun restorePurchases() {
        viewModelScope.launch {
            val feedback = subscriptionGateway.restorePurchases(
                debugSimulatedPro = configState.value.debugProPreview
            )
            if (feedback == PurchaseFeedback.RestoreSuccess) {
                configState.update { cfg ->
                    val resumedAction = if (cfg.showPaywallSheet) cfg.pendingProAction else null
                    cfg.copy(
                        showPaywallSheet = false,
                        pendingProAction = null,
                        readyProAction = resumedAction ?: cfg.readyProAction,
                        purchaseFeedback = feedback
                    )
                }
            } else {
                configState.update { it.copy(purchaseFeedback = feedback) }
            }
        }
    }

    fun resetFossUnlock() {
        viewModelScope.launch {
            subscriptionGateway.resetFossUnlock()
        }
    }

    fun consumePurchaseFeedback() {
        configState.update { it.copy(purchaseFeedback = null) }
    }

    fun consumeReadyProAction() {
        configState.update { it.copy(readyProAction = null) }
    }

    fun requestAddCustomPlant() {
        if (uiState.value.proFeatures.customPlantProfiles) {
            configState.update { it.copy(readyProAction = PendingProAction.OpenCustomPlantDialog) }
        } else {
            openPaywall(PaywallTrigger.CUSTOM_PLANT, PendingProAction.OpenCustomPlantDialog)
        }
    }

    fun requestSaveSpotToVault() {
        val current = uiState.value
        if (current.proFeatures.unlimitedSpotVault || current.savedSpots.size < ProFeatures.FREE_SAVED_SPOTS_LIMIT) {
            configState.update { it.copy(readyProAction = PendingProAction.OpenSaveSpotDialog) }
        } else {
            openPaywall(PaywallTrigger.SPOT_LIMIT, PendingProAction.OpenSaveSpotDialog)
        }
    }

    fun requestExportReport(isPdf: Boolean) {
        val action = if (isPdf) PendingProAction.ExportPdf else PendingProAction.ExportPng
        if (uiState.value.proFeatures.reportExport) {
            configState.update { it.copy(readyProAction = action) }
        } else {
            openPaywall(PaywallTrigger.REPORT_EXPORT, action)
        }
    }

    fun requestCustomizeReport() {
        if (uiState.value.proFeatures.customReportHeader) {
            configState.update { it.copy(readyProAction = PendingProAction.OpenReportCustomizeDialog) }
        } else {
            openPaywall(PaywallTrigger.REPORT_EXPORT, PendingProAction.OpenReportCustomizeDialog)
        }
    }

    fun setShowCameraOverlay(show: Boolean) {
        configState.update { it.copy(showCameraOverlay = show) }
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
        val sanitized = SolarSystemConfig(
            wattPeak = config.wattPeak.coerceIn(200, 4000),
            tiltDeg = config.tiltDeg.coerceIn(0, 90),
            priceEuroPerKwh = if (config.priceEuroPerKwh.isFinite()) config.priceEuroPerKwh.coerceIn(0.05, 1.5) else 0.35
        )
        configState.update { it.copy(solarConfig = sanitized) }
    }

    fun updateReportCustomization(customization: ReportCustomization) {
        configState.update { it.copy(reportCustomization = customization) }
        viewModelScope.launch { prefsRepo.saveReportCustomization(customization) }
    }

    fun addCustomPlant(plant: PlantProfile) {
        if (!uiState.value.proFeatures.customPlantProfiles) {
            openPaywall(PaywallTrigger.CUSTOM_PLANT)
            return
        }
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
        val current = uiState.value
        if (!current.proFeatures.unlimitedSpotVault && current.savedSpots.size >= ProFeatures.FREE_SAVED_SPOTS_LIMIT) {
            openPaywall(PaywallTrigger.SPOT_LIMIT, PendingProAction.OpenSaveSpotDialog)
            return
        }
        val record = SavedSpotRecord(
            id = UUID.randomUUID().toString().take(12),
            label = label.trim().ifBlank {
                "${SolarEngine.cardinalDirectionLabel(current.windowAzimuthDeg)} (${current.windowAzimuthDeg.roundToInt()}°)"
            }.take(80),
            note = note.trim().take(240),
            apartmentGroup = apartmentGroup.trim().take(60),
            azimuthDeg = current.windowAzimuthDeg,
            horizonDeg = current.horizonDeg,
            overhangDeg = current.overhangDeg,
            measuredLux = current.effectiveLux,
            todaySunHours = current.dayAnalysis.directSunHours,
            winterSunHours = current.annualSummary.winterAvgHoursPerDay,
            summerSunHours = current.annualSummary.summerAvgHoursPerDay,
            annualDirectHours = current.annualSummary.totalAnnualDirectHours,
            glareHoursToday = current.dayAnalysis.glareHours,
            verdictTitle = current.apartmentVerdict.title,
            checkDryAndMoldFree = checkDryAndMoldFree,
            checkPowerSocket = checkPowerSocket,
            checkQuietSurroundings = checkQuietSurroundings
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
            verdictTitle = current.apartmentVerdict.title,
            overhangDeg = current.overhangDeg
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
        LocaleHelper.applyLanguage(getApplication(), "system")
        configState.value = WorkingConfig(showOnboarding = true)
        viewModelScope.launch {
            prefsRepo.resetAllData()
            subscriptionGateway.refresh(forceOfferings = false)
            SonnenPlatzWidgetProvider.requestRefresh(getApplication())
        }
    }

    override fun onCleared() {
        super.onCleared()
        sensorManager.stop()
    }
}
