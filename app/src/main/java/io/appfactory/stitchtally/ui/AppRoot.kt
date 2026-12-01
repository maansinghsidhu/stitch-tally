package io.appfactory.stitchtally.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.appfactory.stitchtally.domain.model.ThemePreference
import io.appfactory.stitchtally.platform.LaunchExtras
import io.appfactory.stitchtally.ui.screens.counter.CounterScreen
import io.appfactory.stitchtally.ui.screens.counter.CounterViewModel
import io.appfactory.stitchtally.ui.screens.settings.AtelierSettingsViewModel
import io.appfactory.stitchtally.ui.screens.settings.SettingsScreen
import io.appfactory.stitchtally.ui.screens.stash.YarnStashScreen
import io.appfactory.stitchtally.ui.screens.tools.ToolsScreen
import io.appfactory.stitchtally.ui.screens.tools.ToolsViewModel
import io.appfactory.stitchtally.ui.theme.StitchTallyTheme

enum class StitchDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String,
) {
    COUNTER(LaunchExtras.TAB_COUNTER, "Counter", Icons.Rounded.RadioButtonChecked, "nav_counter"),
    TOOLS(LaunchExtras.TAB_TOOLS, "Tools", Icons.Rounded.Calculate, "nav_tools"),
    STASH(LaunchExtras.TAB_STASH, "Stash", Icons.Rounded.Inventory2, "nav_stash"),
    SETTINGS(LaunchExtras.TAB_SETTINGS, "Settings", Icons.Rounded.Settings, "nav_settings"),
}

@Composable
fun AppRoot(
    initialTab: String = LaunchExtras.TAB_COUNTER,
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

    val startDest =
        StitchDestination.entries.firstOrNull { it.route == initialTab } ?: StitchDestination.COUNTER
    var currentDestination by rememberSaveable { mutableStateOf(startDest) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(initialTab) {
        val matched = StitchDestination.entries.firstOrNull { it.route == initialTab }
        if (matched != null) currentDestination = matched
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
        if (volumeStepEvents > 0 && lastVolumeDelta != 0) {
            counterVm.stepPrimaryRow(lastVolumeDelta)
        }
    }

    LaunchedEffect(counterState.toastMessage) {
        counterState.toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            counterVm.dismissBannerAndToast()
        }
    }

    LaunchedEffect(settingsState.statusMessage) {
        settingsState.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            settingsVm.clearStatusMessage()
        }
    }

    val darkTheme =
        when (settingsState.preferences.themePreference) {
            ThemePreference.SYSTEM -> isSystemInDarkTheme()
            ThemePreference.LIGHT -> false
            ThemePreference.DARK -> true
        }

    StitchTallyTheme(
        darkTheme = darkTheme,
        dynamicColor = settingsState.preferences.useDynamicColor,
    ) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                NavigationBar {
                    StitchDestination.entries.forEach { dest ->
                        NavigationBarItem(
                            selected = currentDestination == dest,
                            onClick = { currentDestination = dest },
                            icon = { Icon(dest.icon, contentDescription = dest.label) },
                            label = { Text(dest.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag(dest.testTag),
                        )
                    }
                }
            },
        ) { innerPadding ->
            val contentMod = Modifier.fillMaxSize().padding(innerPadding)
            when (currentDestination) {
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
                        onToggleMilestone = counterVm::toggleMilestoneCompleted,
                        onDeleteMilestone = counterVm::deleteMilestone,
                        onToggleKeepAwake = counterVm::toggleKeepScreenAwake,
                        onDismissTip = counterVm::dismissOnboardingTip,
                        onDismissBanner = counterVm::dismissBannerAndToast,
                        onEnableProPreview = { settingsVm.setProPreviewEnabled(true) },
                        modifier = contentMod,
                    )
                StitchDestination.TOOLS ->
                    ToolsScreen(
                        state = toolsState,
                        onUpdateSpacing = toolsVm::updateSpacingInputs,
                        onUpdateGauge = toolsVm::updateGaugeInputs,
                        onUpdateSizeFilter = toolsVm::updateSizeChartFilter,
                        onUpdateYarnSub = toolsVm::updateYarnSubInputs,
                        onAskAiShaping = toolsVm::requestAiShapingAdvice,
                        onAskAiYarnSub = toolsVm::requestAiYarnSubAdvice,
                        onEnableProPreview = { settingsVm.setProPreviewEnabled(true) },
                        modifier = contentMod,
                    )
                StitchDestination.STASH ->
                    YarnStashScreen(
                        state = settingsState,
                        onAddSkein = settingsVm::addYarnSkein,
                        onAdjustSkein = settingsVm::adjustSkein,
                        onDeleteSkein = settingsVm::deleteSkein,
                        onExportPdfCard = { settingsVm.exportActiveProjectCardPdf(context) },
                        onEnableProPreview = { settingsVm.setProPreviewEnabled(true) },
                        modifier = contentMod,
                    )
                StitchDestination.SETTINGS ->
                    SettingsScreen(
                        state = settingsState,
                        onToggleProPreview = settingsVm::setProPreviewEnabled,
                        onSelectTheme = settingsVm::setThemePreference,
                        onToggleDynamicColor = settingsVm::setDynamicColor,
                        onToggleKeepAwake = settingsVm::setKeepScreenAwake,
                        onToggleVolumeKeys = settingsVm::setVolumeKeyCounting,
                        onToggleHaptics = settingsVm::setHapticsEnabled,
                        onSelectUnit = settingsVm::setPreferredUnit,
                        onSignIn = settingsVm::signInOptionalAccount,
                        onSignOut = settingsVm::signOutOptionalAccount,
                        onExportJson = { settingsVm.exportJsonBackup(context) },
                        onExportPdf = { settingsVm.exportActiveProjectCardPdf(context) },
                        modifier = contentMod,
                    )
            }
        }
    }
}
