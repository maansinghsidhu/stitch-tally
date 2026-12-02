package io.appfactory.stitchtally.platform

import android.app.Activity
import kotlinx.coroutines.flow.StateFlow

enum class AuthMethod {
    GOOGLE,
    EMAIL_PASSWORD,
    LOCAL_FOSS,
    PREVIEW,
}

sealed interface AccountState {
    data object SignedOut : AccountState

    data class SignedIn(
        val uid: String,
        val displayName: String,
        val email: String,
        val provider: String,
        val authMethod: AuthMethod = AuthMethod.GOOGLE,
        val isPreviewSession: Boolean = false,
    ) : AccountState
}

sealed interface DeleteAccountOutcome {
    data object Deleted : DeleteAccountOutcome

    data class RequiresRecentLogin(val authMethod: AuthMethod, val message: String) : DeleteAccountOutcome

    data class Error(val message: String) : DeleteAccountOutcome
}

/**
 * Optional Google OAuth + Email/Password Firebase Auth abstraction.
 * Never blocks offline-first launch; `foss` uses local-only profile storage and
 * `play` uses Credential Manager + Identity Platform Tenant Auth (with preview fallback until configured).
 */
interface AccountAuthRepository {
    val accountState: StateFlow<AccountState>
    val isFirebaseConfigured: Boolean
    val supportsCloudAuth: Boolean

    suspend fun signIn(activity: Activity? = null): Result<AccountState.SignedIn> = signInWithGoogle(activity)

    suspend fun signInWithGoogle(activity: Activity? = null): Result<AccountState.SignedIn>

    suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn>

    suspend fun signUpWithEmail(
        email: String,
        password: String,
        displayName: String = "",
    ): Result<AccountState.SignedIn>

    suspend fun sendPasswordReset(email: String): Result<Unit>

    suspend fun reauthenticateWithGoogle(activity: Activity? = null): Result<Unit>

    suspend fun reauthenticateWithEmail(password: String): Result<Unit>

    suspend fun signOut()

    suspend fun deleteAccount(onBeforeAuthDelete: suspend (uid: String) -> Result<Unit>): DeleteAccountOutcome
}
