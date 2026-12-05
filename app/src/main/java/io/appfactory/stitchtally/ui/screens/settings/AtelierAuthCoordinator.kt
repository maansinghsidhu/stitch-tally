package io.appfactory.stitchtally.ui.screens.settings

import android.app.Activity
import android.content.Context
import androidx.annotation.StringRes
import io.appfactory.stitchtally.R
import io.appfactory.stitchtally.data.repository.StitchTallyRepository
import io.appfactory.stitchtally.platform.AccountAuthRepository
import io.appfactory.stitchtally.platform.AccountState
import io.appfactory.stitchtally.platform.AppLocaleManager
import io.appfactory.stitchtally.platform.AuthMethod
import io.appfactory.stitchtally.platform.CloudSyncRepository
import io.appfactory.stitchtally.platform.DeleteAccountOutcome
import io.appfactory.stitchtally.platform.StitchTallyWidgetUpdater
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class AuthUiBridge(
    val authFlags: MutableStateFlow<AuthUiFlags>,
    val statusMessage: MutableStateFlow<String?>,
    val contextProvider: () -> Context?,
)

internal class AtelierAuthCoordinator(
    private val scope: CoroutineScope,
    private val stitchRepository: StitchTallyRepository,
    private val accountAuthRepository: AccountAuthRepository,
    private val cloudSyncRepository: CloudSyncRepository,
    private val uiBridge: AuthUiBridge,
) {
    private val authFlags: MutableStateFlow<AuthUiFlags> get() = uiBridge.authFlags
    private val statusMessage: MutableStateFlow<String?> get() = uiBridge.statusMessage
    fun handleAction(action: AuthAction) {
        when (action) {
            is AuthAction.SignInWithGoogle -> runAuthSignIn { accountAuthRepository.signInWithGoogle(action.activity) }
            is AuthAction.SignInWithEmail ->
                runAuthSignIn { accountAuthRepository.signInWithEmail(action.email, action.password) }
            is AuthAction.SignUpWithEmail ->
                runAuthSignIn {
                    accountAuthRepository.signUpWithEmail(action.email, action.password, action.displayName)
                }
            is AuthAction.SendPasswordReset -> sendResetEmail(action.email)
            AuthAction.SyncCloudNow -> syncNow()
            is AuthAction.RestoreCloudBackup -> restoreFromCloud(action.context)
            AuthAction.SignOut -> performSignOut()
            AuthAction.RequestDeleteAccount -> performDeleteAccount()
            is AuthAction.ReauthAndDelete -> performReauthAndDelete(action.activity, action.password)
            AuthAction.DismissReauth ->
                authFlags.update { it.copy(pendingReauthMethod = null, errorMessage = null) }
            AuthAction.ClearAuthMessages ->
                authFlags.update { it.copy(errorMessage = null, infoMessage = null) }
        }
    }

    private fun runAuthSignIn(block: suspend () -> Result<AccountState.SignedIn>) {
        scope.launch {
            authFlags.update { it.copy(isBusy = true, errorMessage = null, infoMessage = null) }
            block()
                .onSuccess { signedIn ->
                    authFlags.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = null,
                            authCompletedEvent = it.authCompletedEvent + 1,
                        )
                    }
                    statusMessage.value =
                        localizedString(R.string.status_signed_in_as, signedIn.displayName)
                            ?: "Signed in as ${signedIn.displayName}"
                }.onFailure { err ->
                    authFlags.update {
                        it.copy(
                            isBusy = false,
                            errorMessage =
                            err.message
                                ?: (localizedString(R.string.status_sign_in_failed) ?: "Unable to sign in right now."),
                        )
                    }
                }
        }
    }

    private fun sendResetEmail(email: String) {
        scope.launch {
            authFlags.update { it.copy(isBusy = true, errorMessage = null, infoMessage = null) }
            accountAuthRepository
                .sendPasswordReset(email)
                .onSuccess {
                    val trimmed = email.trim()
                    authFlags.update {
                        it.copy(
                            isBusy = false,
                            infoMessage =
                            localizedString(R.string.status_reset_sent, trimmed)
                                ?: "Password reset link sent to $trimmed.",
                        )
                    }
                }.onFailure { err ->
                    authFlags.update {
                        it.copy(
                            isBusy = false,
                            errorMessage =
                            err.message
                                ?: (
                                    localizedString(R.string.status_reset_failed)
                                        ?: "Could not send password reset email."
                                    ),
                        )
                    }
                }
        }
    }

    private fun syncNow() {
        val account = accountAuthRepository.accountState.value as? AccountState.SignedIn ?: return
        scope.launch {
            val payload = stitchRepository.buildBackupPayload()
            cloudSyncRepository
                .syncBackup(account.uid, payload)
                .onSuccess { synced ->
                    val modeTag =
                        if (synced.isPreview) {
                            localizedString(R.string.settings_sync_preview_suffix) ?: " (Preview)"
                        } else {
                            ""
                        }
                    statusMessage.value =
                        localizedString(R.string.status_cloud_synced, modeTag, synced.itemCount)
                            ?: "Cloud backup synced$modeTag (${synced.itemCount} items)"
                }.onFailure { err ->
                    statusMessage.value =
                        err.message ?: (localizedString(R.string.status_cloud_sync_failed) ?: "Cloud backup failed.")
                }
        }
    }

    private fun restoreFromCloud(context: Context?) {
        val account = accountAuthRepository.accountState.value as? AccountState.SignedIn ?: return
        scope.launch {
            cloudSyncRepository
                .fetchLatestBackup(account.uid)
                .onSuccess { payload ->
                    if (payload == null) {
                        statusMessage.value =
                            localizedString(R.string.status_cloud_no_backup)
                                ?: "No cloud backup found yet for this account."
                    } else {
                        runCatching {
                            val restored = stitchRepository.restoreFromBackupPayload(payload)
                            context?.let { StitchTallyWidgetUpdater.refreshAll(it) }
                            restored
                        }.onSuccess { restored ->
                            statusMessage.value =
                                if (restored > 0) {
                                    localizedString(R.string.status_cloud_restored, restored)
                                        ?: "Restored $restored item(s) from cloud backup"
                                } else {
                                    localizedString(R.string.status_cloud_up_to_date)
                                        ?: "Cloud backup is already up to date on this device"
                                }
                        }.onFailure { err ->
                            if (err is CancellationException) throw err
                            val fallback =
                                localizedString(R.string.status_cloud_restore_failed)
                                    ?: "Could not restore cloud backup."
                            statusMessage.value = err.message ?: fallback
                        }
                    }
                }.onFailure { err ->
                    val fallback =
                        localizedString(R.string.status_cloud_restore_failed) ?: "Could not restore cloud backup."
                    statusMessage.value = err.message ?: fallback
                }
        }
    }

    private fun performSignOut() {
        scope.launch {
            accountAuthRepository.signOut()
            cloudSyncRepository.resetStatus()
            authFlags.update { AuthUiFlags() }
            statusMessage.value =
                localizedString(R.string.status_signed_out) ?: "Signed out. Your on-device projects stay safe."
        }
    }

    private fun performDeleteAccount() {
        scope.launch {
            authFlags.update { it.copy(isBusy = true, errorMessage = null) }
            when (
                val outcome =
                    accountAuthRepository.deleteAccount { uid ->
                        cloudSyncRepository.deleteUserCloudData(uid)
                    }
            ) {
                DeleteAccountOutcome.Deleted -> {
                    cloudSyncRepository.resetStatus()
                    authFlags.update { AuthUiFlags() }
                    statusMessage.value =
                        localizedString(R.string.status_account_deleted)
                            ?: "Account & cloud backups deleted. On-device projects remain safe."
                }
                is DeleteAccountOutcome.RequiresRecentLogin -> {
                    authFlags.update {
                        it.copy(
                            isBusy = false,
                            pendingReauthMethod = outcome.authMethod,
                            errorMessage = outcome.message,
                        )
                    }
                }
                is DeleteAccountOutcome.Error -> {
                    authFlags.update { it.copy(isBusy = false) }
                    statusMessage.value = outcome.message
                }
            }
        }
    }

    private fun performReauthAndDelete(activity: Activity?, password: String) {
        val method = authFlags.value.pendingReauthMethod ?: return
        scope.launch {
            authFlags.update { it.copy(isBusy = true, errorMessage = null) }
            val reauthResult =
                if (method == AuthMethod.GOOGLE) {
                    accountAuthRepository.reauthenticateWithGoogle(activity)
                } else {
                    accountAuthRepository.reauthenticateWithEmail(password)
                }
            reauthResult
                .onSuccess {
                    authFlags.update { it.copy(pendingReauthMethod = null) }
                    performDeleteAccount()
                }.onFailure { err ->
                    authFlags.update {
                        it.copy(
                            isBusy = false,
                            errorMessage =
                            err.message
                                ?: (
                                    localizedString(R.string.status_reauth_failed)
                                        ?: "Verification failed. Please try again."
                                    ),
                        )
                    }
                }
        }
    }

    private fun localizedString(@StringRes resId: Int, vararg args: Any): String? =
        AppLocaleManager.resolveString(uiBridge.contextProvider(), resId, *args)
}
