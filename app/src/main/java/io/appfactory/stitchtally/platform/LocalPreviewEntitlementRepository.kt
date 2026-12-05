package io.appfactory.stitchtally.platform

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.stitchtally.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException

private val Context.entitlementDataStore by preferencesDataStore(
    name = "entitlements",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * Local DataStore-backed EntitlementRepository for pre-Play-Console builds and FOSS builds.
 * Lets users and QA toggle between FREE and PRO_PREVIEW at runtime with zero billing dependency.
 */
class LocalPreviewEntitlementRepository(
    private val dataStore: DataStore<Preferences>,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : EntitlementRepository {
    constructor(
        context: Context,
        scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    ) : this(context.entitlementDataStore, scope)

    private val tierKey = stringPreferencesKey("preview_tier")
    private val _tier = MutableStateFlow(AppTier.FREE)
    private val _source = MutableStateFlow(EntitlementSource.DEFAULT_FREE)
    private val stateMutex = Mutex()

    @Volatile
    private var hasExplicitTierMutation = false

    override val tier: StateFlow<AppTier> = _tier.asStateFlow()
    override val source: StateFlow<EntitlementSource> = _source.asStateFlow()
    override val isBillingLive: Boolean = BuildConfig.BILLING_ENABLED

    init {
        scope.launch { refreshEntitlementsInternal(skipIfMutated = true) }
    }

    override suspend fun setPreviewTier(tier: AppTier) {
        hasExplicitTierMutation = true
        stateMutex.withLock {
            dataStore.edit { prefs ->
                prefs[tierKey] = tier.name
            }
            applyTier(tier)
        }
    }

    override suspend fun refreshEntitlements() {
        refreshEntitlementsInternal(skipIfMutated = false)
    }

    private suspend fun refreshEntitlementsInternal(skipIfMutated: Boolean) {
        stateMutex.withLock {
            if (skipIfMutated && hasExplicitTierMutation) return@withLock
            runCatching {
                val prefs =
                    dataStore.data
                        .catch { exception ->
                            if (exception is IOException) {
                                emit(emptyPreferences())
                            } else {
                                throw exception
                            }
                        }.first()
                val saved = prefs[tierKey]
                val parsed = runCatching { AppTier.valueOf(saved ?: AppTier.FREE.name) }.getOrDefault(AppTier.FREE)
                applyTier(parsed)
            }.onFailure { error ->
                if (error is CancellationException) throw error
            }
        }
    }

    private fun applyTier(newTier: AppTier) {
        _tier.value = newTier
        _source.value =
            if (newTier == AppTier.PRO) {
                EntitlementSource.LOCAL_PREVIEW_UNLOCK
            } else {
                EntitlementSource.DEFAULT_FREE
            }
    }
}
