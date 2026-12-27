package io.appfactory.stitchtally.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.stitchtally.AppContainer
import io.appfactory.stitchtally.R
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
import io.appfactory.stitchtally.platform.AppLocaleManager
import io.appfactory.stitchtally.platform.AppTier
import io.appfactory.stitchtally.platform.AuthMethod
import io.appfactory.stitchtally.platform.BillingCatalogState
import io.appfactory.stitchtally.platform.BillingPlanOption
import io.appfactory.stitchtally.platform.CloudSyncRepository
import io.appfactory.stitchtally.platform.CloudSyncStatus
import io.appfactory.stitchtally.platform.EntitlementRepository
import io.appfactory.stitchtally.platform.EntitlementSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LegalDocumentType(val title: String) {
    PRIVACY_POLICY("Privacy Policy"),
    TERMS_OF_SERVICE("Terms of Service"),
    OPEN_SOURCE_LICENSES("Open-Source Licenses"),
    ;

    @get:StringRes
    val titleRes: Int
        get() =
            when (this) {
                PRIVACY_POLICY -> R.string.legal_title_privacy
                TERMS_OF_SERVICE -> R.string.legal_title_terms
                OPEN_SOURCE_LICENSES -> R.string.legal_title_licenses
            }
}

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

sealed interface DataExportAction {
    data class ExportJson(val context: Context) : DataExportAction

    data class ImportJson(val context: Context, val uri: Uri) : DataExportAction

    data class ExportPdfCard(val context: Context) : DataExportAction

    data class ClearCache(val context: Context) : DataExportAction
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

sealed interface BillingUiAction {
    data class SelectPlan(val plan: BillingPlanOption) : BillingUiAction
    data class PurchasePlan(val plan: BillingPlanOption, val activity: Activity? = null) : BillingUiAction
    data class ToggleProPreview(val enabled: Boolean) : BillingUiAction
    data object RefreshEntitlements : BillingUiAction
}

data class AtelierSettingsUiState(
    val projects: List<CounterProject> = emptyList(),
    val yarnStash: List<YarnSkein> = emptyList(),
    val preferences: StitchPreferences = StitchPreferences(),
    val tier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val selectedPlan: BillingPlanOption = BillingPlanOption.YEARLY,
    val billingCatalog: BillingCatalogState = BillingCatalogState(),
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
    private var appContext: Context? = null
    private val statusMessage = MutableStateFlow<String?>(null)
    private val authFlags = MutableStateFlow(AuthUiFlags())
    private val authCoordinator =
        AtelierAuthCoordinator(
            scope = viewModelScope,
            stitchRepository = stitchRepository,
            accountAuthRepository = accountAuthRepository,
            cloudSyncRepository = cloudSyncRepository,
            uiBridge =
            AuthUiBridge(
                authFlags = authFlags,
                statusMessage = statusMessage,
                contextProvider = { appContext },
            ),
        )

    private val coreFlow =
        combine(
            stitchRepository.observeProjects(),
            craftExtrasRepository.observeYarnStash(),
            preferencesRepository.preferences,
        ) { projects, stash, prefs ->
            Triple(projects, stash, prefs)
        }

    private val entitlementSnapshotFlow =
        combine(
            entitlementRepository.tier,
            entitlementRepository.source,
            entitlementRepository.selectedPlan,
            entitlementRepository.billingCatalog,
        ) { tier, source, selectedPlan, catalog ->
            EntitlementSnapshot(tier, source, selectedPlan, catalog)
        }

    private val platformFlow =
        combine(
            entitlementSnapshotFlow,
            accountAuthRepository.accountState,
            cloudSyncRepository.syncStatus,
        ) { entitlement, account, sync ->
            PlatformSnapshot(
                tier = entitlement.tier,
                source = entitlement.source,
                selectedPlan = entitlement.selectedPlan,
                billingCatalog = entitlement.billingCatalog,
                account = account,
                sync = sync,
            )
        }

    val uiState: StateFlow<AtelierSettingsUiState> =
        combine(coreFlow, platformFlow, authFlags, statusMessage) { core, platform, flags, status ->
            AtelierSettingsUiState(
                projects = core.first,
                yarnStash = core.second,
                preferences = core.third,
                tier = platform.tier,
                entitlementSource = platform.source,
                selectedPlan = platform.selectedPlan,
                billingCatalog = platform.billingCatalog,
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
            statusMessage.value =
                localizedString(R.string.status_added_yarn, draft.brandName.trim())
                    ?: "Added ${draft.brandName.trim()} to Yarn Stash"
        }
    }

    fun mutateSkein(skein: YarnSkein, delta: Double = 0.0, delete: Boolean = false) {
        viewModelScope.launch {
            craftExtrasRepository.mutateYarnSkein(skein = skein, deltaSkeins = delta, delete = delete)
            if (delete) {
                statusMessage.value =
                    localizedString(R.string.status_removed_yarn, skein.brandName)
                        ?: "Removed ${skein.brandName} from Yarn Stash"
            }
        }
    }

    fun onBillingAction(action: BillingUiAction) {
        viewModelScope.launch {
            when (action) {
                is BillingUiAction.SelectPlan -> entitlementRepository.selectPlan(action.plan)
                is BillingUiAction.RefreshEntitlements -> entitlementRepository.refreshEntitlements()
                is BillingUiAction.ToggleProPreview -> {
                    entitlementRepository.setPreviewTier(if (action.enabled) AppTier.PRO else AppTier.FREE)
                    val resId =
                        if (action.enabled) R.string.status_pro_unlocked else R.string.status_switched_free
                    statusMessage.value = localizedString(resId)
                }
                is BillingUiAction.PurchasePlan -> {
                    entitlementRepository.selectPlan(action.plan)
                    val res = entitlementRepository.purchaseOrPreviewUpgrade(action.plan, action.activity)
                    val tier = res.getOrNull()
                    statusMessage.value =
                        when {
                            res.isFailure -> res.exceptionOrNull()?.localizedMessage
                            tier == AppTier.PRO -> localizedString(R.string.status_pro_unlocked)
                            else -> localizedString(R.string.sub_pending_notice)
                        }
                }
            }
        }
    }

    fun restorePurchases() {
        viewModelScope.launch {
            val result = entitlementRepository.restorePurchases()
            val tier = result.getOrElse { entitlementRepository.tier.value }
            statusMessage.value =
                when {
                    result.isFailure -> result.exceptionOrNull()?.localizedMessage
                    tier == AppTier.PRO ->
                        localizedString(R.string.status_pro_restored)
                            ?: "StitchTally Pro access restored on this device."
                    else -> localizedString(R.string.status_no_active_sub) ?: "No active Play subscription found yet."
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

    fun handleExportAction(action: DataExportAction) {
        viewModelScope.launch {
            AtelierExportHelper.handleAction(
                action = action,
                stitchRepository = stitchRepository,
                craftExtrasRepository = craftExtrasRepository,
                statusMessage = statusMessage,
            )
        }
    }

    fun updateStatusMessage(message: String? = null) {
        statusMessage.value = message
    }

    private fun localizedString(@StringRes resId: Int, vararg args: Any): String? =
        AppLocaleManager.resolveString(appContext, resId, *args)

    private fun attachAppContext(context: Context) {
        appContext = context.applicationContext
    }

    private data class EntitlementSnapshot(
        val tier: AppTier,
        val source: EntitlementSource,
        val selectedPlan: BillingPlanOption,
        val billingCatalog: BillingCatalogState,
    )

    private data class PlatformSnapshot(
        val tier: AppTier,
        val source: EntitlementSource,
        val selectedPlan: BillingPlanOption,
        val billingCatalog: BillingCatalogState,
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
                ).apply {
                    attachAppContext(context)
                } as T
            }
        }
    }
}
