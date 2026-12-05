package io.appfactory.stitchtally

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextReplacement
import io.appfactory.stitchtally.domain.engine.StitchTallyBackupPayload
import io.appfactory.stitchtally.domain.model.CounterProject
import io.appfactory.stitchtally.platform.AccountState
import io.appfactory.stitchtally.platform.AuthMethod
import io.appfactory.stitchtally.platform.CloudSyncStatus
import io.appfactory.stitchtally.platform.DeleteAccountOutcome
import io.appfactory.stitchtally.platform.PlatformAccountAuthRepository
import io.appfactory.stitchtally.platform.PlatformCloudSyncRepository
import io.appfactory.stitchtally.ui.screens.auth.AuthScreen
import io.appfactory.stitchtally.ui.screens.settings.AtelierSettingsUiState
import io.appfactory.stitchtally.ui.screens.settings.AuthAction
import io.appfactory.stitchtally.ui.screens.settings.AuthUiFlags
import io.appfactory.stitchtally.ui.screens.settings.SettingsScreen
import io.appfactory.stitchtally.ui.screens.settings.StudioHubLinks
import io.appfactory.stitchtally.ui.theme.StitchTallyTheme
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows

@RunWith(RobolectricTestRunner::class)
class PlayAuthAndCloudSyncTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun authScreenPlayModeSupportsGoogleEmailSignInAndOfflineEscape() {
        val dispatched = mutableListOf<AuthAction>()
        var dismissedOffline = false

        composeRule.setContent {
            StitchTallyTheme {
                AuthScreen(
                    supportsCloudAuth = true,
                    authFlags = AuthUiFlags(),
                    onAuthAction = { dispatched += it },
                    onDismissOffline = { dismissedOffline = true },
                )
            }
        }

        composeRule.onNodeWithTag("btn_google_sign_in").performScrollTo().performClick()
        assertTrue(dispatched.any { it is AuthAction.SignInWithGoogle })

        composeRule.onNodeWithTag("input_auth_name").assertDoesNotExist()
        composeRule.onNodeWithTag("input_auth_email").performScrollTo().performTextReplacement("crafter@stitch.test")
        composeRule.onNodeWithTag("input_auth_password").performScrollTo().performTextReplacement("yarn1234")
        composeRule.onNodeWithTag("btn_auth_submit_email").performScrollTo().performClick()
        assertTrue(
            dispatched.any {
                it is AuthAction.SignInWithEmail &&
                    it.email == "crafter@stitch.test" &&
                    it.password == "yarn1234"
            },
        )

        composeRule.onNodeWithTag("btn_continue_offline").performScrollTo().performClick()
        assertTrue(dismissedOffline)
    }

    @Test
    fun authScreenPlayModeSupportsCreateAccountToggleAndSubmit() {
        val dispatched = mutableListOf<AuthAction>()

        composeRule.setContent {
            StitchTallyTheme {
                AuthScreen(
                    supportsCloudAuth = true,
                    authFlags = AuthUiFlags(),
                    onAuthAction = { dispatched += it },
                    onDismissOffline = {},
                )
            }
        }

        composeRule.onNodeWithTag("auth_mode_sign_up").performScrollTo().performClick()
        composeRule.onNodeWithTag("auth_mode_sign_up").assertIsSelected()
        composeRule.onNodeWithTag("btn_forgot_password").assertDoesNotExist()
        composeRule.onNodeWithTag("input_auth_name").performScrollTo().performTextReplacement("Merino Maker")
        composeRule.onNodeWithTag("input_auth_email").performScrollTo().performTextReplacement("maker@stitch.test")
        composeRule.onNodeWithTag("input_auth_password").performScrollTo().performTextReplacement("yarn1234")
        composeRule.onNodeWithTag("btn_auth_submit_email").performScrollTo().performClick()
        assertTrue(
            dispatched.any {
                it is AuthAction.SignUpWithEmail &&
                    it.displayName == "Merino Maker" &&
                    it.email == "maker@stitch.test"
            },
        )
    }

    @Test
    fun authScreenPlayModeSupportsForgotPasswordDialog() {
        val dispatched = mutableListOf<AuthAction>()

        composeRule.setContent {
            StitchTallyTheme {
                AuthScreen(
                    supportsCloudAuth = true,
                    authFlags = AuthUiFlags(),
                    onAuthAction = { dispatched += it },
                    onDismissOffline = {},
                )
            }
        }

        composeRule.onNodeWithTag("btn_forgot_password").performScrollTo().performClick()
        composeRule.onNodeWithText("Reset Password").assertIsDisplayed()
        composeRule.onNodeWithTag("input_reset_email").performTextReplacement("reset@stitch.test")
        composeRule.onNodeWithTag("btn_confirm_reset_password").performClick()
        assertTrue(
            dispatched.any {
                it is AuthAction.SendPasswordReset && it.email == "reset@stitch.test"
            },
        )
    }

    @Test
    fun settingsScreenPlayModeSignedInTriggersLogoutAndTwoStepDeleteDialogs() {
        val dispatched = mutableListOf<AuthAction>()
        val signedInState =
            AtelierSettingsUiState(
                supportsCloudAuth = true,
                accountState =
                AccountState.SignedIn(
                    uid = "uid-play-1",
                    displayName = "Nordic Crafter",
                    email = "nordic@stitch.test",
                    provider = "Email · StitchTally Cloud",
                    authMethod = AuthMethod.EMAIL_PASSWORD,
                ),
            )

        composeRule.setContent {
            StitchTallyTheme {
                SettingsScreen(
                    state = signedInState,
                    onToggleProPreview = {},
                    onPreferenceAction = {},
                    onAuthAction = { dispatched += it },
                    onOpenAuth = {},
                    onOpenSubscription = {},
                    onExportJson = {},
                    onImportJson = {},
                    onExportPdf = {},
                    onClearCache = {},
                    onOpenLegal = {},
                )
            }
        }

        composeRule.onNodeWithTag("settings_screen_list").performScrollToKey("account_sync_card")
        composeRule.onNodeWithTag("btn_account_delete_web").performClick()
        val deleteHubIntent = Shadows.shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
        assertNotNull(deleteHubIntent)
        assertEquals(StudioHubLinks.DELETE_ACCOUNT_URL, deleteHubIntent.dataString)

        composeRule.onNodeWithTag("btn_logout").performClick()
        composeRule.onNodeWithTag("btn_confirm_logout").performClick()
        assertTrue(dispatched.contains(AuthAction.SignOut))

        composeRule.onNodeWithTag("btn_delete_account").performClick()
        composeRule.onNodeWithTag("btn_delete_step1_continue").performClick()
        composeRule.onNodeWithTag("btn_delete_step2_confirm").performClick()
        assertTrue(dispatched.contains(AuthAction.RequestDeleteAccount))
    }

    @Test
    fun platformAccountAuthAndCloudSyncWorkInPreviewModeWithoutFirebase() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val authRepo = PlatformAccountAuthRepository(context)
        val cloudRepo = PlatformCloudSyncRepository(context)

        assertFalse(authRepo.isFirebaseConfigured)
        assertTrue(authRepo.supportsCloudAuth)
        assertTrue(cloudRepo.isCloudSyncSupported)

        val googleResult = authRepo.signInWithGoogle(activity = null)
        assertTrue(googleResult.isSuccess)
        assertTrue(googleResult.getOrThrow().isPreviewSession)
        authRepo.signOut()
        assertEquals(AccountState.SignedOut, authRepo.accountState.value)

        val emailSignIn = authRepo.signInWithEmail("crafter@stitch.test", "secret123")
        assertTrue(emailSignIn.isSuccess)
        assertTrue(emailSignIn.getOrThrow().isPreviewSession)
        assertTrue(authRepo.sendPasswordReset("crafter@stitch.test").isSuccess)
        assertTrue(authRepo.sendPasswordReset("invalid-email").isFailure)
        authRepo.signOut()

        val signUpResult = authRepo.signUpWithEmail("maker@stitch.test", "secret123", "Jane Maker")
        assertTrue(signUpResult.isSuccess)
        val signedUp = signUpResult.getOrThrow()
        assertEquals("Jane Maker", signedUp.displayName)
        assertTrue(signedUp.isPreviewSession)

        val payload =
            StitchTallyBackupPayload(
                exportedAtEpochMs = 1_700_000_000_000L,
                projects = listOf(CounterProject(id = 1L, title = "Preview Sweater")),
                linkedCounters = emptyList(),
                milestones = emptyList(),
                yarnStash = emptyList(),
            )
        val syncResult = cloudRepo.syncBackup(signedUp.uid, payload)
        assertTrue(syncResult.isSuccess)
        assertTrue(syncResult.getOrThrow().isPreview)
        assertEquals(payload, cloudRepo.fetchLatestBackup(signedUp.uid).getOrThrow())

        val deleteOutcome = authRepo.deleteAccount { uid -> cloudRepo.deleteUserCloudData(uid) }
        assertEquals(DeleteAccountOutcome.Deleted, deleteOutcome)
        assertEquals(AccountState.SignedOut, authRepo.accountState.value)
        assertEquals(CloudSyncStatus.Idle, cloudRepo.syncStatus.value)
        assertNull(cloudRepo.fetchLatestBackup(signedUp.uid).getOrThrow())
    }
}
