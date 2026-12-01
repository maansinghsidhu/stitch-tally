package io.appfactory.stitchtally.ui.screens.settings

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.stitchtally.AppContainer
import io.appfactory.stitchtally.data.preferences.StitchPreferences
import io.appfactory.stitchtally.data.preferences.StitchPreferencesRepository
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
    private val preferencesRepository: StitchPreferencesRepository,
    private val entitlementRepository: EntitlementRepository,
    private val accountAuthRepository: AccountAuthRepository,
) : ViewModel() {
    private val statusMessage = MutableStateFlow<String?>(null)

    private val coreFlow =
        combine(
            stitchRepository.observeProjects(),
            stitchRepository.observeYarnStash(),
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

    fun addYarnSkein(
        brandName: String,
        colorway: String,
        dyeLot: String,
        weight: YarnWeightCategory,
        fiber: String,
        skeins: Double,
        metersPerSkein: Int,
        allocatedProjectId: Long?,
    ) {
        if (brandName.isBlank()) return
        viewModelScope.launch {
            stitchRepository.upsertYarnSkein(
                YarnSkein(
                    brandName = brandName.trim(),
                    colorway = colorway.trim().ifBlank { "Natural" },
                    dyeLot = dyeLot.trim(),
                    weightCategory = weight,
                    fiberContent = fiber.trim().ifBlank { "100% Merino Wool" },
                    totalSkeins = skeins.coerceAtLeast(0.5),
                    remainingSkeins = skeins.coerceAtLeast(0.5),
                    metersPerSkein = metersPerSkein.coerceAtLeast(25),
                    allocatedProjectId = allocatedProjectId,
                ),
            )
            statusMessage.value = "Added ${brandName.trim()} to Yarn Stash"
        }
    }

    fun adjustSkein(skein: YarnSkein, delta: Double) {
        viewModelScope.launch { stitchRepository.adjustSkeinRemaining(skein, delta) }
    }

    fun deleteSkein(skeinId: Long) {
        viewModelScope.launch { stitchRepository.deleteYarnSkein(skeinId) }
    }

    fun setProPreviewEnabled(enabled: Boolean) {
        viewModelScope.launch {
            entitlementRepository.setPreviewTier(if (enabled) AppTier.PRO else AppTier.FREE)
            statusMessage.value = if (enabled) "Pro Preview enabled" else "Switched to Free tier"
        }
    }

    fun setThemePreference(pref: ThemePreference) {
        viewModelScope.launch { preferencesRepository.setThemePreference(pref) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDynamicColor(enabled) }
    }

    fun setKeepScreenAwake(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setKeepScreenAwake(enabled) }
    }

    fun setVolumeKeyCounting(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setVolumeKeyCounting(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setHapticsEnabled(enabled) }
    }

    fun setPreferredUnit(unit: MeasurementUnit) {
        viewModelScope.launch { preferencesRepository.setPreferredUnit(unit) }
    }

    fun signInOptionalAccount(activity: Activity?) {
        viewModelScope.launch {
            accountAuthRepository.signIn(activity)
                .onSuccess { statusMessage.value = "Signed in as ${it.displayName}" }
                .onFailure { statusMessage.value = "Sign-in unavailable: ${it.message ?: "offline"}" }
        }
    }

    fun signOutOptionalAccount() {
        viewModelScope.launch {
            accountAuthRepository.signOut()
            statusMessage.value = "Signed out of optional profile"
        }
    }

    fun exportJsonBackup(context: Context) {
        viewModelScope.launch {
            val payload = stitchRepository.buildBackupPayload()
            ProjectCardExporter.exportJsonBackup(context, payload)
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
                }
                .onFailure { statusMessage.value = "Backup export failed: ${it.message}" }
        }
    }

    fun exportActiveProjectCardPdf(context: Context) {
        viewModelScope.launch {
            val project = stitchRepository.getActiveProjectSync() ?: return@launch
            val counters = stitchRepository.getLinkedCountersSync(project.id)
            val milestones = stitchRepository.getMilestonesSync(project.id)
            val allocated = stitchRepository.getAllYarnSync().filter { it.allocatedProjectId == project.id }
            ProjectCardExporter.exportPrintableProjectCardPdf(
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
                        preferencesRepository = container.preferencesRepository,
                        entitlementRepository = container.entitlementRepository,
                        accountAuthRepository = container.accountAuthRepository,
                    ) as T
                }
            }
    }
}
