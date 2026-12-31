package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BookResourceItem
import com.selfcarehero.nativeapp.domain.CaptureRecord
import com.selfcarehero.nativeapp.domain.ConnectedGoal
import com.selfcarehero.nativeapp.domain.ConnectedTask
import com.selfcarehero.nativeapp.domain.DevelopmentModuleCanonicalLinks
import com.selfcarehero.nativeapp.domain.FieldbookGuide
import com.selfcarehero.nativeapp.domain.GrowthEvidenceSourceRef
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.SharedTag
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.YouSanctuaryStudioEngine
import com.selfcarehero.nativeapp.plugins.ExtensionPackageV3
import com.selfcarehero.nativeapp.plugins.WorkspaceVariableDef
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** PDM-T4: module canonical refs resolve read-only by id with honest missing/archived states. */
class DevelopmentModuleCanonicalLinksTest {

    private fun pkgWithVars(vararg keys: String) = ExtensionPackageV3(
        kind = "development_module",
        pluginId = "devmod_public_speaking",
        name = "Public Speaking Studio",
        variables = keys.map { WorkspaceVariableDef(key = it, label = it) }
    )

    private fun sampleState(): AppState = AppState(
        connectedTasks = listOf(ConnectedTask(id = "task_1", title = "Prepare talk outline")),
        connectedGoals = listOf(ConnectedGoal(id = "goal_1", title = "Present at meetup", tags = listOf("speaking"))),
        timeBlocks = listOf(TimeBlockTask(id = "tb_1", title = "Practice run", date = "2026-12-31", scheduledTime = "09:00")),
        learnedItems = listOf(
            LearnedItem(id = "lrn_1", title = "Rule of three", masteryLevel = "familiar"),
            LearnedItem(id = "lrn_tagged", title = "Tagged note", tags = listOf("speaking"))
        ),
        fieldbookGuides = listOf(FieldbookGuide(id = "fb_1", title = "Speech checklist", archived = true)),
        captureInbox = listOf(CaptureRecord(id = "cap_1", text = "First line of the opener\nSecond line", status = "inbox")),
        sharedTags = listOf(SharedTag(id = "tag_1", name = "speaking")),
        bookResources = listOf(
            BookResourceItem(id = "book_1", title = "Atomic Habits", author = "James Clear", category = "Habits", status = "reading")
        ),
        userSettings = buildJsonObject { put("scorecard_focus", "8") }
    )

    @Test
    fun packageRefsParseOnlyAllowedSurfacesAndDeduplicate() {
        val pkg = pkgWithVars(
            "ref_plan.task:task_1",
            "ref_vault.note:lrn_1",
            "ref_unknown.surface:x",
            "ref_plan.task:task_1",
            "not_a_ref",
            "unrelated"
        )
        val refs = DevelopmentModuleCanonicalLinks.refsFromPackage(pkg)
        assertEquals(2, refs.size)
        assertEquals(setOf("plan.task", "vault.note"), refs.map { it.surface }.toSet())
        assertTrue(refs.none { it.fromRuntime })
    }

    @Test
    fun runtimeLinksAreSeparatedFromPackageRefsAndOnlyAllowAllowedSurfaces() {
        val key = DevelopmentModuleCanonicalLinks.runtimeLinkVariableKey("plan.timeblock", "tb_1")
        assertNotNull(key)
        assertNull(DevelopmentModuleCanonicalLinks.runtimeLinkVariableKey("bad.surface", "x"))
        assertNull(DevelopmentModuleCanonicalLinks.runtimeLinkVariableKey("plan.task", " "))
        val refs = DevelopmentModuleCanonicalLinks.refsFromRuntimeVariables(
            mapOf(
                key!! to "1",
                "link_vault.note:lrn_1" to "1",
                "link_forbidden:abc" to "1",
                "ref_plan.task:ignored" to "1"
            )
        )
        assertEquals(2, refs.size)
        assertTrue(refs.all { it.fromRuntime })
    }

    @Test
    fun allSupportedSurfacesResolveByIdFromCanonicalState() {
        val state = YouSanctuaryStudioEngine.registerEvidenceSourceRef(
            sampleState(),
            GrowthEvidenceSourceRef(
                evidenceId = "ev_1",
                title = "Completed lesson: Structure & Story",
                sourceType = "development_module",
                sourceId = "devmod_public_speaking",
                dateStr = "2026-12-31"
            )
        )
        val pkg = pkgWithVars(
            "ref_plan.task:task_1",
            "ref_plan.timeblock:tb_1",
            "ref_learn.resource:lrn_1",
            "ref_vault.note:lrn_1",
            "ref_vault.note:fb_1",
            "ref_vault.note:cap_1",
            "ref_vault.tag:speaking",
            "ref_vault.resource:book_1",
            "ref_growth.evidence_source:ev_1",
            "ref_scorecard.key:scorecard_focus"
        )
        val resolved = DevelopmentModuleCanonicalLinks.resolvePackage(pkg, state)
        assertEquals(10, resolved.size)
        assertTrue(resolved.all { it.exists })

        val byTitle = resolved.associateBy { it.title }
        assertTrue(byTitle.containsKey("Prepare talk outline"))
        assertTrue(byTitle.containsKey("Practice run"))
        assertTrue(byTitle.containsKey("Rule of three"))
        assertTrue(byTitle.containsKey("Speech checklist"))
        assertTrue(byTitle.containsKey("First line of the opener"))
        assertTrue(byTitle.containsKey("speaking"))
        assertTrue(byTitle.containsKey("Atomic Habits"))
        val bookRef = resolved.first { it.title == "Atomic Habits" }
        assertEquals("Vault resource", bookRef.surfaceLabel)
        assertEquals("Vault · Books · Reading", bookRef.subtitle)
        assertTrue(byTitle.containsKey("Completed lesson: Structure & Story"))
        assertTrue(byTitle.containsKey("8"))

        val archivedGuide = resolved.first { it.title == "Speech checklist" }
        assertTrue(archivedGuide.archived)
        assertEquals("Vault · Fieldbook guide (Archived)", archivedGuide.subtitle)
    }

    @Test
    fun missingAndArchivedTargetsStayVisibleHonestly() {
        val state = sampleState().copy(
            connectedTasks = listOf(ConnectedTask(id = "task_arch", title = "Old task", status = "archived")),
            timeBlocks = listOf(TimeBlockTask(id = "tb_arch", title = "Retired block", status = "retired"))
        )
        val pkg = pkgWithVars(
            "ref_plan.task:task_arch",
            "ref_plan.task:missing_task",
            "ref_plan.timeblock:tb_arch",
            "ref_vault.note:nope",
            "ref_vault.tag:unknown_tag",
            "ref_vault.resource:missing_book",
            "ref_scorecard.key:absent"
        )
        val resolved = DevelopmentModuleCanonicalLinks.resolvePackage(pkg, state)
        val archivedTask = resolved.first { it.ref.targetId == "task_arch" }
        assertTrue(archivedTask.exists)
        assertTrue(archivedTask.archived)
        val archivedBlock = resolved.first { it.ref.targetId == "tb_arch" }
        assertTrue(archivedBlock.exists)
        assertTrue(archivedBlock.archived)

        val missing = resolved.filterNot { it.exists }
        assertEquals(5, missing.size)
        assertTrue(missing.all { it.title.endsWith("unavailable") })
    }

    @Test
    fun runtimeLinksMergeWithPackageRefsAndSurvivePackageWithoutRefs() {
        val state = sampleState()
        val pkg = pkgWithVars("ref_plan.task:task_1")
        val variables = mapOf(
            "link_plan.timeblock:tb_1" to "1",
            "link_learn.resource:lrn_1" to "1",
            "done_devmod_x" to "tb_1"
        )
        val refs = DevelopmentModuleCanonicalLinks.allRefsFromPackageAndRuntime(pkg, variables)
        assertEquals(3, refs.size)
        val resolved = DevelopmentModuleCanonicalLinks.resolveAll(pkg, variables, state)
        assertEquals(3, resolved.size)
        assertEquals(1, resolved.count { it.ref.fromRuntime && it.ref.surface == "plan.timeblock" })
        assertEquals(1, resolved.count { it.ref.fromRuntime && it.ref.surface == "learn.resource" })

        val onlyRuntime = DevelopmentModuleCanonicalLinks.resolveAll(pkgWithVars(), variables, state)
        assertEquals(2, onlyRuntime.size)
        assertTrue(onlyRuntime.all { it.exists && it.ref.fromRuntime })
        assertFalse(onlyRuntime.any { it.archived })
    }
}
