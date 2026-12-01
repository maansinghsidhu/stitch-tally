package io.appfactory.stitchtally.platform

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.appfactory.stitchtally.data.preferences.StitchPreferencesRepository
import io.appfactory.stitchtally.domain.model.MeasurementUnit
import io.appfactory.stitchtally.domain.model.ThemePreference
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.nio.file.Files

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class EntitlementAndPreferencesTest {
    @Test
    fun localPreviewEntitlementTogglesAndPersistsAcrossRefresh() =
        runTest {
            val dataStore =
                PreferenceDataStoreFactory.create(scope = backgroundScope) {
                    File(Files.createTempDirectory("ds").toFile(), "prefs.preferences_pb")
                }
            val repo = LocalPreviewEntitlementRepository(dataStore = dataStore, scope = backgroundScope)
            advanceUntilIdle()

            assertEquals(AppTier.FREE, repo.tier.value)
            assertEquals(EntitlementSource.DEFAULT_FREE, repo.source.value)

            repo.setPreviewTier(AppTier.PRO)
            assertEquals(AppTier.PRO, repo.tier.value)
            assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, repo.source.value)

            repo.refreshEntitlements()
            assertEquals(AppTier.PRO, repo.tier.value)
            assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, repo.source.value)

            val reloadedRepo = LocalPreviewEntitlementRepository(dataStore = dataStore, scope = backgroundScope)
            advanceUntilIdle()
            assertEquals(AppTier.PRO, reloadedRepo.tier.value)
            assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, reloadedRepo.source.value)

            reloadedRepo.setPreviewTier(AppTier.FREE)
            reloadedRepo.refreshEntitlements()
            assertEquals(AppTier.FREE, reloadedRepo.tier.value)
            assertEquals(EntitlementSource.DEFAULT_FREE, reloadedRepo.source.value)
        }

    @Test
    fun stitchPreferencesRepositoryPersistsSettings() =
        runTest {
            val dataStore =
                PreferenceDataStoreFactory.create(scope = backgroundScope) {
                    File(Files.createTempDirectory("ds").toFile(), "prefs.preferences_pb")
                }
            val prefsRepo = StitchPreferencesRepository(dataStore = dataStore)

            val initial = prefsRepo.getSync()
            assertEquals(ThemePreference.SYSTEM, initial.themePreference)
            assertFalse(initial.useDynamicColor)
            assertFalse(initial.volumeKeyCounting)
            assertTrue(initial.hapticsEnabled)
            assertEquals(MeasurementUnit.METRIC_CM, initial.preferredUnit)

            prefsRepo.setThemePreference(ThemePreference.DARK)
            prefsRepo.setDynamicColor(true)
            prefsRepo.setVolumeKeyCounting(true)
            prefsRepo.setHapticsEnabled(false)
            prefsRepo.setPreferredUnit(MeasurementUnit.IMPERIAL_IN)

            val updated = prefsRepo.preferences.first()
            assertEquals(ThemePreference.DARK, updated.themePreference)
            assertTrue(updated.useDynamicColor)
            assertTrue(updated.volumeKeyCounting)
            assertFalse(updated.hapticsEnabled)
            assertEquals(MeasurementUnit.IMPERIAL_IN, updated.preferredUnit)
        }
}
