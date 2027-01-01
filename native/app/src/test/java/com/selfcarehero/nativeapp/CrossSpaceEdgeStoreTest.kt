package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.CrossSpaceEdgeStore
import com.selfcarehero.nativeapp.domain.CrossSpaceLinkValidation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class CrossSpaceEdgeStoreTest {

    private fun tempDir(): File = Files.createTempDirectory("cairn_xse_").toFile()

    @Test
    fun addListRemoveRoundTrip() {
        val store = CrossSpaceEdgeStore(tempDir())
        val added = store.addEdge(
            sourceKind = "task",
            sourceId = "t1",
            targetKind = "dev_module",
            targetId = "mod_1",
            note = "link"
        )
        assertTrue(added.isSuccess)
        val edges = store.listEdges()
        assertEquals(1, edges.size)
        assertEquals("task", edges[0].sourceKind)
        assertEquals("dev_module", edges[0].targetKind)
        assertTrue(store.removeEdge(edges[0].edgeId))
        assertTrue(store.listEdges().isEmpty())
    }

    @Test
    fun rejectsUnknownKindSelfLinkDuplicateAndCap() {
        val store = CrossSpaceEdgeStore(tempDir())
        assertTrue(store.addEdge("bogus", "a", "task", "b").isFailure)
        assertTrue(store.addEdge("task", "a", "task", "a").isFailure)

        val first = store.addEdge("task", "a", "goal", "g1")
        assertTrue(first.isSuccess)
        val dup = store.addEdge("task", "a", "goal", "g1")
        assertTrue(dup.isFailure)

        val capped = CrossSpaceEdgeStore(tempDir())
        repeat(CrossSpaceEdgeStore.MAX_EDGES) { i ->
            val r = capped.addEdge("task", "t$i", "goal", "g$i")
            assertTrue(r.isSuccess)
        }
        assertTrue(capped.addEdge("task", "t_over", "goal", "g_over").isFailure)
    }

    @Test
    fun validatorHookCanReject() {
        val store = CrossSpaceEdgeStore(tempDir())
        val rejected = store.addEdge("task", "t1", "goal", "g1") { _, _, _, _, _ ->
            CrossSpaceLinkValidation(false, "nope")
        }
        assertTrue(rejected.isFailure)
        val allowed = store.addEdge("task", "t1", "goal", "g1") { _, _, _, _, _ ->
            CrossSpaceLinkValidation(true, "ok")
        }
        assertTrue(allowed.isSuccess)
    }

    @Test
    fun edgesForEndpointFiltersByKindAndId() {
        val store = CrossSpaceEdgeStore(tempDir())
        assertTrue(store.addEdge("task", "t1", "goal", "g1").isSuccess)
        assertTrue(store.addEdge("task", "t2", "goal", "g1").isSuccess)
        val matches = store.edgesForEndpoint("goal", "g1")
        assertEquals(2, matches.size)
        assertTrue(store.edgesForEndpoint("goal", "missing").isEmpty())
        assertTrue(store.edgesForEndpoint("unknown", "g1").isEmpty())
    }

    @Test
    fun persistsEdgesAcrossStoreInstances() {
        val dir = tempDir()
        val first = CrossSpaceEdgeStore(dir)
        val added = first.addEdge(
            sourceKind = "task",
            sourceId = "t1",
            targetKind = "dev_module",
            targetId = "mod_1",
            note = "restart-safe",
            nowMs = 1234L
        )
        assertTrue(added.isSuccess)

        // A brand-new store over the same base dir reads the JSON snapshot back.
        val reopened = CrossSpaceEdgeStore(dir)
        val edges = reopened.listEdges()
        assertEquals(1, edges.size)
        val edge = edges.single()
        assertEquals(added.getOrThrow().edgeId, edge.edgeId)
        assertEquals("task", edge.sourceKind)
        assertEquals("t1", edge.sourceId)
        assertEquals("dev_module", edge.targetKind)
        assertEquals("mod_1", edge.targetId)
        assertEquals("restart-safe", edge.note)
        assertEquals(1234L, edge.createdAtEpochMs)
    }

    @Test
    fun trimsAndCapsNoteLength() {
        val store = CrossSpaceEdgeStore(tempDir())

        val padded = "  " + "n".repeat(200) + "  "
        val capped = store.addEdge("task", "t1", "goal", "g1", note = padded)
        assertTrue(capped.isSuccess)
        val savedNote = capped.getOrThrow().note
        assertEquals(CrossSpaceEdgeStore.MAX_NOTE_CHARS, savedNote.length)
        assertTrue(savedNote.all { it == 'n' })

        val trimmed = store.addEdge("task", "t2", "goal", "g2", note = "  spaced  ")
        assertEquals("spaced", trimmed.getOrThrow().note)
    }

    @Test
    fun listEdgesOrderedByCreatedAtDescending() {
        val store = CrossSpaceEdgeStore(tempDir())
        store.addEdge("task", "a", "goal", "g", nowMs = 1000L)
        store.addEdge("task", "b", "goal", "g", nowMs = 3000L)
        store.addEdge("task", "c", "goal", "g", nowMs = 2000L)

        assertEquals(listOf("b", "c", "a"), store.listEdges().map { it.sourceId })
    }

    @Test
    fun removeEdgeReturnsFalseForUnknownOrBlankId() {
        val store = CrossSpaceEdgeStore(tempDir())
        assertTrue(store.addEdge("task", "t1", "goal", "g1").isSuccess)
        assertFalse(store.removeEdge("xse_does_not_exist"))
        assertFalse(store.removeEdge("   "))
        // Existing edge still present after failed removals.
        assertEquals(1, store.listEdges().size)
    }

    @Test
    fun corruptSnapshotFailsClosedToEmptyAndAllowsRecovery() {
        val dir = tempDir()
        val edgeDir = File(dir, "cairn_cross_space_edges").apply { mkdirs() }
        File(edgeDir, "edges.json").writeText("{ this is not valid json", Charsets.UTF_8)

        val store = CrossSpaceEdgeStore(dir)
        // Corrupt snapshot must not crash reads; it fails closed to empty.
        assertTrue(store.listEdges().isEmpty())
        assertTrue(store.edgesForEndpoint("task", "t1").isEmpty())

        // A new write atomically replaces the corrupt file and reads back.
        val recovered = store.addEdge("task", "t1", "goal", "g1")
        assertTrue(recovered.isSuccess)
        assertEquals(1, store.listEdges().size)
        assertEquals("t1", store.edgesForEndpoint("goal", "g1").single().sourceId)
    }
}
