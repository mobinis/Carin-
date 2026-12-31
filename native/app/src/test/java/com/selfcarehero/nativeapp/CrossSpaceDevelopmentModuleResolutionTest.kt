package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.ConnectedTask
import com.selfcarehero.nativeapp.domain.CrossSpaceDevelopmentModule
import com.selfcarehero.nativeapp.domain.CrossSpaceIntegrationEngine
import com.selfcarehero.nativeapp.domain.CrossSpaceRefResolutionStatus
import com.selfcarehero.nativeapp.domain.CrossSpaceTargetKind
import com.selfcarehero.nativeapp.domain.SpaceOwner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** PDM-T4: cross-space `DEV_MODULE` references resolve safely by id only. */
class CrossSpaceDevelopmentModuleResolutionTest {

    private val catalog = listOf(
        CrossSpaceDevelopmentModule(id = "devmod_public_speaking", name = "Public Speaking Studio"),
        CrossSpaceDevelopmentModule(id = "devmod_paused", name = "Paused Module", enabled = false),
        CrossSpaceDevelopmentModule(id = "devmod_hidden", name = "Hidden Module", hidden = true),
        CrossSpaceDevelopmentModule(id = "devmod_archived", name = "Archived Module", archived = true, hidden = true, enabled = false)
    )

    private fun resolve(id: String) = CrossSpaceIntegrationEngine.resolveReference(
        state = AppState(),
        kind = CrossSpaceTargetKind.DEV_MODULE,
        targetId = id,
        developmentModules = catalog
    )

    @Test
    fun activeModuleResolvesAsValidWithOwnerAndBadge() {
        val res = resolve("devmod_public_speaking")
        assertEquals(CrossSpaceRefResolutionStatus.VALID, res.status)
        assertEquals(CrossSpaceTargetKind.DEV_MODULE, res.kind)
        assertEquals(SpaceOwner.YOU, res.owner)
        assertEquals("Public Speaking Studio", res.displayTitle)
        assertEquals("Active", res.statusBadge)
        assertTrue(res.existsInStore)
    }

    @Test
    fun pausedAndHiddenModulesRemainReadableWithHonestBadges() {
        val paused = resolve("devmod_paused")
        assertEquals(CrossSpaceRefResolutionStatus.VALID, paused.status)
        assertEquals("Paused", paused.statusBadge)

        val hidden = resolve("devmod_hidden")
        assertEquals(CrossSpaceRefResolutionStatus.VALID, hidden.status)
        assertEquals("Hidden", hidden.statusBadge)
    }

    @Test
    fun archivedModuleIsReadableButMarkedArchived() {
        val res = resolve("devmod_archived")
        assertEquals(CrossSpaceRefResolutionStatus.ARCHIVED_READABLE, res.status)
        assertEquals("Archived", res.statusBadge)
        assertEquals("Archived Module", res.displayTitle)
        assertTrue(res.existsInStore)
    }

    @Test
    fun missingOrBlankModuleIsUnavailable() {
        val missing = resolve("devmod_unknown")
        assertEquals(CrossSpaceRefResolutionStatus.MISSING_UNAVAILABLE, missing.status)
        assertEquals("Unavailable", missing.statusBadge)
        assertFalse(missing.existsInStore)

        val blank = resolve("   ")
        assertEquals(CrossSpaceRefResolutionStatus.MISSING_UNAVAILABLE, blank.status)
    }

    @Test
    fun moduleCatalogIsRequiredForResolution() {
        val res = CrossSpaceIntegrationEngine.resolveReference(
            state = AppState(),
            kind = CrossSpaceTargetKind.DEV_MODULE,
            targetId = "devmod_public_speaking"
        )
        assertEquals(CrossSpaceRefResolutionStatus.MISSING_UNAVAILABLE, res.status)
    }

    @Test
    fun enumIdRoundTripsForPersistence() {
        assertEquals(CrossSpaceTargetKind.DEV_MODULE, CrossSpaceTargetKind.fromId("dev_module"))
        assertEquals(SpaceOwner.YOU, CrossSpaceTargetKind.DEV_MODULE.owner)
        assertEquals("Development Module", CrossSpaceTargetKind.DEV_MODULE.label)
    }

    @Test
    fun linkCreationValidatesModuleAgainstCatalogInEitherDirection() {
        val state = AppState(connectedTasks = listOf(ConnectedTask(id = "task_1", title = "Prepare talk")))
        val moduleToTask = CrossSpaceIntegrationEngine.validateCrossSpaceLinkCreation(
            state = state,
            sourceKind = CrossSpaceTargetKind.DEV_MODULE,
            sourceId = "devmod_public_speaking",
            targetKindRaw = "task",
            targetId = "task_1",
            developmentModules = catalog
        )
        assertTrue(moduleToTask.allowed)

        val taskToModule = CrossSpaceIntegrationEngine.validateCrossSpaceLinkCreation(
            state = state,
            sourceKind = CrossSpaceTargetKind.TASK,
            sourceId = "task_1",
            targetKindRaw = "dev_module",
            targetId = "devmod_public_speaking",
            developmentModules = catalog
        )
        assertTrue(taskToModule.allowed)

        val duplicate = CrossSpaceIntegrationEngine.validateCrossSpaceLinkCreation(
            state = state,
            sourceKind = CrossSpaceTargetKind.DEV_MODULE,
            sourceId = "devmod_public_speaking",
            targetKindRaw = "task",
            targetId = "task_1",
            existingLinks = listOf("task" to "task_1"),
            developmentModules = catalog
        )
        assertFalse(duplicate.allowed)
    }

    @Test
    fun linkCreationRejectsMissingOrUncataloguedModule() {
        val state = AppState(connectedTasks = listOf(ConnectedTask(id = "task_1", title = "Prepare talk")))
        val missingModule = CrossSpaceIntegrationEngine.validateCrossSpaceLinkCreation(
            state = state,
            sourceKind = CrossSpaceTargetKind.DEV_MODULE,
            sourceId = "devmod_unknown",
            targetKindRaw = "task",
            targetId = "task_1",
            developmentModules = catalog
        )
        assertFalse(missingModule.allowed)

        val noCatalog = CrossSpaceIntegrationEngine.validateCrossSpaceLinkCreation(
            state = state,
            sourceKind = CrossSpaceTargetKind.DEV_MODULE,
            sourceId = "devmod_public_speaking",
            targetKindRaw = "task",
            targetId = "task_1"
        )
        assertFalse(noCatalog.allowed)

        val selfLink = CrossSpaceIntegrationEngine.validateCrossSpaceLinkCreation(
            state = state,
            sourceKind = CrossSpaceTargetKind.DEV_MODULE,
            sourceId = "devmod_public_speaking",
            targetKindRaw = "dev_module",
            targetId = "devmod_public_speaking",
            developmentModules = catalog
        )
        assertFalse(selfLink.allowed)
    }
}
