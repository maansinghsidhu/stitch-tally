package io.appfactory.stitchtally.ui.screens.settings

import android.app.Activity
import io.appfactory.stitchtally.domain.engine.StitchTallyBackupPayload
import io.appfactory.stitchtally.platform.AccountAuthRepository
import io.appfactory.stitchtally.platform.AccountState
import io.appfactory.stitchtally.platform.AuthMethod
import io.appfactory.stitchtally.platform.CloudSyncRepository
import io.appfactory.stitchtally.platform.CloudSyncStatus
import io.appfactory.stitchtally.platform.DeleteAccountOutcome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeAccountAuthRepository(
    private val eventLog: MutableList<String> = mutableListOf(),
) : AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()
    override val isFirebaseConfigured: Boolean = true
    override val supportsCloudAuth: Boolean = true

    var nextDeleteOutcome: DeleteAccountOutcome? = null

    override suspend fun signInWithGoogle(activity: Activity?): Result<AccountState.SignedIn> {
        val signedIn =
            AccountState.SignedIn(
                uid = "uid-google-1",
                displayName = "Google Crafter",
                email = "google@stitchtally.test",
                provider = "Google",
                authMethod = AuthMethod.GOOGLE,
            )
        _accountState.value = signedIn
        return Result.success(signedIn)
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> {
        val signedIn =
            AccountState.SignedIn(
                uid = "uid-email-1",
                displayName = email.substringBefore("@"),
                email = email,
                provider = "Email",
                authMethod = AuthMethod.EMAIL_PASSWORD,
            )
        _accountState.value = signedIn
        return Result.success(signedIn)
    }

    override suspend fun signUpWithEmail(
        email: String,
        password: String,
        displayName: String,
    ): Result<AccountState.SignedIn> {
        val name = displayName.ifBlank { email.substringBefore("@") }
        val signedIn =
            AccountState.SignedIn(
                uid = "uid-email-2",
                displayName = name,
                email = email,
                provider = "Email",
                authMethod = AuthMethod.EMAIL_PASSWORD,
            )
        _accountState.value = signedIn
        return Result.success(signedIn)
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> = Result.success(Unit)

    override suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit> {
        eventLog += "reauth_google"
        nextDeleteOutcome = null
        return Result.success(Unit)
    }

    override suspend fun reauthenticateWithEmail(password: String): Result<Unit> {
        eventLog += "reauth_email"
        nextDeleteOutcome = null
        return Result.success(Unit)
    }

    override suspend fun signOut() {
        eventLog += "sign_out"
        _accountState.value = AccountState.SignedOut
    }

    override suspend fun deleteAccount(
        onBeforeAuthDelete: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountOutcome {
        val forced = nextDeleteOutcome
        val current = _accountState.value as? AccountState.SignedIn
        return when {
            forced != null -> forced
            current == null -> DeleteAccountOutcome.Error("Not signed in")
            else -> {
                val cleanup = onBeforeAuthDelete(current.uid)
                if (cleanup.isFailure) {
                    DeleteAccountOutcome.Error("Cloud cleanup failed")
                } else {
                    eventLog += "delete_auth:${current.uid}"
                    _accountState.value = AccountState.SignedOut
                    DeleteAccountOutcome.Deleted
                }
            }
        }
    }
}

class FakeCloudSyncRepository(
    private val eventLog: MutableList<String> = mutableListOf(),
) : CloudSyncRepository {
    private val _syncStatus = MutableStateFlow<CloudSyncStatus>(CloudSyncStatus.Idle)
    override val syncStatus: StateFlow<CloudSyncStatus> = _syncStatus.asStateFlow()
    override val isCloudSyncSupported: Boolean = true

    val syncedPayloads = mutableListOf<StitchTallyBackupPayload>()
    val deletedUids = mutableListOf<String>()
    var resetCount: Int = 0
    var storedBackup: StitchTallyBackupPayload? = null

    override suspend fun syncBackup(uid: String, payload: StitchTallyBackupPayload): Result<CloudSyncStatus.Synced> {
        syncedPayloads += payload
        storedBackup = payload
        eventLog += "sync:$uid"
        val synced =
            CloudSyncStatus.Synced(
                lastSyncedEpochMs = payload.exportedAtEpochMs,
                itemCount = payload.projects.size + payload.yarnStash.size,
                isPreview = false,
            )
        _syncStatus.value = synced
        return Result.success(synced)
    }

    override suspend fun fetchLatestBackup(uid: String): Result<StitchTallyBackupPayload?> =
        Result.success(storedBackup)

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> {
        deletedUids += uid
        storedBackup = null
        eventLog += "delete_cloud:$uid"
        _syncStatus.value = CloudSyncStatus.Idle
        return Result.success(Unit)
    }

    override fun resetStatus() {
        resetCount += 1
        _syncStatus.value = CloudSyncStatus.Idle
    }
}
