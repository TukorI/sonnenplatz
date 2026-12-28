package com.example.domain

/**
 * Clean feature-flag layer for optional Pro capabilities.
 *
 * By default in release builds ([BuildConfig.PRO_FEATURES_ENABLED] == false),
 * Pro-only UI stays cleanly hidden so the free/open-source app remains uncluttered
 * with zero dead-end purchase buttons.
 *
 * To build a Pro release variant, pass `-PproFeatures=true` to Gradle, or later
 * swap in a real entitlement provider (e.g. Play Billing one-time unlock).
 */
data class ProFeatures(
    val customSolarCalculator: Boolean,
    val extendedSpotVault: Boolean,
    val customPlantProfiles: Boolean,
    val customReportHeader: Boolean
) {
    val anyEnabled: Boolean
        get() = customSolarCalculator || extendedSpotVault || customPlantProfiles || customReportHeader

    companion object {
        val Disabled = ProFeatures(
            customSolarCalculator = false,
            extendedSpotVault = false,
            customPlantProfiles = false,
            customReportHeader = false
        )

        val AllEnabled = ProFeatures(
            customSolarCalculator = true,
            extendedSpotVault = true,
            customPlantProfiles = true,
            customReportHeader = true
        )

        fun resolve(
            buildFlagEnabled: Boolean,
            isDebugBuild: Boolean,
            debugPreviewEnabled: Boolean
        ): ProFeatures {
            val active = buildFlagEnabled || (isDebugBuild && debugPreviewEnabled)
            return if (active) AllEnabled else Disabled
        }
    }
}
