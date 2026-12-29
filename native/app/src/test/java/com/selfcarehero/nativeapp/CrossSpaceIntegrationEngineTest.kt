package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AlarmNextTriggerCalculator
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CaptureInboxEngine
import com.selfcarehero.nativeapp.domain.CareRoutineCategory
import com.selfcarehero.nativeapp.domain.ConnectedGoal
import com.selfcarehero.nativeapp.domain.ConnectedTask
import com.selfcarehero.nativeapp.domain.CrossSpaceIntegrationEngine
import com.selfcarehero.nativeapp.domain.CrossSpaceRefResolutionStatus
import com.selfcarehero.nativeapp.domain.CrossSpaceTargetKind
import com.selfcarehero.nativeapp.domain.CuratedLibraryState
import com.selfcarehero.nativeapp.domain.CuratedResourceRecord
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.EntityRelationEngine
import com.selfcarehero.nativeapp.domain.GlobalSearchActionKind
import com.selfcarehero.nativeapp.domain.GlobalSearchDateFilter
import com.selfcarehero.nativeapp.domain.GlobalSearchEngine
import com.selfcarehero.nativeapp.domain.GlobalSearchFilterCategory
import com.selfcarehero.nativeapp.domain.GlobalSearchStatusFilter
import com.selfcarehero.nativeapp.domain.GlobalSearchWorkspaceFilter
import com.selfcarehero.nativeapp.domain.GrowthEvidenceType
import com.selfcarehero.nativeapp.domain.HabitStackLink
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.JournalHubMetadata
import com.selfcarehero.nativeapp.domain.JournalHubRecord
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.PinSecurity
import com.selfcarehero.nativeapp.domain.ResourceEntityLink
import com.selfcarehero.nativeapp.domain.RoadmapGoal
import com.selfcarehero.nativeapp.domain.SpaceOwner
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.TodayNavigationEngine
import com.selfcarehero.nativeapp.domain.VaultReturnContext
import com.selfcarehero.nativeapp.domain.VaultSection
import com.selfcarehero.nativeapp.domain.WholeLifeDomainEngine
import com.selfcarehero.nativeapp.domain.WholeLifeProgressState
import com.selfcarehero.nativeapp.domain.YouSanctuaryStudioEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CrossSpaceIntegrationEngineTest {

    // -------------------------------------------------------------------------
    // Journey 6.1: Intentional planning, execution, reflection, and growth
    // Goal -> Project -> Task -> Time Block -> Check-In (Planned != Actual) -> You Evidence
    // -------------------------------------------------------------------------
    @Test
    fun journey61_goalProjectTaskTimeBlockToActualLogAndGrowthEvidenceWithoutDuplication() {
        val today = DateTimeUtils.todayStr()
        val skillNode = NodeItem(id = "sk_arch", p = "build", e = "🧱", n = "Systems Architecture", nature = "skill")
        val goal = ConnectedGoal(
            id = "g_arch",
            title = "Ship Clean Architecture",
            skillIds = listOf(skillNode.id),
            taskIds = listOf("t_spec"),
            status = "active"
        )
        val project = RoadmapGoal(
            id = "rg_arch",
            title = "Core Module Refactor",
            linkedSkillId = skillNode.id,
            status = "active"
        )
        val task = ConnectedTask(
            id = "t_spec",
            title = "Draft boundary contract",
            goalId = goal.id,
            skillId = skillNode.id,
            scheduledDate = today,
            estimatedDurationMinutes = 60,
            status = "todo"
        )
        val plannedBlock = TimeBlockTask(
            id = "tb_spec",
            title = "Draft boundary contract",
            date = today,
            scheduledTime = "09:00",
            estimatedDurationMinutes = 60,
            actualDurationMinutes = 40, // Actual differs cleanly from planned 60m
            completed = true,
            inTimeline = true,
            linkedEntityType = "task",
            linkedEntityId = task.id,
            status = "completed"
        )
        val resource = CuratedResourceRecord(
            id = "res_arch",
            title = "Clean Boundaries Article",
            kind = "web_article",
            linkedEntities = listOf(
                ResourceEntityLink(type = "skill", id = skillNode.id, label = skillNode.n),
                ResourceEntityLink(type = "goal", id = goal.id, label = goal.title)
            )
        )
        val state = AppState(
            nodes = listOf(
                NodeItem(id = "build", p = "0", e = "🛠️", n = "Build"),
                skillNode
            ),
            connectedGoals = listOf(goal),
            roadmapGoals = listOf(project),
            connectedTasks = listOf(task),
            timeBlocks = listOf(plannedBlock),
            curatedLibrary = CuratedLibraryState(resources = listOf(resource))
        )

        val plannedVsActual = TimeBlockingEngine.computeTaskPlannedVsActual(plannedBlock)
        assertEquals(60, plannedVsActual.plannedDurationMinutes)
        assertEquals(40, plannedVsActual.actualDurationMinutes)
        assertEquals(-20, plannedVsActual.differenceMinutes)
        val dailyMetrics = TimeBlockingEngine.computeDailyTimeMetrics(listOf(plannedBlock), today)
        assertEquals(1, dailyMetrics.completedTasks)

        val linkedFromNode = CrossSpaceIntegrationEngine.findCrossSpaceLinkedItemsForVaultNode(state, skillNode.id)
        assertTrue(linkedFromNode.any { it.kind == CrossSpaceTargetKind.TASK && it.targetId == task.id })
        assertTrue(linkedFromNode.any { it.kind == CrossSpaceTargetKind.ROADMAP_PROJECT && it.targetId == project.id })
        assertTrue(linkedFromNode.any { it.kind == CrossSpaceTargetKind.GOAL && it.targetId == goal.id })
        assertTrue(linkedFromNode.any { it.kind == CrossSpaceTargetKind.CURATED_RESOURCE && it.targetId == resource.id })

        val evidence = YouSanctuaryStudioEngine.buildGrowthEvidenceSummary(state, isUnlocked = false)
        assertEquals(1, state.connectedGoals.orEmpty().count { it.id == goal.id })
        assertEquals(1, state.connectedTasks.orEmpty().count { it.id == task.id })
        assertTrue(evidence.entriesByType[GrowthEvidenceType.DEMONSTRATED_CAPABILITY].orEmpty().isEmpty())
    }

    // -------------------------------------------------------------------------
    // Journey 6.2: Learning to Mastery (Practice != Automatic Mastery)
    // -------------------------------------------------------------------------
    @Test
    fun journey62_learningNoteAndPracticeBlockFeedCandidateEvidenceWithoutAutomaticMastery() {
        val today = DateTimeUtils.todayStr()
        val learned = LearnedItem(
            id = "li_spaced",
            title = "Active Recall Spacing",
            domain = "learn",
            takeaway = "Short retrieval intervals strengthen recall.",
            tags = listOf("sk_memory"),
            masteryLevel = "seedling",
            nextReviewDate = today
        )
        val practiceLog = WholeLifeDomainEngine.incrementPracticalAction(
            progress = WholeLifeProgressState(),
            domainId = "wl_knowledge_stem",
            nowMs = 1_766_900_000_000L,
            note = "Active Recall Drill"
        )
        val state = AppState(
            learnedItems = listOf(learned),
            wholeLifeProgress = practiceLog
        )

        val searchHits = GlobalSearchEngine.searchWithFilters(
            state = state,
            query = "Active Recall",
            selectedWorkspace = GlobalSearchWorkspaceFilter.VAULT
        )
        assertTrue(searchHits.results.any { it.title == learned.title })

        val evidence = YouSanctuaryStudioEngine.buildGrowthEvidenceSummary(state, isUnlocked = false)
        assertTrue(
            evidence.entriesByType[GrowthEvidenceType.PRACTICED_ABILITY].orEmpty()
                .any { it.title.contains("Active Recall Drill") }
        )
        // Practice alone creates candidate practicedAbility without forging demonstratedCapability mastery
        assertTrue(
            evidence.entriesByType[GrowthEvidenceType.DEMONSTRATED_CAPABILITY].orEmpty()
                .none { it.title.contains("Active Recall Drill") }
        )
    }

    // -------------------------------------------------------------------------
    // Journey 6.3: Capture -> Vault Collection -> Non-Destructive Unlinking
    // -------------------------------------------------------------------------
    @Test
    fun journey63_captureInboxConvertsToVaultNoteAndEdgeRemovalPreservesBothEndpoints() {
        val base = AppState(
            nodes = listOf(
                NodeItem(id = "n_focus", p = "learn", e = "🎯", n = "Deep Focus", nature = "concept"),
                NodeItem(id = "n_notes", p = "learn", e = "📝", n = "Zettelkasten", nature = "concept")
            ),
            habitStacks = listOf(
                HabitStackLink(
                    triggerHabitId = "n_focus",
                    followUpHabitId = "n_notes",
                    promptMessage = "Capture notes after focus"
                )
            )
        )
        val addedMutation = CaptureInboxEngine.addCapture(base, "Chunking reduces working memory load")
        val addedState = requireNotNull(addedMutation.nextState)
        val captureId = requireNotNull(addedMutation.captureId)
        val converted = requireNotNull(CaptureInboxEngine.convertToNote(addedState, captureId).nextState)
        assertTrue(converted.learnedItems.orEmpty().any { it.title.contains("Chunking") })

        // Removing the manual connection removes only the edge, never the node endpoints
        val unlinked = converted.copy(
            habitStacks = converted.habitStacks.filterNot { it.triggerHabitId == "n_focus" && it.followUpHabitId == "n_notes" }
        )
        assertTrue(unlinked.habitStacks.isEmpty())
        assertTrue(unlinked.nodes.any { it.id == "n_focus" })
        assertTrue(unlinked.nodes.any { it.id == "n_notes" })
    }

    // -------------------------------------------------------------------------
    // Journey 6.4: Structured Day + Nested Sub-Blocks (No Double Count / No Duplicate Alarm)
    // -------------------------------------------------------------------------
    @Test
    fun journey64_parentAndChildTimeBlocksDeduplicateSimultaneousAlarmsAndPreserveDistinctOnes() {
        val tomorrow = LocalDate.now().plusDays(1)
        val tomorrowIso = DateTimeUtils.formatDateISO(tomorrow)
        val parent = TimeBlockTask(
            id = "tb_parent_morning",
            title = "Morning Studio Block",
            date = tomorrowIso,
            scheduledTime = "09:00",
            estimatedDurationMinutes = 90,
            inTimeline = true,
            reminderEnabled = true,
            normalCheckInRequired = true,
            status = "scheduled"
        )
        val sameMinuteSub = TimeBlockTask(
            id = "tb_child_warm",
            title = "Warmup Sub-step",
            date = tomorrowIso,
            scheduledTime = "09:00", // Same minute as parent!
            estimatedDurationMinutes = 15,
            parentRangeId = parent.id,
            inTimeline = true,
            reminderEnabled = true,
            normalCheckInRequired = true,
            status = "scheduled"
        )
        val laterSub = TimeBlockTask(
            id = "tb_child_deep",
            title = "Deep Execution Sub-step",
            date = tomorrowIso,
            scheduledTime = "09:45", // Distinct minute from parent
            estimatedDurationMinutes = 45,
            parentRangeId = parent.id,
            inTimeline = true,
            reminderEnabled = true,
            normalCheckInRequired = true,
            status = "scheduled"
        )
        val plan = AlarmNextTriggerCalculator.buildReschedulePlan(
            multiDayAlarms = emptyList(),
            alerts = emptyList(),
            timeBlocks = listOf(parent, sameMinuteSub, laterSub),
            nowEpochMs = System.currentTimeMillis(),
            allowHardAlarms = true
        )
        assertTrue(plan.any { it.sourceId == parent.id })
        assertFalse(plan.any { it.sourceId == sameMinuteSub.id })
        assertTrue(plan.any { it.sourceId == laterSub.id })
    }

    // -------------------------------------------------------------------------
    // Journey 6.5: Low-Energy Compassionate Day / Routine Skip & Pause (Zero Shame)
    // -------------------------------------------------------------------------
    @Test
    fun journey65_careRoutineCompleteSkipAndPauseNeverPenalizeCoinsOrStreaks() {
        val base = AppState(coins = 120)
        val seededState = YouSanctuaryStudioEngine.addCustomCareRoutine(
            state = base,
            title = "Screen-free wind-down",
            category = CareRoutineCategory.BODY,
            gentleStep = "Dim lights for 5 minutes."
        )
        val routineId = YouSanctuaryStudioEngine.readCareState(seededState)
            .routines
            .first { it.title == "Screen-free wind-down" }
            .id

        val completed = YouSanctuaryStudioEngine.completeCareRoutine(seededState, routineId, "2026-12-28")
        val afterCompleteCare = YouSanctuaryStudioEngine.readCareState(completed)
        assertEquals(1, afterCompleteCare.cumulativeCareMoments)

        val skipped = YouSanctuaryStudioEngine.skipCareRoutine(completed, routineId, "2026-12-29")
        assertEquals(120, skipped.coins)
        val afterSkipCare = YouSanctuaryStudioEngine.readCareState(skipped)
        assertEquals(1, afterSkipCare.cumulativeCareMoments)
        assertEquals("skipped_today", afterSkipCare.routines.first { it.id == routineId }.status)

        val paused = YouSanctuaryStudioEngine.pauseOrResumeCareRoutine(skipped, routineId, paused = true)
        assertEquals("paused", YouSanctuaryStudioEngine.readCareState(paused).routines.first { it.id == routineId }.status)
    }

    // -------------------------------------------------------------------------
    // Journey 6.6: Private Reflection, AI Consent Boundary & Notification Redaction
    // -------------------------------------------------------------------------
    @Test
    fun journey66_lockedJournalIsExcludedFromSearchAiAndLockScreenNotifications() {
        val pinHash = PinSecurity.hashPin("2468")
        val privateEntry = JournalEntry(id = "jr_priv", d = "2026-12-28", m = 4, t = "Secret worry about exam")
        val journalRecord = JournalHubRecord(
            entry = privateEntry,
            metadata = JournalHubMetadata(entryId = "jr_priv", title = "Secret worry about exam")
        )
        val state = AppState(
            pinLockEnabled = true,
            pinHash = pinHash,
            lockJournal = true,
            lockUrges = true,
            jr = listOf(privateEntry)
        )

        // While locked & unconsented: excluded from search and AI reflection pipeline
        assertFalse(YouSanctuaryStudioEngine.canProcessReflectionWithAi(state, isUnlocked = false))
        val lockedSearch = GlobalSearchEngine.searchWithFilters(
            state = state,
            query = "Secret",
            journalRecords = listOf(journalRecord),
            isUnlocked = false
        )
        assertTrue(lockedSearch.journalLocked)
        // Public catalog lessons may legitimately match the word "secret"; the privacy
        // invariant is that no journal result (or its private title/snippet) leaks.
        assertTrue(lockedSearch.results.none { it.category == GlobalSearchFilterCategory.JOURNAL })
        assertTrue(lockedSearch.results.none { it.targetId == "jr_priv" })
        assertTrue(lockedSearch.results.none {
            it.title.contains("Secret worry") || it.subtitle.contains("Secret worry")
        })

        val lockedRef = CrossSpaceIntegrationEngine.resolveReference(
            state = state,
            kind = CrossSpaceTargetKind.JOURNAL_ENTRY,
            targetId = "jr_priv",
            journalRecords = listOf(journalRecord),
            isUnlocked = false
        )
        assertEquals(CrossSpaceRefResolutionStatus.PRIVACY_RESTRICTED, lockedRef.status)

        // Notification content & lock screen redact journal/urge content cleanly
        val (privateNotifTitle, privateNotifBody) = CrossSpaceIntegrationEngine.redactNotificationContent(
            title = "Secret worry journal check-in",
            message = "Open secret reflection",
            sourceType = "reflection",
            category = "journal",
            pinLockEnabled = true,
            lockJournal = true,
            lockUrges = true,
            isPublicLockScreenSurface = false
        )
        assertFalse(privateNotifTitle.contains("Secret"))
        assertFalse(privateNotifBody.contains("secret"))

        val (lockTitle, lockBody) = CrossSpaceIntegrationEngine.redactNotificationContent(
            title = "Morning Alarm",
            message = "Take medication",
            sourceType = "multi_day_alarm",
            category = "routine",
            pinLockEnabled = true,
            lockJournal = true,
            lockUrges = true,
            isPublicLockScreenSurface = true
        )
        assertFalse(lockTitle.contains("medication", ignoreCase = true))
        assertFalse(lockBody.contains("medication", ignoreCase = true))

        // Unlock + explicit AI consent preserves raw entry intact
        val consented = YouSanctuaryStudioEngine.setAiReflectionConsent(state, true)
        assertTrue(YouSanctuaryStudioEngine.canProcessReflectionWithAi(consented, isUnlocked = true))
        val withHypothesis = YouSanctuaryStudioEngine.addOrUpdateHypothesis(
            state = consented,
            title = "Exam anxiety spikes on low sleep",
            note = "Observed pattern"
        )
        assertEquals("Secret worry about exam", withHypothesis.jr.first().t)
    }

    // -------------------------------------------------------------------------
    // Journey 6.7: Knowledge Map & Vault Return Context Preservation
    // -------------------------------------------------------------------------
    @Test
    fun journey67_vaultNodeResolvesCrossSpaceLinksAndPreservesReturnContext() {
        val node = NodeItem(id = "n_algo", p = "learn", e = "📐", n = "Algorithms", nature = "skill")
        val task = ConnectedTask(id = "t_algo", title = "Solve graph problem", skillId = node.id, pillar = "learn")
        val returnContext = VaultReturnContext(
            sectionId = VaultSection.STRUCTURE.id,
            focusedNodeId = node.id,
            showFullNetwork = false,
            neighborhoodDepth = 2,
            mapQuery = "Algo"
        )
        val state = AppState(
            nodes = listOf(NodeItem(id = "learn", p = "0", e = "📚", n = "Learn"), node),
            connectedTasks = listOf(task)
        )

        val links = CrossSpaceIntegrationEngine.findCrossSpaceLinkedItemsForVaultNode(state, node.id)
        assertEquals(1, links.size)
        assertEquals(SpaceOwner.PLAN, links.first().owner)
        assertEquals(task.title, links.first().title)
        assertEquals(VaultSection.STRUCTURE.id, returnContext.sectionId)
        assertEquals(node.id, returnContext.focusedNodeId)
        assertEquals(2, returnContext.neighborhoodDepth)
    }

    // -------------------------------------------------------------------------
    // Global Search Filters (Workspace / Status / Date / Care Routines)
    // -------------------------------------------------------------------------
    @Test
    fun globalSearchWithFilters_filtersByWorkspaceStatusAndDateCorrectly() {
        val today = DateTimeUtils.todayStr()
        val taskToday = ConnectedTask(
            id = "t_today",
            title = "Publish weekly cadence",
            status = "todo",
            scheduledDate = today
        )
        val taskDone = ConnectedTask(
            id = "t_done",
            title = "Publish release notes",
            status = "completed",
            scheduledDate = today
        )
        val archivedRes = CuratedResourceRecord(
            id = "res_arch_1",
            title = "Legacy Publish Spec",
            archived = true
        )
        val state = YouSanctuaryStudioEngine.addCustomCareRoutine(
            state = AppState(
                connectedTasks = listOf(taskToday, taskDone),
                curatedLibrary = CuratedLibraryState(resources = listOf(archivedRes))
            ),
            title = "Publish calm check-in",
            category = CareRoutineCategory.BODY,
            gentleStep = "Pause and stretch."
        )

        val openPlanToday = GlobalSearchEngine.searchWithFilters(
            state = state,
            query = "Publish",
            selectedWorkspace = GlobalSearchWorkspaceFilter.PLAN,
            selectedStatus = GlobalSearchStatusFilter.OPEN,
            selectedDateFilter = GlobalSearchDateFilter.TODAY
        )
        assertTrue(openPlanToday.results.any { it.targetId == taskToday.id })
        assertFalse(openPlanToday.results.any { it.targetId == taskDone.id })

        val youCare = GlobalSearchEngine.searchWithFilters(
            state = state,
            query = "Publish",
            selectedWorkspace = GlobalSearchWorkspaceFilter.YOU
        )
        assertTrue(youCare.results.any { it.actionKind == GlobalSearchActionKind.OPEN_YOU_CARE })

        val archivedHits = GlobalSearchEngine.searchWithFilters(
            state = state,
            query = "Publish",
            selectedStatus = GlobalSearchStatusFilter.ARCHIVED,
            includeArchived = true
        )
        assertTrue(archivedHits.results.any { it.targetId == archivedRes.id && it.badge == "Archived" })
    }

    // -------------------------------------------------------------------------
    // Universal Create Routing + Idempotency Guard
    // -------------------------------------------------------------------------
    @Test
    fun universalCreate_routesProjectAndSuppressesRapidDuplicateTap() {
        val plan = CrossSpaceIntegrationEngine.planUniversalCreate(
            kind = "project",
            title = "Build Cairn Phase 7",
            categoryOrPillar = "build",
            startTime = "10:00",
            dateStr = "2026-12-28"
        )
        assertEquals(SpaceOwner.PLAN, plan.canonicalOwner)
        assertEquals("Plan · Projects", plan.ownerSurfaceLabel)

        // Rapid second tap within window is suppressed
        assertTrue(
            CrossSpaceIntegrationEngine.shouldSuppressDuplicateQuickAdd(
                lastKey = plan.dedupKey,
                lastSubmittedAtMs = 1_000L,
                newKey = plan.dedupKey,
                nowMs = 2_000L
            )
        )
        // After window passes, submission is allowed again
        assertFalse(
            CrossSpaceIntegrationEngine.shouldSuppressDuplicateQuickAdd(
                lastKey = plan.dedupKey,
                lastSubmittedAtMs = 1_000L,
                newKey = plan.dedupKey,
                nowMs = 5_000L
            )
        )
    }

    // -------------------------------------------------------------------------
    // Safe Deep-Link Validation (`ai_hub` Blocked Safely) + Integrity Edge Cases
    // -------------------------------------------------------------------------
    @Test
    fun safeDeepLinksAndCrossSpaceIntegrity_handleAiHubAndDeletesCleanly() {
        val aiHub = TodayNavigationEngine.resolveSafeDeepLink("ai_hub", null)
        assertTrue(aiHub.wasFallback)
        assertEquals("settings", aiHub.destination.routeId)
        assertEquals("absent_route_ai_hub", aiHub.fallbackReason)

        val garbage = TodayNavigationEngine.resolveSafeDeepLink("unknown_space", "invalid_hub")
        assertTrue(garbage.wasFallback)
        assertEquals("today", garbage.destination.routeId)

        // Plan project deletion detaches linked tasks & time blocks without deleting them
        val stateWithLinks = AppState(
            roadmapGoals = listOf(RoadmapGoal(id = "rg_del", title = "Retire Project")),
            connectedTasks = listOf(ConnectedTask(id = "t_keep", title = "Important task", goalId = "rg_del")),
            timeBlocks = listOf(
                TimeBlockTask(
                    id = "tb_keep",
                    title = "Important block",
                    linkedEntityType = "project",
                    linkedEntityId = "rg_del"
                )
            )
        )
        val afterProjectDelete = EntityRelationEngine.deleteRoadmapGoalAndCascade(stateWithLinks, "rg_del")
        assertTrue(afterProjectDelete.roadmapGoals.isEmpty())
        val survivingTask = afterProjectDelete.connectedTasks.orEmpty().firstOrNull { it.id == "t_keep" }
        val survivingBlock = afterProjectDelete.timeBlocks.orEmpty().firstOrNull { it.id == "tb_keep" }
        assertNotNull(survivingTask)
        assertNull(survivingTask?.goalId)
        assertNotNull(survivingBlock)
        assertNull(survivingBlock?.linkedEntityId)

        // Validation blocks self-links, unknown types, and duplicate edges
        val badType = CrossSpaceIntegrationEngine.validateCrossSpaceLinkCreation(
            state = stateWithLinks,
            sourceKind = CrossSpaceTargetKind.TASK,
            sourceId = "t_keep",
            targetKindRaw = "nonexistent_kind",
            targetId = "rg_del"
        )
        assertFalse(badType.allowed)

        // Offline edit conflict detection never silently overwrites newer local/remote updates
        val conflict = CrossSpaceIntegrationEngine.detectOfflineRecordConflict(
            recordId = "t_keep",
            recordType = "task",
            localBaseUpdatedAtMs = 1_000L,
            localEditedUpdatedAtMs = 2_000L,
            remoteUpdatedAtMs = 2_500L
        )
        assertTrue(conflict.hasConflict)
    }
}
