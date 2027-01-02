package com.selfcarehero.nativeapp

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.selfcarehero.nativeapp.data.SettingsDataStore
import com.selfcarehero.nativeapp.testutil.AsyncTestAwait
import com.selfcarehero.nativeapp.testutil.CairnTestFixtures
import com.selfcarehero.nativeapp.testutil.MainDispatcherRule
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.DataSafeguardsPanel
import com.selfcarehero.nativeapp.ui.theme.SelfCareHeroNativeTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlinx.coroutines.runBlocking

/**
 * Regression coverage for the Data Safeguards "Data Hygiene" factory-purge gate:
 * the purge stays disabled until the exact uppercase RESET confirmation is typed,
 * a wrong PIN is rejected through the real rate-limited verifier without touching
 * workspace data, and only the correct PIN runs the factory reset.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp")
class DataSafeguardsPinGateRobolectricTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        CairnTestFixtures.resetRobolectricAppStorage(app)
    }

    @After
    fun tearDown() {
        runCatching { runBlocking { SettingsDataStore(app).resetPinAttempts() } }
        CairnTestFixtures.resetRobolectricAppStorage(app)
    }

    private fun awaitLoaded(vm: SanctuaryViewModel) {
        AsyncTestAwait.awaitCondition(description = "ViewModel finishes Room hydration") {
            !vm.isStateLoading.value && vm.appState.value.nodes.isNotEmpty()
        }
    }

    private fun markerPresent(vm: SanctuaryViewModel, markerTitle: String): Boolean =
        vm.appState.value.connectedGoals.orEmpty().any { it.title == markerTitle }

    @Test
    fun dataHygienePurgeRequiresExactResetAndCorrectPin() {
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitLoaded(vm)

        val markerTitle = "Safeguards PIN Gate Marker Goal"
        vm.submitQuickAdd(
            kind = "goal",
            title = markerTitle,
            categoryOrPillar = "learn",
            durationMinutes = 0,
            startTime = "",
            dateStr = CairnTestFixtures.FIXED_TODAY
        )
        vm.savePinConfiguration(
            rawPin = "4829",
            lockAppLaunch = true,
            lockJournal = true,
            lockUrges = false,
            lockReviews = true,
            biometricEnabled = false
        )
        AsyncTestAwait.awaitCondition(description = "marker goal and PIN configuration saved") {
            markerPresent(vm, markerTitle) &&
                vm.appState.value.pinLockEnabled &&
                vm.appState.value.pinHash.isNotBlank()
        }
        val pinHashBefore = vm.appState.value.pinHash

        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    DataSafeguardsPanel(viewModel = vm)
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Data Safeguards & Privacy Fortress").assertIsDisplayed()

        // The tab strip is a LazyRow; scroll the last tab into composition, then
        // select it by its tab content description ("Data Hygiene" text repeats
        // as the section title once the tab is open).
        val lazyContainers = composeTestRule.onAllNodes(hasScrollToNodeAction())
        val lazyCount = runCatching { lazyContainers.fetchSemanticsNodes().size }.getOrDefault(0)
        for (idx in 0 until lazyCount) {
            runCatching {
                lazyContainers[idx].performScrollToNode(hasContentDescription("Data Hygiene"))
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Data Hygiene").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodes(hasText("Permanently Purge Workspace"))
                .fetchSemanticsNodes().isNotEmpty()
        }

        // No confirmation typed yet: purge must be disabled even with a PIN set.
        composeTestRule.onNodeWithText("Permanently Purge Workspace")
            .performScrollTo()
            .assertIsNotEnabled()
        composeTestRule.onNodeWithText("Verify 4-Digit PIN")
            .performScrollTo()
            .assertIsDisplayed()

        // Lowercase confirmation is not the exact RESET token.
        composeTestRule.onNodeWithText("Type RESET to unlock factory purge")
            .performScrollTo()
            .performTextInput("reset")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Permanently Purge Workspace")
            .performScrollTo()
            .assertIsNotEnabled()

        // Exact uppercase RESET unlocks the button (PIN is verified on click).
        composeTestRule.onNodeWithText("Type RESET to unlock factory purge")
            .performScrollTo()
            .performTextReplacement("RESET")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Permanently Purge Workspace")
            .performScrollTo()
            .assertIsEnabled()

        // Wrong PIN: rate-limited verifier rejects it, records the failed
        // attempt, and leaves the marker goal and PIN configuration intact.
        composeTestRule.onNodeWithText("Verify 4-Digit PIN")
            .performScrollTo()
            .performTextInput("0000")
        composeTestRule.onNodeWithText("Permanently Purge Workspace")
            .performScrollTo()
            .performClick()
        AsyncTestAwait.awaitCondition(
            description = "wrong PIN rejected with toast and failed attempt recorded"
        ) {
            vm.prefs.value.pinFailedAttempts >= 1 &&
                vm.toastMessage.value == "Invalid PIN"
        }
        assertTrue(markerPresent(vm, markerTitle))
        assertTrue(vm.appState.value.pinLockEnabled)
        assertEquals(pinHashBefore, vm.appState.value.pinHash)

        // Verification finished (button re-enabled, RESET still typed) and the
        // PIN field was cleared, so the correct PIN can be entered fresh.
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Permanently Purge Workspace")
            .performScrollTo()
            .assertIsEnabled()
        composeTestRule.onNodeWithText("Verify 4-Digit PIN")
            .performScrollTo()
            .performTextInput("4829")
        composeTestRule.onNodeWithText("Permanently Purge Workspace")
            .performScrollTo()
            .performClick()

        AsyncTestAwait.awaitCondition(
            description = "correct PIN runs factory reset clearing marker and PIN"
        ) {
            !vm.appState.value.pinLockEnabled &&
                vm.appState.value.pinHash.isEmpty() &&
                !markerPresent(vm, markerTitle)
        }
        assertFalse(markerPresent(vm, markerTitle))
        assertTrue(vm.appState.value.nodes.isNotEmpty())

        // With the PIN gone, the reset tab no longer asks for one.
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Verify 4-Digit PIN").assertDoesNotExist()
    }
}
