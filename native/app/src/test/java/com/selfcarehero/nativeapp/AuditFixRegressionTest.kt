package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.BackupSnapshot
import com.selfcarehero.nativeapp.domain.ClxLearningEngine
import com.selfcarehero.nativeapp.domain.ClxLibraryState
import com.selfcarehero.nativeapp.domain.CxextPlatformEngine
import com.selfcarehero.nativeapp.domain.CxextPlatformState
import com.selfcarehero.nativeapp.domain.ExportedExtensionBundle
import com.selfcarehero.nativeapp.domain.MoneyAccount
import com.selfcarehero.nativeapp.domain.MoneyCommitment
import com.selfcarehero.nativeapp.domain.MoneyLead
import com.selfcarehero.nativeapp.domain.MoneyPillarEngine
import com.selfcarehero.nativeapp.domain.MoneyPillarState
import com.selfcarehero.nativeapp.domain.MoneyTxStatus
import com.selfcarehero.nativeapp.domain.MoneyVenture
import com.selfcarehero.nativeapp.domain.MoneyCurrencyHelper
import com.selfcarehero.nativeapp.domain.PinAttemptLimiter
import com.selfcarehero.nativeapp.domain.PinLockoutState
import com.selfcarehero.nativeapp.domain.SM2Algorithm
import com.selfcarehero.nativeapp.domain.SM2State
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression tests for the 2027-01-02 whole-app audit fixes (EL-102).
 */
class AuditFixRegressionTest {

    @Test
    fun exportNeverContainsPinHashInsideSnapshots() {
        val secretHash = "pbkdf2:210000:c2FsdA==:aGFzaA=="
        val embedded = AppState(pinLockEnabled = true, pinHash = secretHash)
        val state = AppState(
            pinLockEnabled = true,
            pinHash = secretHash,
            snapshots = listOf(
                BackupSnapshot(
                    id = "snap1",
                    stateJson = SanctuaryJson.encodeToString(AppState.serializer(), embedded)
                ),
                BackupSnapshot(id = "snap-broken", stateJson = "{not-json")
            )
        )
        val payloadJson = SanctuaryJson.encodeToString(BackupEngine.createExportPayload(state))
        assertFalse("PIN hash leaked into export", payloadJson.contains(secretHash))
        // Undecodable snapshot is dropped (fail closed), decodable one is kept scrubbed.
        val portable = BackupEngine.sanitizePortableState(state)
        assertEquals(1, portable.snapshots.size)
        assertFalse(portable.snapshots.single().stateJson.contains(secretHash))
    }

    @Test
    fun emptyLearnedItemsAndDomainsStayEmptyAtCurrentVersion() {
        val state = AppState(
            v = BackupEngine.STORAGE_VERSION,
            learnedItems = emptyList(),
            connectedDomains = emptyList()
        )
        val migrated = BackupEngine.migrateToLatest(state)
        assertTrue(migrated.learnedItems.orEmpty().isEmpty())
        assertTrue(migrated.connectedDomains.orEmpty().isEmpty())
    }

    @Test
    fun legacyMigrationStillSeedsStarterContent() {
        val migrated = BackupEngine.migrateToLatest(AppState(v = 19))
        assertTrue(migrated.learnedItems.orEmpty().isNotEmpty())
        assertTrue(migrated.connectedDomains.orEmpty().isNotEmpty())
    }

    @Test
    fun disabledCxextExtensionCannotRunAndGrantsAreSanitized() {
        val ext = CxextPlatformEngine.instantiate(CxextPlatformEngine.TEMPLATES[0], 1000L)
        val disabled = ext.copy(status = "DISABLED")
        assertFalse(CxextPlatformEngine.evaluateRule(disabled, "rule_inc", 2000L).ok)

        val tampered = ext.copy(
            grantedCapabilities = ext.grantedCapabilities + listOf("secrets.keystore", "plan.create_task")
        )
        val sanitized = CxextPlatformEngine.sanitizeState(
            CxextPlatformState(extensions = mapOf(ext.manifest.id to tampered), activeExtensionId = ext.manifest.id)
        )
        val grants = sanitized.extensions.getValue(ext.manifest.id).grantedCapabilities
        assertFalse(grants.contains("secrets.keystore"))
        assertFalse("unrequested grant must be dropped", grants.contains("plan.create_task"))
    }

    @Test
    fun emptyCxextAndClxLibrariesStayEmpty() {
        assertTrue(CxextPlatformEngine.sanitizeState(CxextPlatformState()).extensions.isEmpty())
        assertTrue(ClxLearningEngine.sanitizeLibrary(ClxLibraryState()).packages.isEmpty())
    }

    @Test
    fun cxextIncrementSaturatesInsteadOfOverflowing() {
        val ext = CxextPlatformEngine.instantiate(CxextPlatformEngine.TEMPLATES[0], 1000L)
            .copy(numericState = mapOf("reps" to Int.MAX_VALUE))
        val outcome = CxextPlatformEngine.evaluateRule(ext, "rule_inc", 2000L)
        assertTrue(outcome.ok)
        assertEquals(Int.MAX_VALUE, outcome.nextExtension.numericState["reps"])
    }

    @Test
    fun moneyParsingRejectsExcessPrecision() {
        assertNull(MoneyCurrencyHelper.parseToMinorUnits("1.999", "BDT"))
        assertNull(MoneyCurrencyHelper.parseToMinorUnits("100.9", "JPY"))
        assertEquals(199L, MoneyCurrencyHelper.parseToMinorUnits("1.99", "BDT"))
        assertEquals(100L, MoneyCurrencyHelper.parseToMinorUnits("100.0", "JPY"))
        assertEquals(150L, MoneyCurrencyHelper.parseToMinorUnits("1.500", "BDT"))
    }

    @Test
    fun deeplyNestedBackupJsonIsRejectedNotCrashing() {
        val deep = "[".repeat(500) + "]".repeat(500)
        val result = BackupEngine.validateAndPrepareImport(deep)
        assertFalse(result.valid)
        assertTrue(result.error.orEmpty().contains("nested too deeply"))
        assertEquals(3, BackupEngine.jsonNestingDepth("{\"a\":[{\"b\":1}]}"))
        assertEquals(1, BackupEngine.jsonNestingDepth("{\"a\":\"[[[\"}"))
    }

    @Test
    fun pinLockoutFarFutureDeadlineIsClamped() {
        val now = 1_000_000L
        val tampered = PinLockoutState(failedAttempts = 9, lockedUntilEpochMs = now + 10L * 365 * 24 * 3600 * 1000)
        val sanitized = PinAttemptLimiter.sanitizeLockout(tampered, now)
        assertEquals(now + PinAttemptLimiter.MAX_LOCKOUT_MS, sanitized.lockedUntilEpochMs)
    }

    @Test
    fun summarizeExtensionBundleCountsByRoot() {
        fun b64(text: String) = java.util.Base64.getEncoder().encodeToString(text.toByteArray())
        val bundle = ExportedExtensionBundle(
            files = mapOf(
                "cairn_plugins_v1/a.json" to b64("{}"),
                "cairn_plugins_v2/b.json" to b64("{}"),
                "cairn_plugins_v2/c.json" to b64("{}"),
                "cairn_extensions_v3/d.json" to b64("{}"),
                "cairn_cross_space_edges/e.json" to b64("{}"),
                "other/f.json" to b64("{}")
            ),
            included = true
        )
        val summary = BackupEngine.summarizeExtensionBundle(bundle)
        assertTrue(summary.contains("v1=1, v2=2, v3=1, edges=1"))
    }

    @Test
    fun moneyLoggingIsIdempotent() {
        val state = MoneyPillarState(
            accounts = listOf(MoneyAccount(id = "acc1", name = "Main", currencyCode = "BDT")),
            commitments = listOf(
                MoneyCommitment(id = "cm1", title = "Rent", amountMinor = 150_000L, currencyCode = "BDT", cadenceDays = 30, nextDueDateStr = "2026-12-10"),
                MoneyCommitment(id = "cm-off", title = "Old", amountMinor = 1L, active = false)
            ),
            leads = listOf(MoneyLead(id = "ld1", ventureId = "v1", name = "Nadia", estimatedValueMinor = 250_000L, currencyCode = "BDT")),
            ventures = listOf(MoneyVenture(id = "v1", name = "Editing"))
        )
        // Inactive commitment never logs.
        assertTrue(MoneyPillarEngine.logCommitmentAsTransaction(state, "cm-off", "acc1", "2026-12-10", 1L).transactions.isEmpty())
        val once = MoneyPillarEngine.logCommitmentAsTransaction(state, "cm1", "acc1", "2026-12-10", 1000L)
        // Re-logging the same occurrence (state before due-date advance) is a no-op.
        val replay = MoneyPillarEngine.logCommitmentAsTransaction(
            once.copy(commitments = state.commitments), "cm1", "acc1", "2026-12-10", 1001L
        )
        assertEquals(1, replay.transactions.size)

        val (afterLead, delivery) = MoneyPillarEngine.convertWonLeadToDelivery(once, "ld1", null, "2026-12-10", 2000L)
        val (again, delivery2) = MoneyPillarEngine.convertWonLeadToDelivery(afterLead, "ld1", null, "2026-12-10", 2001L)
        assertEquals(delivery!!.id, delivery2!!.id)
        assertEquals(1, again.deliveries.size)

        val (afterFee, _) = MoneyPillarEngine.logDeliveryFeeToLedger(afterLead, delivery.id, MoneyTxStatus.RECEIVED, "acc1", "2026-12-11", 3000L)
        val (afterFee2, _) = MoneyPillarEngine.logDeliveryFeeToLedger(afterFee, delivery.id, MoneyTxStatus.RECEIVED, "acc1", "2026-12-11", 3001L)
        assertEquals(afterFee.transactions.size, afterFee2.transactions.size)
    }

    @Test
    fun sm2RepetitionsDoNotOverflow() {
        val result = SM2Algorithm.calculate(
            previous = SM2State(repetitions = Int.MAX_VALUE, intervalDays = 30, easeFactor = 2.5),
            grade = 5
        )
        assertTrue(result.repetitions in 0..100_001)
    }
}
