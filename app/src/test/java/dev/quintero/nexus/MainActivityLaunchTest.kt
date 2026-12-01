package dev.quintero.nexus

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.quintero.nexus.feature.schedule.UniversityScheduleRepository
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MainActivityLaunchTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @After
    fun tearDown() {
        UniversityScheduleRepository.resetToDemoForTest()
    }

    @Test
    fun mainActivity_launchesAndRendersWithoutCrash() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("arc_reactor_ignition_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("arc_reactor_ignition_screen").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("NEXUS PRIME").assertIsDisplayed()
        composeRule.onNodeWithTag("hub_sync_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("hub_jarvis_security_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("hub_tactical_pager").assertIsDisplayed()
    }
}
