package com.selfcarehero.nativeapp

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.selfcarehero.nativeapp.alarms.AlarmRingingService
import com.selfcarehero.nativeapp.alarms.AlarmScheduleGateway
import com.selfcarehero.nativeapp.alarms.DeviceProtectedAlarmStore
import com.selfcarehero.nativeapp.alarms.DirectBootLoadResult
import com.selfcarehero.nativeapp.alarms.NativeAlarmScheduler
import com.selfcarehero.nativeapp.data.AlarmInstanceEntity
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.domain.AlarmInstanceState
import com.selfcarehero.nativeapp.domain.AlarmNextTriggerCalculator
import com.selfcarehero.nativeapp.domain.PendingSnoozeRecord
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance
import com.selfcarehero.nativeapp.testutil.CairnTestFixtures
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.builtins.ListSerializer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Sentinel test for [NativeAlarmScheduler.cancelAllScheduledAlarmsForFactoryReset]:
 * factory reset must cancel the deduplicated union of every alarm key Cairn
 * knows about — scheduled-keys prefs, pending snoozes, Room alarm instances in
 * SCHEDULED/SNOOZED/RINGING, the Direct Boot snapshot, and the currently
 * ringing alarm — before those records are deleted, and must empty the Direct
 * Boot plan so a pre-unlock reboot cannot resurrect pre-reset alarms.
 *
 * Each source is seeded with a distinct sentinel key (plus one key duplicated
 * across sources and a DISMISSED Room row that must be excluded), so a source
 * silently dropping out of the union fails this test by name.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FactoryResetAlarmSentinelRobolectricTest {

    private lateinit var app: Application

    private val prefsKey = "sentinel:prefs-scheduled-keys"
    private val snoozeKey = "sentinel:pending-snooze"
    private val roomScheduledKey = "sentinel:room-scheduled"
    private val roomSnoozedKey = "sentinel:room-snoozed"
    private val roomRingingKey = "sentinel:room-ringing"
    private val roomDismissedKey = "sentinel:room-dismissed"
    private val directBootKey = "sentinel:direct-boot"
    private val activeRingingKey = "sentinel:active-ringing"

    /** Seeded into prefs, Room, and Direct Boot; must be cancelled exactly once. */
    private val sharedKey = "sentinel:shared-duplicate"

    private class RecordingGateway : AlarmScheduleGateway {
        val cancelled = mutableListOf<Pair<String, Int>>()

        override fun scheduleAlarmClock(instance: ScheduledAlarmInstance) {
            throw AssertionError("Factory-reset cancellation must not schedule: ${instance.uniqueKey}")
        }

        override fun scheduleExactAllowWhileIdle(instance: ScheduledAlarmInstance) {
            throw AssertionError("Factory-reset cancellation must not schedule: ${instance.uniqueKey}")
        }

        override fun scheduleNudge(instance: ScheduledAlarmInstance, delayMs: Long) {
            throw AssertionError("Factory-reset cancellation must not schedule: ${instance.uniqueKey}")
        }

        override fun scheduleInexactFallback(instance: ScheduledAlarmInstance) {
            throw AssertionError("Factory-reset cancellation must not schedule: ${instance.uniqueKey}")
        }

        override fun cancelScheduled(uniqueKey: String, requestCode: Int) {
            cancelled += uniqueKey to requestCode
        }
    }

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        CairnTestFixtures.resetRobolectricAppStorage(app)
        clearAlarmSources()
    }

    @After
    fun tearDown() {
        try {
            clearAlarmSources()
        } finally {
            CairnTestFixtures.resetRobolectricAppStorage(app)
        }
    }

    /**
     * resetRobolectricAppStorage does not clear SharedPreferences or the
     * device-protected Direct Boot snapshot, so clear every source this test
     * seeds explicitly, before and after, to keep sentinels from leaking
     * between test classes sharing the sandbox.
     */
    private fun clearAlarmSources() {
        val cleared = app.getSharedPreferences(ALARM_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        assertTrue("Alarm prefs must clear between tests", cleared)
        DeviceProtectedAlarmStore(app)
            .trySavePlan(emptyList(), System.currentTimeMillis())
            .getOrThrow()
        setActiveUniqueKey(null)
    }

    /**
     * [AlarmRingingService.activeUniqueKey] has a private setter and the only
     * production path that sets it starts real ringing (audio/vibration/FGS),
     * so seed/reset it reflectively, confined to this test.
     */
    private fun setActiveUniqueKey(value: String?) {
        val companion = AlarmRingingService::class.java
            .getField("Companion")
            .get(null)
        val field = runCatching {
            companion.javaClass.getDeclaredField("activeUniqueKey")
        }.getOrElse {
            AlarmRingingService::class.java.getDeclaredField("activeUniqueKey")
        }
        field.isAccessible = true
        if (java.lang.reflect.Modifier.isStatic(field.modifiers)) {
            field.set(null, value)
        } else {
            field.set(companion, value)
        }
        assertEquals(value, AlarmRingingService.activeUniqueKey)
    }

    private fun roomInstance(
        uniqueKey: String,
        state: AlarmInstanceState,
        triggerMs: Long,
        nowMs: Long
    ) = AlarmInstanceEntity(
        instanceId = "instance:$uniqueKey",
        sourceId = "source:$uniqueKey",
        uniqueKey = uniqueKey,
        sourceType = "multi_day_alarm",
        title = "Sentinel $uniqueKey",
        message = "Factory reset sentinel",
        state = state.name,
        deliveryMode = "normal",
        plannedTriggerMs = triggerMs,
        snoozeUntilMs = if (state == AlarmInstanceState.SNOOZED) triggerMs else null,
        createdAtMs = nowMs,
        updatedAtMs = nowMs
    )

    private fun directBootInstance(uniqueKey: String, triggerMs: Long) = ScheduledAlarmInstance(
        uniqueKey = uniqueKey,
        sourceId = "source:$uniqueKey",
        sourceType = "multi_day_alarm",
        requestCode = AlarmNextTriggerCalculator.stableRequestCode(uniqueKey),
        title = "Sentinel $uniqueKey",
        message = "Factory reset sentinel",
        triggerAtEpochMs = triggerMs,
        deliveryMode = "normal"
    )

    @Test
    fun factoryResetCancelsDeduplicatedUnionOfEveryAlarmSourceAndEmptiesDirectBoot() = runBlocking {
        val nowMs = System.currentTimeMillis()
        val triggerMs = nowMs + 3_600_000L

        // Source 1+2: scheduled-keys prefs (including a blank key that must be
        // filtered) and the pending-snoozes JSON in the same prefs file.
        val snooze = PendingSnoozeRecord(
            uniqueKey = snoozeKey,
            sourceId = "source:$snoozeKey",
            sourceType = "multi_day_alarm",
            title = "Sentinel snooze",
            message = "Factory reset sentinel",
            triggerAtEpochMs = triggerMs,
            deliveryMode = "normal",
            snoozeDurationMinutes = 10
        )
        val prefs = app.getSharedPreferences(ALARM_PREFS_NAME, Context.MODE_PRIVATE)
        val seededPrefs = prefs.edit()
            .putStringSet("scheduled_keys", setOf(prefsKey, sharedKey, ""))
            .putString(
                "pending_snoozes_json",
                SanctuaryJson.encodeToString(
                    ListSerializer(PendingSnoozeRecord.serializer()),
                    listOf(snooze)
                )
            )
            .commit()
        assertTrue("Sentinel prefs must seed", seededPrefs)
        assertEquals(
            setOf(prefsKey, sharedKey, ""),
            prefs.getStringSet("scheduled_keys", emptySet())
        )

        // Source 3: Room alarm instances. The scheduler builds its own
        // SanctuaryRepository(appContext) over the default database, so seed
        // through that same default-database repository.
        val repo = SanctuaryRepository(app)
        repo.dao.upsertAlarmInstances(
            listOf(
                roomInstance(roomScheduledKey, AlarmInstanceState.SCHEDULED, triggerMs, nowMs),
                roomInstance(roomSnoozedKey, AlarmInstanceState.SNOOZED, triggerMs, nowMs),
                roomInstance(roomRingingKey, AlarmInstanceState.RINGING, triggerMs, nowMs),
                roomInstance(roomDismissedKey, AlarmInstanceState.DISMISSED, triggerMs, nowMs),
                roomInstance(sharedKey, AlarmInstanceState.SCHEDULED, triggerMs, nowMs)
            )
        )
        assertEquals(
            setOf(roomScheduledKey, roomSnoozedKey, roomRingingKey, roomDismissedKey, sharedKey),
            repo.dao.getAlarmInstancesSync().map { it.uniqueKey }.toSet()
        )

        // Source 4: Direct Boot snapshot.
        val directBootStore = DeviceProtectedAlarmStore(app)
        val seededSnapshot = directBootStore.savePlan(
            listOf(
                directBootInstance(directBootKey, triggerMs),
                directBootInstance(sharedKey, triggerMs)
            ),
            nowMs = nowMs
        )
        assertEquals(
            setOf(directBootKey, sharedKey),
            seededSnapshot.instances.map { it.uniqueKey }.toSet()
        )

        // Source 5: the currently ringing alarm.
        setActiveUniqueKey(activeRingingKey)

        val gateway = RecordingGateway()
        val scheduler = NativeAlarmScheduler(app, gateway)
        assertEquals(
            listOf(snoozeKey),
            scheduler.getPendingSnoozes(nowEpochMs = 0L).map { it.uniqueKey }
        )

        val cancelledCount = try {
            scheduler.cancelAllScheduledAlarmsForFactoryReset()
        } finally {
            setActiveUniqueKey(null)
        }

        val expectedKeys = setOf(
            prefsKey,
            snoozeKey,
            roomScheduledKey,
            roomSnoozedKey,
            roomRingingKey,
            directBootKey,
            activeRingingKey,
            sharedKey
        )
        assertEquals(
            "Factory reset must cancel the union of every alarm source",
            expectedKeys,
            gateway.cancelled.map { it.first }.toSet()
        )
        assertEquals(
            "Duplicated keys must be cancelled exactly once",
            expectedKeys.size,
            gateway.cancelled.size
        )
        assertEquals(expectedKeys.size, cancelledCount)
        assertFalse(
            "DISMISSED Room instances must not be cancelled",
            gateway.cancelled.any { it.first == roomDismissedKey }
        )
        gateway.cancelled.forEach { (uniqueKey, requestCode) ->
            assertEquals(
                "Cancel request code for $uniqueKey",
                AlarmNextTriggerCalculator.stableRequestCode(uniqueKey),
                requestCode
            )
        }

        val afterReset = directBootStore.loadSnapshotResult()
        assertTrue(
            "Direct Boot snapshot must remain readable after factory-reset clear, was: $afterReset",
            afterReset is DirectBootLoadResult.Loaded
        )
        assertTrue(
            "Direct Boot plan must be empty after factory reset",
            (afterReset as DirectBootLoadResult.Loaded).value.instances.isEmpty()
        )
    }

    private companion object {
        // NativeAlarmScheduler's private PREFS_NAME; seeded directly because
        // there is no public API to plant scheduled-keys/pending-snooze state.
        const val ALARM_PREFS_NAME = "selfcare_alarm_reliability_prefs"
    }
}
