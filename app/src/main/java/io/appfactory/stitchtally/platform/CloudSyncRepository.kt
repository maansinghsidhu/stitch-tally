package io.appfactory.stitchtally.platform

import io.appfactory.stitchtally.domain.engine.StitchTallyBackupPayload
import kotlinx.coroutines.flow.StateFlow

sealed interface CloudSyncStatus {
    data object Disabled : CloudSyncStatus

    data object Idle : CloudSyncStatus

    data object Syncing : CloudSyncStatus

    data class Synced(val lastSyncedEpochMs: Long, val itemCount: Int, val isPreview: Boolean = false) : CloudSyncStatus

    data class Error(val message: String) : CloudSyncStatus
}

/**
 * Isolated Cloud Firestore backup & sync abstraction.
 * `foss` provides a zero-network no-op; `play` targets the dedicated named Firestore database.
 */
interface CloudSyncRepository {
    val syncStatus: StateFlow<CloudSyncStatus>
    val isCloudSyncSupported: Boolean

    suspend fun syncBackup(uid: String, payload: StitchTallyBackupPayload): Result<CloudSyncStatus.Synced>

    suspend fun fetchLatestBackup(uid: String): Result<StitchTallyBackupPayload?>

    suspend fun deleteUserCloudData(uid: String): Result<Unit>

    fun resetStatus()
}
