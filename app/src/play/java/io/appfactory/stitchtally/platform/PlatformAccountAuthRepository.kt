package io.appfactory.stitchtally.platform

import android.app.Activity
import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import io.appfactory.stitchtally.BuildConfig
import io.appfactory.stitchtally.platform.FirebaseAuthHelpers.MIN_PASSWORD_LENGTH
import io.appfactory.stitchtally.platform.FirebaseAuthHelpers.clearCredentialStateBestEffort
import io.appfactory.stitchtally.platform.FirebaseAuthHelpers.executeCloudAccountDeletion
import io.appfactory.stitchtally.platform.FirebaseAuthHelpers.fetchGoogleCredential
import io.appfactory.stitchtally.platform.FirebaseAuthHelpers.isValidEmailFormat
import io.appfactory.stitchtally.platform.FirebaseAuthHelpers.mapFriendlyAuthError
import io.appfactory.stitchtally.platform.FirebaseAuthHelpers.previewEmailAccount
import io.appfactory.stitchtally.platform.FirebaseAuthHelpers.toSignedInState
import io.appfactory.stitchtally.platform.FirebaseAuthHelpers.validateEmailAndPassword
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

/**
 * Play-flavor Google OAuth (Credential Manager) + Email/Password Firebase Auth repository
 * pinned strictly to Identity Platform Tenant [DEFAULT_TENANT_ID] (`stitch-tally-bsqw3`).
 * Falls back cleanly to Local Preview when `google-services.json` is absent in public CI.
 */
class PlatformAccountAuthRepository(private val context: Context) : AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()
    override val supportsCloudAuth: Boolean = true

    override val isFirebaseConfigured: Boolean
        get() = FirebaseApp.getApps(context).isNotEmpty()

    private val isGoogleSignInConfigured: Boolean
        get() = isFirebaseConfigured && resolveWebClientId().isNotBlank()

    init {
        if (isFirebaseConfigured) {
            tenantAuth().currentUser?.let { user ->
                _accountState.value = user.toSignedInState()
            }
        }
    }

    override suspend fun signInWithGoogle(activity: Activity?): Result<AccountState.SignedIn> = when {
        !isGoogleSignInConfigured -> {
            val preview =
                AccountState.SignedIn(
                    uid = "preview-google-user",
                    displayName = "Merino Preview Crafter",
                    email = "preview@stitchtally.local",
                    provider = "Google OAuth (Preview)",
                    authMethod = AuthMethod.PREVIEW,
                    isPreviewSession = true,
                )
            _accountState.value = preview
            Result.success(preview)
        }
        activity == null ->
            Result.failure(
                IllegalStateException("Unable to launch Google Sign-In without an active screen."),
            )
        else -> {
            runCatching {
                val googleCred = fetchGoogleCredential(activity, resolveWebClientId())
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                val authResult = tenantAuth().signInWithCredential(firebaseCred).await()
                val user = checkNotNull(authResult.user) { "Sign-in succeeded but no user profile was returned." }
                val signedIn =
                    user.toSignedInState(
                        fallbackName = googleCred.displayName ?: "Google Crafter",
                        fallbackEmail = googleCred.id,
                        explicitMethod = AuthMethod.GOOGLE,
                    )
                _accountState.value = signedIn
                signedIn
            }.recoverCatching { throwable ->
                throw IllegalStateException(mapFriendlyAuthError(throwable), throwable)
            }
        }
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> {
        val cleanEmail = email.trim()
        val validationError = validateEmailAndPassword(cleanEmail, password)
        return when {
            validationError != null -> Result.failure(IllegalArgumentException(validationError))
            !isFirebaseConfigured -> {
                val preview = previewEmailAccount(cleanEmail, displayName = cleanEmail.substringBefore("@"))
                _accountState.value = preview
                Result.success(preview)
            }
            else ->
                runCatching {
                    val authResult = tenantAuth().signInWithEmailAndPassword(cleanEmail, password).await()
                    val user = checkNotNull(authResult.user) { "Unable to load account profile." }
                    val signedIn = user.toSignedInState(explicitMethod = AuthMethod.EMAIL_PASSWORD)
                    _accountState.value = signedIn
                    signedIn
                }.recoverCatching { throwable ->
                    throw IllegalStateException(mapFriendlyAuthError(throwable), throwable)
                }
        }
    }

    override suspend fun signUpWithEmail(
        email: String,
        password: String,
        displayName: String,
    ): Result<AccountState.SignedIn> {
        val cleanEmail = email.trim()
        val validationError = validateEmailAndPassword(cleanEmail, password)
        val trimmedName = displayName.trim().ifBlank { cleanEmail.substringBefore("@") }
        return when {
            validationError != null -> Result.failure(IllegalArgumentException(validationError))
            !isFirebaseConfigured -> {
                val preview = previewEmailAccount(cleanEmail, displayName = trimmedName)
                _accountState.value = preview
                Result.success(preview)
            }
            else ->
                runCatching {
                    val authResult = tenantAuth().createUserWithEmailAndPassword(cleanEmail, password).await()
                    val user = checkNotNull(authResult.user) { "Account created, please try signing in." }
                    val profileUpdate = UserProfileChangeRequest.Builder().setDisplayName(trimmedName).build()
                    runCatching { user.updateProfile(profileUpdate).await() }
                    val signedIn =
                        user.toSignedInState(
                            fallbackName = trimmedName,
                            fallbackEmail = cleanEmail,
                            explicitMethod = AuthMethod.EMAIL_PASSWORD,
                        )
                    _accountState.value = signedIn
                    signedIn
                }.recoverCatching { throwable ->
                    throw IllegalStateException(mapFriendlyAuthError(throwable), throwable)
                }
        }
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> {
        val cleanEmail = email.trim()
        return when {
            !isValidEmailFormat(cleanEmail) ->
                Result.failure(IllegalArgumentException("Enter a valid email address first."))
            !isFirebaseConfigured -> Result.success(Unit)
            else ->
                runCatching {
                    tenantAuth().sendPasswordResetEmail(cleanEmail).await()
                    Unit
                }.recoverCatching { throwable ->
                    throw IllegalStateException(mapFriendlyAuthError(throwable), throwable)
                }
        }
    }

    override suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit> {
        val current = _accountState.value
        val user = if (isFirebaseConfigured) tenantAuth().currentUser else null
        return when {
            current is AccountState.SignedIn && current.isPreviewSession -> Result.success(Unit)
            !isGoogleSignInConfigured || activity == null ->
                Result.failure(IllegalStateException("Google Sign-In is unavailable right now."))
            user == null -> Result.failure(IllegalStateException("No active signed-in session."))
            else ->
                runCatching {
                    val googleCred = fetchGoogleCredential(activity, resolveWebClientId())
                    val cred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                    user.reauthenticate(cred).await()
                    Unit
                }.recoverCatching { throwable ->
                    throw IllegalStateException(mapFriendlyAuthError(throwable), throwable)
                }
        }
    }

    override suspend fun reauthenticateWithEmail(password: String): Result<Unit> {
        val current = _accountState.value
        val user = if (isFirebaseConfigured) tenantAuth().currentUser else null
        val email = user?.email.orEmpty()
        return when {
            current is AccountState.SignedIn && current.isPreviewSession -> Result.success(Unit)
            user == null || email.isBlank() ->
                Result.failure(IllegalStateException("No email session found to verify."))
            password.length < MIN_PASSWORD_LENGTH ->
                Result.failure(IllegalArgumentException("Enter your password (at least 6 characters)."))
            else ->
                runCatching {
                    val cred = EmailAuthProvider.getCredential(email, password)
                    user.reauthenticate(cred).await()
                    Unit
                }.recoverCatching { throwable ->
                    throw IllegalStateException(mapFriendlyAuthError(throwable), throwable)
                }
        }
    }

    override suspend fun signOut() {
        if (isFirebaseConfigured) {
            runCatching { tenantAuth().signOut() }
        }
        if (isGoogleSignInConfigured) {
            clearCredentialStateBestEffort(context)
        }
        _accountState.value = AccountState.SignedOut
    }

    override suspend fun deleteAccount(
        onBeforeAuthDelete: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountOutcome {
        val current = _accountState.value
        val user = if (isFirebaseConfigured) tenantAuth().currentUser else null
        return when {
            current is AccountState.SignedIn && current.isPreviewSession -> {
                val cleanup = onBeforeAuthDelete(current.uid)
                if (cleanup.isSuccess) {
                    _accountState.value = AccountState.SignedOut
                    DeleteAccountOutcome.Deleted
                } else {
                    DeleteAccountOutcome.Error(
                        cleanup.exceptionOrNull()?.message ?: "Could not delete preview backup.",
                    )
                }
            }
            user == null -> {
                _accountState.value = AccountState.SignedOut
                DeleteAccountOutcome.Error("No active cloud account found. Sign in first to delete your cloud account.")
            }
            else ->
                executeCloudAccountDeletion(
                    context = context,
                    user = user,
                    onBeforeAuthDelete = onBeforeAuthDelete,
                    onDeleted = { _accountState.value = AccountState.SignedOut },
                )
        }
    }

    private fun resolveWebClientId(): String {
        if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()) return BuildConfig.GOOGLE_WEB_CLIENT_ID
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return if (resId != 0) context.getString(resId) else ""
    }

    private fun tenantAuth(): FirebaseAuth = FirebaseAuth.getInstance().apply {
        val configuredTenantId = BuildConfig.FIREBASE_TENANT_ID.ifBlank { DEFAULT_TENANT_ID }.trim()
        if (configuredTenantId.isNotEmpty() && tenantId != configuredTenantId) {
            setTenantId(configuredTenantId)
        }
    }

    private companion object {
        const val DEFAULT_TENANT_ID = "stitch-tally-bsqw3"
    }
}
