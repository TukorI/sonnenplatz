package com.example.data

import android.app.Activity
import android.content.Context
import android.os.Build
import com.example.BuildConfig
import com.example.domain.BillingInterval
import com.example.domain.ProFeatures
import com.example.domain.PurchaseFeedback
import com.example.domain.SubscriptionPlanOption
import com.example.domain.SubscriptionState
import com.revenuecat.purchases.CustomerInfo
import com.revenuecat.purchases.LogLevel
import com.revenuecat.purchases.Offerings
import com.revenuecat.purchases.Package
import com.revenuecat.purchases.PackageType
import com.revenuecat.purchases.PurchaseParams
import com.revenuecat.purchases.Purchases
import com.revenuecat.purchases.PurchasesConfiguration
import com.revenuecat.purchases.PurchasesErrorCode
import com.revenuecat.purchases.PurchasesException
import com.revenuecat.purchases.PurchasesTransactionException
import com.revenuecat.purchases.awaitCustomerInfo
import com.revenuecat.purchases.awaitOfferings
import com.revenuecat.purchases.awaitPurchase
import com.revenuecat.purchases.awaitRestore
import com.revenuecat.purchases.interfaces.UpdatedCustomerInfoListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

object PlatformSubscriptionGatewayFactory {
    fun create(context: Context, prefsRepo: PreferencesRepository): SubscriptionGateway =
        RevenueCatSubscriptionRepository(context.applicationContext, prefsRepo)
}

class RevenueCatSubscriptionRepository(
    private val context: Context,
    private val prefsRepo: PreferencesRepository
) : SubscriptionGateway {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(SubscriptionState(isFossDistribution = false))
    override val state: StateFlow<SubscriptionState> = _state.asStateFlow()

    private val packageCache = mutableMapOf<BillingInterval, Package>()
    private var initialized = false

    override fun initialize() {
        if (initialized) return
        initialized = true

        val apiKey = BuildConfig.REVENUECAT_ANDROID_API_KEY.trim()
        val isRobolectric = Build.FINGERPRINT.contains("robolectric", ignoreCase = true)
        val hasValidKey = apiKey.isNotEmpty() &&
            !apiKey.contains("DEFAULT_VALUE", ignoreCase = true) &&
            !isRobolectric

        if (!hasValidKey) {
            _state.update {
                it.copy(
                    isSdkConfigured = false,
                    isFossDistribution = false,
                    isProEntitled = false,
                    monthlyPlan = createFallbackPlan(BillingInterval.MONTHLY),
                    annualPlan = createFallbackPlan(BillingInterval.ANNUAL)
                )
            }
            return
        }

        try {
            Purchases.logLevel = if (BuildConfig.DEBUG) LogLevel.DEBUG else LogLevel.WARN
            Purchases.configure(
                PurchasesConfiguration.Builder(context.applicationContext, apiKey).build()
            )
            Purchases.sharedInstance.updatedCustomerInfoListener =
                UpdatedCustomerInfoListener { customerInfo ->
                    applyCustomerInfo(customerInfo)
                }

            _state.update { it.copy(isSdkConfigured = true, isFossDistribution = false) }

            // Restore last verified entitlement snapshot immediately while network refreshes
            scope.launch {
                val cached = prefsRepo.preferences.first().cachedProEntitled
                if (cached) {
                    _state.update { current ->
                        if (!current.isProEntitled) current.copy(isProEntitled = true) else current
                    }
                }
                refresh(forceOfferings = true)
            }
        } catch (_: Exception) {
            _state.update {
                it.copy(
                    isSdkConfigured = false,
                    isFossDistribution = false,
                    monthlyPlan = createFallbackPlan(BillingInterval.MONTHLY),
                    annualPlan = createFallbackPlan(BillingInterval.ANNUAL)
                )
            }
        }
    }

    override fun refresh(forceOfferings: Boolean) {
        if (!_state.value.isSdkConfigured) return
        scope.launch {
            runCatching {
                val info = Purchases.sharedInstance.awaitCustomerInfo()
                applyCustomerInfo(info)
            }
            if (forceOfferings || !_state.value.hasDynamicPlans) {
                loadOfferings()
            }
        }
    }

    private suspend fun loadOfferings() {
        _state.update { it.copy(isLoadingOfferings = true, offeringsLoadFailed = false) }
        try {
            val offerings = Purchases.sharedInstance.awaitOfferings()
            applyOfferings(offerings)
        } catch (_: PurchasesException) {
            _state.update {
                it.copy(
                    isLoadingOfferings = false,
                    offeringsLoadFailed = !it.hasDynamicPlans,
                    monthlyPlan = it.monthlyPlan ?: createFallbackPlan(BillingInterval.MONTHLY),
                    annualPlan = it.annualPlan ?: createFallbackPlan(BillingInterval.ANNUAL)
                )
            }
        } catch (_: Exception) {
            _state.update {
                it.copy(
                    isLoadingOfferings = false,
                    offeringsLoadFailed = !it.hasDynamicPlans
                )
            }
        }
    }

    private fun applyOfferings(offerings: Offerings) {
        val currentOffering = offerings.current
        val monthlyPkg = currentOffering?.monthly
            ?: currentOffering?.availablePackages?.firstOrNull { it.packageType == PackageType.MONTHLY }
        val annualPkg = currentOffering?.annual
            ?: currentOffering?.availablePackages?.firstOrNull { it.packageType == PackageType.ANNUAL }

        packageCache.clear()
        monthlyPkg?.let { packageCache[BillingInterval.MONTHLY] = it }
        annualPkg?.let { packageCache[BillingInterval.ANNUAL] = it }

        val monthlyPlan = monthlyPkg?.toPlanOption(BillingInterval.MONTHLY)
            ?: createFallbackPlan(BillingInterval.MONTHLY)
        val annualPlan = annualPkg?.toPlanOption(BillingInterval.ANNUAL)
            ?: createFallbackPlan(BillingInterval.ANNUAL)

        val savings = SubscriptionPricingMath.computeAnnualSavingsPercent(
            monthlyMicros = monthlyPlan.priceAmountMicros,
            annualMicros = annualPlan.priceAmountMicros
        )

        _state.update {
            it.copy(
                isLoadingOfferings = false,
                offeringsLoadFailed = !monthlyPlan.isDynamicPriceAvailable && !annualPlan.isDynamicPriceAvailable,
                monthlyPlan = monthlyPlan,
                annualPlan = annualPlan,
                annualSavingsPercent = savings
            )
        }
    }

    private fun applyCustomerInfo(customerInfo: CustomerInfo) {
        val proEntitlement = customerInfo.entitlements[ProFeatures.ENTITLEMENT_PRO_ID]
        val isActive = proEntitlement?.isActive == true
        val expirationMillis = proEntitlement?.expirationDate?.time
        val willRenew = proEntitlement?.willRenew == true
        val managementUrl = customerInfo.managementURL?.toString()

        _state.update {
            it.copy(
                isProEntitled = isActive,
                expirationDateMillis = expirationMillis,
                willRenew = willRenew,
                managementUrl = managementUrl
            )
        }
        scope.launch {
            prefsRepo.saveCachedProEntitled(isActive)
        }
    }

    override suspend fun purchase(activity: Activity?, interval: BillingInterval): PurchaseFeedback? {
        if (_state.value.isPurchaseInProgress) return null

        // Local Debug fallback before Play Console / RevenueCat key is connected
        if (!_state.value.isSdkConfigured) {
            if (!BuildConfig.DEBUG) {
                return PurchaseFeedback.Error()
            }
            _state.update { it.copy(isPurchaseInProgress = true) }
            delay(250)
            _state.update { it.copy(isPurchaseInProgress = false) }
            return PurchaseFeedback.PurchaseSuccess
        }

        if (activity == null) {
            return PurchaseFeedback.Error()
        }

        var targetPackage = packageCache[interval]
        if (targetPackage == null) {
            loadOfferings()
            targetPackage = packageCache[interval]
        }
        if (targetPackage == null) {
            return PurchaseFeedback.Error()
        }

        _state.update { it.copy(isPurchaseInProgress = true) }
        return try {
            val result = Purchases.sharedInstance.awaitPurchase(
                PurchaseParams.Builder(activity, targetPackage).build()
            )
            applyCustomerInfo(result.customerInfo)
            val unlocked = result.customerInfo.entitlements[ProFeatures.ENTITLEMENT_PRO_ID]?.isActive == true
            if (unlocked) PurchaseFeedback.PurchaseSuccess else PurchaseFeedback.PaymentPending
        } catch (e: PurchasesTransactionException) {
            when {
                e.userCancelled || e.error.code == PurchasesErrorCode.PurchaseCancelledError -> null
                e.error.code == PurchasesErrorCode.PaymentPendingError -> PurchaseFeedback.PaymentPending
                else -> PurchaseFeedback.Error(e.error.message)
            }
        } catch (e: PurchasesException) {
            when (e.error.code) {
                PurchasesErrorCode.PurchaseCancelledError -> null
                PurchasesErrorCode.PaymentPendingError -> PurchaseFeedback.PaymentPending
                else -> PurchaseFeedback.Error(e.error.message)
            }
        } catch (e: Exception) {
            PurchaseFeedback.Error(e.localizedMessage)
        } finally {
            _state.update { it.copy(isPurchaseInProgress = false) }
        }
    }

    override suspend fun restorePurchases(debugSimulatedPro: Boolean): PurchaseFeedback {
        if (_state.value.isPurchaseInProgress) return PurchaseFeedback.RestoreNothingFound

        if (!_state.value.isSdkConfigured) {
            if (!BuildConfig.DEBUG) {
                return PurchaseFeedback.Error()
            }
            _state.update { it.copy(isPurchaseInProgress = true) }
            delay(200)
            _state.update { it.copy(isPurchaseInProgress = false) }
            return if (debugSimulatedPro) PurchaseFeedback.RestoreSuccess else PurchaseFeedback.RestoreNothingFound
        }

        _state.update { it.copy(isPurchaseInProgress = true) }
        return try {
            val info = Purchases.sharedInstance.awaitRestore()
            applyCustomerInfo(info)
            if (info.entitlements[ProFeatures.ENTITLEMENT_PRO_ID]?.isActive == true) {
                PurchaseFeedback.RestoreSuccess
            } else {
                PurchaseFeedback.RestoreNothingFound
            }
        } catch (e: PurchasesException) {
            PurchaseFeedback.Error(e.error.message)
        } catch (e: Exception) {
            PurchaseFeedback.Error(e.localizedMessage)
        } finally {
            _state.update { it.copy(isPurchaseInProgress = false) }
        }
    }

    companion object {
        private fun createFallbackPlan(interval: BillingInterval): SubscriptionPlanOption =
            SubscriptionPlanOption(
                interval = interval,
                productId = if (interval == BillingInterval.ANNUAL) "sonnenplatz_pro_annual" else "sonnenplatz_pro_monthly",
                formattedPrice = "",
                priceAmountMicros = 0L,
                billingPeriodIso = if (interval == BillingInterval.ANNUAL) "P1Y" else "P1M",
                isDynamicPriceAvailable = false
            )

        private fun Package.toPlanOption(interval: BillingInterval): SubscriptionPlanOption {
            val option = product.defaultOption
            return SubscriptionPlanOption(
                interval = interval,
                productId = product.id,
                formattedPrice = product.price.formatted,
                priceAmountMicros = product.price.amountMicros,
                billingPeriodIso = product.period?.iso8601
                    ?: if (interval == BillingInterval.ANNUAL) "P1Y" else "P1M",
                freeTrialIsoPeriod = option?.freePhase?.billingPeriod?.iso8601,
                introOfferFormattedPrice = option?.introPhase?.price?.formatted,
                introOfferIsoPeriod = option?.introPhase?.billingPeriod?.iso8601,
                isDynamicPriceAvailable = product.price.formatted.isNotBlank()
            )
        }
    }
}
