package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.plugins.HostCompatibilityProfile
import com.selfcarehero.nativeapp.plugins.pluginApiSatisfiesRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * EXT-T1 (campaign amendment): the host compatibility profile must describe the
 * actual build (BuildConfig), and pluginApiVersion gating must honor the
 * declared semver range instead of exact equality.
 */
class PluginHostProfileContractTest {

    @Test
    fun defaultProfileMatchesBuildConfig() {
        val profile = HostCompatibilityProfile()
        assertEquals(BuildConfig.VERSION_NAME, profile.hostVersionName)
        assertEquals(BuildConfig.VERSION_CODE, profile.hostVersionCode)
        assertEquals("io.github.mobinis.cairn", profile.productId)
    }

    @Test
    fun defaultProfileSatisfiesOwnDeclaredRange() {
        val profile = HostCompatibilityProfile()
        assertTrue(profile.satisfiesPluginApiRange(profile.pluginApiVersion))
        assertTrue(pluginApiSatisfiesRange(1, ">=1.0.0 <2.0.0", hostApiVersion = 1))
    }

    @Test
    fun rangeComparatorsBehave() {
        assertTrue(pluginApiSatisfiesRange(2, ">=2.0.0 <3.0.0", hostApiVersion = 1))
        assertTrue(pluginApiSatisfiesRange(2, ">=2.0.0, <3.0.0", hostApiVersion = 1))
        assertTrue(pluginApiSatisfiesRange(3, ">2.0.0 <=3.0.0", hostApiVersion = 1))
        assertTrue(pluginApiSatisfiesRange(1, "==1.0.0", hostApiVersion = 9))
        assertFalse(pluginApiSatisfiesRange(2, ">=1.0.0 <2.0.0", hostApiVersion = 1))
        assertFalse(pluginApiSatisfiesRange(0, ">=1.0.0 <2.0.0", hostApiVersion = 1))
        assertFalse(pluginApiSatisfiesRange(1, ">=2.0.0", hostApiVersion = 1))
        assertFalse(pluginApiSatisfiesRange(1, "!=1.0.0", hostApiVersion = 1))
    }

    @Test
    fun blankRangeFallsBackToEqualityAndMalformedRangeFailsClosed() {
        assertTrue(pluginApiSatisfiesRange(1, "", hostApiVersion = 1))
        assertFalse(pluginApiSatisfiesRange(2, "", hostApiVersion = 1))
        assertFalse(pluginApiSatisfiesRange(1, "banana", hostApiVersion = 1))
        assertFalse(pluginApiSatisfiesRange(1, ">=1.x.0", hostApiVersion = 1))
    }

    @Test
    fun customProfileRangeIsHonored() {
        val futureProfile = HostCompatibilityProfile(
            pluginApiVersion = 2,
            pluginApiSemverRange = ">=2.0.0 <3.0.0"
        )
        assertTrue(futureProfile.satisfiesPluginApiRange(2))
        assertFalse(futureProfile.satisfiesPluginApiRange(1))
        assertFalse(futureProfile.satisfiesPluginApiRange(3))
    }
}
