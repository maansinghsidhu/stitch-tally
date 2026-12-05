package io.appfactory.stitchtally.ui

import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import io.appfactory.stitchtally.platform.AppTier
import io.appfactory.stitchtally.platform.DistributionInfo
import io.appfactory.stitchtally.ui.screens.auth.AuthScreen
import io.appfactory.stitchtally.ui.screens.settings.AtelierSettingsUiState
import io.appfactory.stitchtally.ui.screens.settings.AuthUiFlags
import io.appfactory.stitchtally.ui.screens.settings.DeleteAccountStepOneDialog
import io.appfactory.stitchtally.ui.screens.settings.DeleteAccountStepTwoDialog
import io.appfactory.stitchtally.ui.screens.settings.LegalDocumentDialog
import io.appfactory.stitchtally.ui.screens.settings.LegalDocumentType
import io.appfactory.stitchtally.ui.screens.settings.LogoutConfirmDialog
import io.appfactory.stitchtally.ui.screens.settings.SettingsScreen
import io.appfactory.stitchtally.ui.screens.settings.StudioHubLinks
import io.appfactory.stitchtally.ui.screens.subscription.SubscriptionScreen
import io.appfactory.stitchtally.ui.theme.StitchTallyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows

@RunWith(RobolectricTestRunner::class)
class AuthAndSubscriptionUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun subscriptionScreenFreeModeShowsFeaturesAndCallbacks() {
        var toggledPro: Boolean? = null
        var restoreClicks = 0
        var privacyClicks = 0
        var termsClicks = 0

        composeRule.setContent {
            StitchTallyTheme {
                SubscriptionScreen(
                    tier = AppTier.FREE,
                    isBillingLive = false,
                    onTogglePro = { toggledPro = it },
                    onRestorePurchases = { restoreClicks += 1 },
                    onOpenPrivacy = { privacyClicks += 1 },
                    onOpenTerms = { termsClicks += 1 },
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithText("StitchTally Free").assertIsDisplayed()
        composeRule.onNodeWithText("FREE TIER").assertIsDisplayed()
        composeRule.onNodeWithText("Included in Free Forever").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Unlocked with StitchTally Pro").performScrollTo().assertIsDisplayed()

        if (DistributionInfo.IS_FOSS) {
            composeRule.onNodeWithTag("plan_option_yearly").assertDoesNotExist()
            composeRule.onNodeWithText("Unlock Pro Atelier Tools").performScrollTo().assertIsDisplayed()
        } else {
            composeRule.onNodeWithTag("plan_option_monthly").performScrollTo().performClick()
            composeRule.onNodeWithTag("btn_restore_purchases").performScrollTo().performClick()
            assertEquals(1, restoreClicks)
        }

        composeRule.onNodeWithTag("btn_subscription_upgrade").performScrollTo().performClick()
        composeRule.onNodeWithTag("btn_sub_privacy").performScrollTo().performClick()
        composeRule.onNodeWithTag("btn_sub_terms").performScrollTo().performClick()

        assertEquals(true, toggledPro)
        assertEquals(1, privacyClicks)
        assertEquals(1, termsClicks)
    }

    @Test
    fun subscriptionScreenProModeShowsActiveBadgeAndDowngrade() {
        var toggledPro: Boolean? = null

        composeRule.setContent {
            StitchTallyTheme {
                SubscriptionScreen(
                    tier = AppTier.PRO,
                    isBillingLive = false,
                    onTogglePro = { toggledPro = it },
                    onRestorePurchases = {},
                    onOpenPrivacy = {},
                    onOpenTerms = {},
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithText("StitchTally Pro").assertIsDisplayed()
        composeRule.onNodeWithText("ACTIVE").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_subscription_downgrade").performScrollTo().performClick()
        assertEquals(false, toggledPro)
    }

    @Test
    fun settingsScreenDeveloperPreviewExpandsAndTogglesProSwitch() {
        var toggledPro: Boolean? = null

        composeRule.setContent {
            StitchTallyTheme {
                SettingsScreen(
                    state = AtelierSettingsUiState(tier = AppTier.FREE),
                    onToggleProPreview = { toggledPro = it },
                    onPreferenceAction = {},
                    onAuthAction = {},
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

        composeRule.onNodeWithTag("settings_screen_list").performScrollToKey("developer_preview_section")
        composeRule.onNodeWithTag("pro_preview_switch").assertDoesNotExist()
        composeRule.onNodeWithTag("section_developer_preview").performClick()
        composeRule.onNodeWithTag("pro_preview_switch").assertIsDisplayed().performClick()
        assertEquals(true, toggledPro)
    }

    @Test
    fun settingsDialogsHandleLogoutAndTwoStepDeleteConfirmation() {
        var showLogout by mutableStateOf(true)
        var deleteStep by mutableIntStateOf(0)
        var logoutConfirmed = false
        var deleteConfirmed = false

        composeRule.setContent {
            StitchTallyTheme {
                if (showLogout) {
                    LogoutConfirmDialog(
                        onDismiss = { showLogout = false },
                        onConfirmLogout = {
                            logoutConfirmed = true
                            showLogout = false
                        },
                    )
                }
                if (deleteStep == 1) {
                    DeleteAccountStepOneDialog(
                        onDismiss = { deleteStep = 0 },
                        onContinue = { deleteStep = 2 },
                    )
                }
                if (deleteStep == 2) {
                    DeleteAccountStepTwoDialog(
                        onDismiss = { deleteStep = 0 },
                        onConfirmDelete = {
                            deleteConfirmed = true
                            deleteStep = 0
                        },
                    )
                }
            }
        }

        composeRule.onNodeWithText("Log Out of Cloud Sync?").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_confirm_logout").performClick()
        assertTrue(logoutConfirmed)

        composeRule.runOnIdle { deleteStep = 1 }
        composeRule.onNodeWithText("Delete Cloud Account?").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_delete_step1_continue").performClick()

        composeRule.onNodeWithText("Permanent Deletion").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_delete_step2_confirm").performClick()
        assertTrue(deleteConfirmed)
    }

    @Test
    fun authScreenDismissOfflineWorksAcrossFlavors() {
        var dismissCount = 0

        composeRule.setContent {
            StitchTallyTheme {
                AuthScreen(
                    supportsCloudAuth = false,
                    authFlags = AuthUiFlags(),
                    onAuthAction = {},
                    onDismissOffline = { dismissCount += 1 },
                )
            }
        }

        composeRule.onNodeWithText("100% Offline FOSS Edition").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Return to StitchTally").performScrollTo().performClick()
        composeRule.onNodeWithTag("btn_auth_close").performClick()
        assertEquals(2, dismissCount)
    }

    @Test
    fun legalPrivacyDialogAndSettingsLaunchStudioHubPrivacyLink() {
        val shadowApp = Shadows.shadowOf(RuntimeEnvironment.getApplication())
        composeRule.setContent {
            StitchTallyTheme {
                LegalDocumentDialog(type = LegalDocumentType.PRIVACY_POLICY, onDismiss = {})
            }
        }

        composeRule.onNodeWithTag("btn_legal_privacy_web").performScrollTo().performClick()
        val launched = shadowApp.nextStartedActivity
        assertNotNull(launched)
        assertEquals(Intent.ACTION_VIEW, launched.action)
        assertEquals(StudioHubLinks.PRIVACY_POLICY_URL, launched.dataString)
    }

    @Test
    fun settingsDataPrivacyCardAndDeleteDialogLaunchStudioHubLinks() {
        val shadowApp = Shadows.shadowOf(RuntimeEnvironment.getApplication())
        var showDelete by mutableStateOf(false)

        composeRule.setContent {
            StitchTallyTheme {
                SettingsScreen(
                    state = AtelierSettingsUiState(tier = AppTier.FREE),
                    onToggleProPreview = {},
                    onPreferenceAction = {},
                    onAuthAction = {},
                    onOpenAuth = {},
                    onOpenSubscription = {},
                    onExportJson = {},
                    onImportJson = {},
                    onExportPdf = {},
                    onClearCache = {},
                    onOpenLegal = {},
                )
                if (showDelete) {
                    DeleteAccountStepOneDialog(onDismiss = { showDelete = false }, onContinue = {})
                }
            }
        }

        composeRule.onNodeWithTag("settings_screen_list").performScrollToKey("data_privacy_card")
        composeRule.onNodeWithTag("btn_settings_privacy_web").performClick()
        val privacyIntent = shadowApp.nextStartedActivity
        assertNotNull(privacyIntent)
        assertEquals(StudioHubLinks.PRIVACY_POLICY_URL, privacyIntent.dataString)

        composeRule.runOnIdle { showDelete = true }
        composeRule.onNodeWithTag("btn_dialog_delete_account_web").performClick()
        val deleteIntent = shadowApp.nextStartedActivity
        assertNotNull(deleteIntent)
        assertEquals(StudioHubLinks.DELETE_ACCOUNT_URL, deleteIntent.dataString)
    }
}
