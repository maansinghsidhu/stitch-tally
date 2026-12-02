package io.appfactory.stitchtally.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.stitchtally.AppContainer
import io.appfactory.stitchtally.data.preferences.StitchPreferences
import io.appfactory.stitchtally.data.preferences.StitchPreferencesRepository
import io.appfactory.stitchtally.data.repository.CraftExtrasRepository
import io.appfactory.stitchtally.data.repository.StitchTallyRepository
import io.appfactory.stitchtally.domain.engine.ProjectBackupSerializer
import io.appfactory.stitchtally.domain.model.CounterProject
import io.appfactory.stitchtally.domain.model.MeasurementUnit
import io.appfactory.stitchtally.domain.model.ThemePreference
import io.appfactory.stitchtally.domain.model.YarnSkein
import io.appfactory.stitchtally.domain.model.YarnWeightCategory
import io.appfactory.stitchtally.platform.AccountAuthRepository
import io.appfactory.stitchtally.platform.AccountState
import io.appfactory.stitchtally.platform.AppTier
import io.appfactory.stitchtally.platform.AuthMethod
import io.appfactory.stitchtally.platform.CloudSyncRepository
import io.appfactory.stitchtally.platform.CloudSyncStatus
import io.appfactory.stitchtally.platform.EntitlementRepository
import io.appfactory.stitchtally.platform.EntitlementSource
import io.appfactory.stitchtally.platform.ProjectCardExporter
import io.appfactory.stitchtally.platform.StitchTallyWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class NewYarnSkeinDraft(
    val brandName: String,
    val colorway: String,
    val dyeLot: String,
    val weight: YarnWeightCategory,
    val fiber: String,
    val skeins: Double,
    val metersPerSkein: Int,
    val allocatedProjectId: Long?,
)

sealed interface SettingsPreferenceAction {
    data class SetTheme(val pref: ThemePreference) : SettingsPreferenceAction

    data class SetDynamicColor(val enabled: Boolean) : SettingsPreferenceAction

    data class SetKeepAwake(val enabled: Boolean) : SettingsPreferenceAction

    data class SetVolumeKeys(val enabled: Boolean) : SettingsPreferenceAction

    data class SetHaptics(val enabled: Boolean) : SettingsPreferenceAction

    data class SetUnit(val unit: MeasurementUnit) : SettingsPreferenceAction
}

sealed interface AuthAction {
    data class SignInWithGoogle(val activity: Activity?) : AuthAction

    data class SignInWithEmail(val email: String, val password: String) : AuthAction

    data class SignUpWithEmail(val email: String, val password: String, val displayName: String) : AuthAction

    data class SendPasswordReset(val email: String) : AuthAction

    data object SyncCloudNow : AuthAction

    data class RestoreCloudBackup(val context: Context? = null) : AuthAction

    data object SignOut : AuthAction

    data object RequestDeleteAccount : AuthAction

    data class ReauthAndDelete(val activity: Activity?, val password: String = "") : AuthAction

    data object DismissReauth : AuthAction

    data object ClearAuthMessages : AuthAction
}

data class AuthUiFlags(
    val isBusy: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val pendingReauthMethod: AuthMethod? = null,
    val authCompletedEvent: Int = 0,
)

data class AtelierSettingsUiState(
    val projects: List<CounterProject> = emptyList(),
    val yarnStash: List<YarnSkein> = emptyList(),
    val preferences: StitchPreferences = StitchPreferences(),
    val tier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val isBillingLive: Boolean = false,
    val accountState: AccountState = AccountState.SignedOut,
    val syncStatus: CloudSyncStatus = CloudSyncStatus.Idle,
    val supportsCloudAuth: Boolean = false,
    val authFlags: AuthUiFlags = AuthUiFlags(),
    val statusMessage: String? = null,
)

class AtelierSettingsViewModel(
    private val stitchRepository: StitchTallyRepository,
    private val craftExtrasRepository: CraftExtrasRepository,
    private val preferencesRepository: StitchPreferencesRepository,
    private val entitlementRepository: EntitlementRepository,
    accountAuthRepository: AccountAuthRepository,
    cloudSyncRepository: CloudSyncRepository,
) : ViewModel() {
    private val statusMessage = MutableStateFlow<String?>(null)
    private val authFlags = MutableStateFlow(AuthUiFlags())
    private val authCoordinator =
        AtelierAuthCoordinator(
            scope = viewModelScope,
            stitchRepository = stitchRepository,
            accountAuthRepository = accountAuthRepository,
            cloudSyncRepository = cloudSyncRepository,
            authFlags = authFlags,
            statusMessage = statusMessage,
        )

    private val coreFlow =
        combine(
            stitchRepository.observeProjects(),
            craftExtrasRepository.observeYarnStash(),
            preferencesRepository.preferences,
        ) { projects, stash, prefs ->
            Triple(projects, stash, prefs)
        }

    private val platformFlow =
        combine(
            entitlementRepository.tier,
            entitlementRepository.source,
            accountAuthRepository.accountState,
            cloudSyncRepository.syncStatus,
        ) { tier, source, account, sync ->
            PlatformSnapshot(tier, source, account, sync)
        }

    val uiState: StateFlow<AtelierSettingsUiState> =
        combine(
            coreFlow,
            platformFlow,
            authFlags,
            statusMessage,
        ) { core, platform, flags, status ->
            AtelierSettingsUiState(
                projects = core.first,
                yarnStash = core.second,
                preferences = core.third,
                tier = platform.tier,
                entitlementSource = platform.source,
                isBillingLive = entitlementRepository.isBillingLive,
                accountState = platform.account,
                syncStatus = platform.sync,
                supportsCloudAuth = accountAuthRepository.supportsCloudAuth,
                authFlags = flags,
                statusMessage = status,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue =
            AtelierSettingsUiState(
                supportsCloudAuth = accountAuthRepository.supportsCloudAuth,
                isBillingLive = entitlementRepository.isBillingLive,
            ),
        )

    fun addYarnSkein(draft: NewYarnSkeinDraft) {
        if (draft.brandName.isBlank()) return
        viewModelScope.launch {
            craftExtrasRepository.mutateYarnSkein(
                skein =
                YarnSkein(
                    brandName = draft.brandName.trim(),
                    colorway = draft.colorway.trim().ifBlank { "Natural" },
                    dyeLot = draft.dyeLot.trim(),
                    weightCategory = draft.weight,
                    fiberContent = draft.fiber.trim().ifBlank { "100% Merino Wool" },
                    totalSkeins = draft.skeins.coerceAtLeast(0.5),
                    remainingSkeins = draft.skeins.coerceAtLeast(0.5),
                    metersPerSkein = draft.metersPerSkein.coerceAtLeast(25),
                    allocatedProjectId = draft.allocatedProjectId,
                ),
                insert = true,
            )
            statusMessage.value = "Added ${draft.brandName.trim()} to Yarn Stash"
        }
    }

    fun mutateSkein(skein: YarnSkein, delta: Double = 0.0, delete: Boolean = false) {
        viewModelScope.launch {
            craftExtrasRepository.mutateYarnSkein(skein = skein, deltaSkeins = delta, delete = delete)
            if (delete) {
                statusMessage.value = "Removed ${skein.brandName} from Yarn Stash"
            }
        }
    }

    fun setProPreviewEnabled(enabled: Boolean) {
        viewModelScope.launch {
            entitlementRepository.setPreviewTier(if (enabled) AppTier.PRO else AppTier.FREE)
            statusMessage.value =
                if (enabled) "StitchTally Pro unlocked" else "Switched to StitchTally Free"
        }
    }

    fun restorePurchases() {
        viewModelScope.launch {
            entitlementRepository.refreshEntitlements()
            val tier = entitlementRepository.tier.value
            statusMessage.value =
                if (tier == AppTier.PRO) {
                    "StitchTally Pro access restored on this device."
                } else {
                    "No active Play subscription found yet."
                }
        }
    }

    fun updatePreference(action: SettingsPreferenceAction) {
        viewModelScope.launch {
            when (action) {
                is SettingsPreferenceAction.SetTheme -> preferencesRepository.setThemePreference(action.pref)
                is SettingsPreferenceAction.SetDynamicColor -> preferencesRepository.setDynamicColor(action.enabled)
                is SettingsPreferenceAction.SetKeepAwake -> preferencesRepository.setKeepScreenAwake(action.enabled)
                is SettingsPreferenceAction.SetVolumeKeys -> preferencesRepository.setVolumeKeyCounting(action.enabled)
                is SettingsPreferenceAction.SetHaptics -> preferencesRepository.setHapticsEnabled(action.enabled)
                is SettingsPreferenceAction.SetUnit -> preferencesRepository.setPreferredUnit(action.unit)
            }
        }
    }

    fun handleAuthAction(action: AuthAction) {
        authCoordinator.handleAction(action)
    }

    fun exportJsonBackup(context: Context) {
        viewModelScope.launch {
            val payload = stitchRepository.buildBackupPayload()
            ProjectCardExporter
                .exportJsonBackup(context, payload)
                .onSuccess { file ->
                    val intent =
                        ProjectCardExporter.buildShareIntent(
                            context = context,
                            file = file,
                            mimeType = "application/json",
                            title = "Export StitchTally JSON Backup",
                        )
                    runCatching { context.startActivity(intent) }
                    statusMessage.value = "Exported JSON backup (${payload.projects.size} projects)"
                }.onFailure { statusMessage.value = "Backup export failed: ${it.message}" }
        }
    }

    fun importJsonBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            val rawText =
                withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                }
            if (rawText.isNullOrBlank()) {
                statusMessage.value = "Could not read selected backup file."
                return@launch
            }
            ProjectBackupSerializer
                .decodeBackup(rawText)
                .onSuccess { payload ->
                    val restored = stitchRepository.restoreFromBackupPayload(payload)
                    StitchTallyWidgetUpdater.refreshAll(context)
                    statusMessage.value =
                        if (restored > 0) {
                            "Restored $restored item(s) from JSON backup"
                        } else {
                            "All projects and skeins in this backup are already on device"
                        }
                }.onFailure {
                    statusMessage.value = "Invalid StitchTally backup JSON file."
                }
        }
    }

    fun exportActiveProjectCardPdf(context: Context) {
        viewModelScope.launch {
            val project = stitchRepository.getActiveProjectSync() ?: return@launch
            val counters = craftExtrasRepository.getLinkedCountersSync(project.id)
            val milestones = craftExtrasRepository.getMilestonesSync(project.id)
            val allocated = craftExtrasRepository.getAllYarnSync().filter { it.allocatedProjectId == project.id }
            ProjectCardExporter
                .exportPrintableProjectCardPdf(
                    context = context,
                    project = project,
                    counters = counters,
                    milestones = milestones,
                    allocatedYarn = allocated,
                ).onSuccess { file ->
                    val intent =
                        ProjectCardExporter.buildShareIntent(
                            context = context,
                            file = file,
                            mimeType = "application/pdf",
                            title = "Share ${project.title} Project Card PDF",
                        )
                    runCatching { context.startActivity(intent) }
                    statusMessage.value = "Generated PDF card for ${project.title}"
                }.onFailure {
                    statusMessage.value = "PDF export failed: ${it.message}"
                }
        }
    }

    fun clearExportCache(context: Context) {
        viewModelScope.launch {
            val removed = ProjectCardExporter.clearExportCache(context)
            statusMessage.value =
                if (removed > 0) "Cleared $removed temporary export file(s)" else "Export cache is already clean"
        }
    }

    fun clearStatusMessage() {
        statusMessage.value = null
    }

    private data class PlatformSnapshot(
        val tier: AppTier,
        val source: EntitlementSource,
        val account: AccountState,
        val sync: CloudSyncStatus,
    )

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val container = AppContainer.from(context)
                return AtelierSettingsViewModel(
                    stitchRepository = container.stitchRepository,
                    craftExtrasRepository = container.craftExtrasRepository,
                    preferencesRepository = container.preferencesRepository,
                    entitlementRepository = container.entitlementRepository,
                    accountAuthRepository = container.accountAuthRepository,
                    cloudSyncRepository = container.cloudSyncRepository,
                ) as T
            }
        }
    }
}
