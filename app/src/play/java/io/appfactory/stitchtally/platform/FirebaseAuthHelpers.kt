package io.appfactory.stitchtally.platform

import android.app.Activity
import android.content.Context
import android.util.Patterns
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

internal object FirebaseAuthHelpers {
    const val MIN_PASSWORD_LENGTH = 6
    const val RECENT_LOGIN_WINDOW_MS = 5 * 60 * 1000L

    suspend fun fetchGoogleCredential(activity: Activity, webClientId: String): GoogleIdTokenCredential {
        val googleIdOption =
            GetGoogleIdOption
                .Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
        val response = CredentialManager.create(activity).getCredential(activity, request)
        return GoogleIdTokenCredential.createFrom(response.credential.data)
    }

    suspend fun clearCredentialStateBestEffort(context: Context) {
        withTimeoutOrNull(1_500L) {
            runCatching {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }
        }
    }

    suspend fun executeCloudAccountDeletion(
        context: Context,
        user: FirebaseUser,
        onBeforeAuthDelete: suspend (uid: String) -> Result<Unit>,
        onDeleted: () -> Unit,
    ): DeleteAccountOutcome {
        runCatching { user.reload().await() }
        val method = detectAuthMethod(user)
        val lastSignInMs = user.metadata?.lastSignInTimestamp ?: 0L
        val isRecentSignIn =
            lastSignInMs > 0L && (System.currentTimeMillis() - lastSignInMs) <= RECENT_LOGIN_WINDOW_MS

        return if (!isRecentSignIn) {
            DeleteAccountOutcome.RequiresRecentLogin(
                authMethod = method,
                message = "For your security, verify your sign-in before deleting your cloud account.",
            )
        } else {
            val dataDelete = onBeforeAuthDelete(user.uid)
            if (dataDelete.isFailure) {
                DeleteAccountOutcome.Error(
                    dataDelete.exceptionOrNull()?.message ?: "Failed to erase cloud backups. Account not deleted.",
                )
            } else {
                deleteFirebaseUserSafely(context, user, method, onDeleted)
            }
        }
    }

    private suspend fun deleteFirebaseUserSafely(
        context: Context,
        user: FirebaseUser,
        method: AuthMethod,
        onDeleted: () -> Unit,
    ): DeleteAccountOutcome = try {
        user.delete().await()
        clearCredentialStateBestEffort(context)
        onDeleted()
        DeleteAccountOutcome.Deleted
    } catch (_: FirebaseAuthRecentLoginRequiredException) {
        DeleteAccountOutcome.RequiresRecentLogin(
            authMethod = method,
            message = "Please sign in again to confirm permanent account deletion.",
        )
    } catch (error: Exception) {
        DeleteAccountOutcome.Error(mapFriendlyAuthError(error))
    }

    fun FirebaseUser.toSignedInState(
        fallbackName: String = "Atelier Crafter",
        fallbackEmail: String = "",
        explicitMethod: AuthMethod? = null,
    ): AccountState.SignedIn {
        val method = explicitMethod ?: detectAuthMethod(this)
        val providerLabel =
            if (method == AuthMethod.GOOGLE) "Google · StitchTally Cloud" else "Email · StitchTally Cloud"
        return AccountState.SignedIn(
            uid = uid,
            displayName = displayName?.takeIf { it.isNotBlank() } ?: fallbackName,
            email = email?.takeIf { it.isNotBlank() } ?: fallbackEmail,
            provider = providerLabel,
            authMethod = method,
            isPreviewSession = false,
        )
    }

    fun detectAuthMethod(user: FirebaseUser): AuthMethod {
        val isGoogle = user.providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID }
        return if (isGoogle) AuthMethod.GOOGLE else AuthMethod.EMAIL_PASSWORD
    }

    fun previewEmailAccount(email: String, displayName: String): AccountState.SignedIn = AccountState.SignedIn(
        uid = "preview-email-${email.hashCode().toUInt()}",
        displayName = displayName,
        email = email,
        provider = "Email (Preview)",
        authMethod = AuthMethod.PREVIEW,
        isPreviewSession = true,
    )

    fun validateEmailAndPassword(email: String, password: String): String? = when {
        !isValidEmailFormat(email) -> "Please enter a valid email address."
        password.length < MIN_PASSWORD_LENGTH -> "Password must be at least $MIN_PASSWORD_LENGTH characters."
        else -> null
    }

    fun isValidEmailFormat(email: String): Boolean =
        email.isNotBlank() && Patterns.EMAIL_ADDRESS.matcher(email).matches()

    fun mapFriendlyAuthError(throwable: Throwable): String = when (throwable) {
        is GetCredentialCancellationException -> "Sign-in was cancelled."
        is NoCredentialException ->
            "No Google account is available on this device. Add one in Settings or sign in with Email."
        is FirebaseNetworkException -> "You appear to be offline. Check your connection and try again."
        is FirebaseAuthWeakPasswordException -> "Choose a stronger password (at least 6 characters)."
        is FirebaseAuthUserCollisionException -> "An account with that email already exists. Try signing in instead."
        is FirebaseAuthInvalidUserException -> "No StitchTally account was found for that email address."
        is FirebaseAuthInvalidCredentialsException -> "Incorrect email or password. Please check and try again."
        is FirebaseAuthRecentLoginRequiredException -> "Please sign in again before completing this sensitive action."
        is FirebaseTooManyRequestsException -> "Too many attempts. Please wait a moment and try again."
        else -> "Could not complete sign-in right now. Check your connection or continue offline."
    }
}
