package io.appfactory.stitchtally.platform

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import io.appfactory.stitchtally.BuildConfig
import io.appfactory.stitchtally.domain.engine.ProjectBackupSerializer
import io.appfactory.stitchtally.domain.engine.StitchTallyBackupPayload
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

/**
 * Play-flavor Cloud Firestore backup repository pinned strictly to the
 * isolated Named Firestore Database [DEFAULT_DATABASE_ID] (`stitch-tally`).
 * Automatically provides Local Preview sync when `google-services.json` is absent.
 */
class PlatformCloudSyncRepository(private val context: Context) : CloudSyncRepository {
    private val _syncStatus = MutableStateFlow<CloudSyncStatus>(CloudSyncStatus.Idle)
    override val syncStatus: StateFlow<CloudSyncStatus> = _syncStatus.asStateFlow()
    override val isCloudSyncSupported: Boolean = true

    private var previewSnapshot: StitchTallyBackupPayload? = null

    private val isFirestoreReady: Boolean
        get() = FirebaseApp.getApps(context).isNotEmpty()

    private fun isolatedFirestore(): FirebaseFirestore {
        val dbId = BuildConfig.FIRESTORE_DATABASE_ID.ifBlank { DEFAULT_DATABASE_ID }.trim()
        return FirebaseFirestore.getInstance(FirebaseApp.getInstance(), dbId)
    }

    override suspend fun syncBackup(uid: String, payload: StitchTallyBackupPayload): Result<CloudSyncStatus.Synced> {
        val encodedJson = ProjectBackupSerializer.encodeBackup(payload)
        return if (encodedJson.toByteArray(Charsets.UTF_8).size > MAX_PAYLOAD_BYTES) {
            val msg = "Backup exceeds the 512 KB cloud snapshot limit. Use local JSON Backup instead."
            _syncStatus.value = CloudSyncStatus.Error(msg)
            Result.failure(IllegalStateException(msg))
        } else {
            executeSyncUpload(uid, payload, encodedJson)
        }
    }

    private suspend fun executeSyncUpload(
        uid: String,
        payload: StitchTallyBackupPayload,
        encodedJson: String,
    ): Result<CloudSyncStatus.Synced> {
        _syncStatus.value = CloudSyncStatus.Syncing
        val itemCount = (payload.projects.size + payload.yarnStash.size).coerceIn(0, MAX_ITEM_COUNT)
        val now = payload.exportedAtEpochMs.coerceAtLeast(System.currentTimeMillis())

        return if (!isFirestoreReady || uid.startsWith("preview-")) {
            previewSnapshot = payload
            val synced = CloudSyncStatus.Synced(lastSyncedEpochMs = now, itemCount = itemCount, isPreview = true)
            _syncStatus.value = synced
            Result.success(synced)
        } else {
            runCatching {
                val docData =
                    mapOf(
                        "updatedAtMs" to now,
                        "payloadJson" to encodedJson,
                        "itemCount" to itemCount,
                    )
                isolatedFirestore()
                    .collection("users")
                    .document(uid)
                    .collection("backups")
                    .document(BACKUP_DOC_ID)
                    .set(docData)
                    .await()

                val synced = CloudSyncStatus.Synced(lastSyncedEpochMs = now, itemCount = itemCount, isPreview = false)
                _syncStatus.value = synced
                synced
            }.onFailure { error ->
                _syncStatus.value = CloudSyncStatus.Error(mapSyncError(error))
            }
        }
    }

    override suspend fun fetchLatestBackup(uid: String): Result<StitchTallyBackupPayload?> {
        if (!isFirestoreReady || uid.startsWith("preview-")) {
            return Result.success(previewSnapshot)
        }

        return runCatching {
            val snapshot =
                isolatedFirestore()
                    .collection("users")
                    .document(uid)
                    .collection("backups")
                    .document(BACKUP_DOC_ID)
                    .get()
                    .await()
            val rawJson = snapshot.getString("payloadJson")
            if (rawJson.isNullOrBlank()) {
                null
            } else {
                ProjectBackupSerializer.decodeBackup(rawJson).getOrThrow()
            }
        }.recoverCatching { throwable ->
            throw IllegalStateException(mapSyncError(throwable), throwable)
        }
    }

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> {
        previewSnapshot = null
        if (!isFirestoreReady || uid.startsWith("preview-")) {
            _syncStatus.value = CloudSyncStatus.Idle
            return Result.success(Unit)
        }

        return runCatching {
            val userDoc = isolatedFirestore().collection("users").document(uid)
            val backups = userDoc.collection("backups").get().await()
            backups.documents.forEach { it.reference.delete().await() }
            val prefs = userDoc.collection("preferences").get().await()
            prefs.documents.forEach { it.reference.delete().await() }
            _syncStatus.value = CloudSyncStatus.Idle
            Unit
        }.recoverCatching { throwable ->
            throw IllegalStateException(mapSyncError(throwable), throwable)
        }
    }

    override fun resetStatus() {
        _syncStatus.value = CloudSyncStatus.Idle
    }

    private fun mapSyncError(throwable: Throwable): String = when (throwable) {
        is FirebaseFirestoreException ->
            when (throwable.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "Cloud access denied for this session. Try signing out and back in."
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    "Cloud sync is currently offline. Your local data is safe."
                else -> "Could not sync with cloud right now. Try again shortly."
            }
        else -> "Could not reach cloud storage. Your projects remain saved on this device."
    }

    private companion object {
        const val DEFAULT_DATABASE_ID = "stitch-tally"
        const val BACKUP_DOC_ID = "latest"
        const val MAX_PAYLOAD_BYTES = 524_288
        const val MAX_ITEM_COUNT = 100_000
    }
}
