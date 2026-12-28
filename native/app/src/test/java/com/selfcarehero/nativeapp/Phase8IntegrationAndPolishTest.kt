package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.ConnectedGoal
import com.selfcarehero.nativeapp.domain.ConnectedTask
import com.selfcarehero.nativeapp.domain.CrossSpaceIntegrationEngine
import com.selfcarehero.nativeapp.domain.CrossSpaceRefResolutionStatus
import com.selfcarehero.nativeapp.domain.CrossSpaceTargetKind
import com.selfcarehero.nativeapp.domain.CuratedLibraryState
import com.selfcarehero.nativeapp.domain.CuratedResourceEngine
import com.selfcarehero.nativeapp.domain.CuratedResourceRecord
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.GlobalSearchEngine
import com.selfcarehero.nativeapp.domain.GlobalSearchWorkspaceFilter
import com.selfcarehero.nativeapp.domain.HomeLayoutEngine
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.PersonalDevelopmentEcosystemEngine
import com.selfcarehero.nativeapp.domain.PinSecurity
import com.selfcarehero.nativeapp.domain.ResourceEntityLink
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TodayNavigationEngine
import com.selfcarehero.nativeapp.domain.YouSanctuaryStudioEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Phase8IntegrationAndPolishTest {

    private fun resolveNativeAppDir(): File {
        val candidates = listOf(File("native/app"), File("."), File("app"), File("../app"))
        return candidates.firstOrNull {
            File(it, "src/main/AndroidManifest.xml").exists() &&
                File(it, "src/main/java/com/selfcarehero/nativeapp/MainActivity.kt").exists()
        } ?: error("Unable to locate native/app directory")
    }

    private fun mainRoot(): File =
        File(resolveNativeAppDir(), "src/main/java/com/selfcarehero/nativeapp")

    private fun readMainSource(rel: String): String {
        val file = File(mainRoot(), rel)
        assertTrue("Missing source file: $rel", file.exists())
        return file.readText()
    }

    private fun stripSingleLineComments(text: String): String =
        text.lineSequence()
            .filterNot {
                val t = it.trim()
                t.startsWith("//") || t.startsWith("*") || t.startsWith("/*")
            }
            .joinToString("\n") { it.substringBefore("//") }

    @Test
    fun uiLayerHasZeroRawColorsAndZeroBlackFontWeightOutsideTheme() {
        val uiDir = File(mainRoot(), "ui")
        val rawColorRegex = Regex("""\bColor\.(White|Black)\b|\bColor\(0x""")
        val rawColorViolations = mutableListOf<String>()
        val fwBlackViolations = mutableListOf<String>()

        uiDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { file ->
                val rel = file.relativeTo(mainRoot()).path.replace('\\', '/')
                if (rel.startsWith("ui/theme/")) return@forEach
                val code = stripSingleLineComments(file.readText())
                if (rawColorRegex.containsMatchIn(code)) rawColorViolations += rel
                if (code.contains("FontWeight.Black")) fwBlackViolations += rel
            }

        assertTrue("Raw colors outside ui/theme/: $rawColorViolations", rawColorViolations.isEmpty())
        assertTrue("FontWeight.Black outside ui/theme/: $fwBlackViolations", fwBlackViolations.isEmpty())

        val colorKt = readMainSource("ui/theme/Color.kt")
        assertFalse("Pure/near-black #0B0F17 background must remain retired", colorKt.contains("0xFF0B0F17", ignoreCase = true))

        val themeKt = readMainSource("ui/theme/Theme.kt")
        assertFalse("Unused SageSanctuaryLightColorScheme dead code must stay removed", themeKt.contains("SageSanctuaryLightColorScheme"))
        assertFalse("Unused SageSanctuaryDarkColorScheme dead code must stay removed", themeKt.contains("SageSanctuaryDarkColorScheme"))
    }

    @Test
    fun phase8TouchTargetsMeet48dpMinimumInAuditedFiles() {
        val skillViews = readMainSource("ui/screens/SkillWorkspaceAndLedgerViews.kt")
        assertFalse(skillViews.contains(".heightIn(min = 36.dp)"))
        assertFalse(skillViews.contains(".heightIn(min = 38.dp)"))
        assertFalse(skillViews.contains(".heightIn(min = 40.dp)"))

        val horizon = readMainSource("ui/screens/TimeBlockingUnifiedAndHorizon.kt")
        assertFalse(horizon.contains(".size(44.dp)"))
        assertFalse(horizon.contains(".heightIn(min = 36.dp)"))
        assertFalse(horizon.contains(".heightIn(min = 38.dp)"))
        assertFalse(horizon.contains(".heightIn(min = 40.dp)"))
        assertFalse(horizon.contains("minWidth = 40.dp"))
        assertFalse(horizon.contains("minWidth = 36.dp"))
        assertFalse(horizon.contains("minHeight = 36.dp"))
        assertTrue(horizon.contains(".sizeIn(minWidth = 48.dp, minHeight = 48.dp)"))

        val bodyAndMap = readMainSource("ui/screens/GrowthHubBodyAndMindMap.kt")
        assertFalse(bodyAndMap.contains("minWidth = 44.dp"))
        assertFalse(bodyAndMap.contains("minHeight = 44.dp"))
        assertTrue(bodyAndMap.contains("minWidth = 48.dp, minHeight = 48.dp"))

        val aiGateway = readMainSource("ui/screens/studio/AiGatewaySection.kt")
        assertTrue(aiGateway.contains(".heightIn(min = 48.dp)"))

        val cozy = readMainSource("ui/components/SanctuaryCozyWidgets.kt")
        assertFalse(cozy.contains(".heightIn(min = 36.dp)"))
    }

    @Test
    fun reducedMotionGuardsOnlyInfiniteAnimationSite() {
        val hits = mainRoot().walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .filter {
                val code = stripSingleLineComments(it.readText())
                code.contains("rememberInfiniteTransition(")
            }
            .map { it.relativeTo(mainRoot()).path.replace('\\', '/') }
            .toList()

        assertEquals(listOf("ui/components/SanctuaryDepthWidgets.kt"), hits)
        val depthWidgets = readMainSource("ui/components/SanctuaryDepthWidgets.kt")
        assertTrue(depthWidgets.contains("reducedMotion"))
    }

    @Test
    fun phase8CoreRoutesHubsAndProtectedArtifactsRemainIntact() {
        val vm = readMainSource("ui/SanctuaryViewModel.kt")
        val routeBlock = Regex("""enum class SanctuaryRoute\b.*?\{(.*?)\n\}""", RegexOption.DOT_MATCHES_ALL)
            .find(vm)?.groupValues?.get(1).orEmpty()
        val hubBlock = Regex("""enum class GrowthHub\b.*?\{(.*?)\n\}""", RegexOption.DOT_MATCHES_ALL)
            .find(vm)?.groupValues?.get(1).orEmpty()

        val routeCount = Regex("""^\s*[A-Z_]+\("[^"]+"""", RegexOption.MULTILINE).findAll(routeBlock).count()
        val hubCount = Regex("""^\s*[A-Z_]+\("[^"]+"""", RegexOption.MULTILINE).findAll(hubBlock).count()
        assertEquals(15, routeCount)
        assertEquals(14, hubCount)

        val appDir = resolveNativeAppDir()
        val manifest = File(appDir, "src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("""android:scheme="cairn""""))
        assertTrue(manifest.contains("""android:host="auth""""))
        assertTrue(manifest.contains("""android:pathPrefix="/callback""""))
        assertTrue(manifest.contains("""android:allowBackup="false""""))
        assertTrue(manifest.contains("""android:usesCleartextTraffic="false""""))

        val shortcuts = File(appDir, "src/main/res/xml/shortcuts.xml").readText()
        assertEquals(4, Regex("""<shortcut\b""").findAll(shortcuts).count())

        val schemaV5 = File(appDir, "schemas/com.selfcarehero.nativeapp.data.AppDatabase/5.json").readText()
        assertTrue(schemaV5.contains(""""version": 5"""))

        val safeLinks = readMainSource("domain/SafeExternalLinkPolicy.kt")
        assertTrue(safeLinks.contains("http") && safeLinks.contains("https"))

        val pendingIntentFiles = listOf(
            "alarms/AlarmReceiver.kt",
            "alarms/AlarmRingingService.kt",
            "alarms/AlarmScheduleGateway.kt",
            "alarms/NativeAlarmScheduler.kt",
            "widget/SelfCareHeroWidgetProvider.kt"
        )
        pendingIntentFiles.forEach { rel ->
            val src = readMainSource(rel)
            if (src.contains("PendingIntent.get")) {
                assertTrue("$rel must use PendingIntent.FLAG_IMMUTABLE", src.contains("PendingIntent.FLAG_IMMUTABLE"))
            }
        }
    }

    @Test
    fun phase8Case2_archiveVaultResourcePreservesLinkedProjectsAndLessons() {
        val goal = ConnectedGoal(id = "g_res_1", title = "Build Deep Systems", status = "active")
        val lesson = LearnedItem(id = "li_res_1", title = "Memory Systems Note", domain = "learn", takeaway = "Spaced cues retain recall.")
        val resource = CuratedResourceRecord(
            id = "res_vault_shared",
            title = "Systems Reference Manual",
            kind = "web_article",
            linkedEntities = listOf(
                ResourceEntityLink(type = "goal", id = goal.id, label = goal.title),
                ResourceEntityLink(type = "learned", id = lesson.id, label = lesson.title)
            )
        )
        val library = CuratedLibraryState(resources = listOf(resource))
        val archivedLib = CuratedResourceEngine.archiveResource(library, resource.id, archived = true, nowMs = 1_766_900_000_000L)
        val state = AppState(
            connectedGoals = listOf(goal),
            learnedItems = listOf(lesson),
            curatedLibrary = archivedLib
        )

        val archivedRecord = archivedLib.resources.first { it.id == resource.id }
        assertTrue(archivedRecord.archived)
        assertEquals("archived", archivedRecord.status)
        assertEquals(1, state.connectedGoals.orEmpty().size)
        assertEquals(1, state.learnedItems.orEmpty().size)

        val resolved = CrossSpaceIntegrationEngine.resolveReference(
            state = state,
            kind = CrossSpaceTargetKind.CURATED_RESOURCE,
            targetId = resource.id,
            isUnlocked = false
        )
        assertEquals(CrossSpaceRefResolutionStatus.ARCHIVED_READABLE, resolved.status)
        assertEquals(resource.title, resolved.displayTitle)
    }

    @Test
    fun phase8Case5_rapidChallengeDoubleSubmitDeduplicatesWithoutDuplicateAttempt() {
        val nowMs = 1_766_900_100_000L
        val first = PersonalDevelopmentEcosystemEngine.logAppliedChallengeCascade(
            state = AppState(),
            lessonId = "pd_comm_1",
            domainId = "dom_comm",
            contextLabel = "Team sync",
            outcomeNote = "Summarized their point calmly before suggesting next steps.",
            confidenceRating = 4,
            todayStr = "2026-12-28",
            nowMs = nowMs
        )
        assertTrue(first.accepted)
        assertEquals(1, first.nextState.learningEcosystem!!.appliedChallenges.size)

        val rapidDuplicate = PersonalDevelopmentEcosystemEngine.logAppliedChallengeCascade(
            state = first.nextState,
            lessonId = "pd_comm_1",
            domainId = "dom_comm",
            contextLabel = "Team sync",
            outcomeNote = "Summarized their point calmly before suggesting next steps.",
            confidenceRating = 4,
            todayStr = "2026-12-28",
            nowMs = nowMs + 450L
        )
        assertFalse(rapidDuplicate.accepted)
        assertTrue(rapidDuplicate.duplicateIgnored)
        assertEquals(1, rapidDuplicate.nextState.learningEcosystem!!.appliedChallenges.size)
    }

    @Test
    fun phase8Case7_timeBlockMidnightSplitAdvancesPart2DateAndPreservesDuration() {
        val baseDate = "2026-12-31"
        val overnightBlock = TimeBlockTask(
            id = "tb_ny_eve",
            title = "Quiet midnight review",
            date = baseDate,
            scheduledTime = "23:30",
            plannedEndTime = DateTimeUtils.calculateEndTime("23:30", 60),
            estimatedDurationMinutes = 60,
            inTimeline = true
        )
        assertEquals("00:30", overnightBlock.plannedEndTime)

        val split = TimeBlockLifecycleEngine.splitTimeBlock(
            tasks = listOf(overnightBlock),
            blockId = overnightBlock.id,
            nowMs = 1_766_900_200_000L
        )
        assertEquals(2, split.size)
        val part1 = split.first { it.id == overnightBlock.id }
        val part2 = split.first { it.id != overnightBlock.id }

        assertEquals("2026-12-31", part1.date)
        assertEquals("23:30", part1.scheduledTime)
        assertEquals("00:00", part1.plannedEndTime)
        assertEquals(30, part1.estimatedDurationMinutes)

        assertEquals("2027-01-01", part2.date)
        assertEquals("00:00", part2.scheduledTime)
        assertEquals("00:30", part2.plannedEndTime)
        assertEquals(30, part2.estimatedDurationMinutes)
        assertEquals(60, part1.estimatedDurationMinutes + part2.estimatedDurationMinutes)
    }

    @Test
    fun phase8Case9And10_hideHomeWidgetKeepsTasksSearchableAndHomeRespectsJournalLock() {
        val today = "2026-12-28"
        val hiddenTask = ConnectedTask(
            id = "tsk_home_hidden",
            title = "Quarterly Tax Envelope Check",
            status = "todo",
            scheduledDate = today
        )
        val lockedJournal = JournalEntry(
            id = "jr_private_home",
            d = today,
            m = 4,
            t = "Private reflection secret text"
        )
        val hiddenPrefs = HomeLayoutEngine.toggleHide(HomeLayoutEngine.defaultPrefs(), "primary-life-system")
        assertFalse(HomeLayoutEngine.isSectionVisible(hiddenPrefs, "primary-life-system"))

        val state = AppState(
            connectedTasks = listOf(hiddenTask),
            jr = listOf(lockedJournal),
            pinLockEnabled = true,
            pinHash = PinSecurity.hashPin("2580"),
            lockJournal = true,
            userSettings = HomeLayoutEngine.writePrefsIntoSettings(null, hiddenPrefs)
        )

        val searchResults = GlobalSearchEngine.searchWithFilters(
            state = state,
            query = "Quarterly Tax",
            selectedWorkspace = GlobalSearchWorkspaceFilter.PLAN
        )
        assertTrue(searchResults.results.any { it.title == hiddenTask.title })

        val lockedCmd = TodayNavigationEngine.buildTodayCommandCenterState(
            state = state,
            todayStr = today,
            nowMinutes = 600,
            isUnlocked = false
        )
        assertEquals(0, lockedCmd.quickStats.journalTodayCount)

        val unlockedCmd = TodayNavigationEngine.buildTodayCommandCenterState(
            state = state,
            todayStr = today,
            nowMinutes = 600,
            isUnlocked = true
        )
        assertEquals(1, unlockedCmd.quickStats.journalTodayCount)
    }

    @Test
    fun phase8Case13AndCareSkip_revisitStaleHypothesesPreserveCorrectionsAndSkipCareIsNonPunitive() {
        var state = AppState(coins = 40, xp = 120)
        state = YouSanctuaryStudioEngine.addOrUpdateHypothesis(
            state = state,
            id = "hyp_unedited",
            title = "Morning energy peaks around 9 AM",
            note = "Initial baseline note",
            nowMs = 1_000L
        )
        state = YouSanctuaryStudioEngine.addOrUpdateHypothesis(
            state = state,
            id = "hyp_user_edited",
            title = "Evening reading aids calm",
            note = "User calibrated",
            userCorrection = "Actually feels clearest after 8 PM.",
            nowMs = 2_000L
        )

        val updatedUnderstand = YouSanctuaryStudioEngine.submitDiscoverCheckIn(
            state = state,
            currentFocusArea = "Calm evening rhythm",
            energyPattern = "evening",
            reflectionDepthPreference = "gentle",
            nowMs = 3_000L
        )
        val understand = YouSanctuaryStudioEngine.readUnderstandState(updatedUnderstand)
        assertEquals(1, understand.discoverCheckIn.answerRevision)
        assertEquals(
            "stale_revisit_suggested",
            understand.hypotheses.first { it.id == "hyp_unedited" }.status
        )
        val preserved = understand.hypotheses.first { it.id == "hyp_user_edited" }
        assertEquals("revisable", preserved.status)
        assertEquals("Actually feels clearest after 8 PM.", preserved.userCorrection)

        val routineId = YouSanctuaryStudioEngine.readCareState(updatedUnderstand).routines.first().id
        val completedOnce = YouSanctuaryStudioEngine.completeCareRoutine(updatedUnderstand, routineId, todayStr = "2026-12-27")
        val skippedDay1 = YouSanctuaryStudioEngine.skipCareRoutine(completedOnce, routineId, todayStr = "2026-12-28")
        val skippedDay2 = YouSanctuaryStudioEngine.skipCareRoutine(skippedDay1, routineId, todayStr = "2026-12-29")
        val careSummary = YouSanctuaryStudioEngine.buildCareSummary(skippedDay2, todayStr = "2026-12-29")

        assertEquals(1, careSummary.cumulativeCareMoments)
        assertEquals(40, skippedDay2.coins)
        assertEquals(120, skippedDay2.xp)
        assertTrue(careSummary.supportiveNotice.contains("never wilts", ignoreCase = true))
    }
}

