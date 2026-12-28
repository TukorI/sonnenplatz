package com.example.data

import android.app.Activity
import com.example.domain.BillingInterval
import com.example.domain.PurchaseFeedback
import com.example.domain.SubscriptionState
import kotlinx.coroutines.flow.StateFlow

interface SubscriptionGateway {
    val state: StateFlow<SubscriptionState>
    fun initialize()
    fun refresh(forceOfferings: Boolean = false)
    suspend fun purchase(activity: Activity?, interval: BillingInterval): PurchaseFeedback?
    suspend fun restorePurchases(debugSimulatedPro: Boolean = false): PurchaseFeedback
    suspend fun resetFossUnlock() {}
}

object SubscriptionPricingMath {
    fun computeAnnualSavingsPercent(monthlyMicros: Long, annualMicros: Long): Int? {
        if (monthlyMicros <= 0L || annualMicros <= 0L) return null
        val yearlyEquivalent = monthlyMicros * 12L
        if (annualMicros >= yearlyEquivalent) return null
        val pct = (((yearlyEquivalent - annualMicros) * 100.0) / yearlyEquivalent).toInt()
        return pct.takeIf { it >= 5 }
    }
}
