package com.example.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.domain.AnnualSunSummary
import com.example.domain.ApartmentVerdictKey
import com.example.domain.DaySunAnalysis
import com.example.domain.DeskTipKey
import com.example.domain.LuxCategory
import com.example.domain.PlantEvaluation
import com.example.domain.PlantFitLevel
import com.example.domain.PlantPlacementKey
import com.example.domain.PraxisMode
import com.example.domain.SeasonPreset
import com.example.domain.SolarEngine
import com.example.domain.SolarRatingKey
import com.example.domain.SolarTipKey
import com.example.domain.SpotSnapshot
import com.example.domain.WinterLightKey
import kotlin.math.roundToInt

fun cardinalShortRes(internalKey: String): Int = when (internalKey) {
    "N" -> R.string.cardinal_n_short
    "NO" -> R.string.cardinal_ne_short
    "O" -> R.string.cardinal_e_short
    "SO" -> R.string.cardinal_se_short
    "S" -> R.string.cardinal_s_short
    "SW" -> R.string.cardinal_sw_short
    "W" -> R.string.cardinal_w_short
    else -> R.string.cardinal_nw_short
}

fun cardinalFullRes(internalKey: String): Int = when (internalKey) {
    "N" -> R.string.cardinal_n_full
    "NO" -> R.string.cardinal_ne_full
    "O" -> R.string.cardinal_e_full
    "SO" -> R.string.cardinal_se_full
    "S" -> R.string.cardinal_s_full
    "SW" -> R.string.cardinal_sw_full
    "W" -> R.string.cardinal_w_full
    else -> R.string.cardinal_nw_full
}

fun Context.localizedCardinalShort(azimuthDeg: Double): String =
    getString(cardinalShortRes(SolarEngine.cardinalDirectionLabel(azimuthDeg)))

fun Context.localizedCardinalFull(azimuthDeg: Double): String =
    getString(cardinalFullRes(SolarEngine.cardinalDirectionLabel(azimuthDeg)))

@Composable
fun localizedCardinalShort(azimuthDeg: Double): String =
    stringResource(cardinalShortRes(SolarEngine.cardinalDirectionLabel(azimuthDeg)))

@Composable
fun localizedCardinalFull(azimuthDeg: Double): String =
    stringResource(cardinalFullRes(SolarEngine.cardinalDirectionLabel(azimuthDeg)))

@Composable
fun localizedMonthShort(monthIndex: Int): String {
    val months = stringArrayResource(R.array.months_short)
    return months.getOrElse(monthIndex.coerceIn(0, months.lastIndex)) { "" }
}

fun Context.localizedMonthShort(monthIndex: Int): String {
    val months = resources.getStringArray(R.array.months_short)
    return months.getOrElse(monthIndex.coerceIn(0, months.lastIndex)) { "" }
}

@Composable
fun localizedSeasonLabel(preset: SeasonPreset): String = stringResource(
    when (preset) {
        SeasonPreset.TODAY -> R.string.season_today
        SeasonPreset.SUMMER -> R.string.season_summer
        SeasonPreset.EQUINOX -> R.string.season_equinox
        SeasonPreset.WINTER -> R.string.season_winter
    }
)

@Composable
fun localizedPraxisModeShort(mode: PraxisMode): String = stringResource(
    when (mode) {
        PraxisMode.DESK_GLARE -> R.string.praxis_mode_desk_short
        PraxisMode.PLANTS -> R.string.praxis_mode_plants_short
        PraxisMode.BALCONY_SOLAR -> R.string.praxis_mode_solar_short
        PraxisMode.APARTMENT_CHECK -> R.string.praxis_mode_apartment_short
    }
)

@Composable
fun localizedLuxLabel(category: LuxCategory): String = stringResource(
    when (category) {
        LuxCategory.DEEP_SHADE -> R.string.lux_cat_deep_shade
        LuxCategory.SOFT_SHADE -> R.string.lux_cat_soft_shade
        LuxCategory.BRIGHT_INDIRECT -> R.string.lux_cat_bright_indirect
        LuxCategory.PARTIAL_SUN -> R.string.lux_cat_partial_sun
        LuxCategory.DIRECT_SUN -> R.string.lux_cat_direct_sun
    }
)

@Composable
fun localizedLuxDescription(category: LuxCategory): String = stringResource(
    when (category) {
        LuxCategory.DEEP_SHADE -> R.string.lux_cat_deep_shade_desc
        LuxCategory.SOFT_SHADE -> R.string.lux_cat_soft_shade_desc
        LuxCategory.BRIGHT_INDIRECT -> R.string.lux_cat_bright_indirect_desc
        LuxCategory.PARTIAL_SUN -> R.string.lux_cat_partial_sun_desc
        LuxCategory.DIRECT_SUN -> R.string.lux_cat_direct_sun_desc
    }
)

@Composable
fun localizedPlantFit(fit: PlantFitLevel): String = stringResource(
    when (fit) {
        PlantFitLevel.IDEAL -> R.string.plant_fit_ideal
        PlantFitLevel.GOOD -> R.string.plant_fit_good
        PlantFitLevel.MARGINAL -> R.string.plant_fit_marginal
        PlantFitLevel.UNSUITABLE -> R.string.plant_fit_unsuitable
    }
)

fun Context.localizedPlantName(germanName: String): String = when (germanName) {
    "Bogenhanf" -> getString(R.string.plant_snake_name)
    "Efeutute" -> getString(R.string.plant_pothos_name)
    "Monstera Deliciosa" -> getString(R.string.plant_monstera_name)
    "Einblatt" -> getString(R.string.plant_peace_lily_name)
    "Calathea" -> getString(R.string.plant_calathea_name)
    "Gummibaum" -> getString(R.string.plant_rubber_name)
    "Geigenfeige" -> getString(R.string.plant_fiddle_name)
    "Basilikum" -> getString(R.string.plant_basil_name)
    "Sukkulenten & Echeveria" -> getString(R.string.plant_succulents_name)
    "Olivenbäumchen" -> getString(R.string.plant_olive_name)
    else -> germanName
}

fun Context.localizedPlantBotanical(botanical: String): String = when (botanical) {
    "Fensterblatt" -> getString(R.string.plant_monstera_sub)
    "Korbmarante" -> getString(R.string.plant_calathea_sub)
    "Dickblattgewächse" -> getString(R.string.plant_succulents_sub)
    else -> botanical
}

@Composable
fun localizedPlantName(germanName: String): String = when (germanName) {
    "Bogenhanf" -> stringResource(R.string.plant_snake_name)
    "Efeutute" -> stringResource(R.string.plant_pothos_name)
    "Monstera Deliciosa" -> stringResource(R.string.plant_monstera_name)
    "Einblatt" -> stringResource(R.string.plant_peace_lily_name)
    "Calathea" -> stringResource(R.string.plant_calathea_name)
    "Gummibaum" -> stringResource(R.string.plant_rubber_name)
    "Geigenfeige" -> stringResource(R.string.plant_fiddle_name)
    "Basilikum" -> stringResource(R.string.plant_basil_name)
    "Sukkulenten & Echeveria" -> stringResource(R.string.plant_succulents_name)
    "Olivenbäumchen" -> stringResource(R.string.plant_olive_name)
    else -> germanName
}

@Composable
fun localizedPlantBotanical(botanical: String): String = when (botanical) {
    "Fensterblatt" -> stringResource(R.string.plant_monstera_sub)
    "Korbmarante" -> stringResource(R.string.plant_calathea_sub)
    "Dickblattgewächse" -> stringResource(R.string.plant_succulents_sub)
    else -> botanical
}

@Composable
fun localizedPlantHint(germanName: String, fallback: String): String = when (germanName) {
    "Bogenhanf" -> stringResource(R.string.plant_snake_hint)
    "Efeutute" -> stringResource(R.string.plant_pothos_hint)
    "Monstera Deliciosa" -> stringResource(R.string.plant_monstera_hint)
    "Einblatt" -> stringResource(R.string.plant_peace_lily_hint)
    "Calathea" -> stringResource(R.string.plant_calathea_hint)
    "Gummibaum" -> stringResource(R.string.plant_rubber_hint)
    "Geigenfeige" -> stringResource(R.string.plant_fiddle_hint)
    "Basilikum" -> stringResource(R.string.plant_basil_hint)
    "Sukkulenten & Echeveria" -> stringResource(R.string.plant_succulents_hint)
    "Olivenbäumchen" -> stringResource(R.string.plant_olive_hint)
    else -> fallback
}

@Composable
fun localizedPlantPlacement(item: PlantEvaluation): String = stringResource(
    when (item.placementKey) {
        PlantPlacementKey.BACK_FROM_GLASS -> R.string.plant_place_back
        PlantPlacementKey.DIRECT_BY_SHADED_WINDOW -> R.string.plant_place_shaded
        PlantPlacementKey.MID_ROOM -> R.string.plant_place_mid
        PlantPlacementKey.WINDOWSILL -> R.string.plant_place_sill
        PlantPlacementKey.GROW_LIGHT -> R.string.plant_place_lamp
    }
)

@Composable
fun localizedDeskRiskLabel(riskTier: Int): String = stringResource(
    when (riskTier) {
        3 -> R.string.desk_risk_high
        2 -> R.string.desk_risk_medium
        1 -> R.string.desk_risk_low
        else -> R.string.desk_risk_none
    }
)

@Composable
fun localizedDeskAdvice(riskTier: Int): String = stringResource(
    when (riskTier) {
        3 -> R.string.desk_risk_high_advice
        2 -> R.string.desk_risk_medium_advice
        1 -> R.string.desk_risk_low_advice
        else -> R.string.desk_risk_none_advice
    }
)

@Composable
fun localizedDeskTip(tipKey: DeskTipKey): String = stringResource(
    when (tipKey) {
        DeskTipKey.EQUATOR -> R.string.desk_tip_south
        DeskTipKey.EAST -> R.string.desk_tip_east
        DeskTipKey.WEST -> R.string.desk_tip_west
        DeskTipKey.POLE -> R.string.desk_tip_north
    }
)

@Composable
fun localizedWorstGlareMonths(annualSummary: AnnualSunSummary): String {
    val months = stringArrayResource(R.array.months_short)
    val peakMonths = annualSummary.months
        .filter { it.glareHours >= 1.5f }
        .mapNotNull { months.getOrNull(it.monthIndex) }
    return if (peakMonths.isEmpty()) {
        stringResource(R.string.desk_worst_none)
    } else {
        stringResource(R.string.desk_worst_list, peakMonths.joinToString(", "))
    }
}

@Composable
fun localizedSolarRating(ratingKey: SolarRatingKey): String = stringResource(
    when (ratingKey) {
        SolarRatingKey.HIGH -> R.string.solar_rating_high
        SolarRatingKey.SOLID -> R.string.solar_rating_solid
        SolarRatingKey.PARTIAL -> R.string.solar_rating_partial
        SolarRatingKey.LOW -> R.string.solar_rating_low
    }
)

@Composable
fun localizedSolarTip(
    tipKey: SolarTipKey,
    windowAzimuthDeg: Double,
    horizonDeg: Double,
    isSouthernHemisphere: Boolean = false
): String {
    val dir = localizedCardinalFull(windowAzimuthDeg)
    val equatorDir = stringResource(if (isSouthernHemisphere) R.string.cardinal_n_full else R.string.cardinal_s_full)
    return when (tipKey) {
        SolarTipKey.BLOCKED_HORIZON -> stringResource(R.string.solar_tip_blocked, horizonDeg.roundToInt())
        SolarTipKey.OPTIMAL_EXPOSURE -> stringResource(R.string.solar_tip_south, dir)
        SolarTipKey.EAST_WEST -> stringResource(R.string.solar_tip_ew)
        SolarTipKey.LOW_RETURN -> stringResource(R.string.solar_tip_low, dir, equatorDir)
    }
}

fun apartmentVerdictTitleRes(key: ApartmentVerdictKey): Int = when (key) {
    ApartmentVerdictKey.COURTYARD -> R.string.apt_title_courtyard
    ApartmentVerdictKey.SOUTH_YEAR -> R.string.apt_title_south_year
    ApartmentVerdictKey.MORNING -> R.string.apt_title_morning
    ApartmentVerdictKey.EVENING -> R.string.apt_title_evening
    ApartmentVerdictKey.NORTH -> R.string.apt_title_north
    ApartmentVerdictKey.BALANCED -> R.string.apt_title_balanced
}

fun apartmentVerdictTitleRes(
    azimuthDeg: Double,
    horizonDeg: Double,
    winterAvg: Float,
    summerAvg: Float,
    isSouthernHemisphere: Boolean = false
): Int {
    val dir = SolarEngine.cardinalDirectionLabel(azimuthDeg)
    val equatorDirs = if (isSouthernHemisphere) listOf("N", "NO", "NW") else listOf("S", "SO", "SW")
    val eastDirs = if (isSouthernHemisphere) listOf("O", "SO") else listOf("O", "NO")
    val westDirs = if (isSouthernHemisphere) listOf("W", "SW") else listOf("W", "NW")
    val poleDir = if (isSouthernHemisphere) "S" else "N"
    val key = when {
        horizonDeg >= 40.0 -> ApartmentVerdictKey.COURTYARD
        dir in equatorDirs && winterAvg >= 2.0f -> ApartmentVerdictKey.SOUTH_YEAR
        dir in eastDirs && summerAvg >= 2.5f -> ApartmentVerdictKey.MORNING
        dir in westDirs && summerAvg >= 2.5f -> ApartmentVerdictKey.EVENING
        dir == poleDir -> ApartmentVerdictKey.NORTH
        else -> ApartmentVerdictKey.BALANCED
    }
    return apartmentVerdictTitleRes(key)
}

@Composable
fun localizedApartmentTitle(key: ApartmentVerdictKey): String =
    stringResource(apartmentVerdictTitleRes(key))

@Composable
fun localizedApartmentTitle(
    azimuthDeg: Double,
    horizonDeg: Double,
    winterAvg: Float,
    summerAvg: Float,
    isSouthernHemisphere: Boolean = false
): String = stringResource(
    apartmentVerdictTitleRes(azimuthDeg, horizonDeg, winterAvg, summerAvg, isSouthernHemisphere)
)

fun Context.localizedSpotVerdict(spot: SpotSnapshot, isSouthernHemisphere: Boolean = false): String =
    getString(
        apartmentVerdictTitleRes(
            spot.azimuthDeg,
            spot.horizonDeg,
            spot.winterSunHours,
            spot.summerSunHours,
            isSouthernHemisphere
        )
    )

@Composable
fun localizedApartmentSummary(
    verdictKey: ApartmentVerdictKey,
    horizonDeg: Double
): String = when (verdictKey) {
    ApartmentVerdictKey.COURTYARD -> stringResource(R.string.apt_sum_courtyard, horizonDeg.roundToInt())
    ApartmentVerdictKey.SOUTH_YEAR -> stringResource(R.string.apt_sum_south)
    ApartmentVerdictKey.MORNING -> stringResource(R.string.apt_sum_east)
    ApartmentVerdictKey.EVENING -> stringResource(R.string.apt_sum_west)
    ApartmentVerdictKey.NORTH, ApartmentVerdictKey.BALANCED -> stringResource(R.string.apt_sum_north)
}

@Composable
fun localizedApartmentWinterNote(winterKey: WinterLightKey, winterAvg: Float): String = when (winterKey) {
    WinterLightKey.STRONG -> stringResource(R.string.apt_winter_strong, SolarEngine.formatHours(winterAvg))
    WinterLightKey.MODERATE -> stringResource(R.string.apt_winter_moderate, SolarEngine.formatHours(winterAvg))
    WinterLightKey.LOW -> stringResource(R.string.apt_winter_low)
}

@Composable
fun localizedSpotLabel(spot: SpotSnapshot): String {
    val isDefaultAutoLabel = spot.label.isBlank() ||
        spot.label.startsWith("Spot ${spot.slotName} · ")
    val displayAz = ((spot.azimuthDeg.roundToInt() % 360) + 360) % 360
    return if (isDefaultAutoLabel) {
        stringResource(
            R.string.compare_spot_label,
            spot.slotName,
            localizedCardinalShort(spot.azimuthDeg),
            displayAz
        )
    } else {
        spot.label
    }
}

@Composable
fun localizedSunWindowText(sunWindowText: String): String =
    if (sunWindowText == "Keine direkte Sonne") {
        stringResource(R.string.heatmap_no_direct_sun)
    } else {
        sunWindowText
    }
