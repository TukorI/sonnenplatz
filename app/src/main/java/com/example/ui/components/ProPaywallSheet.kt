package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SolarPower
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.BuildConfig
import com.example.R
import com.example.domain.BillingInterval
import com.example.domain.PaywallTrigger
import com.example.domain.PurchaseFeedback
import com.example.domain.SubscriptionPlanOption
import com.example.domain.SubscriptionState

private const val URL_PRIVACY = "https://github.com/TukorI/sonnenplatz/blob/main/PRIVACY.md"
private const val URL_TERMS = "https://github.com/TukorI/sonnenplatz/blob/main/TERMS.md"
private const val URL_FOSS_DONATE = "https://buymeacoffee.com/tukori"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProPaywallSheet(
    trigger: PaywallTrigger,
    subscriptionState: SubscriptionState,
    feedback: PurchaseFeedback?,
    onPurchase: (Activity?, BillingInterval) -> Unit,
    onRestore: () -> Unit,
    onRetryOfferings: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var selectedInterval by remember { mutableStateOf(BillingInterval.ANNUAL) }

    val selectedPlan = subscriptionState.planFor(selectedInterval)
    val selectedTrialLabel = formatIsoPeriod(selectedPlan?.freeTrialIsoPeriod)
    val isInProgress = subscriptionState.isPurchaseInProgress
    val isFossMode = subscriptionState.isFossDistribution

    val subtitleRes = when (trigger) {
        PaywallTrigger.SPOT_LIMIT -> R.string.paywall_subtitle_spot_limit
        PaywallTrigger.REPORT_EXPORT -> R.string.paywall_subtitle_export
        PaywallTrigger.CUSTOM_PLANT -> R.string.paywall_subtitle_plant
        PaywallTrigger.SOLAR_CALCULATOR -> R.string.paywall_subtitle_solar
        PaywallTrigger.GENERAL -> R.string.paywall_subtitle_general
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isInProgress) onDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("pro_paywall_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.paywall_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = stringResource(if (isFossMode) R.string.foss_badge else R.string.paywall_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = stringResource(subtitleRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    enabled = !isInProgress,
                    modifier = Modifier.testTag("paywall_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.paywall_close_cd)
                    )
                }
            }

            // Top 3 Pro Benefits
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PaywallBenefitRow(
                        icon = Icons.Rounded.BookmarkAdded,
                        title = stringResource(R.string.paywall_benefit_1_title),
                        body = stringResource(R.string.paywall_benefit_1_body)
                    )
                    PaywallBenefitRow(
                        icon = Icons.Rounded.PictureAsPdf,
                        title = stringResource(R.string.paywall_benefit_2_title),
                        body = stringResource(R.string.paywall_benefit_2_body)
                    )
                    PaywallBenefitRow(
                        icon = Icons.Rounded.SolarPower,
                        title = stringResource(R.string.paywall_benefit_3_title),
                        body = stringResource(R.string.paywall_benefit_3_body)
                    )
                }
            }

            // Subscription Options (Play Billing) OR F-Droid One-Time Unlock Card
            if (isFossMode) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("paywall_foss_unlock_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.foss_unlock_card_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = stringResource(R.string.foss_unlock_price_free),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.foss_unlock_card_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (BuildConfig.FOSS_BUILD) {
                            Spacer(modifier = Modifier.height(4.dp))
                            FilledTonalButton(
                                onClick = { openExternalUrl(context, URL_FOSS_DONATE) },
                                enabled = !isInProgress,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("paywall_foss_support_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Coffee,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.foss_support_button))
                            }
                        }
                    }
                }
            } else if (subscriptionState.isLoadingOfferings && !subscriptionState.hasDynamicPlans) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.paywall_price_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                PlanOptionCard(
                    title = stringResource(R.string.paywall_plan_annual),
                    periodLabel = stringResource(R.string.paywall_plan_period_year),
                    plan = subscriptionState.annualPlan,
                    badgeText = subscriptionState.annualSavingsPercent
                        ?.let { stringResource(R.string.paywall_plan_save_badge, it) }
                        ?: stringResource(R.string.paywall_plan_popular_badge),
                    isSdkConfigured = subscriptionState.isSdkConfigured,
                    selected = selectedInterval == BillingInterval.ANNUAL,
                    enabled = !isInProgress,
                    onClick = { selectedInterval = BillingInterval.ANNUAL },
                    modifier = Modifier.testTag("paywall_plan_annual")
                )

                PlanOptionCard(
                    title = stringResource(R.string.paywall_plan_monthly),
                    periodLabel = stringResource(R.string.paywall_plan_period_month),
                    plan = subscriptionState.monthlyPlan,
                    badgeText = null,
                    isSdkConfigured = subscriptionState.isSdkConfigured,
                    selected = selectedInterval == BillingInterval.MONTHLY,
                    enabled = !isInProgress,
                    onClick = { selectedInterval = BillingInterval.MONTHLY },
                    modifier = Modifier.testTag("paywall_plan_monthly")
                )

                if (subscriptionState.isSdkConfigured && subscriptionState.offeringsLoadFailed) {
                    OutlinedButton(
                        onClick = onRetryOfferings,
                        enabled = !isInProgress,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("paywall_retry_offerings_button")
                    ) {
                        Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.paywall_retry_offerings))
                    }
                }
            }

            // Inline Feedback Banner (Pending, Restore not found, Error)
            if (feedback != null && feedback != PurchaseFeedback.PurchaseSuccess && feedback != PurchaseFeedback.RestoreSuccess) {
                val (msgText, containerColor, contentColor) = when (feedback) {
                    PurchaseFeedback.PaymentPending -> Triple(
                        stringResource(R.string.pro_feedback_pending),
                        MaterialTheme.colorScheme.secondaryContainer,
                        MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    PurchaseFeedback.RestoreNothingFound -> Triple(
                        stringResource(R.string.pro_feedback_no_purchase),
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                        MaterialTheme.colorScheme.onSurface
                    )
                    is PurchaseFeedback.Error -> Triple(
                        feedback.detail?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.pro_feedback_error),
                        MaterialTheme.colorScheme.errorContainer,
                        MaterialTheme.colorScheme.onErrorContainer
                    )
                    PurchaseFeedback.PurchaseSuccess, PurchaseFeedback.RestoreSuccess -> Triple(
                        "",
                        MaterialTheme.colorScheme.surfaceContainer,
                        MaterialTheme.colorScheme.onSurface
                    )
                }
                if (msgText.isNotEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = containerColor
                    ) {
                        Text(
                            text = msgText,
                            style = MaterialTheme.typography.bodySmall,
                            color = contentColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        )
                    }
                }
            }

            // Primary CTA
            val canPurchase = !isInProgress && (
                isFossMode ||
                    (subscriptionState.isSdkConfigured && selectedPlan?.isDynamicPriceAvailable == true) ||
                    (!subscriptionState.isSdkConfigured && BuildConfig.DEBUG)
                )

            val ctaLabel = when {
                isFossMode ->
                    stringResource(R.string.foss_unlock_cta)
                !subscriptionState.isSdkConfigured && BuildConfig.DEBUG ->
                    stringResource(R.string.paywall_cta_test_mode)
                selectedTrialLabel != null ->
                    stringResource(R.string.paywall_cta_trial, selectedTrialLabel)
                selectedInterval == BillingInterval.ANNUAL ->
                    stringResource(R.string.paywall_cta_annual)
                else ->
                    stringResource(R.string.paywall_cta_monthly)
            }

            Button(
                onClick = { onPurchase(activity, selectedInterval) },
                enabled = canPurchase,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("paywall_purchase_button")
            ) {
                if (isInProgress) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(text = ctaLabel, style = MaterialTheme.typography.titleSmall)
            }

            // Restore Purchases (Play Billing only)
            if (!isFossMode) {
                TextButton(
                    onClick = onRestore,
                    enabled = !isInProgress,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("paywall_restore_button")
                ) {
                    Text(stringResource(R.string.paywall_restore_button))
                }
            }

            // Legal note + Privacy / Terms links
            Text(
                text = when {
                    isFossMode -> stringResource(R.string.foss_legal_note)
                    selectedTrialLabel != null -> stringResource(R.string.paywall_legal_trial_note)
                    else -> stringResource(R.string.paywall_legal_note)
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { openExternalUrl(context, URL_PRIVACY) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("paywall_privacy_link")
                ) {
                    Text(
                        text = stringResource(R.string.paywall_link_privacy),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                Text(
                    text = "·",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(
                    onClick = { openExternalUrl(context, URL_TERMS) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("paywall_terms_link")
                ) {
                    Text(
                        text = stringResource(R.string.paywall_link_terms),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun PaywallBenefitRow(
    icon: ImageVector,
    title: String,
    body: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PlanOptionCard(
    title: String,
    periodLabel: String,
    plan: SubscriptionPlanOption?,
    badgeText: String?,
    isSdkConfigured: Boolean,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trialLabel = formatIsoPeriod(plan?.freeTrialIsoPeriod)
    val introPrice = plan?.introOfferFormattedPrice
    val introPeriod = formatIsoPeriod(plan?.introOfferIsoPeriod)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clip(MaterialTheme.shapes.large)
            .clickable(enabled = enabled, onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!badgeText.isNullOrBlank()) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    when {
                        trialLabel != null -> Text(
                            text = stringResource(R.string.paywall_plan_trial_badge, trialLabel),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        introPrice != null && introPeriod != null -> Text(
                            text = stringResource(R.string.paywall_plan_intro_badge, introPrice, introPeriod),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (plan?.isDynamicPriceAvailable != true) {
                        Text(
                            text = if (!isSdkConfigured && BuildConfig.DEBUG) {
                                stringResource(R.string.paywall_price_test_mode)
                            } else {
                                stringResource(R.string.paywall_price_unavailable)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (plan?.isDynamicPriceAvailable == true) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = plan.formattedPrice,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = periodLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun formatIsoPeriod(iso: String?): String? {
    if (iso.isNullOrBlank()) return null
    val match = Regex("^P(\\d+)([DWMY])$", RegexOption.IGNORE_CASE).matchEntire(iso.trim()) ?: return null
    val count = match.groupValues[1].toIntOrNull() ?: return null
    return when (match.groupValues[2].uppercase()) {
        "D" -> if (count == 1) stringResource(R.string.paywall_period_one_day) else stringResource(R.string.paywall_period_days, count)
        "W" -> if (count == 1) stringResource(R.string.paywall_period_one_week) else stringResource(R.string.paywall_period_weeks, count)
        "M" -> if (count == 1) stringResource(R.string.paywall_period_one_month) else stringResource(R.string.paywall_period_months, count)
        "Y" -> if (count == 1) stringResource(R.string.paywall_period_one_year) else stringResource(R.string.paywall_period_years, count)
        else -> null
    }
}

internal fun openExternalUrl(context: Context, url: String) {
    if (!url.startsWith("https://")) return
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    }
}

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
