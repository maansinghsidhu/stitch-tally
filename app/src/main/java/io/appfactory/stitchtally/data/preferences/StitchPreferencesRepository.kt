package io.appfactory.stitchtally.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.stitchtally.domain.model.MeasurementUnit
import io.appfactory.stitchtally.domain.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.stitchPrefsDataStore by preferencesDataStore(
    name = "stitch_tally_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

data class StitchPreferences(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val useDynamicColor: Boolean = false,
    val keepScreenAwake: Boolean = true,
    val volumeKeyCounting: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val preferredUnit: MeasurementUnit = MeasurementUnit.METRIC_CM,
    val onboardingTipDismissed: Boolean = false,
    val activeProjectId: Long = -1L,
    val seededStarterData: Boolean = false,
)

class StitchPreferencesRepository(private val dataStore: DataStore<Preferences>) {
    constructor(context: Context) : this(context.stitchPrefsDataStore)

    private object Keys {
        val THEME = stringPreferencesKey("theme_preference")
        val DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val KEEP_SCREEN_AWAKE = booleanPreferencesKey("keep_screen_awake")
        val VOLUME_KEY_COUNTING = booleanPreferencesKey("volume_key_counting")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val PREFERRED_UNIT = stringPreferencesKey("preferred_unit")
        val ONBOARDING_DISMISSED = booleanPreferencesKey("onboarding_tip_dismissed")
        val ACTIVE_PROJECT_ID = longPreferencesKey("active_project_id")
        val SEEDED_STARTER = booleanPreferencesKey("seeded_starter_data")
    }

    val preferences: Flow<StitchPreferences> =
        dataStore.data
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }.map { prefs ->
                StitchPreferences(
                    themePreference =
                    runCatching {
                        ThemePreference.valueOf(prefs[Keys.THEME] ?: ThemePreference.SYSTEM.name)
                    }.getOrDefault(ThemePreference.SYSTEM),
                    useDynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
                    keepScreenAwake = prefs[Keys.KEEP_SCREEN_AWAKE] ?: true,
                    volumeKeyCounting = prefs[Keys.VOLUME_KEY_COUNTING] ?: false,
                    hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                    preferredUnit =
                    runCatching {
                        MeasurementUnit.valueOf(prefs[Keys.PREFERRED_UNIT] ?: MeasurementUnit.METRIC_CM.name)
                    }.getOrDefault(MeasurementUnit.METRIC_CM),
                    onboardingTipDismissed = prefs[Keys.ONBOARDING_DISMISSED] ?: false,
                    activeProjectId = prefs[Keys.ACTIVE_PROJECT_ID] ?: -1L,
                    seededStarterData = prefs[Keys.SEEDED_STARTER] ?: false,
                )
            }

    suspend fun getSync(): StitchPreferences = preferences.first()

    suspend fun setThemePreference(theme: ThemePreference) {
        dataStore.edit { it[Keys.THEME] = theme.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setKeepScreenAwake(enabled: Boolean) {
        dataStore.edit { it[Keys.KEEP_SCREEN_AWAKE] = enabled }
    }

    suspend fun setVolumeKeyCounting(enabled: Boolean) {
        dataStore.edit { it[Keys.VOLUME_KEY_COUNTING] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setPreferredUnit(unit: MeasurementUnit) {
        dataStore.edit { it[Keys.PREFERRED_UNIT] = unit.name }
    }

    suspend fun dismissOnboardingTip() {
        dataStore.edit { it[Keys.ONBOARDING_DISMISSED] = true }
    }

    suspend fun setActiveProjectId(projectId: Long) {
        dataStore.edit { it[Keys.ACTIVE_PROJECT_ID] = projectId }
    }

    suspend fun markStarterSeeded() {
        dataStore.edit { it[Keys.SEEDED_STARTER] = true }
    }
}
