package io.appfactory.stitchtally.ui.screens.settings

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.stitchtally.AppContainer
import io.appfactory.stitchtally.data.preferences.StitchPreferences
import io.appfactory.stitchtally.data.preferences.StitchPreferencesRepository
import io.appfactory.stitchtally.data.repository.CraftExtrasRepository
import io.appfactory.stitchtally.data.repository.StitchTallyRepository
import io.appfactory.stitchtally.domain.model.CounterProject
import io.appfactory.stitchtally.domain.model.MeasurementUnit
import io.appfactory.stitchtally.domain.model.ThemePreference
import io.appfactory.stitchtally.domain.model.YarnSkein
import io.appfactory.stitchtally.domain.model.YarnWeightCategory
import io.appfactory.stitchtally.platform.AccountAuthRepository
import io.appfactory.stitchtally.platform.AccountState
import io.appfactory.stitchtally.platform.AppTier
import io.appfactory.stitchtally.platform.EntitlementRepository
import io.appfactory.stitchtally.platform.ProjectCardExporter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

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
    data class SetTheme(
        val pref: ThemePreference,
    ) : SettingsPreferenceAction

    data class SetDynamicColor(
        val enabled: Boolean,
    ) : SettingsPreferenceAction

    data class SetKeepAwake(
        val enabled: Boolean,
    ) : SettingsPreferenceAction

    data class SetVolumeKeys(
        val enabled: Boolean,
    ) : SettingsPreferenceAction

    data class SetHaptics(
        val enabled: Boolean,
    ) : SettingsPreferenceAction

    data class SetUnit(
        val unit: MeasurementUnit,
    ) : SettingsPreferenceAction
}

data class AtelierSettingsUiState(
    val projects: List<CounterProject> = emptyList(),
    val yarnStash: List<YarnSkein> = emptyList(),
    val preferences: StitchPreferences = StitchPreferences(),
    val tier: AppTier = AppTier.FREE,
    val accountState: AccountState = AccountState.SignedOut,
    val statusMessage: String? = null,
)

class AtelierSettingsViewModel(
    private val stitchRepository: StitchTallyRepository,
    private val craftExtrasRepository: CraftExtrasRepository,
    private val preferencesRepository: StitchPreferencesRepository,
    private val entitlementRepository: EntitlementRepository,
    private val accountAuthRepository: AccountAuthRepository,
) : ViewModel() {
    private val statusMessage = MutableStateFlow<String?>(null)

    private val coreFlow =
        combine(
            stitchRepository.observeProjects(),
            craftExtrasRepository.observeYarnStash(),
            preferencesRepository.preferences,
        ) { projects, stash, prefs ->
            Triple(projects, stash, prefs)
        }

    val uiState: StateFlow<AtelierSettingsUiState> =
        combine(
            coreFlow,
            entitlementRepository.tier,
            accountAuthRepository.accountState,
            statusMessage,
        ) { core, tier, account, status ->
            AtelierSettingsUiState(
                projects = core.first,
                yarnStash = core.second,
                preferences = core.third,
                tier = tier,
                accountState = account,
                statusMessage = status,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = AtelierSettingsUiState(),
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

    fun mutateSkein(
        skein: YarnSkein,
        delta: Double = 0.0,
        delete: Boolean = false,
    ) {
        viewModelScope.launch {
            craftExtrasRepository.mutateYarnSkein(skein = skein, deltaSkeins = delta, delete = delete)
        }
    }

    fun setProPreviewEnabled(enabled: Boolean) {
        viewModelScope.launch {
            entitlementRepository.setPreviewTier(if (enabled) AppTier.PRO else AppTier.FREE)
            statusMessage.value = if (enabled) "Pro Preview enabled" else "Switched to Free tier"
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

    fun handleAccountAction(
        signIn: Boolean,
        activity: Activity? = null,
    ) {
        viewModelScope.launch {
            if (signIn) {
                accountAuthRepository
                    .signIn(activity)
                    .onSuccess { statusMessage.value = "Signed in as ${it.displayName}" }
                    .onFailure { statusMessage.value = "Sign-in unavailable: ${it.message ?: "offline"}" }
            } else {
                accountAuthRepository.signOut()
                statusMessage.value = "Signed out of optional profile"
            }
        }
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

    fun clearStatusMessage() {
        statusMessage.value = null
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val container = AppContainer.from(context)
                    return AtelierSettingsViewModel(
                        stitchRepository = container.stitchRepository,
                        craftExtrasRepository = container.craftExtrasRepository,
                        preferencesRepository = container.preferencesRepository,
                        entitlementRepository = container.entitlementRepository,
                        accountAuthRepository = container.accountAuthRepository,
                    ) as T
                }
            }
    }
}
