package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.PaywallTrigger
import com.example.domain.PurchaseFeedback
import com.example.ui.AppTab
import com.example.ui.LocaleHelper
import com.example.ui.SonnenPlatzViewModel
import com.example.ui.components.CityPickerSheet
import com.example.ui.components.OnboardingDialog
import com.example.ui.components.ProPaywallSheet
import com.example.ui.components.SettingsSheet
import com.example.ui.components.SightingGuideSheet
import com.example.ui.screens.CameraOverlayScreen
import com.example.ui.screens.CompareScreen
import com.example.ui.screens.PraxisScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.theme.SonnenPlatzTheme

class MainActivity : ComponentActivity() {

    private val viewModel: SonnenPlatzViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrapBaseContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SonnenPlatzTheme {
                SonnenPlatzApp(
                    viewModel = viewModel,
                    onRequestRecreate = { recreate() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SonnenPlatzApp(
    viewModel: SonnenPlatzViewModel,
    onRequestRecreate: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    val feedbackMessage = when (val feedback = state.purchaseFeedback) {
        PurchaseFeedback.PurchaseSuccess -> stringResource(R.string.pro_feedback_unlocked)
        PurchaseFeedback.RestoreSuccess -> stringResource(R.string.pro_feedback_restored)
        PurchaseFeedback.RestoreNothingFound -> stringResource(R.string.pro_feedback_no_purchase)
        PurchaseFeedback.PaymentPending -> stringResource(R.string.pro_feedback_pending)
        is PurchaseFeedback.Error -> feedback.detail?.takeIf { it.isNotBlank() }
            ?: stringResource(R.string.pro_feedback_error)
        null -> null
    }

    LaunchedEffect(state.purchaseFeedback, state.showPaywallSheet, feedbackMessage) {
        val feedback = state.purchaseFeedback ?: return@LaunchedEffect
        val msg = feedbackMessage ?: return@LaunchedEffect
        // Show Snackbar when Paywall is closed, or always for success/restore
        val shouldShowSnackbar = !state.showPaywallSheet ||
            feedback == PurchaseFeedback.PurchaseSuccess ||
            feedback == PurchaseFeedback.RestoreSuccess
        if (shouldShowSnackbar) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumePurchaseFeedback()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.startSensors()
                Lifecycle.Event.ON_PAUSE -> viewModel.stopSensors()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.stopSensors()
        }
    }

    // Return to primary Scanner tab on system back when viewing secondary tabs (camera overlay handles its own back)
    BackHandler(enabled = !state.showCameraOverlay && state.activeTab != AppTab.SCANNER) {
        viewModel.selectTab(AppTab.SCANNER)
    }

    val navItems = listOf(
        Triple(AppTab.SCANNER, stringResource(R.string.tab_scanner), Pair(Icons.Rounded.Explore, Icons.Outlined.Explore)),
        Triple(AppTab.PRAXIS, stringResource(R.string.tab_praxis), Pair(Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome)),
        Triple(AppTab.COMPARE, stringResource(R.string.tab_compare), Pair(Icons.AutoMirrored.Rounded.CompareArrows, Icons.AutoMirrored.Outlined.CompareArrows))
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp
        val showTopBarCamera = maxWidth >= 420.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    navItems.forEach { (tab, label, icons) ->
                        val selected = state.activeTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(tab) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) icons.first else icons.second,
                                    contentDescription = label
                                )
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag("tab_${tab.name.lowercase()}")
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        actions = {
                            FilledTonalButton(
                                onClick = { viewModel.setShowCitySheet(true) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .widthIn(max = 112.dp)
                                    .testTag("city_picker_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = stringResource(R.string.cd_city_picker),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = state.selectedCity.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (showTopBarCamera) {
                                IconButton(
                                    onClick = { viewModel.setShowCameraOverlay(true) },
                                    modifier = Modifier.testTag("topbar_camera_ar_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CameraAlt,
                                        contentDescription = stringResource(R.string.cd_camera_ar_open)
                                    )
                                }
                            }
                            IconButton(
                                onClick = { viewModel.setShowGuideSheet(true) },
                                modifier = Modifier.testTag("guide_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                    contentDescription = stringResource(R.string.cd_guide_sheet)
                                )
                            }
                            IconButton(
                                onClick = { viewModel.setShowSettingsSheet(true) },
                                modifier = Modifier.testTag("settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = stringResource(R.string.cd_settings_sheet)
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                },
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            navItems.forEach { (tab, label, icons) ->
                                val selected = state.activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) icons.first else icons.second,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                when (state.activeTab) {
                    AppTab.SCANNER -> ScannerScreen(
                        state = state,
                        onToggleLiveSensor = viewModel::toggleLiveSensorFollowing,
                        onLockLiveReading = viewModel::lockLiveReadingNow,
                        onAzimuthChange = viewModel::setManualAzimuth,
                        onHorizonChange = viewModel::setManualHorizon,
                        onOverhangChange = viewModel::setManualOverhang,
                        onSelectSeason = viewModel::selectSeason,
                        onScrubMinute = viewModel::setScrubbedMinute,
                        onCaptureSpot = { isA -> viewModel.captureSpot(isA) },
                        onOpenCameraAr = { viewModel.setShowCameraOverlay(true) },
                        onAddSkylinePoint = viewModel::addSkylinePoint,
                        onUpdateSkylinePoint = viewModel::updateSkylinePointElevation,
                        onRemoveSkylinePoint = viewModel::removeSkylinePoint,
                        onClearSkyline = viewModel::clearSkylineProfile,
                        onDismissIntro = viewModel::dismissIntroBanner,
                        modifier = Modifier.padding(innerPadding)
                    )
                    AppTab.PRAXIS -> PraxisScreen(
                        state = state,
                        onSelectMode = viewModel::selectPraxisMode,
                        onSelectMonth = viewModel::selectMonth,
                        onUpdateSolarConfig = viewModel::updateSolarConfig,
                        onRequestAddCustomPlant = viewModel::requestAddCustomPlant,
                        onAddCustomPlant = viewModel::addCustomPlant,
                        onDeleteCustomPlant = viewModel::deleteCustomPlant,
                        onOpenSolarPaywall = { viewModel.openPaywall(PaywallTrigger.SOLAR_CALCULATOR) },
                        onConsumeReadyProAction = viewModel::consumeReadyProAction,
                        modifier = Modifier.padding(innerPadding)
                    )
                    AppTab.COMPARE -> CompareScreen(
                        state = state,
                        onCaptureSpot = { isA -> viewModel.captureSpot(isA) },
                        onClearSpot = { isA -> viewModel.clearSpot(isA) },
                        onRequestSaveSpotToVault = viewModel::requestSaveSpotToVault,
                        onSaveSpotToVault = viewModel::saveCurrentSpotToVault,
                        onDeleteSavedSpot = viewModel::deleteSavedSpot,
                        onLoadSavedSpot = viewModel::loadSavedSpotIntoComparison,
                        onRequestExportReport = viewModel::requestExportReport,
                        onRequestCustomizeReport = viewModel::requestCustomizeReport,
                        onUpdateReportCustomization = viewModel::updateReportCustomization,
                        onOpenSpotLimitPaywall = { viewModel.openPaywall(PaywallTrigger.SPOT_LIMIT) },
                        onConsumeReadyProAction = viewModel::consumeReadyProAction,
                        onOpenGuide = { viewModel.setShowGuideSheet(true) },
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }

    if (state.showCitySheet) {
        CityPickerSheet(
            selectedCity = state.selectedCity,
            customLatitude = state.customLatitude,
            customLongitude = state.customLongitude,
            onSelectCity = viewModel::selectCity,
            onLatitudeChange = viewModel::setCustomLatitude,
            onLongitudeChange = viewModel::setCustomLongitude,
            onDismiss = { viewModel.setShowCitySheet(false) }
        )
    }

    if (state.showGuideSheet) {
        SightingGuideSheet(
            onDismiss = { viewModel.setShowGuideSheet(false) }
        )
    }

    if (state.showSettingsSheet) {
        SettingsSheet(
            appLanguage = state.appLanguage,
            isProActive = state.proFeatures.isPro,
            subscriptionState = state.subscriptionState,
            debugProPreview = state.debugProPreview,
            onSelectLanguage = { tag ->
                viewModel.setAppLanguage(tag)
                if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) {
                    onRequestRecreate()
                }
            },
            onOpenPaywall = { viewModel.openPaywall(PaywallTrigger.GENERAL) },
            onRestorePurchases = viewModel::restorePurchases,
            onResetFossUnlock = viewModel::resetFossUnlock,
            onToggleDebugProPreview = viewModel::setDebugProPreview,
            onReopenOnboarding = viewModel::reopenOnboarding,
            onResetAllData = {
                val hadCustomLang = state.appLanguage != "system"
                viewModel.resetAllData()
                if (hadCustomLang && android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) {
                    onRequestRecreate()
                }
            },
            onDismiss = { viewModel.setShowSettingsSheet(false) }
        )
    }

    if (state.showPaywallSheet) {
        ProPaywallSheet(
            trigger = state.paywallTrigger,
            subscriptionState = state.subscriptionState,
            feedback = state.purchaseFeedback,
            onPurchase = viewModel::purchasePlan,
            onRestore = viewModel::restorePurchases,
            onRetryOfferings = viewModel::retryLoadOfferings,
            onDismiss = viewModel::dismissPaywall
        )
    }

    if (state.showOnboarding) {
        OnboardingDialog(onFinish = viewModel::completeOnboarding)
    }

    if (state.showCameraOverlay) {
        CameraOverlayScreen(
            state = state,
            onApplyAim = viewModel::applyCameraAim,
            onAddSkylinePoint = viewModel::addSkylinePoint,
            onClose = { viewModel.setShowCameraOverlay(false) }
        )
    }
}
