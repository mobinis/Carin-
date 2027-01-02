package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.ui.components.resolveSanctuaryHeaderLayoutPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression guard for N-POLISH-02: the shared sub-screen header must stop
 * starving long titles on phone widths. Below 430 dp the decorative category
 * tile is hidden and the title may wrap to two lines; at wider widths the
 * full tile + single-line title layout is preserved.
 */
class SanctuaryHeaderLayoutPolicyTest {

    @Test
    fun narrowPhoneWidthsHideDecorativeTileAndAllowTwoLineTitle() {
        listOf(320, 360, 379, 380, 411, 429).forEach { widthDp ->
            val policy = resolveSanctuaryHeaderLayoutPolicy(widthDp)
            assertTrue("width=$widthDp should use compact title", policy.compactTitle)
            assertFalse("width=$widthDp should hide the category tile", policy.showCategoryTile)
            assertEquals("width=$widthDp title max lines", 2, policy.titleMaxLines)
        }
    }

    @Test
    fun wideWidthsKeepCategoryTileAndSingleLineTitle() {
        listOf(430, 480, 600, 840).forEach { widthDp ->
            val policy = resolveSanctuaryHeaderLayoutPolicy(widthDp)
            assertFalse("width=$widthDp should not be compact", policy.compactTitle)
            assertTrue("width=$widthDp should show the category tile", policy.showCategoryTile)
            assertEquals("width=$widthDp title max lines", 1, policy.titleMaxLines)
        }
    }

    @Test
    fun thresholdBoundaryIsExactAt430Dp() {
        assertEquals(2, resolveSanctuaryHeaderLayoutPolicy(429).titleMaxLines)
        assertEquals(1, resolveSanctuaryHeaderLayoutPolicy(430).titleMaxLines)
        assertFalse(resolveSanctuaryHeaderLayoutPolicy(429).showCategoryTile)
        assertTrue(resolveSanctuaryHeaderLayoutPolicy(430).showCategoryTile)
    }
}
