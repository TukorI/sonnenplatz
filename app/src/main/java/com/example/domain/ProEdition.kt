package com.example.domain

/**
 * Entitlement and monetization domain models for SonnenPlatz Pro.
 *
 * Free users get the full core scanning, 39 global cities, live camera overlay,
 * desk glare, 10 standard plants, 800 Wp solar estimate, Spot A vs. B comparison,
 * widget, and up to [FREE_SAVED_SPOTS_LIMIT] saved spots in the vault.
 *
 * A single Pro entitlement (`pro`) unlocks:
 * 1. Unlimited saved spots in the Spot Vault
 * 2. PDF & PNG inspection report export with custom headers
 * 3. Custom Balcony PV calculator (€/year) & custom plant profiles
 */
data class ProFeatures(
    val isPro: Boolean,
    val unlimitedSpotVault: Boolean,
    val reportExport: Boolean,
    val customReportHeader: Boolean,
    val customSolarCalculator: Boolean,
    val customPlantProfiles: Boolean
) {
    val anyEnabled: Boolean
        get() = isPro

    companion object {
        const val ENTITLEMENT_PRO_ID = "pro"
        const val FREE_SAVED_SPOTS_LIMIT = 2

        val Disabled = ProFeatures(
            isPro = false,
            unlimitedSpotVault = false,
            reportExport = false,
            customReportHeader = false,
            customSolarCalculator = false,
            customPlantProfiles = false
        )

        val AllEnabled = ProFeatures(
            isPro = true,
            unlimitedSpotVault = true,
            reportExport = true,
            customReportHeader = true,
            customSolarCalculator = true,
            customPlantProfiles = true
        )

        fun resolve(
            entitledByStore: Boolean = false,
            buildFlagEnabled: Boolean = false,
            isDebugBuild: Boolean = false,
            debugPreviewEnabled: Boolean = false
        ): ProFeatures {
            val active = entitledByStore || buildFlagEnabled || (isDebugBuild && debugPreviewEnabled)
            return if (active) AllEnabled else Disabled
        }
    }
}

enum class BillingInterval {
    ANNUAL,
    MONTHLY
}

enum class PaywallTrigger {
    GENERAL,
    SPOT_LIMIT,
    REPORT_EXPORT,
    CUSTOM_PLANT,
    SOLAR_CALCULATOR
}

sealed interface PendingProAction {
    data object OpenSaveSpotDialog : PendingProAction
    data object OpenCustomPlantDialog : PendingProAction
    data object OpenReportCustomizeDialog : PendingProAction
    data object ExportPdf : PendingProAction
    data object ExportPng : PendingProAction
    data object FocusSolarCalculator : PendingProAction
}

data class SubscriptionPlanOption(
    val interval: BillingInterval,
    val productId: String,
    val formattedPrice: String,
    val priceAmountMicros: Long,
    val billingPeriodIso: String? = null,
    val freeTrialIsoPeriod: String? = null,
    val introOfferFormattedPrice: String? = null,
    val introOfferIsoPeriod: String? = null,
    val isDynamicPriceAvailable: Boolean = false
)

sealed interface PurchaseFeedback {
    data object PurchaseSuccess : PurchaseFeedback
    data object RestoreSuccess : PurchaseFeedback
    data object RestoreNothingFound : PurchaseFeedback
    data object PaymentPending : PurchaseFeedback
    data class Error(val detail: String? = null) : PurchaseFeedback
}

data class SubscriptionState(
    val isProEntitled: Boolean = false,
    val isFossDistribution: Boolean = false,
    val expirationDateMillis: Long? = null,
    val willRenew: Boolean = false,
    val managementUrl: String? = null,
    val isSdkConfigured: Boolean = false,
    val isLoadingOfferings: Boolean = false,
    val isPurchaseInProgress: Boolean = false,
    val monthlyPlan: SubscriptionPlanOption? = null,
    val annualPlan: SubscriptionPlanOption? = null,
    val annualSavingsPercent: Int? = null,
    val offeringsLoadFailed: Boolean = false
) {
    val hasDynamicPlans: Boolean
        get() = (annualPlan?.isDynamicPriceAvailable == true) || (monthlyPlan?.isDynamicPriceAvailable == true)

    fun planFor(interval: BillingInterval): SubscriptionPlanOption? = when (interval) {
        BillingInterval.ANNUAL -> annualPlan
        BillingInterval.MONTHLY -> monthlyPlan
    }
}
