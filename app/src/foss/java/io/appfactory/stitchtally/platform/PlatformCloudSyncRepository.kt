package io.appfactory.stitchtally.platform

import io.appfactory.stitchtally.domain.engine.StitchTallyBackupPayload
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Zero-Firebase, 100% offline stub for the FOSS flavor.
 */
class PlatformCloudSyncRepository : CloudSyncRepository {
    private val _syncStatus = MutableStateFlow<CloudSyncStatus>(CloudSyncStatus.Disabled)
    override val syncStatus: StateFlow<CloudSyncStatus> = _syncStatus.asStateFlow()
    override val isCloudSyncSupported: Boolean = false

    override suspend fun syncBackup(uid: String, payload: StitchTallyBackupPayload): Result<CloudSyncStatus.Synced> =
        Result.failure(UnsupportedOperationException("Cloud sync is disabled in FOSS builds. Use JSON Backup."))

    override suspend fun fetchLatestBackup(uid: String): Result<StitchTallyBackupPayload?> =
        Result.failure(UnsupportedOperationException("Cloud sync is disabled in FOSS builds."))

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> = Result.success(Unit)

    override fun resetStatus() {
        _syncStatus.value = CloudSyncStatus.Disabled
    }
}
