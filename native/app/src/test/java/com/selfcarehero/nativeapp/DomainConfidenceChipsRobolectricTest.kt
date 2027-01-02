package com.selfcarehero.nativeapp

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.selfcarehero.nativeapp.ui.components.DomainChip
import com.selfcarehero.nativeapp.ui.components.DomainConfidenceSummaryChip
import com.selfcarehero.nativeapp.ui.theme.SelfCareHeroNativeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * N-POLISH-01: the Home domain strip now shows one honest summary/settings chip plus only
 * rated domains. These tests lock the chip label contract and click routing at the
 * component level; the full Home header composition is covered by CI instrumentation.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h780dp")
class DomainConfidenceChipsRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun summaryChipShowsSetCountAndFiresClick() {
        var clicks = 0
        composeRule.setContent {
            SelfCareHeroNativeTheme {
                DomainConfidenceSummaryChip(setCount = 3, totalCount = 12, onClick = { clicks++ })
            }
        }

        composeRule.onNodeWithText("Domains 3/12").assertIsDisplayed()
        composeRule.onNodeWithText("Domains 3/12").performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun summaryChipZeroStateAndRatedDomainChipRender() {
        composeRule.setContent {
            SelfCareHeroNativeTheme {
                Column {
                    DomainConfidenceSummaryChip(setCount = 0, totalCount = 12, onClick = {})
                    DomainChip(domain = "Money", confidence = 90)
                }
            }
        }

        composeRule.onNodeWithText("Domains 0/12").assertIsDisplayed()
        composeRule.onNodeWithText("Money").assertIsDisplayed()
    }
}
