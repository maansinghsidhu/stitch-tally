package io.appfactory.stitchtally

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.appfactory.stitchtally.ui.AppRoot
import io.appfactory.stitchtally.ui.theme.StitchTallyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppRootUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun appRootDisplaysTitleBottomNavAndNavigatesToTools() {
        composeRule.setContent {
            StitchTallyTheme {
                AppRoot()
            }
        }

        composeRule.onNodeWithText("StitchTally").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_counter").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tools").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_stash").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_settings").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tools").performClick()
        composeRule.onNodeWithText("Atelier Calculators").assertIsDisplayed()
    }
}
