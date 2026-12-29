package com.selfcarehero.nativeapp

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CrossSpaceIntegrationEngine
import com.selfcarehero.nativeapp.domain.DOMAIN_PSYCHOLOGY
import com.selfcarehero.nativeapp.domain.HomeLayoutEngine
import com.selfcarehero.nativeapp.domain.KnowledgeGraphIntegrityEngine
import com.selfcarehero.nativeapp.domain.PlanExecutionSummaryEngine
import com.selfcarehero.nativeapp.domain.ProgressOsEngine
import com.selfcarehero.nativeapp.domain.YouSanctuaryStudioEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumentation contract coverage for all six Phase 1–8 core engines (closes MMR-F-004 / F-A-004).
 * Verifies real Android runtime behavior, serialization, privacy redaction, and non-punitive invariants
 * without weakening any existing test suite or modifying user data.
 */
@RunWith(AndroidJUnit4::class)
class CairnPhase1To8EnginesInstrumentationTest {

    @Test
    fun homeLayoutEnginePreservesProtectedSectionsAndWiredHideFlags() {
        val defaults = HomeLayoutEngine.defaultPrefs()
        assertEquals(24, HomeLayoutEngine.ALL_SECTIONS.size)

        val attemptHideProtected = HomeLayoutEngine.toggleHide(defaults, "command-center")
        assertTrue(HomeLayoutEngine.isSectionVisible(attemptHideProtected, "command-center"))

        listOf("life-toolkit-grid", "today-becoming-practice", "fieldbook-today-cues").forEach { id ->
            val hidden = HomeLayoutEngine.toggleHide(defaults, id)
            assertFalse("Expected $id to be hideable", HomeLayoutEngine.isSectionVisible(hidden, id))
            val roundTrip = HomeLayoutEngine.parsePrefs(HomeLayoutEngine.serializePrefs(hidden))
            assertFalse("Expected $id hidden state to survive round-trip", HomeLayoutEngine.isSectionVisible(roundTrip, id))
        }

        assertTrue(HomeLayoutEngine.restoreRecommendedLayout().hiddenIds.isEmpty())
    }

    @Test
    fun planAndProgressEnginesEnforceCycleAndMasteryContracts() {
        assertEquals("+15m", PlanExecutionSummaryEngine.formatSignedMinutes(15))
        assertEquals("-10m", PlanExecutionSummaryEngine.formatSignedMinutes(-10))
        assertTrue(PlanExecutionSummaryEngine.hasDependencyCycle(mapOf("a" to listOf("b"), "b" to listOf("a"))))
        assertFalse(PlanExecutionSummaryEngine.hasDependencyCycle(mapOf("a" to listOf("b"), "b" to listOf("c"))))

        val passive = ProgressOsEngine.updateKnowledgeProgress(
            conceptId = "instr-concept-1",
            masteryLevel = 6,
            nowMs = 1_700_000_000_000L,
            hasDemonstratedEvidence = false
        )
        assertEquals(ProgressOsEngine.MAX_PASSIVE_MASTERY_LEVEL, passive.masteryLevel)

        val summary = ProgressOsEngine.getProgressSummary(3, 2, 1, 1, 0, 4)
        assertFalse(summary.contains("Consistency streak"))
        assertTrue(summary.contains("Days practiced recently: 4"))
    }

    @Test
    fun vaultYouAndCrossSpaceEnginesPreservePrivacyAndEdgeRejection() {
        val edgeKey = KnowledgeGraphIntegrityEngine.edgeKey("node-a", "node-b", "relates_to")
        val afterReject = KnowledgeGraphIntegrityEngine.rejectEdge(null, edgeKey)
        assertTrue(KnowledgeGraphIntegrityEngine.readRejectedEdgeKeys(afterReject).contains(edgeKey))
        val afterRestore = KnowledgeGraphIntegrityEngine.restoreRejectedEdge(afterReject, edgeKey)
        assertFalse(KnowledgeGraphIntegrityEngine.readRejectedEdgeKeys(afterRestore).contains(edgeKey))

        val updatedYou = YouSanctuaryStudioEngine.updateLegacyDomConfidence(AppState(), DOMAIN_PSYCHOLOGY, 140)
        assertEquals(100, YouSanctuaryStudioEngine.readLegacyDomConfidencePct(updatedYou, DOMAIN_PSYCHOLOGY))

        assertTrue(
            CrossSpaceIntegrationEngine.shouldSuppressDuplicateQuickAdd(
                lastKey = "task|Read",
                lastSubmittedAtMs = 1_000L,
                newKey = "task|Read",
                nowMs = 2_000L
            )
        )
        val (redactedTitle, redactedBody) = CrossSpaceIntegrationEngine.redactNotificationContent(
            title = "Sensitive Journal",
            message = "Private body",
            sourceType = "journal",
            category = "journal",
            pinLockEnabled = true,
            lockJournal = true,
            lockUrges = false,
            isPublicLockScreenSurface = true
        )
        assertFalse(redactedTitle.contains("Sensitive"))
        assertFalse(redactedBody.contains("Private"))
    }
}
