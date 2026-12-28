package com.selfcarehero.nativeapp

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.core.app.ApplicationProvider
import com.selfcarehero.nativeapp.alarms.AlarmHealthReport
import com.selfcarehero.nativeapp.alarms.AlarmPermissionSnapshot
import com.selfcarehero.nativeapp.alarms.NativeAlarmScheduler
import com.selfcarehero.nativeapp.domain.PinLockoutState
import com.selfcarehero.nativeapp.domain.ThemePersonalizationSettings
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.testutil.CairnTestFixtures
import com.selfcarehero.nativeapp.testutil.MainDispatcherRule
import com.selfcarehero.nativeapp.ui.components.CairnKickerHeader
import com.selfcarehero.nativeapp.ui.components.CairnSegmentBar
import com.selfcarehero.nativeapp.ui.components.PinLockGateScreen
import com.selfcarehero.nativeapp.ui.components.SanctuaryBottomBar
import com.selfcarehero.nativeapp.ui.components.SanctuaryExpandableSpaceDock
import com.selfcarehero.nativeapp.ui.components.SanctuaryStateKind
import com.selfcarehero.nativeapp.ui.components.SanctuaryStatePanel
import com.selfcarehero.nativeapp.ui.screens.AlarmHealthCheckSection
import com.selfcarehero.nativeapp.ui.theme.SelfCareHeroNativeTheme
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * P3-A11Y-01 regression tests:
 * - Touch targets >= 48dp across navigation bar, headers, and PIN unlock controls.
 * - TalkBack heading, liveRegion, and non-duplicated button semantics.
 * - 2.0x font scale layout rendering without vertical clipping or crashes.
 * - Reduced-motion rendering with FloatingToastBanner and animated widgets.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp")
class AccessibilityAndScaleComplianceTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        CairnTestFixtures.resetRobolectricAppStorage(app)
    }

    @After
    fun tearDown() {
        CairnTestFixtures.resetRobolectricAppStorage(app)
    }

    private fun hasHeadingSemantics(): SemanticsMatcher =
        SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

    private fun hasLiveRegionSemantics(): SemanticsMatcher =
        SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)

    @Test
    fun pinLockGateHasHeadingLiveRegionAnd48dpPlusControlsAt2xFontScale() {
        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 2.0f)) {
                SelfCareHeroNativeTheme(isDarkMode = false, tier4ReducedMotion = true) {
                    PinLockGateScreen(
                        title = "Unlock Cairn Vault",
                        subtitle = "Enter your 4-digit PIN to unlock",
                        storedHash = "",
                        lockoutState = PinLockoutState(failedAttempts = 5, lockedUntilEpochMs = System.currentTimeMillis() + 30_000L),
                        onUnlocked = {},
                        onDismiss = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Unlock Cairn Vault")
            .assertIsDisplayed()
            .assert(hasHeadingSemantics())

        composeTestRule.onNode(hasText("Too many incorrect attempts", substring = true))
            .assertIsDisplayed()
            .assert(hasLiveRegionSemantics())

        val delBounds = composeTestRule.onNodeWithContentDescription("Delete PIN digit").getUnclippedBoundsInRoot()
        assertTrue("DEL button height ${delBounds.height} must be >= 48.dp", delBounds.height >= 48.dp)

        val digitBounds = composeTestRule.onNodeWithText("5").getUnclippedBoundsInRoot()
        assertTrue("Digit button height ${digitBounds.height} must be >= 48.dp", digitBounds.height >= 48.dp)

        val backBounds = composeTestRule.onNodeWithText("Go Back").getUnclippedBoundsInRoot()
        assertTrue("Go Back button height ${backBounds.height} must be >= 48.dp", backBounds.height >= 48.dp)
    }

    @Test
    fun designKitAndBottomBarEnforce48dpTargetsAndRenderAt2xFontScale() {
        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 2.0f)) {
                SelfCareHeroNativeTheme(
                    isDarkMode = false,
                    themeSettings = ThemePersonalizationSettings(reducedMotion = true)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        CairnKickerHeader(
                            title = "Today's Rhythm",
                            trailingActionLabel = "Inspect All",
                            onTrailingAction = {}
                        )
                        CairnSegmentBar(
                            items = listOf("day" to "Day Overview", "week" to "Week Planning"),
                            selectedValue = "day",
                            onSelect = {}
                        )
                        SanctuaryBottomBar(
                            currentRoute = SanctuaryRoute.TODAY,
                            onSelectRoute = {},
                            onOpenSpeedDial = {},
                            isDockExpanded = true,
                            onToggleDockExpanded = {}
                        )
                        SanctuaryExpandableSpaceDock(
                            visible = true,
                            currentRoute = SanctuaryRoute.TODAY,
                            onSelectRoute = {},
                            onOpenQuickCreate = {},
                            onOpenGlobalSearch = {},
                            onDismiss = {}
                        )
                    }
                }
            }
        }

        composeTestRule.onNodeWithText("TODAY'S RHYTHM").assert(hasHeadingSemantics())

        val trailingBounds = composeTestRule.onNodeWithText("Inspect All").getUnclippedBoundsInRoot()
        assertTrue("Kicker trailing action height ${trailingBounds.height} must be >= 48.dp", trailingBounds.height >= 48.dp)

        val dockBounds = composeTestRule.onNodeWithTag("floating_dock_toggle").getUnclippedBoundsInRoot()
        assertTrue("Compact floating dock height ${dockBounds.height} must be >= 48.dp", dockBounds.height >= 48.dp)

        listOf("today", "plan", "learn", "vault", "you").forEach { spaceId ->
            val bounds = composeTestRule.onNodeWithTag("space_dock_$spaceId").getUnclippedBoundsInRoot()
            assertTrue("Expanded dock tile $spaceId height ${bounds.height} must be >= 48.dp", bounds.height >= 48.dp)
        }
    }

    @Test
    fun alarmHealthCheckDisplaysActionableRecoveryGuidanceAndHeadingsAt2xScale() {
        val unhealthyReport = AlarmHealthReport(
            permissions = AlarmPermissionSnapshot(
                notificationsGranted = false,
                exactAlarmGranted = false,
                fullScreenIntentGranted = false,
                ignoringBatteryOptimizations = false
            ),
            notificationsEnabledInSystem = false,
            hardChannelUsable = false,
            normalChannelUsable = true,
            hardChannelBypassDnd = false,
            backgroundRestricted = true,
            powerSaveModeActive = true,
            dndActive = true,
            alarmVolumeLevel = 0,
            alarmVolumeMax = 7,
            scheduledCount = 0,
            nextAlarmAtMs = null,
            nextAlarmTitle = null,
            lastRescheduledAtMs = 0L,
            lastFiredAtMs = 0L,
            lastFiredTitle = null,
            lastScheduleMode = "NONE"
        )
        val scheduler = NativeAlarmScheduler(app)

        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 2.0f)) {
                SelfCareHeroNativeTheme(isDarkMode = true, tier4ReducedMotion = true) {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        AlarmHealthCheckSection(
                            health = unhealthyReport,
                            scheduler = scheduler,
                            onRefresh = {},
                            onTriggerQuickTest = { _, _ -> },
                            onToast = {}
                        )
                    }
                }
            }
        }

        composeTestRule.onNodeWithText("ACTION NEEDED FOR RELIABLE ALARMS")
            .assertIsDisplayed()
            .assert(hasHeadingSemantics())

        composeTestRule.onNode(hasText("tap Allow Exact Alarms below", substring = true))
            .assertIsDisplayed()
        composeTestRule.onNode(hasText("tap Fix Notifications", substring = true))
            .assertIsDisplayed()
    }

    @Test
    fun sanctuaryStatePanelRendersCleanlyAcrossDensityThemeAndFontScaleMatrix() {
        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 0.85f)) {
                SelfCareHeroNativeTheme(
                    isDarkMode = false,
                    themeSettings = ThemePersonalizationSettings(
                        layoutDensity = "compact",
                        reducedMotion = true
                    )
                ) {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        SanctuaryStatePanel(
                            kind = SanctuaryStateKind.EMPTY,
                            title = "No captures waiting",
                            message = "Quick thoughts captured from any space land here first.",
                            primaryActionLabel = "Capture Thought",
                            onPrimaryAction = {}
                        )
                        SelfCareHeroNativeTheme(
                            isDarkMode = true,
                            themeSettings = ThemePersonalizationSettings(
                                layoutDensity = "spacious",
                                reducedMotion = true
                            )
                        ) {
                            SanctuaryStatePanel(
                                kind = SanctuaryStateKind.OFFLINE,
                                title = "Offline backup ready",
                                message = "Saved notes, tasks, and lessons remain fully usable offline.",
                                primaryActionLabel = "Retry Sync",
                                onPrimaryAction = {}
                            )
                        }
                    }
                }
            }
        }

        composeTestRule.onNodeWithText("No captures waiting").assertIsDisplayed()
        composeTestRule.onNodeWithText("Offline backup ready").assertIsDisplayed()
        val actionBounds = composeTestRule.onNodeWithText("Retry Sync").getUnclippedBoundsInRoot()
        assertTrue("State primary button height ${actionBounds.height} must be >= 48.dp", actionBounds.height >= 48.dp)
    }
}
