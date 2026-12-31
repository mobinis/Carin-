package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.DevelopmentModuleApprovals
import com.selfcarehero.nativeapp.domain.DevelopmentModuleCanonicalLinks
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleLesson
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleRoutine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** PDM-T4: module proposals never write canonical state before explicit approval. */
class DevelopmentModuleApprovalsTest {

    private val moduleId = "devmod_public_speaking"
    private val moduleName = "Public Speaking Studio"

    @Test
    fun routineProposalCoercesDurationAndNeverMutatesState() {
        val routine = DevelopmentModuleRoutine(
            id = "routine_daily",
            title = "Daily drill",
            cue = "After coffee",
            timesPerWeek = 5,
            durationMinutes = 999
        )
        val proposal = DevelopmentModuleApprovals.proposeRoutineTimeBlock(moduleId, moduleName, routine)
        assertNotNull(proposal)
        assertEquals(DevelopmentModuleApprovals.ACTION_CREATE_TIME_BLOCK, proposal!!.actionType)
        assertEquals(DevelopmentModuleApprovals.CAPABILITY_PLAN_WRITE, proposal.capabilityId)
        assertEquals("480", proposal.params["durationMinutes"])
        assertEquals("routine_daily", proposal.params["routineId"])
        assertTrue(proposal.summary.contains("Nothing is written until you approve"))

        val before = AppState()
        val committed = DevelopmentModuleApprovals.commit(proposal, before, nowMs = 1_700_000_000_000L, todayStr = "2026-12-31")
        assertNotNull(committed)
        assertTrue(before.timeBlocks.isNullOrEmpty())
        assertEquals(1, committed!!.state.timeBlocks.orEmpty().size)
        val block = committed.state.timeBlocks!!.single()
        assertTrue(block.id.startsWith("tb_devmod_"))
        assertEquals("Practice · Daily drill", block.title)
        assertEquals(480, block.estimatedDurationMinutes)
        assertEquals("2026-12-31", block.date)
        assertEquals(DevelopmentModuleApprovals.DEFAULT_TIME_BLOCK_START, block.scheduledTime)
        assertEquals("dev_module", block.linkedEntityType)
        assertEquals(moduleId, block.linkedEntityId)
        assertEquals(DevelopmentModuleApprovals.SURFACE_TIME_BLOCK, committed.linkSurface)
        assertEquals(block.id, committed.createdId)

        val vars = DevelopmentModuleApprovals.runtimeVariablesForCommit(proposal, committed.createdId, committed.linkSurface)
        assertTrue(DevelopmentModuleApprovals.isRoutineAlreadyScheduled(moduleId, routine, vars))
        assertTrue(DevelopmentModuleApprovals.isActionDone(vars, proposal.actionId))
        val linkKey = DevelopmentModuleCanonicalLinks.runtimeLinkVariableKey("plan.timeblock", block.id)
        assertNotNull(linkKey)
        assertEquals("1", vars[linkKey])
    }

    @Test
    fun lessonProposalSavesToRecallOnlyAfterApproval() {
        val lesson = DevelopmentModuleLesson(
            id = "lesson_1",
            title = "Structure & Story",
            body = "Open with a promise, signpost three beats, close with a callback.",
            durationMinutes = 6
        )
        val proposal = DevelopmentModuleApprovals.proposeLessonLearning(moduleId, moduleName, lesson)!!
        assertEquals(DevelopmentModuleApprovals.ACTION_ADD_LEARNING, proposal.actionType)
        assertEquals(DevelopmentModuleApprovals.CAPABILITY_LEARNING_WRITE, proposal.capabilityId)
        assertTrue(proposal.title.contains("Structure & Story"))

        val empty = AppState()
        assertTrue(empty.learnedItems.isNullOrEmpty())

        val committed = DevelopmentModuleApprovals.commit(proposal, empty, nowMs = 1_700_000_000_123L, todayStr = "2026-12-31")!!
        val item = committed.state.learnedItems!!.single()
        assertTrue(item.id.startsWith("lrn_devmod_"))
        assertEquals("Structure & Story", item.title)
        assertTrue(item.takeaway.startsWith("Open with a promise"))
        assertEquals(moduleName, item.sourceTitle)
        assertEquals("development_module", item.sourceType)
        assertEquals("2026-12-31", item.nextReviewDate)
        assertEquals(DevelopmentModuleApprovals.SURFACE_LEARNED_ITEM, committed.linkSurface)

        val vars = DevelopmentModuleApprovals.runtimeVariablesForCommit(proposal, committed.createdId, committed.linkSurface)
        assertTrue(DevelopmentModuleApprovals.isLessonAlreadySaved(moduleId, lesson, vars))
        assertFalse(DevelopmentModuleApprovals.isRoutineAlreadyScheduled(moduleId, DevelopmentModuleRoutine(id = "x", title = "x"), vars))
    }

    @Test
    fun vaultCaptureProposalRequiresNonBlankTextAndApproval() {
        assertNull(DevelopmentModuleApprovals.proposeVaultCapture(moduleId, moduleName, "ex_1", "Title", "   "))
        assertNull(DevelopmentModuleApprovals.proposeVaultCapture(" ", moduleName, "ex_1", "Title", "Body"))
        val proposal = DevelopmentModuleApprovals.proposeVaultCapture(
            moduleId,
            moduleName,
            "ex_1",
            "My opener",
            "Hello everyone, today I want to show one idea."
        )!!
        assertEquals(DevelopmentModuleApprovals.ACTION_CAPTURE_VAULT_NOTE, proposal.actionType)
        assertEquals(DevelopmentModuleApprovals.CAPABILITY_VAULT_WRITE, proposal.capabilityId)

        val committed = DevelopmentModuleApprovals.commit(proposal, AppState(), nowMs = 1_700_000_000_000L, todayStr = "2026-12-31")!!
        val capture = committed.state.captureInbox!!.single()
        assertTrue(capture.id.startsWith("cap_devmod_"))
        assertEquals("My opener", proposal.title)
        assertEquals("Hello everyone, today I want to show one idea.", capture.text)
        assertEquals("development_module", capture.sourceSurface)
        assertEquals("inbox", capture.status)
        assertEquals(DevelopmentModuleApprovals.SURFACE_VAULT_NOTE, committed.linkSurface)
        assertTrue(DevelopmentModuleCanonicalLinks.runtimeLinkVariableKey(committed.linkSurface, committed.createdId) != null)
        val vars = DevelopmentModuleApprovals.runtimeVariablesForCommit(proposal, committed.createdId, committed.linkSurface)
        assertTrue(DevelopmentModuleApprovals.isNoteAlreadyCaptured(moduleId, "ex_1", vars))
        assertFalse(DevelopmentModuleApprovals.isNoteAlreadyCaptured(moduleId, "ex_2", vars))
    }

    @Test
    fun blankInputsAndUnknownActionTypesAreRejected() {
        assertNull(
            DevelopmentModuleApprovals.proposeRoutineTimeBlock(
                pluginId = " ",
                pluginName = moduleName,
                routine = DevelopmentModuleRoutine(id = "r1", title = "Drill")
            )
        )
        assertNull(
            DevelopmentModuleApprovals.proposeLessonLearning(
                pluginId = moduleId,
                pluginName = moduleName,
                lesson = DevelopmentModuleLesson(id = " ", title = "No id")
            )
        )
        val unknown = DevelopmentModuleApprovals.proposeRoutineTimeBlock(
            moduleId,
            moduleName,
            DevelopmentModuleRoutine(id = "r1", title = "Drill", durationMinutes = 0)
        )!!.copy(actionType = "create_something_else")
        assertNull(DevelopmentModuleApprovals.commit(unknown, AppState()))
        // Duration 0 clamps up to the 5-minute minimum, never below.
        val clamped = DevelopmentModuleApprovals.proposeRoutineTimeBlock(
            moduleId,
            moduleName,
            DevelopmentModuleRoutine(id = "r2", title = "Quick drill", durationMinutes = 0)
        )!!
        assertEquals("5", clamped.params["durationMinutes"])
    }
}
