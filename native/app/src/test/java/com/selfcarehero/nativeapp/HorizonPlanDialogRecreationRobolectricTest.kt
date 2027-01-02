package com.selfcarehero.nativeapp

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.selfcarehero.nativeapp.domain.FutureHorizonPlan
import com.selfcarehero.nativeapp.testutil.MainDispatcherRule
import com.selfcarehero.nativeapp.ui.screens.HorizonPlanDialog
import com.selfcarehero.nativeapp.ui.theme.SelfCareHeroNativeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Horizon recreation regression (EL-106): [HorizonPlanDialog] draft fields are
 * `rememberSaveable`, and the TodayScreen host keeps `showHorizonModal` /
 * `editingHorizonPlanId` in `rememberSaveable` too. When the editing target
 * lived only in memory, rotation restored the edited draft but lost the
 * target id, so Save silently created a duplicate plan instead of updating
 * the existing one.
 *
 * The host below mirrors TodayScreen's exact saved-state wiring (closed ->
 * open-with-target-id -> resolve plan by id -> dialog) because composing the
 * full TodayScreen needs the whole ViewModel/app-state graph; the dialog
 * itself is the real production composable. This proves the save/restore
 * round trip of the wiring + dialog, not TodayScreen's own declarations.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp")
class HorizonPlanDialogRecreationRobolectricTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val composeRule = createComposeRule()

    private data class SavedHorizon(
        val title: String,
        val startDate: String,
        val isRange: Boolean,
        val endDate: String?,
        val startTime: String?,
        val location: String?,
        val existingId: String?
    )

    /**
     * Mirrors TodayScreen: modal visibility and the editing target id share
     * the draft fields' saved-state lifetime, and the dialog's initial plan
     * is resolved from the id on every (re)composition.
     */
    @Composable
    private fun HorizonHost(
        existingPlan: FutureHorizonPlan?,
        defaultDate: String,
        openLabel: String,
        onSave: (SavedHorizon) -> Unit
    ) {
        var showHorizonModal by rememberSaveable { mutableStateOf(false) }
        var editingHorizonPlanId by rememberSaveable { mutableStateOf<String?>(null) }
        val editingHorizonPlan = listOfNotNull(existingPlan)
            .firstOrNull { it.id == editingHorizonPlanId }

        Column {
            Button(
                onClick = {
                    editingHorizonPlanId = existingPlan?.id
                    showHorizonModal = true
                }
            ) { Text(openLabel) }
            if (showHorizonModal) {
                HorizonPlanDialog(
                    initialPlan = editingHorizonPlan,
                    defaultDate = defaultDate,
                    onDismiss = {
                        showHorizonModal = false
                        editingHorizonPlanId = null
                    },
                    onSave = { title, startDate, isRange, endDate, startTime, location, existingId ->
                        onSave(
                            SavedHorizon(
                                title = title,
                                startDate = startDate,
                                isRange = isRange,
                                endDate = endDate,
                                startTime = startTime,
                                location = location,
                                existingId = existingId
                            )
                        )
                        showHorizonModal = false
                        editingHorizonPlanId = null
                    }
                )
            }
        }
    }

    private fun scrollToText(text: String) {
        runCatching { composeRule.onNodeWithText(text).performScrollTo() }
        composeRule.waitForIdle()
    }

    private fun replaceField(currentValue: String, replacement: String) {
        scrollToText(currentValue)
        composeRule.onNodeWithText(currentValue).performTextReplacement(replacement)
        composeRule.waitForIdle()
    }

    private fun assertFieldShown(value: String) {
        scrollToText(value)
        composeRule.onNodeWithText(value).assertIsDisplayed()
    }

    private fun clickText(text: String) {
        scrollToText(text)
        composeRule.onNodeWithText(text).performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun editingExistingPlanSurvivesRecreationAndSavesAgainstOriginalId() {
        val existing = FutureHorizonPlan(
            id = "hor_existing_1",
            title = "Original Summit",
            startDate = "2027-03-01",
            endDate = null,
            startTime = "09:30",
            isRange = false,
            location = "Old Basecamp"
        )
        var saved: SavedHorizon? = null
        val restorationTester = StateRestorationTester(composeRule)

        restorationTester.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                HorizonHost(
                    existingPlan = existing,
                    defaultDate = "2027-01-15",
                    openLabel = "Open horizon editor",
                    onSave = { saved = it }
                )
            }
        }

        clickText("Open horizon editor")
        composeRule.onNodeWithText("Edit Future Horizon").assertIsDisplayed()
        composeRule.onNodeWithText("Date Range").assertIsOff()
        composeRule.onNodeWithText("End Date (YYYY-MM-DD)").assertDoesNotExist()

        // Edit every draft field, including toggling the range on so the end
        // date field appears seeded with the default date.
        replaceField("Original Summit", "Edited Summit Retreat")
        replaceField("2027-03-01", "2027-04-10")
        clickText("Date Range")
        composeRule.onNodeWithText("Date Range").assertIsOn()
        replaceField("2027-01-15", "2027-04-12")
        replaceField("09:30", "07:45")
        replaceField("Old Basecamp", "New Lakeside Lodge")

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        // The dialog is still open as an edit (not reset to a new plan) and
        // every edited draft field survived recreation.
        composeRule.onNodeWithText("Edit Future Horizon").assertIsDisplayed()
        composeRule.onNodeWithText("New Future Horizon").assertDoesNotExist()
        composeRule.onNodeWithText("Original Summit").assertDoesNotExist()
        assertFieldShown("Edited Summit Retreat")
        assertFieldShown("2027-04-10")
        scrollToText("Date Range")
        composeRule.onNodeWithText("Date Range").assertIsOn()
        assertFieldShown("2027-04-12")
        assertFieldShown("07:45")
        assertFieldShown("New Lakeside Lodge")

        clickText("Save")

        assertNotNull("Save must fire after recreation", saved)
        assertEquals(
            SavedHorizon(
                title = "Edited Summit Retreat",
                startDate = "2027-04-10",
                isRange = true,
                endDate = "2027-04-12",
                startTime = "07:45",
                location = "New Lakeside Lodge",
                // The whole point of the fix: still the original plan, so
                // TodayScreen updates it instead of creating a duplicate.
                existingId = "hor_existing_1"
            ),
            saved
        )
    }

    @Test
    fun newPlanDraftSurvivesRecreationAndSavesWithNullExistingId() {
        var saved: SavedHorizon? = null
        val restorationTester = StateRestorationTester(composeRule)

        restorationTester.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                HorizonHost(
                    existingPlan = null,
                    defaultDate = "2027-01-15",
                    openLabel = "Create horizon plan",
                    onSave = { saved = it }
                )
            }
        }

        clickText("Create horizon plan")
        composeRule.onNodeWithText("New Future Horizon").assertIsDisplayed()
        composeRule.onNodeWithText("Date Range").assertIsOff()

        scrollToText("Event or Milestone Title")
        composeRule.onNodeWithText("Event or Milestone Title")
            .performTextInput("Brand New Horizon")
        composeRule.waitForIdle()
        replaceField("2027-01-15", "2027-05-20")
        scrollToText("Location (optional)")
        composeRule.onNodeWithText("Location (optional)")
            .performTextInput("Harbor Town")
        composeRule.waitForIdle()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("New Future Horizon").assertIsDisplayed()
        assertFieldShown("Brand New Horizon")
        assertFieldShown("2027-05-20")
        assertFieldShown("Harbor Town")
        scrollToText("Date Range")
        composeRule.onNodeWithText("Date Range").assertIsOff()
        composeRule.onNodeWithText("End Date (YYYY-MM-DD)").assertDoesNotExist()

        clickText("Save")

        assertNotNull("Save must fire after recreation", saved)
        assertEquals("Brand New Horizon", saved!!.title)
        assertEquals("2027-05-20", saved!!.startDate)
        assertEquals(false, saved!!.isRange)
        assertNull(saved!!.endDate)
        assertNull(saved!!.startTime)
        assertEquals("Harbor Town", saved!!.location)
        assertNull("A genuinely new plan must not invent an existing id", saved!!.existingId)
    }
}
