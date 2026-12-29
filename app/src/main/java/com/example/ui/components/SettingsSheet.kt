package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.BuildConfig
import com.example.R
import com.example.domain.SubscriptionState
import java.text.DateFormat
import java.util.Date

private const val PLAY_SUBSCRIPTIONS_URL = "https://play.google.com/store/account/subscriptions"
private const val FOSS_DONATE_URL = "https://buymeacoffee.com/tukori"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    appLanguage: String,
    isProActive: Boolean,
    subscriptionState: SubscriptionState,
    debugProPreview: Boolean,
    onSelectLanguage: (String) -> Unit,
    onOpenPaywall: () -> Unit,
    onRestorePurchases: () -> Unit,
    onResetFossUnlock: () -> Unit = {},
    onToggleDebugProPreview: (Boolean) -> Unit,
    onReopenOnboarding: () -> Unit,
    onResetAllData: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    var showResetConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            // SonnenPlatz Pro Status Card
            Surface(
                shape = MaterialTheme.shapes.large,
                color = if (isProActive) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                if (isProActive) {
                                    R.string.settings_pro_card_title_active
                                } else {
                                    R.string.settings_pro_card_title_free
                                }
                            ),
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    val proSubtitle = if (isProActive) {
                        val expMillis = subscriptionState.expirationDateMillis
                        if (expMillis != null) {
                            val formattedDate = remember(expMillis) {
                                DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(expMillis))
                            }
                            if (subscriptionState.willRenew) {
                                stringResource(R.string.settings_pro_card_renews, formattedDate)
                            } else {
                                stringResource(R.string.settings_pro_card_expires, formattedDate)
                            }
                        } else {
                            stringResource(R.string.settings_pro_card_active_local)
                        }
                    } else {
                        stringResource(R.string.settings_pro_card_body_free)
                    }
                    Text(
                        text = proSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (subscriptionState.isFossDistribution) {
                            if (isProActive) {
                                OutlinedButton(
                                    onClick = onResetFossUnlock,
                                    modifier = Modifier.testTag("settings_foss_relock_button")
                                ) {
                                    Text(stringResource(R.string.settings_foss_relock_button))
                                }
                            } else {
                                FilledTonalButton(
                                    onClick = onOpenPaywall,
                                    modifier = Modifier.testTag("settings_open_paywall_button")
                                ) {
                                    Text(stringResource(R.string.settings_foss_upgrade_button))
                                }
                            }
                            if (BuildConfig.FOSS_BUILD) {
                                TextButton(
                                    onClick = { openExternalUrl(context, FOSS_DONATE_URL) },
                                    modifier = Modifier.testTag("settings_foss_support_button")
                                ) {
                                    Text(stringResource(R.string.settings_foss_support_button))
                                }
                            }
                        } else {
                            if (isProActive) {
                                OutlinedButton(
                                    onClick = {
                                        val url = subscriptionState.managementUrl ?: PLAY_SUBSCRIPTIONS_URL
                                        openExternalUrl(context, url)
                                    },
                                    modifier = Modifier.testTag("settings_manage_subscription_button")
                                ) {
                                    Text(stringResource(R.string.settings_pro_manage_button))
                                }
                            } else {
                                FilledTonalButton(
                                    onClick = onOpenPaywall,
                                    modifier = Modifier.testTag("settings_open_paywall_button")
                                ) {
                                    Text(stringResource(R.string.settings_pro_upgrade_button))
                                }
                            }
                            TextButton(
                                onClick = onRestorePurchases,
                                modifier = Modifier.testTag("settings_restore_purchases_button")
                            ) {
                                Text(stringResource(R.string.paywall_restore_button))
                            }
                        }
                    }
                }
            }

            // Language Switcher
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_language_title),
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "system" to R.string.settings_lang_system,
                            "de" to R.string.settings_lang_de,
                            "en" to R.string.settings_lang_en
                        ).forEach { (tag, labelRes) ->
                            FilterChip(
                                selected = appLanguage == tag,
                                onClick = { onSelectLanguage(tag) },
                                label = { Text(stringResource(labelRes)) },
                                modifier = Modifier.testTag("settings_lang_$tag")
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.settings_language_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Debug-only preview switch & paywall tester before Play Console linking
            if (BuildConfig.DEBUG && !subscriptionState.isFossDistribution) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Science,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = stringResource(R.string.settings_debug_pro_title),
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_debug_pro_body),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = debugProPreview,
                                onCheckedChange = onToggleDebugProPreview,
                                modifier = Modifier.testTag("settings_debug_pro_switch")
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenPaywall,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_debug_open_paywall_button")
                        ) {
                            Text(stringResource(R.string.settings_debug_open_paywall))
                        }
                    }
                }
            }

            // Info & Actions
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TextButton(
                        onClick = onReopenOnboarding,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp)
                            .testTag("settings_reopen_onboarding")
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.settings_show_onboarding),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp))
                    TextButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        "https://github.com/TukorI/sonnenplatz/blob/main/PRIVACY.md".toUri()
                                    )
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp)
                            .testTag("settings_privacy_link")
                    ) {
                        Icon(imageVector = Icons.Rounded.Policy, contentDescription = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.settings_privacy_link),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp))
                    TextButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        "https://github.com/TukorI/sonnenplatz/issues".toUri()
                                    )
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp)
                            .testTag("settings_issues_link")
                    ) {
                        Icon(imageVector = Icons.Rounded.BugReport, contentDescription = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.settings_feedback_link),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Text(
                text = stringResource(
                    if (subscriptionState.isFossDistribution) {
                        R.string.settings_external_link_note_foss
                    } else {
                        R.string.settings_external_link_note
                    }
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedButton(
                onClick = { showResetConfirm = true },
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_reset_data_button")
            ) {
                Icon(imageVector = Icons.Rounded.DeleteForever, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.settings_reset_button))
            }

            Text(
                text = stringResource(
                    if (BuildConfig.FOSS_BUILD) {
                        R.string.settings_version_footer_foss
                    } else {
                        R.string.settings_version_footer
                    },
                    BuildConfig.VERSION_NAME,
                    BuildConfig.VERSION_CODE
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(modifier = Modifier.height(2.dp))
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(stringResource(R.string.settings_reset_confirm_title)) },
            text = { Text(stringResource(R.string.settings_reset_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onResetAllData()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("settings_reset_confirm_yes")
                ) {
                    Text(
                        stringResource(R.string.settings_reset_confirm_action),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(stringResource(R.string.camera_perm_cancel))
                }
            }
        )
    }
}
