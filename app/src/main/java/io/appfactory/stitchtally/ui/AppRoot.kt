package io.appfactory.stitchtally.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.appfactory.stitchtally.domain.model.ThemePreference
import io.appfactory.stitchtally.ui.screens.counter.CounterScreen
import io.appfactory.stitchtally.ui.screens.counter.CounterUiFlag
import io.appfactory.stitchtally.ui.screens.counter.CounterUiState
import io.appfactory.stitchtally.ui.screens.counter.CounterViewModel
import io.appfactory.stitchtally.ui.screens.settings.AtelierSettingsUiState
import io.appfactory.stitchtally.ui.screens.settings.AtelierSettingsViewModel
import io.appfactory.stitchtally.ui.screens.settings.SettingsScreen
import io.appfactory.stitchtally.ui.screens.stash.YarnStashScreen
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
    val snackbarHostState = remember { SnackbarHostState() }

    val darkTheme =
        when (settingsState.preferences.themePreference) {
            ThemePreference.SYSTEM -> isSystemInDarkTheme()
            ThemePreference.LIGHT -> false
            ThemePreference.DARK -> true
        }

    AppRootSideEffects(
        requestedTab = requestedTab,
        requestedTabEventId = requestedTabEventId,
        darkTheme = darkTheme,
        currentDestination = currentDestination,
        counterState = counterState,
        settingsState = settingsState,
        volumeStepEvents = volumeStepEvents,
        lastVolumeDelta = lastVolumeDelta,
        snackbarHostState = snackbarHostState,
        onDestinationChange = { currentDestination = it },
        onDarkThemeChanged = onDarkThemeChanged,
        onKeepScreenAwakeChanged = onKeepScreenAwakeChanged,
        onVolumeKeyStateChanged = onVolumeKeyStateChanged,
        onStepVolume = counterVm::stepPrimaryRow,
        onClearCounterToast = { counterVm.handleUiFlag(CounterUiFlag.DISMISS_BANNER) },
        onClearSettingsStatus = settingsVm::clearStatusMessage,
    )

    StitchTallyTheme(
        darkTheme = darkTheme,
        dynamicColor = settingsState.preferences.useDynamicColor,
    ) {
        Scaffold(
            modifier = modifier.fillMaxSize().semantics { testTagsAsResourceId = true },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                StitchBottomBar(
                    current = currentDestination,
                    onSelect = { currentDestination = it },
                )
            },
        ) { innerPadding ->
            StitchDestinationHost(
                destination = currentDestination,
                counterState = counterState,
                toolsState = toolsState,
                settingsState = settingsState,
                counterVm = counterVm,
                toolsVm = toolsVm,
                settingsVm = settingsVm,
                modifier = Modifier.fillMaxSize().padding(innerPadding),
            )
        }
    }
}

@Composable
private fun AppRootSideEffects(
    requestedTab: String?,
    requestedTabEventId: Int,
    darkTheme: Boolean,
    currentDestination: StitchDestination,
    counterState: CounterUiState,
    settingsState: AtelierSettingsUiState,
    volumeStepEvents: Int,
    lastVolumeDelta: Int,
    snackbarHostState: SnackbarHostState,
    onDestinationChange: (StitchDestination) -> Unit,
    onDarkThemeChanged: (Boolean) -> Unit,
    onKeepScreenAwakeChanged: (Boolean) -> Unit,
    onVolumeKeyStateChanged: (Boolean, Boolean) -> Unit,
    onStepVolume: (Int) -> Unit,
    onClearCounterToast: () -> Unit,
    onClearSettingsStatus: () -> Unit,
) {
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
    LaunchedEffect(settingsState.preferences.volumeKeyCounting, currentDestination) {
        onVolumeKeyStateChanged(
            settingsState.preferences.volumeKeyCounting,
            currentDestination == StitchDestination.COUNTER,
        )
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
            NavigationBarItem(
                selected = current == dest,
                onClick = { onSelect(dest) },
                icon = { Icon(dest.icon, contentDescription = dest.label) },
                label = { Text(dest.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    when (destination) {
        StitchDestination.COUNTER ->
            CounterScreen(
                state = counterState,
                onSelectProject = counterVm::selectProject,
                onCreateProject = counterVm::createProject,
                onStepRow = counterVm::stepPrimaryRow,
                onUndo = counterVm::undoLastRowStep,
                onAddLinkedCounter = counterVm::addLinkedCounter,
                onMutateLinkedCounter = counterVm::mutateLinkedCounter,
                onAddMilestone = counterVm::addMilestone,
                onUpdateMilestone = counterVm::updateMilestone,
                onUiFlag = counterVm::handleUiFlag,
                onEnableProPreview = { settingsVm.setProPreviewEnabled(true) },
                modifier = modifier,
            )
        StitchDestination.TOOLS ->
            ToolsScreen(
                state = toolsState,
                onUpdateSpacing = toolsVm::updateSpacing,
                onUpdateForm = toolsVm::updateForm,
                onAskAiShaping = toolsVm::requestAiShapingAdvice,
                onAskAiYarnSub = toolsVm::requestAiYarnSubAdvice,
                onEnableProPreview = { settingsVm.setProPreviewEnabled(true) },
                modifier = modifier,
            )
        StitchDestination.STASH ->
            YarnStashScreen(
                state = settingsState,
                onAddSkein = settingsVm::addYarnSkein,
                onMutateSkein = settingsVm::mutateSkein,
                onExportPdfCard = { settingsVm.exportActiveProjectCardPdf(context) },
                onEnableProPreview = { settingsVm.setProPreviewEnabled(true) },
                modifier = modifier,
            )
        StitchDestination.SETTINGS ->
            SettingsScreen(
                state = settingsState,
                onToggleProPreview = settingsVm::setProPreviewEnabled,
                onPreferenceAction = settingsVm::updatePreference,
                onAccountAction = settingsVm::handleAccountAction,
                onExportJson = { settingsVm.exportJsonBackup(context) },
                onExportPdf = { settingsVm.exportActiveProjectCardPdf(context) },
                modifier = modifier,
            )
    }
}
