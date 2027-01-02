package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.AiGatewayEngine
import com.selfcarehero.nativeapp.domain.AiGatewayErrorCategory
import com.selfcarehero.nativeapp.domain.AiGatewayTransport
import com.selfcarehero.nativeapp.domain.AiGatewayTransportRequest
import com.selfcarehero.nativeapp.domain.AiGatewayTransportResult
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.BackupSnapshot
import com.selfcarehero.nativeapp.domain.CaptureClass
import com.selfcarehero.nativeapp.domain.CaptureInboxEngine
import com.selfcarehero.nativeapp.domain.ClxLearningEngine
import com.selfcarehero.nativeapp.domain.ClxExerciseResult
import com.selfcarehero.nativeapp.domain.ClxLibraryState
import com.selfcarehero.nativeapp.domain.ClxPackageProgress
import com.selfcarehero.nativeapp.domain.ClxTimestampNote
import com.selfcarehero.nativeapp.domain.ClxValidationResult
import com.selfcarehero.nativeapp.domain.CxextPlatformEngine
import com.selfcarehero.nativeapp.domain.CxextPlatformState
import com.selfcarehero.nativeapp.domain.ExportedExtensionBundle
import com.selfcarehero.nativeapp.domain.CanonicalBlockState
import com.selfcarehero.nativeapp.domain.MoneyFinanceScope
import com.selfcarehero.nativeapp.domain.MoneyTxDirection
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.MoneyAccount
import com.selfcarehero.nativeapp.domain.MoneyClientDelivery
import com.selfcarehero.nativeapp.domain.MoneyCommitment
import com.selfcarehero.nativeapp.domain.MoneyTransaction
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
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.selfcarehero.nativeapp.testutil.LocalLoopbackHttpServer
import com.selfcarehero.nativeapp.testutil.ScriptedHttpResponse
import java.util.concurrent.atomic.AtomicBoolean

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
        val ext = CxextPlatformEngine.instantiate(CxextPlatformEngine.TEMPLATES[0], 1000L, CxextPlatformEngine.TEMPLATES[0].capabilities)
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
        val ext = CxextPlatformEngine.instantiate(CxextPlatformEngine.TEMPLATES[0], 1000L, CxextPlatformEngine.TEMPLATES[0].capabilities)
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

    @Test
    fun firstRunSeedHasNoFabricatedCompletionsOrActuals() {
        val seed = TimeBlockingEngine.createInitialSeedState()
        assertTrue(seed.tasks.isNotEmpty())
        assertTrue(seed.tasks.none { it.completed })
        assertTrue(seed.tasks.all { it.actualDurationMinutes == 0 })
        assertTrue(seed.tasks.all { it.completedAt.isNullOrBlank() && it.outcome != "completed" })
    }

    @Test
    fun clxDepthBombAndMalformedShapesAreRejected() {
        val deep = "[".repeat(500) + "]".repeat(500)
        assertTrue(ClxLearningEngine.validatePackageJson(deep) is ClxValidationResult.Invalid)
        val base = ClxLearningEngine.exportPackageJson(
            ClxLearningEngine.defaultLibraryState().packages.values.first(), null, false
        )
        assertTrue(ClxLearningEngine.validatePackageJson(base) is ClxValidationResult.Valid)
        assertTrue(
            ClxLearningEngine.validatePackageJson(base.replace(Regex("""\"schemaVersion\"\s*:\s*1"""), "\"schemaVersion\":999"))
                is ClxValidationResult.Invalid
        )
        assertTrue(
            ClxLearningEngine.validatePackageJson(base.replace(Regex("""\"correctIndex\"\s*:\s*2"""), "\"correctIndex\":99"))
                is ClxValidationResult.Invalid
        )
        assertFalse(ClxLearningEngine.isSafeHttpsUrl("https://user:pass@example.com/x"))
        assertFalse(ClxLearningEngine.isSafeHttpsUrl("https://192.168.1.5/x"))
        assertFalse(ClxLearningEngine.isSafeLocalRef("a//b"))
    }

    @Test
    fun clxDowngradeImportKeepsInstalledPackage() {
        val lib = ClxLearningEngine.defaultLibraryState()
        val pkg = lib.packages.values.first()
        val older = pkg.copy(manifest = pkg.manifest.copy(contentVersion = "0.0.1"))
        val (next, _) = ClxLearningEngine.applyNonDestructiveImport(lib, older, 123L)
        assertEquals(pkg.manifest.contentVersion, next.packages.getValue(pkg.manifest.packageId).manifest.contentVersion)
    }

    @Test
    fun byokProvidersIncludeAnthropicGroqAndLocalOllama() {
        val ids = AiGatewayEngine.PROVIDERS.map { it.id }.toSet()
        assertTrue(ids.containsAll(setOf("anthropic", "groq", "ollama_local")))
        val payload = AiGatewayTransport.buildAnthropicPayload("claude-sonnet-4-5", "sys", "hi")
        assertTrue(payload.contains("\"max_tokens\""))
        assertEquals(
            "hello",
            AiGatewayTransport.parseAnthropicReply(
                "{\"content\":[{\"type\":\"text\",\"text\":\"hello\"}]}"
            )
        )
    }

    @Test
    fun byokCancelDisconnectsBlockingRequest() {
        LocalLoopbackHttpServer {
            java.util.concurrent.locks.LockSupport.parkNanos(10_000_000_000L)
            ScriptedHttpResponse(200, "{\"choices\":[{\"message\":{\"content\":\"late\"}}]}")
        }.use { server ->
            val cancel = AtomicBoolean(false)
            val canceller = Thread {
                java.util.concurrent.locks.LockSupport.parkNanos(300_000_000L)
                cancel.set(true)
            }.apply { isDaemon = true; start() }
            val started = System.nanoTime()
            val result = AiGatewayTransport.dispatch(
                AiGatewayTransportRequest(
                    "openai_compatible", "openai_compatible", server.baseUrl + "/v1",
                    "gpt-4o-mini", "test-key", "sys", "hi", 30
                ),
                cancel
            )
            val elapsedMs = (System.nanoTime() - started) / 1_000_000L
            canceller.interrupt()
            assertTrue("cancel took ${elapsedMs}ms", elapsedMs < 5_000L)
            assertTrue(result is AiGatewayTransportResult.Failure)
            assertEquals(
                AiGatewayErrorCategory.CANCELLED,
                (result as AiGatewayTransportResult.Failure).category
            )
        }
    }

    @Test
    fun cxextGrantsRequireExplicitConsentAndStorageIsEnforced() {
        val tpl = CxextPlatformEngine.TEMPLATES[0]
        val unapproved = CxextPlatformEngine.instantiate(tpl, 1000L)
        assertTrue(unapproved.grantedCapabilities.isEmpty())
        assertFalse(CxextPlatformEngine.evaluateRule(unapproved, "rule_inc", 2000L).ok)
        assertFalse(CxextPlatformEngine.isCapabilityGrantable("plan.create_task"))
        assertTrue(CxextPlatformEngine.TEMPLATES.all { manifest ->
            manifest.capabilities.all { CxextPlatformEngine.isCapabilityGrantable(it) }
        })
    }

    @Test
    fun captureCoversSixteenSpecTypesAndRoutesCanonically() {
        assertEquals(17, CaptureClass.entries.size) // 16 spec types + unsorted
        val journal = CaptureInboxEngine.addCapture(AppState(), "Dear diary", "journal", nowMs = 1000L)
        val converted = CaptureInboxEngine.convertToCanonical(journal.nextState!!, journal.captureId!!, "2027-01-02", 2000L)
        assertTrue(converted.succeeded)
        assertEquals(1, converted.nextState!!.jr.size)
        val event = CaptureInboxEngine.addCapture(AppState(), "Dentist Friday", "event", nowMs = 1000L)
        val reminder = CaptureInboxEngine.convertToCanonical(event.nextState!!, event.captureId!!, "2027-01-02", 2000L)
        assertTrue(reminder.nextState!!.rm.any { it.type == "event" })
        val expense = CaptureInboxEngine.addCapture(AppState(), "Bus fare 60", "expense", nowMs = 1000L)
        assertEquals("expense", CaptureInboxEngine.captures(expense.nextState!!).first().kindHint)
    }

    @Test
    fun moneyCommitmentNeverAssignsMismatchedAccountAndDoubleLogIsBlocked() {
        val state = MoneyPillarState(
            accounts = listOf(MoneyAccount(id = "bdt", name = "BDT", currencyCode = "BDT")),
            commitments = listOf(
                MoneyCommitment(
                    id = "cm1", title = "USD sub", amountMinor = 1000, currencyCode = "USD",
                    nextDueDateStr = "2027-01-02", cadenceDays = 30
                )
            )
        )
        val once = MoneyPillarEngine.logCommitmentAsTransaction(state, "cm1", "bdt", "2027-01-02", 1000L)
        assertEquals(1, once.transactions.size)
        assertNull("mismatched account must not be assigned", once.transactions.first().accountId)
        val twice = MoneyPillarEngine.logCommitmentAsTransaction(once, "cm1", null, "2027-01-02", 2000L)
        assertEquals("sequential double-log blocked", 1, twice.transactions.size)
    }

    @Test
    fun overnightBlockIsActiveAfterMidnightNotMissed() {
        val block = TimeBlockTask(
            id = "b1", title = "Night", date = "2027-01-01",
            scheduledTime = "23:30", plannedEndTime = "00:30",
            estimatedDurationMinutes = 60, inTimeline = true
        )
        val at0015 = TimeBlockLifecycleEngine.deriveCanonicalBlockState(
            block, todayStr = "2027-01-02", nowMinutes = 15
        )
        assertEquals(CanonicalBlockState.ACTIVE, at0015.canonicalState)
        val at0045 = TimeBlockLifecycleEngine.deriveCanonicalBlockState(
            block, todayStr = "2027-01-02", nowMinutes = 45
        )
        assertEquals(CanonicalBlockState.MISSED, at0045.canonicalState)
        val equal = block.copy(date = "2027-01-02", scheduledTime = "09:00", plannedEndTime = "09:00")
        val equalState = TimeBlockLifecycleEngine.deriveCanonicalBlockState(
            equal, todayStr = "2027-01-02", nowMinutes = 8 * 60
        )
        assertEquals(60, equalState.endMinute - equalState.startMinute)
    }

    @Test
    fun clxUpdateRemovingUnitArchivesHistoryAndReintroducingRestoresIt() {
        val lib = ClxLearningEngine.defaultLibraryState()
        val pkg = lib.packages.values.first()
        val pkgId = pkg.manifest.packageId
        val units = pkg.modules.flatMap { it.units }
        val removed = units.first()
        val progress = ClxPackageProgress(
            completedUnitIds = listOf(removed.id),
            exerciseResults = mapOf(removed.exercise.id to ClxExerciseResult(passed = true)),
            bookmarks = listOf(removed.id),
            timestampNotes = listOf(
                ClxTimestampNote(
                    id = "note1", packageId = pkgId, unitId = removed.id,
                    seconds = 42, text = "key idea"
                )
            ),
            lastUnitId = removed.id
        )
        val withProgress = lib.copy(progressByPackage = mapOf(pkgId to progress))
        val withoutUnit = pkg.copy(
            manifest = pkg.manifest.copy(contentVersion = "9.0.0"),
            modules = pkg.modules.map { module ->
                module.copy(units = module.units.filterNot { it.id == removed.id })
            }.filter { it.units.isNotEmpty() }
        )
        val (afterRemoval, diff) = ClxLearningEngine.applyNonDestructiveImport(
            withProgress, withoutUnit, 1000L
        )
        val archived = afterRemoval.progressByPackage.getValue(pkgId)
        assertEquals(listOf(removed.id), archived.completedUnitIds)
        assertEquals(listOf(removed.id), archived.bookmarks)
        assertEquals(1, archived.timestampNotes.size)
        assertTrue(archived.exerciseResults.containsKey(removed.exercise.id))
        assertEquals(removed.id, archived.lastUnitId)
        assertEquals(1, diff.preservedProgressCount)
        assertEquals(1, diff.preservedNotesCount)
        // Archived orphan progress must not inflate current-package counts.
        assertEquals(
            0,
            ClxLearningEngine.currentCompletedCount(
                afterRemoval.packages.getValue(pkgId), archived
            )
        )
        val restored = withoutUnit.copy(
            manifest = pkg.manifest.copy(contentVersion = "9.0.1"),
            modules = pkg.modules
        )
        val (afterRestore, _) = ClxLearningEngine.applyNonDestructiveImport(
            afterRemoval, restored, 2000L
        )
        assertEquals(
            1,
            ClxLearningEngine.currentCompletedCount(
                afterRestore.packages.getValue(pkgId),
                afterRestore.progressByPackage.getValue(pkgId)
            )
        )
    }

    @Test
    fun clxSanitizeArchivesProgressForDroppedPackageBounded() {
        val progress = ClxPackageProgress(
            completedUnitIds = listOf("unit_a", "../evil", "unit_a"),
            timestampNotes = listOf(
                ClxTimestampNote(
                    id = "note1", packageId = "other.pkg", unitId = "unit_a",
                    seconds = 999_999, text = "x".repeat(2_000)
                )
            ),
            lastUnitId = "../evil"
        )
        val sanitized = ClxLearningEngine.sanitizeLibrary(
            ClxLibraryState(
                activePackageId = "gone.pkg",
                packages = emptyMap(),
                progressByPackage = mapOf("gone.pkg" to progress, "../evil" to progress)
            )
        )
        val archived = sanitized.progressByPackage.getValue("gone.pkg")
        assertEquals(listOf("unit_a"), archived.completedUnitIds)
        assertEquals("gone.pkg", archived.timestampNotes.single().packageId)
        assertEquals(86_400, archived.timestampNotes.single().seconds)
        assertEquals(600, archived.timestampNotes.single().text.length)
        assertNull(archived.lastUnitId)
        assertFalse(sanitized.progressByPackage.containsKey("../evil"))
    }

    @Test
    fun clxNonScalarFieldsReturnInvalidInsteadOfThrowing() {
        val base = ClxLearningEngine.exportPackageJson(
            ClxLearningEngine.defaultLibraryState().packages.values.first(), null, false
        )
        fun invalid(mutated: String) =
            ClxLearningEngine.validatePackageJson(mutated) is ClxValidationResult.Invalid
        assertTrue(invalid(base.replace(Regex(""""schemaVersion"\s*:\s*1"""), """"schemaVersion":{}""")))
        assertTrue(invalid(base.replace(Regex(""""schemaVersion"\s*:\s*1"""), """"schemaVersion":"1"""")))
        assertTrue(invalid(base.replace(Regex(""""correctIndex"\s*:\s*2"""), """"correctIndex":{}""")))
        assertTrue(invalid(base.replace(Regex(""""durationMinutes"\s*:\s*\d+"""), """"durationMinutes":"ten"""")))
    }

    @Test
    fun moneyDeliveryFeeDedupesByDeliveryIdentityAndSettlesInvoice() {
        val delivery = MoneyClientDelivery(
            id = "del1", clientName = "Client", projectTitle = "Site",
            agreedFeeMinor = 50_000L, currencyCode = "USD"
        )
        val historical = MoneyTransaction(
            id = "mtx_generated_123", dateStr = "2027-01-01",
            scope = MoneyFinanceScope.BUSINESS, direction = MoneyTxDirection.INCOME,
            status = MoneyTxStatus.RECEIVED, amountMinor = 50_000L,
            currencyCode = "USD", deliveryId = "del1"
        )
        val state = MoneyPillarState(
            deliveries = listOf(delivery), transactions = listOf(historical)
        )
        val (afterPaid, fee) = MoneyPillarEngine.logDeliveryFeeToLedger(
            state, "del1", MoneyTxStatus.RECEIVED, null, "2027-01-02", 1000L
        )
        assertEquals("historical received fee must block duplicate", 1, afterPaid.transactions.size)
        assertEquals("mtx_generated_123", fee?.id)

        val invoicedState = MoneyPillarState(deliveries = listOf(delivery))
        val (invoiced, invoice) = MoneyPillarEngine.logDeliveryFeeToLedger(
            invoicedState, "del1", MoneyTxStatus.INVOICED, null, "2027-01-02", 1000L
        )
        val (settled, settledFee) = MoneyPillarEngine.logDeliveryFeeToLedger(
            invoiced, "del1", MoneyTxStatus.RECEIVED, null, "2027-01-03", 2000L
        )
        assertEquals("Log Paid settles the invoice, no second entry", 1, settled.transactions.size)
        assertEquals(invoice?.id, settledFee?.id)
        assertEquals(MoneyTxStatus.RECEIVED, settledFee?.status)
        assertEquals("2027-01-03", settledFee?.dateStr)

        val cancelled = settled.copy(
            transactions = settled.transactions.map { it.copy(status = MoneyTxStatus.CANCELLED) }
        )
        val (relogged, reloggedFee) = MoneyPillarEngine.logDeliveryFeeToLedger(
            cancelled, "del1", MoneyTxStatus.RECEIVED, null, "2027-01-04", 3000L
        )
        assertEquals(2, relogged.transactions.size)
        assertTrue(reloggedFee?.id?.contains("_r3000") == true)
    }

    @Test
    fun moneyCrossScopeTwoSidedEndpointsValidateTogether() {
        val state = MoneyPillarState(
            accounts = listOf(
                MoneyAccount(
                    id = "personal_usd", name = "Personal", currencyCode = "USD",
                    scope = MoneyFinanceScope.PERSONAL
                ),
                MoneyAccount(
                    id = "business_usd", name = "Business", currencyCode = "USD",
                    scope = MoneyFinanceScope.BUSINESS
                ),
                MoneyAccount(
                    id = "business_bdt", name = "Business BDT", currencyCode = "BDT",
                    scope = MoneyFinanceScope.BUSINESS
                )
            )
        )
        val transfer = MoneyPillarEngine.validateTransactionAccounts(
            state, MoneyTxDirection.TRANSFER, MoneyFinanceScope.PERSONAL,
            "USD", "personal_usd", "business_usd"
        )
        assertEquals("personal_usd", transfer?.accountId)
        assertEquals("business_usd", transfer?.toAccountId)
        assertNull(
            MoneyPillarEngine.validateTransactionAccounts(
                state, MoneyTxDirection.OWNER_CONTRIBUTION, MoneyFinanceScope.BUSINESS,
                "USD", "personal_usd", "business_bdt"
            )
        )
        assertNull(
            "income into another scope's account is rejected, not silently unassigned",
            MoneyPillarEngine.validateTransactionAccounts(
                state, MoneyTxDirection.INCOME, MoneyFinanceScope.PERSONAL,
                "USD", "business_usd", null
            )
        )
        assertNull(
            MoneyPillarEngine.validateTransactionAccounts(
                state, MoneyTxDirection.TRANSFER, MoneyFinanceScope.PERSONAL,
                "USD", "personal_usd", "personal_usd"
            )
        )
        // Repair nulls both endpoints when one side is invalid: no phantom debit/credit.
        val broken = AppState(
            moneyPillar = state.copy(
                transactions = listOf(
                    MoneyTransaction(
                        id = "tx1", dateStr = "2027-01-02",
                        scope = MoneyFinanceScope.PERSONAL,
                        direction = MoneyTxDirection.TRANSFER,
                        status = MoneyTxStatus.PAID, amountMinor = 1000L,
                        currencyCode = "USD",
                        accountId = "business_usd", toAccountId = "personal_usd"
                    ),
                    MoneyTransaction(
                        id = "tx2", dateStr = "2027-01-02",
                        scope = MoneyFinanceScope.PERSONAL,
                        direction = MoneyTxDirection.TRANSFER,
                        status = MoneyTxStatus.PAID, amountMinor = 1000L,
                        currencyCode = "USD",
                        accountId = "personal_usd", toAccountId = "business_bdt"
                    )
                )
            )
        )
        val repaired = MoneyPillarEngine.repairReferentialIntegrity(broken)
            .moneyPillar!!.transactions.associateBy { it.id }
        assertEquals("business_usd", repaired.getValue("tx1").accountId)
        assertEquals("personal_usd", repaired.getValue("tx1").toAccountId)
        assertNull(repaired.getValue("tx2").accountId)
        assertNull(repaired.getValue("tx2").toAccountId)
    }

    @Test
    fun byokCredentialIsScopedToProviderEndpoint() {
        val cloud = AiGatewayEngine.defaultConfig().copy(
            enabled = true, credential = "cloud-secret-key",
            allowedTaskIds = listOf("TutorExplanation")
        )
        val ollama = AiGatewayEngine.withProvider(
            cloud, "ollama_local", "llama3.1", "http://10.0.2.2:11434/v1", 1000L
        )
        assertEquals("cloud key must not follow the Ollama preset", "", ollama.credential)
        assertTrue(
            "Ollama needs no credential",
            AiGatewayEngine.canSend(ollama, "TutorExplanation").allowed
        )
        assertEquals(
            "",
            AiGatewayEngine.sanitizeConfig(ollama.copy(credential = "cloud-secret-key")).credential
        )
        val modelOnly = AiGatewayEngine.withProvider(
            cloud, cloud.providerId, "gemini-2.5-pro", cloud.baseUrl, 2000L
        )
        assertEquals("model-only change keeps the key", "cloud-secret-key", modelOnly.credential)
        val otherHost = AiGatewayEngine.withProvider(
            cloud, "openai_compatible", "gpt-4o-mini", "https://example.com/v1", 3000L
        )
        assertEquals("", otherHost.credential)
    }

    @Test
    fun byokHydrationMergeHonoursExplicitCredentialDeletion() {
        val loaded = AiGatewayEngine.defaultConfig().copy(
            enabled = true, credential = "stored-key",
            allowedTaskIds = listOf("TutorExplanation")
        )
        val deleted = AiGatewayEngine.mergeHydratedConfig(
            AiGatewayEngine.defaultConfig(), loaded, credentialExplicitlyCleared = true
        )
        assertEquals("explicit deletion wins over stored key", "", deleted.credential)
        assertTrue("other loaded settings survive deletion", deleted.enabled)
        val untouched = AiGatewayEngine.mergeHydratedConfig(
            AiGatewayEngine.defaultConfig(), loaded, credentialExplicitlyCleared = false
        )
        assertEquals("stored-key", untouched.credential)
        val switched = AiGatewayEngine.mergeHydratedConfig(
            AiGatewayEngine.defaultConfig().copy(
                providerId = "ollama_local", modelId = "llama3.1",
                baseUrl = "http://10.0.2.2:11434/v1"
            ),
            loaded,
            credentialExplicitlyCleared = false
        )
        assertEquals("provider switch during hydration inherits no key", "", switched.credential)
    }
}
