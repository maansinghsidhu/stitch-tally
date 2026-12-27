package io.appfactory.stitchtally.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.appfactory.stitchtally.domain.model.ThemePreference
import io.appfactory.stitchtally.ui.screens.auth.AuthScreen
import io.appfactory.stitchtally.ui.screens.counter.CounterScreen
import io.appfactory.stitchtally.ui.screens.counter.CounterUiFlag
import io.appfactory.stitchtally.ui.screens.counter.CounterUiState
import io.appfactory.stitchtally.ui.screens.counter.CounterViewModel
import io.appfactory.stitchtally.ui.screens.settings.AtelierSettingsUiState
import io.appfactory.stitchtally.ui.screens.settings.AtelierSettingsViewModel
import io.appfactory.stitchtally.ui.screens.settings.AuthAction
import io.appfactory.stitchtally.ui.screens.settings.BillingUiAction
import io.appfactory.stitchtally.ui.screens.settings.DataExportAction
import io.appfactory.stitchtally.ui.screens.settings.LegalDocumentDialog
import io.appfactory.stitchtally.ui.screens.settings.LegalDocumentType
import io.appfactory.stitchtally.ui.screens.settings.SettingsScreen
import io.appfactory.stitchtally.ui.screens.stash.YarnStashScreen
import io.appfactory.stitchtally.ui.screens.subscription.SubscriptionScreen
import io.appfactory.stitchtally.ui.screens.tools.ToolsScreen
import io.appfactory.stitchtally.ui.screens.tools.ToolsUiState
import io.appfactory.stitchtally.ui.screens.tools.ToolsViewModel
import io.appfactory.stitchtally.ui.theme.StitchTallyTheme

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppRoot(
    requestedTab: String? = null,
    requestedTabEventId: Int = 0,
    onDarkThemeChanged: (Boolean) -> Unit = {},
    onKeepScreenAwakeChanged: (Boolean) -> Unit = {},
    onVolumeKeyStateChanged: (Boolean, Boolean) -> Unit = { _, _ -> },
    volumeStepEvents: Int = 0,
    lastVolumeDelta: Int = 0,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val counterVm: CounterViewModel = viewModel(factory = CounterViewModel.factory(context))
    val toolsVm: ToolsViewModel = viewModel(factory = ToolsViewModel.factory(context))
    val settingsVm: AtelierSettingsViewModel = viewModel(factory = AtelierSettingsViewModel.factory(context))

    val counterState by counterVm.uiState.collectAsStateWithLifecycle()
    val toolsState by toolsVm.uiState.collectAsStateWithLifecycle()
    val settingsState by settingsVm.uiState.collectAsStateWithLifecycle()

    var currentDestination by rememberSaveable { mutableStateOf(StitchDestination.COUNTER) }
    var modalRoute by rememberSaveable { mutableStateOf(AtelierModalRoute.NONE) }
    var activeLegalDoc by rememberSaveable { mutableStateOf<LegalDocumentType?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    val darkTheme =
        when (settingsState.preferences.themePreference) {
            ThemePreference.SYSTEM -> isSystemInDarkTheme()
            ThemePreference.LIGHT -> false
            ThemePreference.DARK -> true
        }

    BackHandler(enabled = modalRoute != AtelierModalRoute.NONE) {
        modalRoute = AtelierModalRoute.NONE
    }

    EntitlementRefreshEffect(modalRoute = modalRoute, settingsVm = settingsVm)

    val volumeControlsActive =
        settingsState.preferences.volumeKeyCounting &&
            currentDestination == StitchDestination.COUNTER &&
            modalRoute == AtelierModalRoute.NONE

    AppRootSideEffects(
        requestedTab = requestedTab,
        requestedTabEventId = requestedTabEventId,
        darkTheme = darkTheme,
        volumeControlsActive = volumeControlsActive,
        volumeEnabled = settingsState.preferences.volumeKeyCounting,
        counterState = counterState,
        settingsState = settingsState,
        modalRoute = modalRoute,
        volumeStepEvents = volumeStepEvents,
        lastVolumeDelta = lastVolumeDelta,
        snackbarHostState = snackbarHostState,
        onDestinationChange = {
            currentDestination = it
            modalRoute = AtelierModalRoute.NONE
        },
        onCloseAuthModal = { modalRoute = AtelierModalRoute.NONE },
        onDarkThemeChanged = onDarkThemeChanged,
        onKeepScreenAwakeChanged = onKeepScreenAwakeChanged,
        onVolumeKeyStateChanged = onVolumeKeyStateChanged,
        onStepVolume = counterVm::stepPrimaryRow,
        onClearCounterToast = { counterVm.handleUiFlag(CounterUiFlag.DISMISS_BANNER) },
        onClearSettingsStatus = { settingsVm.updateStatusMessage(null) },
    )

    StitchTallyTheme(darkTheme = darkTheme, dynamicColor = settingsState.preferences.useDynamicColor) {
        AppRootScaffold(
            modifier = modifier,
            currentDestination = currentDestination,
            modalRoute = modalRoute,
            activeLegalDoc = activeLegalDoc,
            counterState = counterState,
            toolsState = toolsState,
            settingsState = settingsState,
            counterVm = counterVm,
            toolsVm = toolsVm,
            settingsVm = settingsVm,
            snackbarHostState = snackbarHostState,
            onSelectDestination = { currentDestination = it },
            onSetModalRoute = { modalRoute = it },
            onSetLegalDoc = { activeLegalDoc = it },
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun AppRootScaffold(
    modifier: Modifier,
    currentDestination: StitchDestination,
    modalRoute: AtelierModalRoute,
    activeLegalDoc: LegalDocumentType?,
    counterState: CounterUiState,
    toolsState: ToolsUiState,
    settingsState: AtelierSettingsUiState,
    counterVm: CounterViewModel,
    toolsVm: ToolsViewModel,
    settingsVm: AtelierSettingsViewModel,
    snackbarHostState: SnackbarHostState,
    onSelectDestination: (StitchDestination) -> Unit,
    onSetModalRoute: (AtelierModalRoute) -> Unit,
    onSetLegalDoc: (LegalDocumentType?) -> Unit,
) {
    Box(modifier = modifier.fillMaxSize().semantics { testTagsAsResourceId = true }) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (modalRoute == AtelierModalRoute.NONE) {
                    StitchBottomBar(
                        current = currentDestination,
                        onSelect = onSelectDestination,
                    )
                }
            },
        ) { innerPadding ->
            when (modalRoute) {
                AtelierModalRoute.NONE -> {
                    val hostModifier =
                        Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding)
                            .imePadding()
                    StitchDestinationHost(
                        destination = currentDestination,
                        counterState = counterState,
                        toolsState = toolsState,
                        settingsState = settingsState,
                        counterVm = counterVm,
                        toolsVm = toolsVm,
                        settingsVm = settingsVm,
                        onOpenAuth = {
                            settingsVm.handleAuthAction(AuthAction.ClearAuthMessages)
                            onSetModalRoute(AtelierModalRoute.AUTH)
                        },
                        onOpenSubscription = { onSetModalRoute(AtelierModalRoute.SUBSCRIPTION) },
                        onOpenLegal = onSetLegalDoc,
                        onShowStatus = settingsVm::updateStatusMessage,
                        modifier = hostModifier,
                    )
                }
                AtelierModalRoute.AUTH, AtelierModalRoute.SUBSCRIPTION ->
                    AtelierModalOverlay(
                        modalRoute = modalRoute,
                        settingsState = settingsState,
                        settingsVm = settingsVm,
                        onSetModalRoute = onSetModalRoute,
                        onSetLegalDoc = onSetLegalDoc,
                    )
            }
        }
        activeLegalDoc?.let { doc ->
            LegalDocumentDialog(
                type = doc,
                onDismiss = { onSetLegalDoc(null) },
                onShowStatus = settingsVm::updateStatusMessage,
            )
        }
    }
}

@Composable
private fun AtelierModalOverlay(
    modalRoute: AtelierModalRoute,
    settingsState: AtelierSettingsUiState,
    settingsVm: AtelierSettingsViewModel,
    onSetModalRoute: (AtelierModalRoute) -> Unit,
    onSetLegalDoc: (LegalDocumentType?) -> Unit,
) {
    when (modalRoute) {
        AtelierModalRoute.NONE -> Unit
        AtelierModalRoute.AUTH ->
            AuthScreen(
                supportsCloudAuth = settingsState.supportsCloudAuth,
                authFlags = settingsState.authFlags,
                onAuthAction = settingsVm::handleAuthAction,
                onDismissOffline = { onSetModalRoute(AtelierModalRoute.NONE) },
            )
        AtelierModalRoute.SUBSCRIPTION ->
            SubscriptionScreen(
                tier = settingsState.tier,
                isBillingLive = settingsState.isBillingLive,
                selectedPlan = settingsState.selectedPlan,
                billingCatalog = settingsState.billingCatalog,
                onSelectPlan = { settingsVm.onBillingAction(BillingUiAction.SelectPlan(it)) },
                onPurchasePlan = { plan, activity ->
                    settingsVm.onBillingAction(BillingUiAction.PurchasePlan(plan, activity))
                },
                onTogglePro = { settingsVm.onBillingAction(BillingUiAction.ToggleProPreview(it)) },
                onRestorePurchases = settingsVm::restorePurchases,
                onOpenPrivacy = { onSetLegalDoc(LegalDocumentType.PRIVACY_POLICY) },
                onOpenTerms = { onSetLegalDoc(LegalDocumentType.TERMS_OF_SERVICE) },
                onBack = { onSetModalRoute(AtelierModalRoute.NONE) },
            )
    }
}

@Composable
private fun EntitlementRefreshEffect(
    modalRoute: AtelierModalRoute,
    settingsVm: AtelierSettingsViewModel,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, settingsVm) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    settingsVm.onBillingAction(BillingUiAction.RefreshEntitlements)
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(modalRoute) {
        if (modalRoute == AtelierModalRoute.SUBSCRIPTION) {
            settingsVm.onBillingAction(BillingUiAction.RefreshEntitlements)
        }
    }
}

@Composable
private fun AppRootSideEffects(
    requestedTab: String?,
    requestedTabEventId: Int,
    darkTheme: Boolean,
    volumeControlsActive: Boolean,
    volumeEnabled: Boolean,
    counterState: CounterUiState,
    settingsState: AtelierSettingsUiState,
    modalRoute: AtelierModalRoute,
    volumeStepEvents: Int,
    lastVolumeDelta: Int,
    snackbarHostState: SnackbarHostState,
    onDestinationChange: (StitchDestination) -> Unit,
    onCloseAuthModal: () -> Unit,
    onDarkThemeChanged: (Boolean) -> Unit,
    onKeepScreenAwakeChanged: (Boolean) -> Unit,
    onVolumeKeyStateChanged: (Boolean, Boolean) -> Unit,
    onStepVolume: (Int) -> Unit,
    onClearCounterToast: () -> Unit,
    onClearSettingsStatus: () -> Unit,
) {
    var lastHandledAuthEvent by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(settingsState.authFlags.authCompletedEvent) {
        val evt = settingsState.authFlags.authCompletedEvent
        if (evt > lastHandledAuthEvent) {
            lastHandledAuthEvent = evt
            if (modalRoute == AtelierModalRoute.AUTH) onCloseAuthModal()
        }
    }
    LaunchedEffect(requestedTabEventId) {
        if (requestedTabEventId > 0 && requestedTab != null) {
            StitchDestination.entries.firstOrNull { it.route == requestedTab }?.let(onDestinationChange)
        }
    }
    LaunchedEffect(darkTheme) {
        onDarkThemeChanged(darkTheme)
    }
    LaunchedEffect(settingsState.preferences.keepScreenAwake) {
        onKeepScreenAwakeChanged(settingsState.preferences.keepScreenAwake)
    }
    LaunchedEffect(volumeEnabled, volumeControlsActive) {
        onVolumeKeyStateChanged(volumeEnabled, volumeControlsActive)
    }
    LaunchedEffect(volumeStepEvents) {
        if (volumeStepEvents > 0 && lastVolumeDelta != 0) onStepVolume(lastVolumeDelta)
    }
    LaunchedEffect(counterState.toastMessage) {
        counterState.toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            onClearCounterToast()
        }
    }
    LaunchedEffect(settingsState.statusMessage) {
        settingsState.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            onClearSettingsStatus()
        }
    }
}

@Composable
private fun StitchBottomBar(current: StitchDestination, onSelect: (StitchDestination) -> Unit) {
    NavigationBar {
        StitchDestination.entries.forEach { dest ->
            val label = stringResource(dest.labelRes)
            NavigationBarItem(
                selected = current == dest,
                onClick = { onSelect(dest) },
                icon = { Icon(dest.icon, contentDescription = label) },
                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag(dest.testTag),
            )
        }
    }
}

@Composable
private fun StitchDestinationHost(
    destination: StitchDestination,
    counterState: CounterUiState,
    toolsState: ToolsUiState,
    settingsState: AtelierSettingsUiState,
    counterVm: CounterViewModel,
    toolsVm: ToolsViewModel,
    settingsVm: AtelierSettingsViewModel,
    onOpenAuth: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenLegal: (LegalDocumentType) -> Unit,
    onShowStatus: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    when (destination) {
        StitchDestination.COUNTER ->
            CounterScreen(
                state = counterState,
                onSelectProject = counterVm::selectProject,
                onCreateProject = counterVm::createProject,
                onDeleteActiveProject = { counterVm.handleUiFlag(CounterUiFlag.DELETE_ACTIVE_PROJECT) },
                onStepRow = counterVm::stepPrimaryRow,
                onUndo = counterVm::undoLastRowStep,
                onAddLinkedCounter = counterVm::addLinkedCounter,
                onMutateLinkedCounter = counterVm::mutateLinkedCounter,
                onAddMilestone = counterVm::addMilestone,
                onUpdateMilestone = counterVm::updateMilestone,
                onUiFlag = counterVm::handleUiFlag,
                onEnableProPreview = onOpenSubscription,
                modifier = modifier,
            )
        StitchDestination.TOOLS ->
            ToolsScreen(
                state = toolsState,
                onUpdateSpacing = toolsVm::updateSpacing,
                onUpdateForm = toolsVm::updateForm,
                onAskAiShaping = toolsVm::requestAiShapingAdvice,
                onAskAiYarnSub = toolsVm::requestAiYarnSubAdvice,
                onEnableProPreview = onOpenSubscription,
                modifier = modifier,
            )
        StitchDestination.STASH ->
            YarnStashScreen(
                state = settingsState,
                onAddSkein = settingsVm::addYarnSkein,
                onMutateSkein = settingsVm::mutateSkein,
                onExportPdfCard = { settingsVm.handleExportAction(DataExportAction.ExportPdfCard(context)) },
                onEnableProPreview = onOpenSubscription,
                modifier = modifier,
            )
        StitchDestination.SETTINGS ->
            SettingsScreen(
                state = settingsState,
                onToggleProPreview = { settingsVm.onBillingAction(BillingUiAction.ToggleProPreview(it)) },
                onPreferenceAction = settingsVm::updatePreference,
                onAuthAction = settingsVm::handleAuthAction,
                onOpenAuth = onOpenAuth,
                onOpenSubscription = onOpenSubscription,
                onExportJson = { settingsVm.handleExportAction(DataExportAction.ExportJson(context)) },
                onImportJson = { uri -> settingsVm.handleExportAction(DataExportAction.ImportJson(context, uri)) },
                onExportPdf = { settingsVm.handleExportAction(DataExportAction.ExportPdfCard(context)) },
                onClearCache = { settingsVm.handleExportAction(DataExportAction.ClearCache(context)) },
                onOpenLegal = onOpenLegal,
                onShowStatus = onShowStatus,
                modifier = modifier,
            )
    }
}
