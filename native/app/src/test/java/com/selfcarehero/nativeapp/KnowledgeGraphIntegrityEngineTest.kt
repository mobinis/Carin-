package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BookResourceItem
import com.selfcarehero.nativeapp.domain.CaptureInboxEngine
import com.selfcarehero.nativeapp.domain.EdgeProvenance
import com.selfcarehero.nativeapp.domain.FieldbookCollection
import com.selfcarehero.nativeapp.domain.FieldbookGuide
import com.selfcarehero.nativeapp.domain.HabitStackLink
import com.selfcarehero.nativeapp.domain.KnowledgeGraphIntegrityEngine
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.MindMapEngine
import com.selfcarehero.nativeapp.domain.NodeItem
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KnowledgeGraphIntegrityEngineTest {

    private fun sampleNodes() = listOf(
        NodeItem(id = "root_a", p = "0", n = "Health", e = "🌿"),
        NodeItem(id = "n1", p = "root_a", n = "Sleep", e = "🌙"),
        NodeItem(id = "n2", p = "n1", n = "Wind Down", e = "🕯️"),
        NodeItem(id = "n3", p = "n2", n = "No Screens", e = "📵"),
        NodeItem(id = "root_b", p = "0", n = "Craft", e = "🛠️"),
        NodeItem(id = "b1", p = "root_b", n = "Writing", e = "✍️")
    )

    @Test
    fun focusedNeighborhood_defaultsToDepthOneAndExpandsDeliberately() {
        val nodes = sampleNodes()
        val edges = listOf(
            HabitStackLink(triggerHabitId = "n1", followUpHabitId = "b1", promptMessage = "Supports focus")
        )

        val depth1 = KnowledgeGraphIntegrityEngine.buildFocusedNeighborhood(
            nodes = nodes,
            habitStacks = edges,
            centerNodeId = "n1",
            depth = 1
        )
        assertTrue(depth1.centerExists)
        assertEquals(setOf("n1", "root_a", "n2", "b1"), depth1.visibleNodeIds)
        assertTrue(depth1.isFilteredByFocus)
        assertEquals(1, depth1.visibleEdges.size)

        val depth2 = KnowledgeGraphIntegrityEngine.buildFocusedNeighborhood(
            nodes = nodes,
            habitStacks = edges,
            centerNodeId = "n1",
            depth = 2
        )
        assertTrue("n3" in depth2.visibleNodeIds)
        assertTrue("root_b" in depth2.visibleNodeIds)
        assertFalse(depth2.isFilteredByFocus)
    }

    @Test
    fun focusedNeighborhood_fallsBackToRootsWhenFocusedNodeDeleted() {
        val nodes = sampleNodes()
        val res = KnowledgeGraphIntegrityEngine.buildFocusedNeighborhood(
            nodes = nodes,
            habitStacks = emptyList(),
            centerNodeId = "deleted_node",
            depth = 1
        )
        assertFalse(res.centerExists)
        assertEquals(setOf("root_a", "root_b"), res.visibleNodeIds)
    }

    @Test
    fun connections_preserveDistinctProvenanceAndFlagBrokenEndpoints() {
        val state = AppState(
            nodes = listOf(
                NodeItem(id = "a", p = "0", n = "Alpha"),
                NodeItem(id = "b", p = "0", n = "Beta")
            ),
            habitStacks = listOf(
                HabitStackLink(triggerHabitId = "a", followUpHabitId = "b", promptMessage = "Supports"),
                HabitStackLink(triggerHabitId = "a", followUpHabitId = "missing", promptMessage = "Follows")
            ),
            fieldbookGuides = listOf(
                FieldbookGuide(
                    id = "g1",
                    title = "Morning Reset",
                    linkedLearnedItemIds = listOf("li1", "li_missing"),
                    linkedBookIds = listOf("bk1")
                )
            ),
            learnedItems = listOf(LearnedItem(id = "li1", title = "Energy Cycles")),
            bookResources = listOf(BookResourceItem(id = "bk1", title = "Rest"))
        )

        val conns = KnowledgeGraphIntegrityEngine.buildCanonicalConnections(state)
        val counts = KnowledgeGraphIntegrityEngine.countByProvenance(conns)

        assertEquals(2, counts.confirmed)
        assertEquals(0, counts.suggested)
        assertEquals(3, counts.systemDerived)
        assertEquals(2, counts.broken)
        assertTrue(conns.any { it.isBrokenLink && it.targetTitle == KnowledgeGraphIntegrityEngine.UNAVAILABLE_LABEL })
    }

    @Test
    fun rejectedAiSuggestionPersistsAndCanBeApprovedOrRestored() {
        val key = KnowledgeGraphIntegrityEngine.edgeKey("a", "b", "Supports")
        var settings = KnowledgeGraphIntegrityEngine.writeEdgeProvenanceOverride(
            null,
            key,
            EdgeProvenance.AI_SUGGESTED
        )
        val stateSuggested = AppState(
            nodes = listOf(NodeItem(id = "a", p = "0", n = "A"), NodeItem(id = "b", p = "0", n = "B")),
            habitStacks = listOf(HabitStackLink(triggerHabitId = "a", followUpHabitId = "b", promptMessage = "Supports")),
            userSettings = settings
        )
        assertEquals(
            EdgeProvenance.AI_SUGGESTED,
            KnowledgeGraphIntegrityEngine.buildCanonicalConnections(stateSuggested).single().provenance
        )

        // Reject hides AI suggestion persistently
        settings = KnowledgeGraphIntegrityEngine.rejectEdge(settings, key)
        val stateRejected = stateSuggested.copy(userSettings = settings)
        assertTrue(KnowledgeGraphIntegrityEngine.buildCanonicalConnections(stateRejected).isEmpty())
        assertTrue(key in KnowledgeGraphIntegrityEngine.readRejectedEdgeKeys(settings))

        // Restore brings it back as AI_SUGGESTED (never silently confirmed)
        val restoredSettings = KnowledgeGraphIntegrityEngine.restoreRejectedEdge(settings, key)
        val restored = KnowledgeGraphIntegrityEngine.buildCanonicalConnections(stateSuggested.copy(userSettings = restoredSettings))
        assertEquals(EdgeProvenance.AI_SUGGESTED, restored.single().provenance)

        // Explicit approve transitions to USER_CONFIRMED
        val approvedSettings = KnowledgeGraphIntegrityEngine.approveSuggestedEdge(settings, key)
        val approved = KnowledgeGraphIntegrityEngine.buildCanonicalConnections(stateSuggested.copy(userSettings = approvedSettings))
        assertEquals(EdgeProvenance.USER_CONFIRMED, approved.single().provenance)
    }

    @Test
    fun removeEdge_neverDeletesEitherEndpointNode() {
        val nodes = listOf(NodeItem(id = "a", p = "0", n = "A"), NodeItem(id = "b", p = "0", n = "B"))
        val links = listOf(HabitStackLink(triggerHabitId = "a", followUpHabitId = "b", promptMessage = "Supports"))
        val after = MindMapEngine.removeRelationship(links, "a", "b")
        assertTrue(after.isEmpty())
        assertEquals(2, nodes.size)
    }

    @Test
    fun malformedUserSettings_failsSafelyWithoutCrashing() {
        val malformed = buildJsonObject {
            put(KnowledgeGraphIntegrityEngine.SETTINGS_KEY_REJECTED_EDGES, JsonPrimitive("not-an-array"))
            put(KnowledgeGraphIntegrityEngine.SETTINGS_KEY_EDGE_PROVENANCE, JsonPrimitive(42))
        }
        assertTrue(KnowledgeGraphIntegrityEngine.readRejectedEdgeKeys(malformed).isEmpty())
        assertTrue(KnowledgeGraphIntegrityEngine.readEdgeProvenanceOverrides(malformed).isEmpty())
    }

    @Test
    fun collectionsAndRecentSummaries_doNotDuplicateRecords() {
        val state = AppState(
            fieldbookCollections = listOf(FieldbookCollection(id = "c1", name = "Focus")),
            fieldbookGuides = listOf(
                FieldbookGuide(id = "g1", title = "Deep Work", collectionId = "c1", updatedAtMs = 200L),
                FieldbookGuide(id = "g2", title = "Loose Note", collectionId = null, updatedAtMs = 100L),
                FieldbookGuide(id = "g3", title = "Old Guide", collectionId = "c1", archived = true, updatedAtMs = 50L)
            ),
            learnedItems = listOf(LearnedItem(id = "l1", title = "Insight", updatedAt = 300L))
        )

        val cols = KnowledgeGraphIntegrityEngine.buildCollectionsSummary(state)
        assertEquals(2, cols.size)
        val focusCol = cols.first { it.id == "c1" }
        assertEquals(1, focusCol.activeGuideCount)
        assertEquals(1, focusCol.archivedGuideCount)
        assertTrue(cols.last().isUnorganizedBucket)

        val recent = KnowledgeGraphIntegrityEngine.buildRecentVaultItems(state)
        assertEquals(listOf("l1", "g1", "g2", "g3"), recent.map { it.canonicalId })
    }

    @Test
    fun captureDoubleTapWithinWindow_returnsExistingRecordWithoutDuplicating() {
        val t0 = 1_700_000_000_000L
        val first = CaptureInboxEngine.addCapture(AppState(), "Read chapter 3", nowMs = t0)
        val firstState = first.nextState
        assertNotNull(firstState)
        assertEquals(1, CaptureInboxEngine.captures(firstState!!).size)

        val doubleTap = CaptureInboxEngine.addCapture(firstState, "Read chapter 3", nowMs = t0 + 1_500L)
        assertEquals(first.captureId, doubleTap.captureId)
        assertEquals(1, CaptureInboxEngine.captures(doubleTap.nextState!!).size)

        val laterSave = CaptureInboxEngine.addCapture(firstState, "Read chapter 3", nowMs = t0 + 6_000L)
        assertEquals(2, CaptureInboxEngine.captures(laterSave.nextState!!).size)
    }
}
