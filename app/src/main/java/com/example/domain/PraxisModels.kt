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

data class PlantEvaluation(
    val plant: PlantProfile,
    val fit: PlantFitLevel,
    val placementAdvice: String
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
    val riskLabel: String,
    val riskTier: Int, // 0 = none, 1 = low, 2 = medium, 3 = high
    val advice: String,
    val monitorOrientationTip: String,
    val worstMonthsText: String
)

data class SolarSystemConfig(
    val wattPeak: Int = 800,
    val tiltDeg: Int = 30,
    val priceEuroPerKwh: Double = 0.35
)

data class SolarHarvestAssessment(
    val estimatedKwhYear: Int,
    val yieldPercent: Int,
    val ratingLabel: String,
    val tip: String,
    val estimatedSavingsEuroPerYear: Int = 0,
    val wattPeak: Int = 800,
    val tiltDeg: Int = 30
)

data class ApartmentVerdict(
    val title: String,
    val summary: String,
    val winterNote: String,
    val scoreOutOf100: Int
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
    val overhangDeg: Double = 90.0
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
    val checkQuietSurroundings: Boolean = false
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
        overhangDeg = overhangDeg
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

            val placement = when {
                !plant.prefersDirectSun && effectiveSun > plant.maxSunHours ->
                    "1,5–3,0 m zurück in den Raum stellen (nicht ans Glas)"
                !plant.prefersDirectSun && safeHorizon > 35.0 ->
                    "Direkt ans Fenster (0–0,5 m) wegen hoher Verschattung"
                !plant.prefersDirectSun ->
                    "0,5–1,5 m Abstand vom Fenster ideal"
                effectiveSun >= plant.minSunHours ->
                    "Direkt auf die Fensterbank oder max. 0,5 m Abstand"
                else ->
                    "Unmittelbar ans Glas — im Winter ggf. Pflanzenlampe ergänzen"
            }

            PlantEvaluation(plant = plant, fit = fit, placementAdvice = placement)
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
        val worst = annualSummary.peakGlareMonths

        val (tier, label, advice) = when {
            glareHours >= 2.0f || avgGlare >= 1.8f -> Triple(
                3,
                "Hohes Blendrisiko",
                "Flach einfallende Sonne trifft den Bereich direkt — Bildschirm ohne Blendschutz kaum ablesbar."
            )
            glareHours >= 0.75f || avgGlare >= 0.75f -> Triple(
                2,
                "Zeitweise Blendung",
                "Vor allem bei tiefem Sonnenstand entstehen starke Reflexe auf glänzenden Displays."
            )
            todayAnalysis.directSunHours > 0.5f -> Triple(
                1,
                "Geringes Risiko",
                "Steilere Sonnenstände — meist reicht ein leichter Vorhang oder seitliche Tischstellung."
            )
            else -> Triple(
                0,
                "Blendfreies Arbeitslicht",
                "Gleichmäßiges Streulicht ohne direkte Sonnenreflexe — hervorragend für lange Bildschirmarbeit."
            )
        }

        val dir = SolarEngine.cardinalDirectionLabel(windowAzimuthDeg)
        val equatorDirs = if (isSouthernHemisphere) listOf("N", "NO", "NW") else listOf("S", "SO", "SW")
        val eastDirs = if (isSouthernHemisphere) listOf("O", "SO") else listOf("O", "NO")
        val westDirs = if (isSouthernHemisphere) listOf("W", "SW") else listOf("W", "NW")
        val deskTip = when (dir) {
            in equatorDirs ->
                "Schreibtisch im 90°-Winkel seitlich zum Fenster stellen; weder mit dem Rücken noch frontal zur Scheibe."
            in eastDirs ->
                "Morgens zwischen 07:30 und 10:30 seitlich abschirmen; nachmittags komplett blendfrei."
            in westDirs ->
                "Nachmittags ab 14:30 Jalousie einplanen; vormittags ideales diffuses Licht."
            else ->
                "Die sonnenabgewandte Seite erlaubt freie Schreibtisch-Ausrichtung ohne störende Direktreflexe."
        }

        val worstText = if (worst.isEmpty()) {
            "Keine kritischen Blend-Monate"
        } else {
            "Kritischste Monate: ${worst.joinToString(", ")}"
        }

        return DeskGlareAssessment(
            riskLabel = label,
            riskTier = tier,
            advice = advice,
            monitorOrientationTip = deskTip,
            worstMonthsText = worstText
        )
    }

    fun evaluateBalconySolar(
        windowAzimuthDeg: Double,
        horizonDeg: Double,
        annualSummary: AnnualSunSummary,
        systemConfig: SolarSystemConfig = SolarSystemConfig(),
        isSouthernHemisphere: Boolean = false
    ): SolarHarvestAssessment {
        // Reference ~925 kWh/kWp/year at optimal ~32° south tilt in Central Europe; adjust for tilt & shading
        val safeWp = systemConfig.wattPeak.coerceIn(200, 4000)
        val safeTilt = systemConfig.tiltDeg.coerceIn(0, 90)
        val safePrice = if (systemConfig.priceEuroPerKwh.isFinite()) systemConfig.priceEuroPerKwh.coerceIn(0.05, 1.5) else 0.35
        val safeHorizon = if (horizonDeg.isFinite()) horizonDeg.coerceIn(0.0, 65.0) else 14.0

        // Smooth tilt factor peaking around 32° (~1.0), ~0.88 flat (0°), ~0.72 vertical (90°)
        val tiltFactor = when {
            safeTilt <= 32 -> 0.88 + (safeTilt / 32.0) * 0.12
            else -> 1.0 - ((safeTilt - 32.0) / 58.0) * 0.28
        }.coerceIn(0.68, 1.0)

        val yieldPct = annualSummary.relativeSolarYieldPercent.coerceAtLeast(0)
        val baseAnnualKwhForWp = 740.0 * (safeWp / 800.0)
        val estimatedKwh = if (yieldPct <= 0) {
            0
        } else {
            (baseAnnualKwhForWp * tiltFactor * (yieldPct / 100.0)).roundToInt().coerceAtLeast(1)
        }
        // Conservative self-consumption assumption for balcony PV without battery (~70%)
        val savingsEuro = (estimatedKwh * 0.70 * safePrice).roundToInt()

        val rating = when {
            yieldPct >= 75 -> "Sehr rentabel"
            yieldPct >= 50 -> "Solide Ausbeute"
            yieldPct >= 28 -> "Nur Teil-Ertrag"
            else -> "Kaum wirtschaftlich"
        }
        val dir = SolarEngine.cardinalDirectionFull(windowAzimuthDeg)
        val equatorAngleLabel = if (isSouthernHemisphere) "Nordwinkel" else "Südwinkel"
        val tip = when {
            safeHorizon > 35.0 ->
                "Starke Horizont-Verschattung (${safeHorizon.roundToInt()}°) drückt den Winterertrag erheblich. Module möglichst weit außen/oben anwinkeln."
            yieldPct >= 70 ->
                "$dir-Ausrichtung mit freiem Horizont: 15°–30° Neigung am Geländer maximiert den Ganzjahresertrag."
            yieldPct >= 40 ->
                "Ost/West-Neigung liefert besonders morgens oder abends genau dann Strom, wenn Haushaltsgeräte laufen."
            else ->
                "Bei dieser $dir-Lage lohnt ein Balkonkraftwerk meist nur, wenn ein unverschatteter $equatorAngleLabel erreichbar ist."
        }

        return SolarHarvestAssessment(
            estimatedKwhYear = estimatedKwh,
            yieldPercent = yieldPct,
            ratingLabel = rating,
            tip = tip,
            estimatedSavingsEuroPerYear = savingsEuro,
            wattPeak = safeWp,
            tiltDeg = safeTilt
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

        val title = when {
            safeHorizon >= 40.0 -> "Innenhof- / Schattenlage"
            dir in equatorDirs && winter >= 2.0f -> "Ganzjahres-Sonnenplatz"
            dir in eastDirs && summer >= 2.5f -> "Morgensonne-Perle"
            dir in westDirs && summer >= 2.5f -> "Nachmittags- & Abendgold"
            dir == poleDir -> "Ruhiges Atelier-Nordlicht"
            else -> "Ausgewogene Tageslicht-Lage"
        }

        val summary = when {
            safeHorizon >= 40.0 ->
                "Gegenüberliegende Bebauung (${safeHorizon.roundToInt()}°) schirmt tiefstehende Sonne ab. Helle Wandfarben & Spiegel nutzen."
            dir in equatorDirs ->
                "Kräftige Sonnenausbeute über das Jahr — im Hochsommer Wärmeschutz/Außenrollo einplanen."
            dir in eastDirs ->
                "Wachmacher-Sonne am Morgen, angenehm kühle Räume am Spätnachmittag und Abend."
            dir in westDirs ->
                "Ideal für Berufstätige: Sonne flutet den Raum am späten Nachmittag und zum Feierabend."
            else ->
                "Konstantes, weiches Tageslicht ohne sommerliche Überhitzung — perfekt als Arbeits- oder Schlafzimmer."
        }

        val winterNote = when {
            winter >= 2.5f -> "Winterlicht stark (${SolarEngine.formatHours(winter)}/Tag im Ø) — wärmt & hebt die Stimmung."
            winter >= 0.8f -> "Im Winter ${SolarEngine.formatHours(winter)}/Tag direkte Sonne bei tiefem Sonnenstand."
            else -> "Im Winter kaum direkte Sonne — Tageslichtlampe für dunkle Monate empfehlenswert."
        }

        return ApartmentVerdict(
            title = title,
            summary = summary,
            winterNote = winterNote,
            scoreOutOf100 = rawScore
        )
    }
}
