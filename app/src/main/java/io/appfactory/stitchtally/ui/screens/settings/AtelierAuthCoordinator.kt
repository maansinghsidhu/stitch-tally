package io.appfactory.stitchtally.ui.screens.settings

import android.app.Activity
import android.content.Context
import io.appfactory.stitchtally.data.repository.StitchTallyRepository
import io.appfactory.stitchtally.platform.AccountAuthRepository
import io.appfactory.stitchtally.platform.AccountState
import io.appfactory.stitchtally.platform.AuthMethod
import io.appfactory.stitchtally.platform.CloudSyncRepository
import io.appfactory.stitchtally.platform.DeleteAccountOutcome
import io.appfactory.stitchtally.platform.StitchTallyWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class AtelierAuthCoordinator(
    private val scope: CoroutineScope,
    private val stitchRepository: StitchTallyRepository,
    private val accountAuthRepository: AccountAuthRepository,
    private val cloudSyncRepository: CloudSyncRepository,
    private val authFlags: MutableStateFlow<AuthUiFlags>,
    private val statusMessage: MutableStateFlow<String?>,
) {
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
                    statusMessage.value = "Signed in as ${signedIn.displayName}"
                }.onFailure { err ->
                    authFlags.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = err.message ?: "Unable to sign in right now.",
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
                    authFlags.update {
                        it.copy(
                            isBusy = false,
                            infoMessage = "Password reset link sent to ${email.trim()}.",
                        )
                    }
                }.onFailure { err ->
                    authFlags.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = err.message ?: "Could not send password reset email.",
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
                    val modeTag = if (synced.isPreview) " (Preview)" else ""
                    statusMessage.value = "Cloud backup synced$modeTag (${synced.itemCount} items)"
                }.onFailure { err ->
                    statusMessage.value = err.message ?: "Cloud backup failed."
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
                        statusMessage.value = "No cloud backup found yet for this account."
                    } else {
                        val restored = stitchRepository.restoreFromBackupPayload(payload)
                        context?.let { StitchTallyWidgetUpdater.refreshAll(it) }
                        statusMessage.value =
                            if (restored > 0) {
                                "Restored $restored item(s) from cloud backup"
                            } else {
                                "Cloud backup is already up to date on this device"
                            }
                    }
                }.onFailure { err ->
                    statusMessage.value = err.message ?: "Could not restore cloud backup."
                }
        }
    }

    private fun performSignOut() {
        scope.launch {
            accountAuthRepository.signOut()
            cloudSyncRepository.resetStatus()
            authFlags.update { AuthUiFlags() }
            statusMessage.value = "Signed out. Your on-device projects stay safe."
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
                    statusMessage.value = "Account & cloud backups deleted. On-device projects remain safe."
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
                            errorMessage = err.message ?: "Verification failed. Please try again.",
                        )
                    }
                }
        }
    }
}
