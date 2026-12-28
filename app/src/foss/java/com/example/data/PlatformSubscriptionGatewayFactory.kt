package com.example.data

import android.app.Activity
import android.content.Context
import com.example.domain.BillingInterval
import com.example.domain.PurchaseFeedback
import com.example.domain.SubscriptionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

object PlatformSubscriptionGatewayFactory {
    fun create(@Suppress("UNUSED_PARAMETER") context: Context, prefsRepo: PreferencesRepository): SubscriptionGateway =
        FossSubscriptionRepository(prefsRepo)
}

/**
 * 100% offline, Google-Play-Billing-free one-time local unlock for F-Droid builds (`-PfossBuild=true`).
 * Persists permanent Pro unlock locally in DataStore with zero network calls and zero proprietary SDKs.
 */
class FossSubscriptionRepository(
    private val prefsRepo: PreferencesRepository
) : SubscriptionGateway {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(
        SubscriptionState(
            isProEntitled = false,
            isFossDistribution = true,
            isSdkConfigured = false
        )
    )
    override val state: StateFlow<SubscriptionState> = _state.asStateFlow()

    private var initialized = false

    override fun initialize() {
        if (initialized) return
        initialized = true
        scope.launch {
            prefsRepo.preferences.collect { prefs ->
                _state.update {
                    it.copy(
                        isProEntitled = prefs.fossProUnlocked,
                        isFossDistribution = true,
                        isSdkConfigured = false
                    )
                }
            }
        }
    }

    override fun refresh(forceOfferings: Boolean) {
        scope.launch {
            val unlocked = prefsRepo.preferences.first().fossProUnlocked
            _state.update {
                it.copy(
                    isProEntitled = unlocked,
                    isFossDistribution = true,
                    isSdkConfigured = false
                )
            }
        }
    }

    override suspend fun purchase(activity: Activity?, interval: BillingInterval): PurchaseFeedback? {
        if (_state.value.isPurchaseInProgress) return null
        _state.update { it.copy(isPurchaseInProgress = true) }
        return try {
            prefsRepo.saveFossProUnlocked(true)
            _state.update {
                it.copy(
                    isProEntitled = true,
                    isFossDistribution = true,
                    isPurchaseInProgress = false
                )
            }
            PurchaseFeedback.PurchaseSuccess
        } finally {
            _state.update { it.copy(isPurchaseInProgress = false) }
        }
    }

    override suspend fun restorePurchases(debugSimulatedPro: Boolean): PurchaseFeedback {
        val unlocked = prefsRepo.preferences.first().fossProUnlocked
        _state.update { it.copy(isProEntitled = unlocked, isFossDistribution = true) }
        return if (unlocked) PurchaseFeedback.RestoreSuccess else PurchaseFeedback.RestoreNothingFound
    }

    override suspend fun resetFossUnlock() {
        prefsRepo.saveFossProUnlocked(false)
        _state.update { it.copy(isProEntitled = false, isFossDistribution = true) }
    }
}
