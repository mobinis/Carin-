package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.ui.components.domainConfidenceEntries
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression coverage for the Home domain-confidence strip polish (N-POLISH-01 /
 * N-P10ORPHAN-01): the 12 legacy fields project in a stable order, a fresh install has
 * every domain unset (0), and only explicitly self-reported values count as "set".
 */
class DomainConfidenceProjectionTest {

    @Test
    fun freshStateProjectsTwelveUnsetDomainsInStableOrder() {
        val entries = domainConfidenceEntries(AppState())

        assertEquals(12, entries.size)
        assertEquals(
            listOf(
                "Psychology",
                "Communication",
                "English",
                "Fitness",
                "Appearance",
                "Creativity",
                "Safety",
                "Identity",
                "Money",
                "Learning",
                "Career",
                "Relationships"
            ),
            entries.map { it.name }
        )
        assertTrue(entries.all { it.percent == 0 })
        assertEquals(0, entries.count { it.percent > 0 })
    }

    @Test
    fun setCountIncludesOnlyPositiveSelfReportedValues() {
        val state = AppState(
            psychDomainConfidence = 40,
            moneyDomainConfidence = 90,
            relationshipsDomainConfidence = 10
        )

        val entries = domainConfidenceEntries(state)

        assertEquals(3, entries.count { it.percent > 0 })
        assertEquals(40, entries.first { it.name == "Psychology" }.percent)
        assertEquals(90, entries.first { it.name == "Money" }.percent)
        assertEquals(10, entries.first { it.name == "Relationships" }.percent)
        // Zero and negative-equivalent defaults must never count as rated.
        assertEquals(0, entries.first { it.name == "Career" }.percent)
    }
}
