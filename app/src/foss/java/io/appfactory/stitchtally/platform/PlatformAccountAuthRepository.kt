package io.appfactory.stitchtally.platform

import android.app.Activity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Zero-GMS, 100% FOSS local account repository for F-Droid and GitHub Releases.
 */
class PlatformAccountAuthRepository : AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()
    override val isFirebaseConfigured: Boolean = false
    override val supportsCloudAuth: Boolean = false

    override suspend fun signInWithGoogle(activity: Activity?): Result<AccountState.SignedIn> {
        val local =
            AccountState.SignedIn(
                uid = "foss-local",
                displayName = "Local Atelier Profile",
                email = "offline@local.device",
                provider = "Local (FOSS)",
                authMethod = AuthMethod.LOCAL_FOSS,
                isPreviewSession = true,
            )
        _accountState.value = local
        return Result.success(local)
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> =
        Result.failure(UnsupportedOperationException("FOSS builds run offline without cloud accounts."))

    override suspend fun signUpWithEmail(
        email: String,
        password: String,
        displayName: String,
    ): Result<AccountState.SignedIn> =
        Result.failure(UnsupportedOperationException("FOSS builds run offline without cloud accounts."))

    override suspend fun sendPasswordReset(email: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("FOSS builds run offline without cloud accounts."))

    override suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit> = Result.success(Unit)

    override suspend fun reauthenticateWithEmail(password: String): Result<Unit> = Result.success(Unit)

    override suspend fun signOut() {
        _accountState.value = AccountState.SignedOut
    }

    override suspend fun deleteAccount(
        onBeforeAuthDelete: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountOutcome {
        _accountState.value = AccountState.SignedOut
        return DeleteAccountOutcome.Deleted
    }
}
