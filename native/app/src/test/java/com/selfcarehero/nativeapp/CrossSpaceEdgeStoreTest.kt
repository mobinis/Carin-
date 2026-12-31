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
}
