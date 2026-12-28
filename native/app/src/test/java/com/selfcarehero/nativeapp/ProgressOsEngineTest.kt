package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.ActivityEvent
import com.selfcarehero.nativeapp.domain.CompletionRecord
import com.selfcarehero.nativeapp.domain.ProgressOsEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressOsEngineTest {

    @Test
    fun updateKnowledgeProgressPreservesLearnedAtAndCapsPassiveMastery() {
        val originalLearnedAt = 1_700_000_000_000L
        val first = ProgressOsEngine.updateKnowledgeProgress(
            conceptId = "c1",
            masteryLevel = 5,
            notes = "First read",
            nowMs = originalLearnedAt,
            hasDemonstratedEvidence = false
        )
        assertEquals(ProgressOsEngine.MAX_PASSIVE_MASTERY_LEVEL, first.masteryLevel)
        assertEquals(originalLearnedAt, first.learnedAt)

        val reviewedAt = originalLearnedAt + 86_400_000L
        val second = ProgressOsEngine.updateKnowledgeProgress(
            conceptId = "c1",
            masteryLevel = 5,
            notes = "",
            nowMs = reviewedAt,
            existing = first,
            hasDemonstratedEvidence = true,
            recallSucceeded = true
        )
        assertEquals(originalLearnedAt, second.learnedAt)
        assertEquals(reviewedAt, second.lastReviewed)
        assertEquals(5, second.masteryLevel)
        assertEquals(1, second.recallSuccessCount)
        assertEquals("First read", second.notes)
    }

    @Test
    fun updateConsistencyRecordSeparatesCurrentStreakFromLongestStreak() {
        val rec = ProgressOsEngine.updateConsistencyRecord(
            skillOrConceptId = "s1",
            consistencyType = "daily",
            lastEngaged = 1_700_000_000_000L,
            totalDaysTracked = 10,
            daysEngaged = 6,
            longestStreak = 5,
            currentStreakDays = 2
        )
        assertEquals(2, rec.streakDays)
        assertEquals(5, rec.longestStreak)
        assertEquals(6, rec.daysEngaged)
        assertEquals(60.0, rec.engagementRate, 0.001)
    }

    @Test
    fun idempotentAppendPreventsDoubleSubmitDuplicates() {
        val act = ActivityEvent(id = "act-1", title = "Completed lab")
        val once = ProgressOsEngine.appendActivityIdempotent(emptyList(), act)
        val twice = ProgressOsEngine.appendActivityIdempotent(once, act)
        assertEquals(1, twice.size)

        val comp = CompletionRecord(id = "cmp-1", title = "Finished module")
        val compOnce = ProgressOsEngine.appendCompletionIdempotent(emptyList(), comp)
        val compTwice = ProgressOsEngine.appendCompletionIdempotent(compOnce, comp)
        assertEquals(1, compTwice.size)
    }

    @Test
    fun fourLensSummaryAndNonPunitiveCopyEnforcePrincipleFive() {
        val passiveOnly = ProgressOsEngine.computeFourLensSummary(
            exposureCount = 5,
            understandingCount = 3,
            practiceCount = 0,
            demonstratedCount = 0
        )
        assertFalse(passiveOnly.hasCandidateEvidence)
        assertEquals("Building", passiveOnly.evidenceStatusLabel)
        assertTrue(passiveOnly.honestyNote.contains("mastery requires"))

        val withDemo = ProgressOsEngine.computeFourLensSummary(
            exposureCount = 5,
            understandingCount = 3,
            practiceCount = 2,
            demonstratedCount = 1
        )
        assertTrue(withDemo.hasCandidateEvidence)
        assertEquals("Candidate evidence", withDemo.evidenceStatusLabel)
        assertTrue(withDemo.honestyNote.contains("not definitive mastery"))

        val summary = ProgressOsEngine.getProgressSummary(4, 2, 3, 2, 1, 5)
        assertFalse("Summary copy must avoid punitive streak framing", summary.contains("Consistency streak"))
        assertTrue(summary.contains("Days practiced recently: 5"))
    }
}
