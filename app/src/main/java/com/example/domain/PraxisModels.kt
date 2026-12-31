package com.example.domain

import kotlin.math.roundToInt

data class CityPreset(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val baseUtcOffset: Double,
    val countryCode: String = "DE",
    val observesDst: Boolean = true,
    val zoneId: String = "Europe/Berlin"
)

val DefaultCities = listOf(
    // DACH
    CityPreset("berlin", "Berlin", 52.52, 13.40, 1.0, "DE", zoneId = "Europe/Berlin"),
    CityPreset("muenchen", "München", 48.14, 11.58, 1.0, "DE", zoneId = "Europe/Berlin"),
    CityPreset("hamburg", "Hamburg", 53.55, 9.99, 1.0, "DE", zoneId = "Europe/Berlin"),
    CityPreset("koeln", "Köln", 50.94, 6.96, 1.0, "DE", zoneId = "Europe/Berlin"),
    CityPreset("frankfurt", "Frankfurt", 50.11, 8.68, 1.0, "DE", zoneId = "Europe/Berlin"),
    CityPreset("stuttgart", "Stuttgart", 48.78, 9.18, 1.0, "DE", zoneId = "Europe/Berlin"),
    CityPreset("leipzig", "Leipzig", 51.34, 12.37, 1.0, "DE", zoneId = "Europe/Berlin"),
    CityPreset("freiburg", "Freiburg", 47.99, 7.84, 1.0, "DE", zoneId = "Europe/Berlin"),
    CityPreset("wien", "Wien", 48.21, 16.37, 1.0, "AT", zoneId = "Europe/Vienna"),
    CityPreset("zurich", "Zürich", 47.37, 8.54, 1.0, "CH", zoneId = "Europe/Zurich"),
    CityPreset("graz", "Graz", 47.07, 15.44, 1.0, "AT", zoneId = "Europe/Vienna"),
    CityPreset("innsbruck", "Innsbruck", 47.27, 11.40, 1.0, "AT", zoneId = "Europe/Vienna"),
    CityPreset("basel", "Basel", 47.56, 7.59, 1.0, "CH", zoneId = "Europe/Zurich"),
    CityPreset("genf", "Genf", 46.20, 6.14, 1.0, "CH", zoneId = "Europe/Zurich"),
    // Europe
    CityPreset("amsterdam", "Amsterdam", 52.37, 4.90, 1.0, "NL", zoneId = "Europe/Amsterdam"),
    CityPreset("bruessel", "Brüssel", 50.85, 4.35, 1.0, "BE", zoneId = "Europe/Brussels"),
    CityPreset("paris", "Paris", 48.86, 2.35, 1.0, "FR", zoneId = "Europe/Paris"),
    CityPreset("london", "London", 51.51, -0.13, 0.0, "GB", zoneId = "Europe/London"),
    CityPreset("dublin", "Dublin", 53.35, -6.26, 0.0, "IE", zoneId = "Europe/Dublin"),
    CityPreset("madrid", "Madrid", 40.42, -3.70, 1.0, "ES", zoneId = "Europe/Madrid"),
    CityPreset("barcelona", "Barcelona", 41.39, 2.17, 1.0, "ES", zoneId = "Europe/Madrid"),
    CityPreset("lissabon", "Lissabon", 38.72, -9.14, 0.0, "PT", zoneId = "Europe/Lisbon"),
    CityPreset("rom", "Rom", 41.90, 12.50, 1.0, "IT", zoneId = "Europe/Rome"),
    CityPreset("mailand", "Mailand", 45.46, 9.19, 1.0, "IT", zoneId = "Europe/Rome"),
    CityPreset("prag", "Prag", 50.08, 14.44, 1.0, "CZ", zoneId = "Europe/Prague"),
    CityPreset("warschau", "Warschau", 52.23, 21.01, 1.0, "PL", zoneId = "Europe/Warsaw"),
    CityPreset("kopenhagen", "Kopenhagen", 55.68, 12.57, 1.0, "DK", zoneId = "Europe/Copenhagen"),
    CityPreset("stockholm", "Stockholm", 59.33, 18.07, 1.0, "SE", zoneId = "Europe/Stockholm"),
    CityPreset("oslo", "Oslo", 59.91, 10.75, 1.0, "NO", zoneId = "Europe/Oslo"),
    CityPreset("helsinki", "Helsinki", 60.17, 24.94, 2.0, "FI", zoneId = "Europe/Helsinki"),
    CityPreset("athen", "Athen", 37.98, 23.73, 2.0, "GR", zoneId = "Europe/Athens"),
    // Worldwide
    CityPreset("new_york", "New York", 40.71, -74.01, -5.0, "US", zoneId = "America/New_York"),
    CityPreset("san_francisco", "San Francisco", 37.77, -122.42, -8.0, "US", zoneId = "America/Los_Angeles"),
    CityPreset("toronto", "Toronto", 43.65, -79.38, -5.0, "CA", zoneId = "America/Toronto"),
    CityPreset("tokyo", "Tokyo", 35.68, 139.65, 9.0, "JP", observesDst = false, zoneId = "Asia/Tokyo"),
    CityPreset("seoul", "Seoul", 37.57, 126.98, 9.0, "KR", observesDst = false, zoneId = "Asia/Seoul"),
    CityPreset("singapore", "Singapore", 1.35, 103.82, 8.0, "SG", observesDst = false, zoneId = "Asia/Singapore"),
    CityPreset("sydney", "Sydney", -33.87, 151.21, 10.0, "AU", zoneId = "Australia/Sydney"),
    CityPreset("cape_town", "Cape Town", -33.92, 18.42, 2.0, "ZA", observesDst = false, zoneId = "Africa/Johannesburg")
)

enum class PraxisMode(val title: String, val shortTitle: String, val subtitle: String) {
    DESK_GLARE(
        title = "Schreibtisch & Blendung",
        shortTitle = "Schreibtisch",
        subtitle = "Direkte Monitor-Reflexe & optimale Tisch-Ausrichtung"
    ),
    PLANTS(
        title = "Zimmerpflanzen & Licht",
        shortTitle = "Pflanzen",
        subtitle = "Passende Arten & exakter Fensterabstand nach Lux"
    ),
    BALCONY_SOLAR(
        title = "Balkon-Solar & Ertrag",
        shortTitle = "Balkon-PV",
        subtitle = "Saisonales Potenzial für Mini-PV (800 Wp)"
    ),
    APARTMENT_CHECK(
        title = "Wohnungs-Check",
        shortTitle = "Wohnung",
        subtitle = "Gesamt-Urteil zu Winterlicht, Wärme & Tagesrhythmus"
    )
}

enum class LuxCategory(
    val label: String,
    val description: String,
    val minLux: Float
) {
    DEEP_SHADE(
        label = "Tiefschatten",
        description = "Reicht kaum zum Lesen ohne Lampe. Nur extrem schattentolerante Pflanzen.",
        minLux = 0f
    ),
    SOFT_SHADE(
        label = "Halbschatten",
        description = "Angenehm ruhiges Arbeitslicht ohne Blendung. Ideal für Nord-Arbeitsplätze.",
        minLux = 150f
    ),
    BRIGHT_INDIRECT(
        label = "Helles Indirektlicht",
        description = "Perfektes Wohlfühl-Licht für fast alle tropischen Zimmerpflanzen und Lesen.",
        minLux = 650f
    ),
    PARTIAL_SUN(
        label = "Halbsonne",
        description = "Kräftiges Tageslicht. Bildschirm entspiegeln oder seitlich zum Fenster stellen.",
        minLux = 2500f
    ),
    DIRECT_SUN(
        label = "Direkte Sonne",
        description = "Volle Sonneneinstrahlung (>12.000 lx). Starke Wärme & Blendgefahr am Monitor.",
        minLux = 12000f
    );

    companion object {
        fun fromLux(lux: Float): LuxCategory = when {
            lux >= DIRECT_SUN.minLux -> DIRECT_SUN
            lux >= PARTIAL_SUN.minLux -> PARTIAL_SUN
            lux >= BRIGHT_INDIRECT.minLux -> BRIGHT_INDIRECT
            lux >= SOFT_SHADE.minLux -> SOFT_SHADE
            else -> DEEP_SHADE
        }
    }
}

enum class PlantFitLevel(val label: String) {
    IDEAL("Ideal"),
    GOOD("Gut geeignet"),
    MARGINAL("Grenzwertig"),
    UNSUITABLE("Nicht empfohlen")
}

data class PlantProfile(
    val name: String,
    val botanical: String,
    val minSunHours: Float,
    val maxSunHours: Float,
    val prefersDirectSun: Boolean,
    val indoorHint: String,
    val isPetSafe: Boolean = false,
    val lowMaintenance: Boolean = false,
    val isCustom: Boolean = false,
    val id: String = name.lowercase().replace(" ", "_")
)

enum class PlantPlacementKey {
    BACK_FROM_GLASS,
    DIRECT_BY_SHADED_WINDOW,
    MID_ROOM,
    WINDOWSILL,
    GROW_LIGHT
}

enum class DeskTipKey {
    EQUATOR,
    EAST,
    WEST,
    POLE
}

enum class SolarRatingKey {
    HIGH,
    SOLID,
    PARTIAL,
    LOW
}

enum class SolarTipKey {
    BLOCKED_HORIZON,
    OPTIMAL_EXPOSURE,
    EAST_WEST,
    LOW_RETURN
}

enum class ApartmentVerdictKey {
    COURTYARD,
    SOUTH_YEAR,
    MORNING,
    EVENING,
    NORTH,
    BALANCED
}

enum class WinterLightKey {
    STRONG,
    MODERATE,
    LOW
}

data class PlantEvaluation(
    val plant: PlantProfile,
    val fit: PlantFitLevel,
    val placementKey: PlantPlacementKey = PlantPlacementKey.MID_ROOM
)

val CuratedPlants = listOf(
    PlantProfile(
        name = "Bogenhanf",
        botanical = "Dracaena trifasciata",
        minSunHours = 0f,
        maxSunHours = 5.5f,
        prefersDirectSun = false,
        indoorHint = "Verträgt fast jede Ecke, wächst schneller bei Indirektlicht.",
        isPetSafe = false,
        lowMaintenance = true
    ),
    PlantProfile(
        name = "Efeutute",
        botanical = "Epipremnum aureum",
        minSunHours = 0f,
        maxSunHours = 4.0f,
        prefersDirectSun = false,
        indoorHint = "Keine pralle Mittagssonne nötig; ideal im Regal bis 2,5 m Abstand.",
        isPetSafe = false,
        lowMaintenance = true
    ),
    PlantProfile(
        name = "Monstera Deliciosa",
        botanical = "Fensterblatt",
        minSunHours = 0.5f,
        maxSunHours = 4.5f,
        prefersDirectSun = false,
        indoorHint = "Liebt helles, gefiltertes Licht; harte Nachmittagssonne verbrennt Blätter.",
        isPetSafe = false,
        lowMaintenance = true
    ),
    PlantProfile(
        name = "Einblatt",
        botanical = "Spathiphyllum",
        minSunHours = 0f,
        maxSunHours = 2.5f,
        prefersDirectSun = false,
        indoorHint = "Perfekt für schattigere Nord-/Ostfenster ohne grelle Sonne.",
        isPetSafe = false,
        lowMaintenance = false
    ),
    PlantProfile(
        name = "Calathea",
        botanical = "Korbmarante",
        minSunHours = 0f,
        maxSunHours = 2.0f,
        prefersDirectSun = false,
        indoorHint = "Direkte Sonne lässt Blätter einrollen — braucht Streulicht.",
        isPetSafe = true,
        lowMaintenance = false
    ),
    PlantProfile(
        name = "Gummibaum",
        botanical = "Ficus elastica",
        minSunHours = 2.0f,
        maxSunHours = 6.5f,
        prefersDirectSun = true,
        indoorHint = "Braucht viel Helligkeit und gern 2–4 h sanfte Morgen- oder Abendsonne.",
        isPetSafe = false,
        lowMaintenance = true
    ),
    PlantProfile(
        name = "Geigenfeige",
        botanical = "Ficus lyrata",
        minSunHours = 3.0f,
        maxSunHours = 7.0f,
        prefersDirectSun = true,
        indoorHint = "Standorttreu direkt ans helle Fenster stellen.",
        isPetSafe = false,
        lowMaintenance = false
    ),
    PlantProfile(
        name = "Basilikum",
        botanical = "Ocimum basilicum",
        minSunHours = 4.0f,
        maxSunHours = 10.0f,
        prefersDirectSun = true,
        indoorHint = "Kräuter brauchen volle Sonne auf dem Fensterbrett (Süd/West).",
        isPetSafe = true,
        lowMaintenance = false
    ),
    PlantProfile(
        name = "Sukkulenten & Echeveria",
        botanical = "Dickblattgewächse",
        minSunHours = 4.5f,
        maxSunHours = 12.0f,
        prefersDirectSun = true,
        indoorHint = "Direkt auf die sonnigste Fensterbank; vergeilen sonst im Winter.",
        isPetSafe = true,
        lowMaintenance = true
    ),
    PlantProfile(
        name = "Olivenbäumchen",
        botanical = "Olea europaea",
        minSunHours = 5.5f,
        maxSunHours = 12.0f,
        prefersDirectSun = true,
        indoorHint = "Nur für vollsonnige Südbalkone oder große unverbaute Südfenster.",
        isPetSafe = true,
        lowMaintenance = false
    )
)

data class DeskGlareAssessment(
    val riskTier: Int = 0, // 0 = none, 1 = low, 2 = medium, 3 = high
    val tipKey: DeskTipKey = DeskTipKey.POLE
)

data class SolarSystemConfig(
    val wattPeak: Int = 800,
    val tiltDeg: Int = 30,
    val priceEuroPerKwh: Double = 0.35
)

data class SolarHarvestAssessment(
    val estimatedKwhYear: Int,
    val yieldPercent: Int,
    val ratingKey: SolarRatingKey = SolarRatingKey.LOW,
    val tipKey: SolarTipKey = SolarTipKey.LOW_RETURN,
    val estimatedSavingsEuroPerYear: Int = 0,
    val wattPeak: Int = 800,
    val tiltDeg: Int = 30,
    val optimalTiltDeg: Int = 35,
    val directSharePercent: Int = 0,
    val monthlyKwh: List<Float> = emptyList(),
    val usesIrradianceModel: Boolean = false
)

data class ApartmentVerdict(
    val verdictKey: ApartmentVerdictKey = ApartmentVerdictKey.BALANCED,
    val winterKey: WinterLightKey = WinterLightKey.LOW,
    val scoreOutOf100: Int = 70
)

data class SpotSnapshot(
    val slotName: String,
    val label: String,
    val azimuthDeg: Double,
    val horizonDeg: Double,
    val measuredLux: Float?,
    val todaySunHours: Float,
    val winterSunHours: Float,
    val summerSunHours: Float,
    val annualDirectHours: Int,
    val glareHoursToday: Float,
    val verdictTitle: String,
    val overhangDeg: Double = 90.0,
    val skylineProfile: List<SkylinePoint> = emptyList()
)

data class SavedSpotRecord(
    val id: String,
    val label: String,
    val note: String = "",
    val apartmentGroup: String = "",
    val azimuthDeg: Double,
    val horizonDeg: Double,
    val overhangDeg: Double = 90.0,
    val measuredLux: Float? = null,
    val todaySunHours: Float = 0f,
    val winterSunHours: Float = 0f,
    val summerSunHours: Float = 0f,
    val annualDirectHours: Int = 0,
    val glareHoursToday: Float = 0f,
    val verdictTitle: String = "",
    val checkDryAndMoldFree: Boolean = false,
    val checkPowerSocket: Boolean = false,
    val checkQuietSurroundings: Boolean = false,
    val skylineProfile: List<SkylinePoint> = emptyList()
) {
    fun toSnapshot(slotName: String): SpotSnapshot = SpotSnapshot(
        slotName = slotName,
        label = label,
        azimuthDeg = azimuthDeg,
        horizonDeg = horizonDeg,
        measuredLux = measuredLux,
        todaySunHours = todaySunHours,
        winterSunHours = winterSunHours,
        summerSunHours = summerSunHours,
        annualDirectHours = annualDirectHours,
        glareHoursToday = glareHoursToday,
        verdictTitle = verdictTitle,
        overhangDeg = overhangDeg,
        skylineProfile = skylineProfile
    )
}

data class ReportCustomization(
    val title: String = "",
    val address: String = "",
    val notes: String = "",
    val includeChecklist: Boolean = true
)

object PraxisAdvisor {

    fun evaluatePlants(
        annualSummary: AnnualSunSummary,
        todayAnalysis: DaySunAnalysis,
        horizonDeg: Double,
        customPlants: List<PlantProfile> = emptyList()
    ): List<PlantEvaluation> {
        val avgSun = (annualSummary.summerAvgHoursPerDay * 0.6f + annualSummary.winterAvgHoursPerDay * 0.4f)
        val effectiveSun = (avgSun + todayAnalysis.directSunHours) / 2f

        val safeHorizon = if (horizonDeg.isFinite()) horizonDeg.coerceIn(0.0, 65.0) else 14.0
        return (CuratedPlants + customPlants).distinctBy { it.id }.map { plant ->
            val fit = when {
                plant.prefersDirectSun -> when {
                    effectiveSun >= plant.minSunHours && annualSummary.winterAvgHoursPerDay >= 0.7f -> PlantFitLevel.IDEAL
                    effectiveSun >= plant.minSunHours - 1.2f -> PlantFitLevel.GOOD
                    effectiveSun >= plant.minSunHours - 2.3f -> PlantFitLevel.MARGINAL
                    else -> PlantFitLevel.UNSUITABLE
                }
                else -> when {
                    effectiveSun in plant.minSunHours..plant.maxSunHours && safeHorizon <= 42.0 -> PlantFitLevel.IDEAL
                    effectiveSun <= plant.maxSunHours + 2.0f -> PlantFitLevel.GOOD
                    effectiveSun > plant.maxSunHours + 2.0f -> PlantFitLevel.MARGINAL
                    else -> PlantFitLevel.GOOD
                }
            }

            val placementKey = when {
                !plant.prefersDirectSun && effectiveSun > plant.maxSunHours -> PlantPlacementKey.BACK_FROM_GLASS
                !plant.prefersDirectSun && safeHorizon > 35.0 -> PlantPlacementKey.DIRECT_BY_SHADED_WINDOW
                !plant.prefersDirectSun -> PlantPlacementKey.MID_ROOM
                effectiveSun >= plant.minSunHours -> PlantPlacementKey.WINDOWSILL
                else -> PlantPlacementKey.GROW_LIGHT
            }

            PlantEvaluation(plant = plant, fit = fit, placementKey = placementKey)
        }.sortedBy { it.fit.ordinal }
    }

    fun evaluateDeskGlare(
        windowAzimuthDeg: Double,
        todayAnalysis: DaySunAnalysis,
        annualSummary: AnnualSunSummary,
        isSouthernHemisphere: Boolean = false
    ): DeskGlareAssessment {
        val glareHours = todayAnalysis.glareHours
        val avgGlare = annualSummary.months.map { it.glareHours }.ifEmpty { listOf(0f) }.average().toFloat()

        val tier = when {
            glareHours >= 2.0f || avgGlare >= 1.8f -> 3
            glareHours >= 0.75f || avgGlare >= 0.75f -> 2
            todayAnalysis.directSunHours > 0.5f -> 1
            else -> 0
        }

        val dir = SolarEngine.cardinalDirectionLabel(windowAzimuthDeg)
        val equatorDirs = if (isSouthernHemisphere) listOf("N", "NO", "NW") else listOf("S", "SO", "SW")
        val eastDirs = if (isSouthernHemisphere) listOf("O", "SO") else listOf("O", "NO")
        val westDirs = if (isSouthernHemisphere) listOf("W", "SW") else listOf("W", "NW")
        val tipKey = when (dir) {
            in equatorDirs -> DeskTipKey.EQUATOR
            in eastDirs -> DeskTipKey.EAST
            in westDirs -> DeskTipKey.WEST
            else -> DeskTipKey.POLE
        }

        return DeskGlareAssessment(
            riskTier = tier,
            tipKey = tipKey
        )
    }

    fun evaluateBalconySolar(
        windowAzimuthDeg: Double,
        horizonDeg: Double,
        annualSummary: AnnualSunSummary,
        systemConfig: SolarSystemConfig = SolarSystemConfig(),
        isSouthernHemisphere: Boolean = false,
        latitudeDeg: Double = 51.0,
        panelYield: AnnualPanelYield? = null
    ): SolarHarvestAssessment {
        val safeWp = systemConfig.wattPeak.coerceIn(200, 4000)
        val safeTilt = systemConfig.tiltDeg.coerceIn(0, 90)
        val safePrice = if (systemConfig.priceEuroPerKwh.isFinite()) systemConfig.priceEuroPerKwh.coerceIn(0.05, 1.5) else 0.35
        val safeHorizon = if (horizonDeg.isFinite()) horizonDeg.coerceIn(0.0, 65.0) else 14.0
        val absLat = if (latitudeDeg.isFinite()) kotlin.math.abs(latitudeDeg).coerceIn(0.0, 70.0) else 51.0
        val wpScale = safeWp / 1000.0

        val effectiveYieldPct: Int
        val estimatedKwh: Int
        val optimalTiltDeg: Int
        val directSharePct: Int
        val monthlyKwh: List<Float>
        val usesIrradiance: Boolean

        if (panelYield != null) {
            effectiveYieldPct = panelYield.yieldPercentOfOptimal.coerceIn(0, 100)
            estimatedKwh = (panelYield.annualKwhPerKwp * wpScale).roundToInt().coerceAtLeast(0)
            optimalTiltDeg = panelYield.optimalTiltDeg
            directSharePct = panelYield.directSharePercent.coerceIn(0, 100)
            monthlyKwh = panelYield.monthlyKwhPerKwp.map { (it * wpScale).toFloat() }
            usesIrradiance = true
        } else {
            // Legacy fallback when no precomputed POA irradiance summary is supplied
            val latFactor = (1.0 + (51.0 - absLat) * 0.015).coerceIn(0.75, 1.35)
            val tiltFactor = when {
                safeTilt <= 32 -> 0.88 + (safeTilt / 32.0) * 0.12
                else -> 1.0 - ((safeTilt - 32.0) / 58.0) * 0.28
            }.coerceIn(0.68, 1.0)
            val baseRelYield = annualSummary.relativeSolarYieldPercent.coerceIn(0, 100)
            effectiveYieldPct = (baseRelYield * tiltFactor).roundToInt().coerceIn(0, 100)
            val baseAnnualKwhForWp = 740.0 * latFactor * (safeWp / 800.0)
            estimatedKwh = if (baseRelYield <= 0) {
                0
            } else {
                (baseAnnualKwhForWp * tiltFactor * (baseRelYield / 100.0)).roundToInt().coerceAtLeast(1)
            }
            optimalTiltDeg = (absLat - 10.0).roundToInt().coerceIn(12, 48)
            directSharePct = if (baseRelYield > 0) (baseRelYield * 0.72).roundToInt().coerceIn(10, 85) else 0
            monthlyKwh = emptyList()
            usesIrradiance = false
        }

        // Conservative self-consumption assumption for balcony PV without battery (~70%)
        val savingsEuro = (estimatedKwh * 0.70 * safePrice).roundToInt()

        val ratingKey = when {
            effectiveYieldPct >= 75 -> SolarRatingKey.HIGH
            effectiveYieldPct >= 50 -> SolarRatingKey.SOLID
            effectiveYieldPct >= 28 -> SolarRatingKey.PARTIAL
            else -> SolarRatingKey.LOW
        }
        val tipKey = when {
            safeHorizon > 35.0 -> SolarTipKey.BLOCKED_HORIZON
            effectiveYieldPct >= 70 -> SolarTipKey.OPTIMAL_EXPOSURE
            effectiveYieldPct >= 40 -> SolarTipKey.EAST_WEST
            else -> SolarTipKey.LOW_RETURN
        }

        return SolarHarvestAssessment(
            estimatedKwhYear = estimatedKwh,
            yieldPercent = effectiveYieldPct,
            ratingKey = ratingKey,
            tipKey = tipKey,
            estimatedSavingsEuroPerYear = savingsEuro,
            wattPeak = safeWp,
            tiltDeg = safeTilt,
            optimalTiltDeg = optimalTiltDeg,
            directSharePercent = directSharePct,
            monthlyKwh = monthlyKwh,
            usesIrradianceModel = usesIrradiance
        )
    }

    fun evaluateApartment(
        windowAzimuthDeg: Double,
        horizonDeg: Double,
        annualSummary: AnnualSunSummary,
        isSouthernHemisphere: Boolean = false
    ): ApartmentVerdict {
        val winter = annualSummary.winterAvgHoursPerDay
        val summer = annualSummary.summerAvgHoursPerDay
        val dir = SolarEngine.cardinalDirectionLabel(windowAzimuthDeg)
        val equatorDirs = if (isSouthernHemisphere) listOf("N", "NO", "NW") else listOf("S", "SO", "SW")
        val eastDirs = if (isSouthernHemisphere) listOf("O", "SO") else listOf("O", "NO")
        val westDirs = if (isSouthernHemisphere) listOf("W", "SW") else listOf("W", "NW")
        val poleDir = if (isSouthernHemisphere) "S" else "N"

        val safeHorizon = if (horizonDeg.isFinite()) horizonDeg.coerceIn(0.0, 65.0) else 14.0
        val safeWinter = if (winter.isFinite()) winter else 0f
        val rawScore = (annualSummary.totalAnnualDirectHours / 16.0 +
            safeWinter * 11.0 -
            safeHorizon * 0.45).roundToInt().coerceIn(18, 98)

        val verdictKey = when {
            safeHorizon >= 40.0 -> ApartmentVerdictKey.COURTYARD
            dir in equatorDirs && winter >= 2.0f -> ApartmentVerdictKey.SOUTH_YEAR
            dir in eastDirs && summer >= 2.5f -> ApartmentVerdictKey.MORNING
            dir in westDirs && summer >= 2.5f -> ApartmentVerdictKey.EVENING
            dir == poleDir -> ApartmentVerdictKey.NORTH
            else -> ApartmentVerdictKey.BALANCED
        }

        val winterKey = when {
            winter >= 2.5f -> WinterLightKey.STRONG
            winter >= 0.8f -> WinterLightKey.MODERATE
            else -> WinterLightKey.LOW
        }

        return ApartmentVerdict(
            verdictKey = verdictKey,
            winterKey = winterKey,
            scoreOutOf100 = rawScore
        )
    }
}
