package com.example.domain

import kotlin.math.roundToInt

data class CityPreset(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val baseUtcOffset: Double
)

val DefaultCities = listOf(
    CityPreset("berlin", "Berlin", 52.52, 13.40, 1.0),
    CityPreset("muenchen", "München", 48.14, 11.58, 1.0),
    CityPreset("hamburg", "Hamburg", 53.55, 9.99, 1.0),
    CityPreset("koeln", "Köln", 50.94, 6.96, 1.0),
    CityPreset("frankfurt", "Frankfurt", 50.11, 8.68, 1.0),
    CityPreset("stuttgart", "Stuttgart", 48.78, 9.18, 1.0),
    CityPreset("leipzig", "Leipzig", 51.34, 12.37, 1.0),
    CityPreset("freiburg", "Freiburg", 47.99, 7.84, 1.0),
    CityPreset("wien", "Wien", 48.21, 16.37, 1.0),
    CityPreset("zurich", "Zürich", 47.37, 8.54, 1.0)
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
    val indoorHint: String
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
        indoorHint = "Verträgt fast jede Ecke, wächst schneller bei Indirektlicht."
    ),
    PlantProfile(
        name = "Efeutute",
        botanical = "Epipremnum aureum",
        minSunHours = 0f,
        maxSunHours = 4.0f,
        prefersDirectSun = false,
        indoorHint = "Keine pralle Mittagssonne nötig; ideal im Regal bis 2,5 m Abstand."
    ),
    PlantProfile(
        name = "Monstera Deliciosa",
        botanical = "Fensterblatt",
        minSunHours = 0.5f,
        maxSunHours = 4.5f,
        prefersDirectSun = false,
        indoorHint = "Liebt helles, gefiltertes Licht; harte Nachmittagssonne verbrennt Blätter."
    ),
    PlantProfile(
        name = "Einblatt",
        botanical = "Spathiphyllum",
        minSunHours = 0f,
        maxSunHours = 2.5f,
        prefersDirectSun = false,
        indoorHint = "Perfekt für schattigere Nord-/Ostfenster ohne grelle Sonne."
    ),
    PlantProfile(
        name = "Calathea",
        botanical = "Korbmarante",
        minSunHours = 0f,
        maxSunHours = 2.0f,
        prefersDirectSun = false,
        indoorHint = "Direkte Sonne lässt Blätter einrollen — braucht Streulicht."
    ),
    PlantProfile(
        name = "Gummibaum",
        botanical = "Ficus elastica",
        minSunHours = 2.0f,
        maxSunHours = 6.5f,
        prefersDirectSun = true,
        indoorHint = "Braucht viel Helligkeit und gern 2–4 h sanfte Morgen- oder Abendsonne."
    ),
    PlantProfile(
        name = "Geigenfeige",
        botanical = "Ficus lyrata",
        minSunHours = 3.0f,
        maxSunHours = 7.0f,
        prefersDirectSun = true,
        indoorHint = "Standorttreu direkt ans helle Fenster stellen."
    ),
    PlantProfile(
        name = "Basilikum",
        botanical = "Ocimum basilicum",
        minSunHours = 4.0f,
        maxSunHours = 10.0f,
        prefersDirectSun = true,
        indoorHint = "Kräuter brauchen volle Sonne auf dem Fensterbrett (Süd/West)."
    ),
    PlantProfile(
        name = "Sukkulenten & Echeveria",
        botanical = "Dickblattgewächse",
        minSunHours = 4.5f,
        maxSunHours = 12.0f,
        prefersDirectSun = true,
        indoorHint = "Direkt auf die sonnigste Fensterbank; vergeilen sonst im Winter."
    ),
    PlantProfile(
        name = "Olivenbäumchen",
        botanical = "Olea europaea",
        minSunHours = 5.5f,
        maxSunHours = 12.0f,
        prefersDirectSun = true,
        indoorHint = "Nur für vollsonnige Südbalkone oder große unverbaute Südfenster."
    )
)

data class DeskGlareAssessment(
    val riskLabel: String,
    val riskTier: Int, // 0 = none, 1 = low, 2 = medium, 3 = high
    val advice: String,
    val monitorOrientationTip: String,
    val worstMonthsText: String
)

data class SolarHarvestAssessment(
    val estimatedKwhYear: Int,
    val yieldPercent: Int,
    val ratingLabel: String,
    val tip: String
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
    val verdictTitle: String
)

object PraxisAdvisor {

    fun evaluatePlants(
        annualSummary: AnnualSunSummary,
        todayAnalysis: DaySunAnalysis,
        horizonDeg: Double
    ): List<PlantEvaluation> {
        val avgSun = (annualSummary.summerAvgHoursPerDay * 0.6f + annualSummary.winterAvgHoursPerDay * 0.4f)
        val effectiveSun = (avgSun + todayAnalysis.directSunHours) / 2f

        return CuratedPlants.map { plant ->
            val fit = when {
                plant.prefersDirectSun -> when {
                    effectiveSun >= plant.minSunHours && annualSummary.winterAvgHoursPerDay >= 0.7f -> PlantFitLevel.IDEAL
                    effectiveSun >= plant.minSunHours - 1.2f -> PlantFitLevel.GOOD
                    effectiveSun >= plant.minSunHours - 2.3f -> PlantFitLevel.MARGINAL
                    else -> PlantFitLevel.UNSUITABLE
                }
                else -> when {
                    effectiveSun in plant.minSunHours..plant.maxSunHours && horizonDeg <= 42.0 -> PlantFitLevel.IDEAL
                    effectiveSun <= plant.maxSunHours + 2.0f -> PlantFitLevel.GOOD
                    effectiveSun > plant.maxSunHours + 2.0f -> PlantFitLevel.MARGINAL
                    else -> PlantFitLevel.GOOD
                }
            }

            val placement = when {
                !plant.prefersDirectSun && effectiveSun > plant.maxSunHours ->
                    "1,5–3,0 m zurück in den Raum stellen (nicht ans Glas)"
                !plant.prefersDirectSun && horizonDeg > 35.0 ->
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
        annualSummary: AnnualSunSummary
    ): DeskGlareAssessment {
        val glareHours = todayAnalysis.glareHours
        val avgGlare = annualSummary.months.map { it.glareHours }.average().toFloat()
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
        val deskTip = when (dir) {
            "S", "SO", "SW" ->
                "Schreibtisch im 90°-Winkel seitlich zum Fenster stellen; weder mit dem Rücken noch frontal zur Scheibe."
            "O", "NO" ->
                "Morgens zwischen 07:30 und 10:30 seitlich abschirmen; nachmittags komplett blendfrei."
            "W", "NW" ->
                "Nachmittags ab 14:30 Jalousie einplanen; vormittags ideales diffuses Licht."
            else ->
                "Nordlicht erlaubt freie Schreibtisch-Ausrichtung ohne störende Direktreflexe."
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
        annualSummary: AnnualSunSummary
    ): SolarHarvestAssessment {
        // 800 Wp optimal south in Germany yields ~760 kWh/year; adjust for facade vertical tilt (~72%) & shading
        val yieldPct = annualSummary.relativeSolarYieldPercent
        val estimatedKwh = (740.0 * 0.72 * (yieldPct / 100.0)).roundToInt().coerceAtLeast(35)
        val rating = when {
            yieldPct >= 75 -> "Sehr rentabel"
            yieldPct >= 50 -> "Solide Ausbeute"
            yieldPct >= 28 -> "Nur Teil-Ertrag"
            else -> "Kaum wirtschaftlich"
        }
        val dir = SolarEngine.cardinalDirectionFull(windowAzimuthDeg)
        val tip = when {
            horizonDeg > 35.0 ->
                "Starke Horizont-Verschattung (${horizonDeg.roundToInt()}°) drückt den Winterertrag erheblich. Module möglichst weit außen/oben anwinkeln."
            yieldPct >= 70 ->
                "$dir-Ausrichtung mit freiem Horizont: 15°–30° Neigung am Geländer maximiert den Ganzjahresertrag."
            yieldPct >= 40 ->
                "Ost/West-Neigung liefert besonders morgens oder abends genau dann Strom, wenn Haushaltsgeräte laufen."
            else ->
                "Bei dieser $dir-Lage lohnt ein Balkonkraftwerk meist nur, wenn ein unverschatteter Südwinkel erreichbar ist."
        }

        return SolarHarvestAssessment(
            estimatedKwhYear = estimatedKwh,
            yieldPercent = yieldPct,
            ratingLabel = rating,
            tip = tip
        )
    }

    fun evaluateApartment(
        windowAzimuthDeg: Double,
        horizonDeg: Double,
        annualSummary: AnnualSunSummary
    ): ApartmentVerdict {
        val winter = annualSummary.winterAvgHoursPerDay
        val summer = annualSummary.summerAvgHoursPerDay
        val dir = SolarEngine.cardinalDirectionLabel(windowAzimuthDeg)

        val rawScore = (annualSummary.totalAnnualDirectHours / 16.0 +
            winter * 11.0 -
            horizonDeg * 0.45).roundToInt().coerceIn(18, 98)

        val title = when {
            horizonDeg >= 40.0 -> "Innenhof- / Schattenlage"
            dir in listOf("S", "SO", "SW") && winter >= 2.0f -> "Ganzjahres-Sonnenplatz"
            dir in listOf("O", "NO") && summer >= 2.5f -> "Morgensonne-Perle"
            dir in listOf("W", "NW") && summer >= 2.5f -> "Nachmittags- & Abendgold"
            dir == "N" -> "Ruhiges Atelier-Nordlicht"
            else -> "Ausgewogene Tageslicht-Lage"
        }

        val summary = when {
            horizonDeg >= 40.0 ->
                "Gegenüberliegende Bebauung (${horizonDeg.roundToInt()}°) schirmt tiefstehende Sonne ab. Helle Wandfarben & Spiegel nutzen."
            dir in listOf("S", "SO", "SW") ->
                "Kräftige Sonnenausbeute über das Jahr — im Hochsommer Wärmeschutz/Außenrollo einplanen."
            dir in listOf("O", "NO") ->
                "Wachmacher-Sonne am Morgen, angenehm kühle Räume am Spätnachmittag und Abend."
            dir in listOf("W", "NW") ->
                "Ideal für Berufstätige: Sonne flutet den Raum am späten Nachmittag und zum Feierabend."
            else ->
                "Konstantes, weiches Tageslicht ohne sommerliche Überhitzung — perfekt als Arbeits- oder Schlafzimmer."
        }

        val winterNote = when {
            winter >= 2.5f -> "Winterlicht stark (${SolarEngine.formatHours(winter)}/Tag im Ø) — wärmt & hebt die Stimmung."
            winter >= 0.8f -> "Im Winter ${SolarEngine.formatHours(winter)}/Tag direkte Sonne bei tiefem Sonnenstand."
            else -> "Zwischen Nov und Jan kaum direkte Sonne — Tageslichtlampe für dunkle Monate empfehlenswert."
        }

        return ApartmentVerdict(
            title = title,
            summary = summary,
            winterNote = winterNote,
            scoreOutOf100 = rawScore
        )
    }
}
