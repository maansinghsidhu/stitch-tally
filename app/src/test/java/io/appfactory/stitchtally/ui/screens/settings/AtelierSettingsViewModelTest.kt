package io.appfactory.stitchtally.ui.screens.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import io.appfactory.stitchtally.data.local.StitchTallyDatabase
import io.appfactory.stitchtally.data.preferences.StitchPreferencesRepository
import io.appfactory.stitchtally.data.repository.CraftExtrasRepository
import io.appfactory.stitchtally.data.repository.StitchTallyRepository
import io.appfactory.stitchtally.domain.engine.StitchTallyBackupPayload
import io.appfactory.stitchtally.domain.model.CounterProject
import io.appfactory.stitchtally.domain.model.CraftType
import io.appfactory.stitchtally.domain.model.LinkedCounter
import io.appfactory.stitchtally.domain.model.RowMilestoneNote
import io.appfactory.stitchtally.domain.model.YarnSkein
import io.appfactory.stitchtally.domain.model.YarnWeightCategory
import io.appfactory.stitchtally.platform.AccountState
import io.appfactory.stitchtally.platform.AppTier
import io.appfactory.stitchtally.platform.AuthMethod
import io.appfactory.stitchtally.platform.CloudSyncStatus
import io.appfactory.stitchtally.platform.DeleteAccountOutcome
import io.appfactory.stitchtally.platform.LocalPreviewEntitlementRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File
import java.nio.file.Files

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AtelierSettingsViewModelTest {
    private val mainDispatcher = UnconfinedTestDispatcher()
    private lateinit var database: StitchTallyDatabase
    private lateinit var tempDir: File

    @Before
    fun setUp() {
        Dispatchers.setMain(mainDispatcher)
        database =
            Room
                .inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), StitchTallyDatabase::class.java)
                .allowMainThreadQueries()
                .setQueryExecutor { it.run() }
                .setTransactionExecutor { it.run() }
                .build()
        tempDir = Files.createTempDirectory("stitch-vm-test").toFile()
    }

    @After
    fun tearDown() {
        database.close()
        tempDir.deleteRecursively()
        Dispatchers.resetMain()
    }

    private fun createSubject(scope: CoroutineScope, eventLog: MutableList<String> = mutableListOf()): SubjectBundle {
        val prefsStore =
            PreferenceDataStoreFactory.create(scope = scope) {
                File(tempDir, "prefs.preferences_pb")
            }
        val entStore =
            PreferenceDataStoreFactory.create(scope = scope) {
                File(tempDir, "entitlements.preferences_pb")
            }
        val prefsRepo = StitchPreferencesRepository(prefsStore)
        val stitchRepo =
            StitchTallyRepository(
                projectDao = database.projectDao(),
                linkedCounterDao = database.linkedCounterDao(),
                milestoneDao = database.milestoneDao(),
                yarnStashDao = database.yarnStashDao(),
                preferencesRepository = prefsRepo,
                database = database,
            )
        val craftRepo =
            CraftExtrasRepository(
                linkedCounterDao = database.linkedCounterDao(),
                milestoneDao = database.milestoneDao(),
                yarnStashDao = database.yarnStashDao(),
            )
        val entRepo = LocalPreviewEntitlementRepository(dataStore = entStore, scope = scope)
        val fakeAuth = FakeAccountAuthRepository(eventLog)
        val fakeCloud = FakeCloudSyncRepository(eventLog)
        val viewModel =
            AtelierSettingsViewModel(
                stitchRepository = stitchRepo,
                craftExtrasRepository = craftRepo,
                preferencesRepository = prefsRepo,
                entitlementRepository = entRepo,
                accountAuthRepository = fakeAuth,
                cloudSyncRepository = fakeCloud,
            )
        return SubjectBundle(
            viewModel = viewModel,
            stitchRepo = stitchRepo,
            craftRepo = craftRepo,
            entStore = entStore,
            fakeAuth = fakeAuth,
            fakeCloud = fakeCloud,
        )
    }

    private fun TestScope.subscribeState(viewModel: AtelierSettingsViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
    }

    @Test
    fun signInAndSignUpWithEmailUpdateAccountStateAndEmitCompletion() = runTest {
        val bundle = createSubject(backgroundScope)
        subscribeState(bundle.viewModel)

        bundle.viewModel.handleAuthAction(AuthAction.SignInWithEmail("knitter@atelier.test", "secret123"))
        val afterSignIn =
            bundle.viewModel.uiState.first {
                it.accountState is AccountState.SignedIn && it.authFlags.authCompletedEvent == 1
            }
        assertEquals("knitter@atelier.test", (afterSignIn.accountState as AccountState.SignedIn).email)

        bundle.viewModel.handleAuthAction(
            AuthAction.SignUpWithEmail("maker@atelier.test", "secret123", "Atelier Maker"),
        )
        val afterSignUp =
            bundle.viewModel.uiState.first {
                it.authFlags.authCompletedEvent == 2 &&
                    (it.accountState as? AccountState.SignedIn)?.displayName == "Atelier Maker"
            }
        assertEquals("maker@atelier.test", (afterSignUp.accountState as AccountState.SignedIn).email)
    }

    @Test
    fun signOutClearsAccountResetsCloudSyncAndPreservesLocalProjects() = runTest {
        val bundle = createSubject(backgroundScope)
        subscribeState(bundle.viewModel)
        bundle.stitchRepo.createProject(CounterProject(title = "Cable Scarf", updatedAtEpochMs = 100L))
        bundle.viewModel.handleAuthAction(AuthAction.SignInWithEmail("knitter@atelier.test", "secret123"))
        bundle.viewModel.uiState.first { it.accountState is AccountState.SignedIn }

        bundle.viewModel.handleAuthAction(AuthAction.SyncCloudNow)
        bundle.viewModel.uiState.first { it.syncStatus is CloudSyncStatus.Synced }

        bundle.viewModel.handleAuthAction(AuthAction.SignOut)
        val signedOutState =
            bundle.viewModel.uiState.first {
                it.accountState == AccountState.SignedOut && it.syncStatus == CloudSyncStatus.Idle
            }
        assertTrue(bundle.fakeCloud.resetCount > 0)
        assertEquals(listOf("Cable Scarf"), signedOutState.projects.map { it.title })
        assertEquals(1, database.projectDao().getProjectsSync().size)
    }

    @Test
    fun requestDeleteAccountRequiresRecentLoginDoesNotEraseCloudData() = runTest {
        val bundle = createSubject(backgroundScope)
        subscribeState(bundle.viewModel)
        bundle.viewModel.handleAuthAction(AuthAction.SignInWithEmail("knitter@atelier.test", "secret123"))
        bundle.viewModel.uiState.first { it.accountState is AccountState.SignedIn }

        bundle.fakeAuth.nextDeleteOutcome =
            DeleteAccountOutcome.RequiresRecentLogin(AuthMethod.EMAIL_PASSWORD, "Verify recent login")

        bundle.viewModel.handleAuthAction(AuthAction.RequestDeleteAccount)
        val reauthState =
            bundle.viewModel.uiState.first {
                it.authFlags.pendingReauthMethod == AuthMethod.EMAIL_PASSWORD
            }
        assertEquals("Verify recent login", reauthState.authFlags.errorMessage)
        assertTrue(bundle.fakeCloud.deletedUids.isEmpty())
        assertTrue(reauthState.accountState is AccountState.SignedIn)
    }

    @Test
    fun reauthenticateAndRetryDeleteErasesCloudBeforeAuthAndPreservesRoomProjects() = runTest {
        val eventLog = mutableListOf<String>()
        val bundle = createSubject(backgroundScope, eventLog)
        subscribeState(bundle.viewModel)
        bundle.stitchRepo.createProject(CounterProject(title = "Heirloom Shawl", updatedAtEpochMs = 200L))
        bundle.viewModel.handleAuthAction(AuthAction.SignInWithEmail("knitter@atelier.test", "secret123"))
        val signedIn = bundle.viewModel.uiState.first { it.accountState is AccountState.SignedIn }
        val uid = (signedIn.accountState as AccountState.SignedIn).uid

        bundle.fakeAuth.nextDeleteOutcome =
            DeleteAccountOutcome.RequiresRecentLogin(AuthMethod.EMAIL_PASSWORD, "Verify recent login")
        bundle.viewModel.handleAuthAction(AuthAction.RequestDeleteAccount)
        bundle.viewModel.uiState.first { it.authFlags.pendingReauthMethod == AuthMethod.EMAIL_PASSWORD }

        bundle.viewModel.handleAuthAction(AuthAction.ReauthAndDelete(activity = null, password = "secret123"))
        val finalState =
            bundle.viewModel.uiState.first {
                it.accountState == AccountState.SignedOut &&
                    it.authFlags.pendingReauthMethod == null &&
                    it.statusMessage == "Account & cloud backups deleted. On-device projects remain safe."
            }
        assertEquals(listOf("reauth_email", "delete_cloud:$uid", "delete_auth:$uid"), eventLog)
        assertNull(finalState.authFlags.errorMessage)
        assertEquals(listOf("Heirloom Shawl"), finalState.projects.map { it.title })
        assertEquals(1, database.projectDao().getProjectsSync().size)
    }

    @Test
    fun syncCloudNowUploadsPayloadAndRestorePurchasesRefreshesEntitlements() = runTest {
        val bundle = createSubject(backgroundScope)
        subscribeState(bundle.viewModel)
        bundle.stitchRepo.createProject(CounterProject(title = "Brioche Hat", updatedAtEpochMs = 300L))
        bundle.craftRepo.mutateYarnSkein(
            YarnSkein(brandName = "Malabrigo", colorway = "Archangel", dyeLot = "LOT-9"),
            insert = true,
        )
        bundle.viewModel.handleAuthAction(AuthAction.SignInWithEmail("knitter@atelier.test", "secret123"))
        bundle.viewModel.uiState.first { it.accountState is AccountState.SignedIn }

        bundle.viewModel.handleAuthAction(AuthAction.SyncCloudNow)
        val syncedState = bundle.viewModel.uiState.first { it.syncStatus is CloudSyncStatus.Synced }
        val syncStatus = syncedState.syncStatus as CloudSyncStatus.Synced
        assertEquals(2, syncStatus.itemCount)
        assertEquals(1, bundle.fakeCloud.syncedPayloads.size)

        val secondaryRepo = LocalPreviewEntitlementRepository(dataStore = bundle.entStore, scope = backgroundScope)
        secondaryRepo.setPreviewTier(AppTier.PRO)
        bundle.viewModel.restorePurchases()
        val restoredState =
            bundle.viewModel.uiState.first {
                it.tier == AppTier.PRO &&
                    it.statusMessage == "StitchTally Pro access restored on this device."
            }
        assertEquals("StitchTally Pro access restored on this device.", restoredState.statusMessage)
    }

    @Test
    fun restoreFromBackupPayloadRestoresEntitiesWithoutDuplicatesOrFkErrors() = runTest {
        val bundle = createSubject(backgroundScope)
        val payload =
            StitchTallyBackupPayload(
                exportedAtEpochMs = 1_700_000_000_000L,
                projects =
                listOf(
                    CounterProject(
                        id = 99L,
                        title = "Restored Cardigan",
                        craftType = CraftType.KNITTING,
                        currentRow = 14,
                        targetRows = 80,
                        updatedAtEpochMs = 500L,
                    ),
                ),
                linkedCounters =
                listOf(
                    LinkedCounter(id = 10L, projectId = 99L, name = "Cable Repeat", repeatLength = 8),
                    LinkedCounter(id = 11L, projectId = 777L, name = "Orphan Counter", repeatLength = 4),
                ),
                milestones =
                listOf(
                    RowMilestoneNote(
                        id = 20L,
                        projectId = 99L,
                        triggerRow = 20,
                        title = "Armhole Shaping",
                        instruction = "Bind off 4 sts",
                    ),
                ),
                yarnStash =
                listOf(
                    YarnSkein(
                        id = 30L,
                        brandName = "Holst Garn",
                        colorway = "Coast Tide",
                        dyeLot = "HG-12",
                        weightCategory = YarnWeightCategory.FINGERING,
                        allocatedProjectId = 99L,
                    ),
                ),
            )

        val firstCount = bundle.stitchRepo.restoreFromBackupPayload(payload)
        assertEquals(2, firstCount)

        val projects = database.projectDao().getProjectsSync()
        assertEquals(1, projects.size)
        val newProjectId = projects.first().id
        assertEquals(1, database.linkedCounterDao().getLinkedCountersSync(newProjectId).size)
        assertEquals(1, database.milestoneDao().getMilestonesSync(newProjectId).size)
        assertEquals(newProjectId, database.yarnStashDao().getAllYarnSync().first().allocatedProjectId)

        val secondCount = bundle.stitchRepo.restoreFromBackupPayload(payload)
        assertEquals(0, secondCount)
        assertEquals(1, database.projectDao().getProjectsSync().size)
        assertEquals(1, database.linkedCounterDao().getAllLinkedCountersSync().size)
        assertEquals(1, database.milestoneDao().getAllMilestonesSync().size)
        assertEquals(1, database.yarnStashDao().getAllYarnSync().size)
    }

    private data class SubjectBundle(
        val viewModel: AtelierSettingsViewModel,
        val stitchRepo: StitchTallyRepository,
        val craftRepo: CraftExtrasRepository,
        val entStore: DataStore<Preferences>,
        val fakeAuth: FakeAccountAuthRepository,
        val fakeCloud: FakeCloudSyncRepository,
    )
}
