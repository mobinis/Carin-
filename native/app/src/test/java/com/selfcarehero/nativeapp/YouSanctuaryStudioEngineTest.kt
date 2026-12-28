package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CareRoutineCategory
import com.selfcarehero.nativeapp.domain.GrowthEvidenceSourceRef
import com.selfcarehero.nativeapp.domain.GrowthEvidenceType
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.RoadmapGoal
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.domain.WholeLifeDomainCatalog
import com.selfcarehero.nativeapp.domain.WorkoutSessionRecord
import com.selfcarehero.nativeapp.domain.YouSanctuaryStudioEngine
import com.selfcarehero.nativeapp.domain.YouSection
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YouSanctuaryStudioEngineTest {

    @Test
    fun allSixteenDomainsAndTwelveLegacyConstantsReconcileCleanly() {
        val base = SeedDataFactory.createInitialState()
        val updated = YouSanctuaryStudioEngine.ALL_LEGACY_DOM_IDS.fold(base) { acc, domId ->
            YouSanctuaryStudioEngine.updateLegacyDomConfidence(acc, domId, 72)
        }
        val reconciled = YouSanctuaryStudioEngine.reconcileAllDomains(updated)

        assertEquals(16, WholeLifeDomainCatalog.DOMAINS.size)
        assertEquals(16, reconciled.size)
        assertEquals(
            WholeLifeDomainCatalog.DOMAINS.map { it.id },
            reconciled.map { it.wlDomainId }
        )
        // Every one of the 12 legacy dom_* IDs appears in at least one wl_* domain mapping
        val mappedLegacyIds = reconciled.flatMap { it.legacyDomIds }.toSet()
        assertEquals(YouSanctuaryStudioEngine.ALL_LEGACY_DOM_IDS.toSet(), mappedLegacyIds)
        assertTrue(reconciled.all { it.isSelfReportOnly && it.legacyConfidencePct == 72 })

        // Clamping bounds check
        val clamped = YouSanctuaryStudioEngine.updateLegacyDomConfidence(updated, "dom_money", 999)
        assertEquals(100, YouSanctuaryStudioEngine.readLegacyDomConfidencePct(clamped, "dom_money"))
        val clampedLow = YouSanctuaryStudioEngine.updateLegacyDomConfidence(clamped, "dom_money", -40)
        assertEquals(0, YouSanctuaryStudioEngine.readLegacyDomConfidencePct(clampedLow, "dom_money"))
    }

    @Test
    fun workoutTimerPreservesActiveTimeAcrossPauseResumeAndProcessDeathWithoutCountingPausedTime() {
        val base = AppState(
            v = 25,
            userSettings = buildJsonObject { put("name", JsonPrimitive("Cairn Explorer")) }
        )
        val t0 = 1_700_000_000_000L

        val started = YouSanctuaryStudioEngine.startOrResumeWorkoutTimer(
            state = base,
            routineName = "Morning Push",
            prepDefaultSeconds = 15,
            restDefaultSeconds = 45,
            nowMs = t0
        )
        val activeAt30s = YouSanctuaryStudioEngine.readActiveWorkoutTimer(started)
        assertNotNull(activeAt30s)
        assertEquals(10, activeAt30s!!.computeRemainingSeconds(t0 + 5_000L))
        assertEquals(30, activeAt30s.computeElapsedWorkSeconds(t0 + 30_000L))

        // Pause at t0 + 30s
        val paused = YouSanctuaryStudioEngine.pauseWorkoutTimer(started, nowMs = t0 + 30_000L)
        val pausedSnap = YouSanctuaryStudioEngine.readActiveWorkoutTimer(paused)!!
        assertFalse(pausedSnap.isRunning)
        assertNull(pausedSnap.runningSinceEpochMs)

        // Simulate 1 hour offline/process-death while paused -> paused duration MUST NOT count
        val afterLongPauseMs = t0 + 3_630_000L
        assertEquals(30, pausedSnap.computeElapsedWorkSeconds(afterLongPauseMs))

        // Resume at afterLongPauseMs and run 20s -> total active work == 50s
        val resumed = YouSanctuaryStudioEngine.startOrResumeWorkoutTimer(
            state = paused,
            routineName = "Morning Push",
            nowMs = afterLongPauseMs
        )
        val resumedSnap = YouSanctuaryStudioEngine.readActiveWorkoutTimer(resumed)!!
        assertEquals(50, resumedSnap.computeElapsedWorkSeconds(afterLongPauseMs + 20_000L))

        // Clearing timer leaves unrelated userSettings intact
        val cleared = YouSanctuaryStudioEngine.clearActiveWorkoutTimer(resumed)
        assertNull(YouSanctuaryStudioEngine.readActiveWorkoutTimer(cleared))
        assertEquals("Cairn Explorer", (cleared.userSettings?.get("name") as? JsonPrimitive)?.content)
    }

    @Test
    fun compassionateCareRoutinesSupportSkipAndPauseWithZeroPunishmentOrGardenReset() {
        val today = "2026-12-28"
        val tomorrow = "2026-12-29"
        val base = AppState(v = 25, coins = 50)
        val initialCare = YouSanctuaryStudioEngine.buildCareSummary(base, today)
        assertEquals(4, initialCare.routines.size)
        val firstId = initialCare.routines.first().id

        // Complete once -> cumulative care moments rises to 1
        val afterComplete = YouSanctuaryStudioEngine.completeCareRoutine(base, firstId, today)
        val completedCare = YouSanctuaryStudioEngine.buildCareSummary(afterComplete, today)
        assertEquals(1, completedCare.cumulativeCareMoments)
        assertEquals(1, completedCare.gardenGrowthStage)

        // Repeatedly skip and pause on subsequent days -> coins & garden moments NEVER decrease
        val secondId = completedCare.routines[1].id
        val skipped = YouSanctuaryStudioEngine.skipCareRoutine(afterComplete, secondId, tomorrow)
        val paused = YouSanctuaryStudioEngine.pauseOrResumeCareRoutine(skipped, secondId, paused = true)
        val afterPenaltyCheck = YouSanctuaryStudioEngine.buildCareSummary(paused, tomorrow)

        assertEquals(50, paused.coins)
        assertEquals(1, afterPenaltyCheck.cumulativeCareMoments)
        assertEquals(1, afterPenaltyCheck.gardenGrowthStage)
        assertEquals(1, afterPenaltyCheck.pausedCount)
        assertFalse(afterPenaltyCheck.supportiveNotice.contains("streak", ignoreCase = true))

        // Custom care routine creation works across categories
        val customAdded = YouSanctuaryStudioEngine.addCustomCareRoutine(
            state = paused,
            title = "Evening warm tea",
            category = CareRoutineCategory.ENVIRONMENT,
            gentleStep = "Turn off bright overhead lights"
        )
        assertTrue(YouSanctuaryStudioEngine.buildCareSummary(customAdded, tomorrow).routines.any { it.title == "Evening warm tea" })
    }

    @Test
    fun understandPreservesUserCorrectionsMarksStaleHypothesesAndEnforcesAiPrivacyBoundary() {
        val base = AppState(
            v = 25,
            pinLockEnabled = true,
            lockJournal = true,
            jr = listOf(JournalEntry(id = "j1", d = "2026-12-28", m = 4, t = "Private note"))
        )

        // Journal locked & AI consent false by default -> AI reflection processing strictly blocked
        val lockedSummary = YouSanctuaryStudioEngine.buildUnderstandSummary(base, isUnlocked = false, todayStr = "2026-12-28")
        assertTrue(lockedSummary.isJournalLocked)
        assertNull(lockedSummary.visibleJournalCount)
        assertFalse(lockedSummary.aiReflectionConsentGranted)
        assertFalse(YouSanctuaryStudioEngine.canProcessReflectionWithAi(base, isUnlocked = true))

        // Grant consent while unlocked -> allowed; revoking consent -> immediately blocked
        val consented = YouSanctuaryStudioEngine.setAiReflectionConsent(base, granted = true)
        assertFalse(YouSanctuaryStudioEngine.canProcessReflectionWithAi(consented, isUnlocked = false))
        assertTrue(YouSanctuaryStudioEngine.canProcessReflectionWithAi(consented, isUnlocked = true))
        val revoked = YouSanctuaryStudioEngine.setAiReflectionConsent(consented, granted = false)
        assertFalse(YouSanctuaryStudioEngine.canProcessReflectionWithAi(revoked, isUnlocked = true))

        // Hypotheses: user correction survives Discover check-in while unedited ones get marked stale
        val withHypotheses = YouSanctuaryStudioEngine.addOrUpdateHypothesis(
            state = YouSanctuaryStudioEngine.addOrUpdateHypothesis(
                state = revoked,
                id = "h_unedited",
                title = "Morning walks help focus",
                note = "From last week"
            ),
            id = "h_corrected",
            title = "Evening fatigue lowers reading depth",
            note = "Observed pattern",
            userCorrection = "Only when I skipped lunch"
        )
        val afterCheckIn = YouSanctuaryStudioEngine.submitDiscoverCheckIn(
            state = withHypotheses,
            currentFocusArea = "Calm routines",
            energyPattern = "low",
            reflectionDepthPreference = "gentle"
        )
        val updatedSummary = YouSanctuaryStudioEngine.buildUnderstandSummary(afterCheckIn, isUnlocked = true, todayStr = "2026-12-28")
        val h1 = updatedSummary.activeHypotheses.first { it.id == "h_unedited" }
        val h2 = updatedSummary.activeHypotheses.first { it.id == "h_corrected" }
        assertEquals("stale_revisit_suggested", h1.status)
        assertEquals("Only when I skipped lunch", h2.userCorrection)
        assertEquals("revisable", h2.status)
    }

    @Test
    fun growthEvidenceSeparatesFourDimensionsHandlesMissingSourcesAndPreservesOriginals() {
        val base = AppState(
            v = 25,
            fitnessDomainConfidence = 60,
            workoutSessions = listOf(
                WorkoutSessionRecord(
                    id = "ws_1",
                    date = "2026-12-28",
                    routineName = "Mobility Flow",
                    durationMinutes = 20,
                    totalVolumeReps = 40
                )
            ),
            roadmapGoals = listOf(
                RoadmapGoal(id = "g_done", title = "Build calm mornings", status = "completed")
            )
        )
        val withMissingRef = YouSanctuaryStudioEngine.registerEvidenceSourceRef(
            state = base,
            ref = GrowthEvidenceSourceRef(
                evidenceId = "ev_missing_task",
                title = "Archived reflection task",
                domainId = "wl_habits_systems",
                evidenceTypeId = GrowthEvidenceType.PRACTICED_ABILITY.id,
                sourceType = "task",
                sourceId = "deleted_task_999",
                dateStr = "2026-12-28"
            )
        )

        val summary = YouSanctuaryStudioEngine.buildGrowthEvidenceSummary(withMissingRef, isUnlocked = true, todayStr = "2026-12-28")
        assertTrue(summary.entriesByType[GrowthEvidenceType.SELF_REPORTED_GROWTH].orEmpty().isNotEmpty())
        assertTrue(summary.entriesByType[GrowthEvidenceType.PRACTICED_ABILITY].orEmpty().isNotEmpty())
        assertTrue(summary.entriesByType[GrowthEvidenceType.DEMONSTRATED_CAPABILITY].orEmpty().isNotEmpty())

        val missingEntry = summary.entriesByType[GrowthEvidenceType.PRACTICED_ABILITY]
            .orEmpty()
            .first { it.id == "ev_missing_task" }
        assertTrue(missingEntry.isSourceMissing)
        assertTrue(missingEntry.sourceDisplayLabel.contains("unavailable", ignoreCase = true))

        // Dismissing evidence reference does NOT delete the underlying workout session or goal
        val dismissed = YouSanctuaryStudioEngine.dismissEvidenceReference(withMissingRef, "ev_prac_ws_ws_1")
        val afterDismissSummary = YouSanctuaryStudioEngine.buildGrowthEvidenceSummary(dismissed, isUnlocked = true, todayStr = "2026-12-28")
        assertEquals(1, dismissed.workoutSessions.size)
        assertEquals(1, dismissed.roadmapGoals.size)
        assertEquals(1, afterDismissSummary.dismissedCount)
        assertFalse(
            afterDismissSummary.entriesByType[GrowthEvidenceType.PRACTICED_ABILITY]
                .orEmpty()
                .any { it.id == "ev_prac_ws_ws_1" }
        )

        // Check primary PDF You sections exist cleanly
        val primaryLabels = YouSection.entries.filter { it.isPrimaryPdfArea }.map { it.label }
        assertEquals(
            listOf("Overview", "Understand", "Care", "Connect", "Develop", "Growth Evidence"),
            primaryLabels
        )
    }

    @Test
    fun connectSummaryIncludesAllFiveCoreSkillsAndPersistsPractice() {
        val base = AppState(v = 25)
        val summary = YouSanctuaryStudioEngine.buildConnectSummary(base)
        assertEquals(5, summary.skills.size)
        assertTrue(summary.skills.any { it.title.contains("Listening") })
        assertTrue(summary.skills.any { it.title.contains("Empathy") })
        assertTrue(summary.skills.any { it.title.contains("Boundaries") })
        assertTrue(summary.skills.any { it.title.contains("Conflict") })
        assertTrue(summary.skills.any { it.title.contains("Public Speaking") })

        val practiced = YouSanctuaryStudioEngine.recordConnectSkillPractice(base, "conn_boundaries")
        val after = YouSanctuaryStudioEngine.buildConnectSummary(practiced)
        assertEquals(listOf("conn_boundaries"), after.practicedIds)
    }
}
