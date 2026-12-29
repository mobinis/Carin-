package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.R
import com.selfcarehero.nativeapp.domain.CareRoutineCategory
import com.selfcarehero.nativeapp.domain.DomainConfidenceBridgeEntry
import com.selfcarehero.nativeapp.domain.GrowthEvidenceType
import com.selfcarehero.nativeapp.domain.YouWorkspaceSnapshot
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnStatPill
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.youUnderstandSection(
    snapshot: YouWorkspaceSnapshot,
    onSetAiReflectionConsent: (Boolean) -> Unit,
    onSaveHypothesis: (id: String?, title: String, note: String, correction: String) -> Unit,
    onDismissHypothesis: (String) -> Unit,
    onSubmitDiscoverCheckIn: (focus: String, energy: String, depth: String) -> Unit,
    onReviewObservation: (obsId: String, status: String, correction: String) -> Unit,
    onOpenReflect: () -> Unit,
    onOpenAiSettings: () -> Unit
) {
    val understand = snapshot.understand

    item(key = "you_understand_header") {
        UnderstandWorkspacePanel(
            snapshot = snapshot,
            onSetAiReflectionConsent = onSetAiReflectionConsent,
            onSaveHypothesis = onSaveHypothesis,
            onDismissHypothesis = onDismissHypothesis,
            onSubmitDiscoverCheckIn = onSubmitDiscoverCheckIn,
            onReviewObservation = onReviewObservation,
            onOpenReflect = onOpenReflect,
            onOpenAiSettings = onOpenAiSettings
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnderstandWorkspacePanel(
    snapshot: YouWorkspaceSnapshot,
    onSetAiReflectionConsent: (Boolean) -> Unit,
    onSaveHypothesis: (id: String?, title: String, note: String, correction: String) -> Unit,
    onDismissHypothesis: (String) -> Unit,
    onSubmitDiscoverCheckIn: (focus: String, energy: String, depth: String) -> Unit,
    onReviewObservation: (obsId: String, status: String, correction: String) -> Unit,
    onOpenReflect: () -> Unit,
    onOpenAiSettings: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val understand = snapshot.understand
    var subArea by rememberSaveable { mutableStateOf("discover") } // discover | reflect | observe

    CairnCard(borderColor = style.categoryPalette("rest").border) {
        CairnSectionTitle(
            title = "Understand",
            subtitle = "Discover · Reflect · Observe — revisable self-understanding under your control",
            categoryKey = "rest",
            icon = CairnIcons.Compass,
            badgeText = if (understand.isJournalLocked) "Private" else "Open"
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "discover" to "Discover",
                "reflect" to "Reflect",
                "observe" to "Observe (${understand.observations.size})"
            ).forEach { (id, label) ->
                CairnSelectChip(
                    label = label,
                    selected = subArea == id,
                    onClick = { subArea = id },
                    isEmberHighlight = subArea == id
                )
            }
        }

        when (subArea) {
            "discover" -> {
                var focusDraft by rememberSaveable(understand.discoverCheckIn.answerRevision) {
                    mutableStateOf(understand.discoverCheckIn.currentFocusArea)
                }
                var energyDraft by rememberSaveable(understand.discoverCheckIn.answerRevision) {
                    mutableStateOf(understand.discoverCheckIn.energyPattern)
                }
                var styleDraft by rememberSaveable(understand.discoverCheckIn.answerRevision) {
                    mutableStateOf(understand.discoverCheckIn.reflectionDepthPreference)
                }
                var hypTitleDraft by rememberSaveable { mutableStateOf("") }
                var hypNoteDraft by rememberSaveable { mutableStateOf("") }

                CairnSunkenBox {
                    Text(
                        text = "Gentle Discover Check-In",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Your answers help tailor prompts and flag stale interpretations — never fixed personality labels.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                    OutlinedTextField(
                        value = focusDraft,
                        onValueChange = { focusDraft = it },
                        label = { Text("What matters most this week?") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .imePadding()
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("low" to "Energy: Low", "steady" to "Energy: Steady", "variable" to "Energy: Variable").forEach { (k, lbl) ->
                            CairnSelectChip(
                                label = lbl,
                                selected = energyDraft == k,
                                onClick = { energyDraft = k }
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("practical" to "Practical", "gentle" to "Gentle", "structured" to "Structured").forEach { (k, lbl) ->
                            CairnSelectChip(
                                label = lbl,
                                selected = styleDraft == k,
                                onClick = { styleDraft = k }
                            )
                        }
                    }
                    CairnPrimaryButton(
                        onClick = { onSubmitDiscoverCheckIn(focusDraft, energyDraft, styleDraft) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Save Check-In")
                    }
                }

                CairnSunkenBox {
                    Text(
                        text = "Revisable Self-Understanding Hypotheses",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    OutlinedTextField(
                        value = hypTitleDraft,
                        onValueChange = { hypTitleDraft = it },
                        label = { Text("Tentative pattern or hypothesis") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = hypNoteDraft,
                        onValueChange = { hypNoteDraft = it },
                        label = { Text("Context note (optional)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .imePadding()
                    )
                    CairnSecondaryButton(
                        enabled = hypTitleDraft.isNotBlank(),
                        onClick = {
                            onSaveHypothesis(null, hypTitleDraft, hypNoteDraft, "")
                            hypTitleDraft = ""
                            hypNoteDraft = ""
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Add Revisable Note")
                    }

                    if (understand.activeHypotheses.isEmpty()) {
                        Text(
                            text = "No hypotheses recorded yet. Add one above whenever you notice something worth testing calmly.",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    } else {
                        understand.activeHypotheses.forEach { hyp ->
                            Surface(
                                shape = RoundedCornerShape(style.controlCorner),
                                color = style.surface,
                                border = BorderStroke(1.dp, style.lineStrong),
                                tonalElevation = 0.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = hyp.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = style.text,
                                            modifier = Modifier.weight(1f)
                                        )
                                        CairnTagBadge(
                                            text = when (hyp.status) {
                                                "confirmed" -> "Confirmed"
                                                "stale_revisit_suggested" -> "Revisit suggested"
                                                else -> "Revisable"
                                            },
                                            isEmber = hyp.status == "stale_revisit_suggested"
                                        )
                                    }
                                    if (hyp.note.isNotBlank()) {
                                        Text(hyp.note, style = MaterialTheme.typography.labelSmall, color = style.text2)
                                    }
                                    if (hyp.userCorrection.isNotBlank()) {
                                        Text(
                                            text = "Your correction: ${hyp.userCorrection}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = style.emberText
                                        )
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CairnSecondaryButton(
                                            onClick = {
                                                onSaveHypothesis(hyp.id, hyp.title, hyp.note, hyp.userCorrection.ifBlank { "Confirmed accurate right now" })
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("Confirm") }
                                        CairnSecondaryButton(
                                            onClick = { onDismissHypothesis(hyp.id) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("Dismiss") }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "reflect" -> {
                CairnSunkenBox {
                    Text(
                        text = "Reflection stays private on this device by default",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = if (understand.isJournalLocked) {
                            "Journal is protected behind App Lock. Private entries are never summarized or exposed here."
                        } else {
                            "${understand.visibleJournalCount ?: 0} reflection entry/entries stored locally. Open Reflect to write or read."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    CairnPrimaryButton(
                        onClick = onOpenReflect,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (understand.isJournalLocked) "Unlock & Open Reflect" else "Open Reflect Workspace")
                    }
                }

                CairnSunkenBox {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Optional AI Reflection Consent",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            Text(
                                text = if (understand.aiReflectionConsentGranted) {
                                    "Enabled by choice. Locked journal items still stay excluded unless unlocked and opted in."
                                } else {
                                    "Off by default — no AI reflection analysis runs unless you explicitly enable it."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        }
                        Switch(
                            checked = understand.aiReflectionConsentGranted,
                            onCheckedChange = onSetAiReflectionConsent
                        )
                    }
                    CairnSecondaryButton(
                        onClick = onOpenAiSettings,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Open AI Permissions & Keys")
                    }
                }
            }

            else -> { // observe
                if (understand.observations.isEmpty()) {
                    CairnSunkenBox {
                        Text(
                            text = "No descriptive observations yet. As you log routines or blocks, neutral pattern summaries with source counts appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }
                } else {
                    understand.observations.filter { it.reviewStatus != "dismissed" }.forEach { obs ->
                        var correctionDraft by rememberSaveable(obs.id) { mutableStateOf(obs.userCorrection) }
                        CairnSunkenBox {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = obs.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text,
                                    modifier = Modifier.weight(1f)
                                )
                                CairnTagBadge(text = obs.dateWindow)
                            }
                            Text(obs.detail, style = MaterialTheme.typography.bodySmall, color = style.text)
                            Text(
                                text = "${obs.sourceCountsLabel} · ${obs.uncertaintyNote}",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                            OutlinedTextField(
                                value = correctionDraft,
                                onValueChange = { correctionDraft = it },
                                label = { Text("Your nuance or correction (optional)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .imePadding()
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CairnSecondaryButton(
                                    onClick = { onReviewObservation(obs.id, "confirmed", correctionDraft) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(if (obs.reviewStatus == "confirmed") "Confirmed ✓" else "Confirm")
                                }
                                CairnSecondaryButton(
                                    onClick = { onReviewObservation(obs.id, "corrected", correctionDraft) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Save Note")
                                }
                                CairnSecondaryButton(
                                    onClick = { onReviewObservation(obs.id, "dismissed", correctionDraft) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Dismiss")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.youCareSection(
    snapshot: YouWorkspaceSnapshot,
    onCompleteRoutine: (String) -> Unit,
    onSkipRoutine: (String) -> Unit,
    onTogglePauseRoutine: (String, Boolean) -> Unit,
    onAddCustomRoutine: (title: String, category: CareRoutineCategory, gentleStep: String) -> Unit,
    onSendToPlan: (title: String, categoryId: String) -> Unit,
    onLaunchWorkoutTimer: () -> Unit,
    onNavigateGrowth: (GrowthHub) -> Unit
) {
    item(key = "you_care_panel") {
        CareSanctuaryPanel(
            snapshot = snapshot,
            onCompleteRoutine = onCompleteRoutine,
            onSkipRoutine = onSkipRoutine,
            onTogglePauseRoutine = onTogglePauseRoutine,
            onAddCustomRoutine = onAddCustomRoutine,
            onSendToPlan = onSendToPlan,
            onLaunchWorkoutTimer = onLaunchWorkoutTimer,
            onNavigateGrowth = onNavigateGrowth
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CareSanctuaryPanel(
    snapshot: YouWorkspaceSnapshot,
    onCompleteRoutine: (String) -> Unit,
    onSkipRoutine: (String) -> Unit,
    onTogglePauseRoutine: (String, Boolean) -> Unit,
    onAddCustomRoutine: (title: String, category: CareRoutineCategory, gentleStep: String) -> Unit,
    onSendToPlan: (title: String, categoryId: String) -> Unit,
    onLaunchWorkoutTimer: () -> Unit,
    onNavigateGrowth: (GrowthHub) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val care = snapshot.care
    val healthPal = style.categoryPalette("health")
    var categoryFilter by rememberSaveable { mutableStateOf("all") }
    var customTitle by rememberSaveable { mutableStateOf("") }
    var customStep by rememberSaveable { mutableStateOf("") }
    var customCategoryId by rememberSaveable { mutableStateOf(CareRoutineCategory.BODY.id) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Gentle Self-Care Garden card (visual sanctuary + equal list controls below)
        CairnCard(borderColor = healthPal.border) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .clip(RoundedCornerShape(style.controlCorner))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.cairn_self_love_garden),
                    contentDescription = "Sunlit self-care garden illustration showing steady care growth",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    style.surface.copy(alpha = 0.08f),
                                    style.surface.copy(alpha = 0.88f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Care & Self-Care Garden",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = care.gardenStageLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = style.emberText
                    )
                }
            }

            CairnSunkenBox(borderColor = healthPal.border) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = CairnIcons.Sprout,
                        contentDescription = null,
                        tint = healthPal.ink,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = care.supportiveNotice,
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnPrimaryButton(
                    onClick = onLaunchWorkoutTimer,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(CairnIcons.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (snapshot.activeWorkoutTimer != null) "Resume Workout Timer" else "Open Workout Timer"
                    )
                }
                CairnSecondaryButton(
                    onClick = { onNavigateGrowth(GrowthHub.BODY) },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Full Body Hub")
                }
            }
        }

        // Equal Non-Illustrated Practical List & Form Route (Body / Mind / Daily Routines / Environment)
        CairnCard(borderColor = style.lineStrong) {
            CairnSectionTitle(
                title = "Practical Care Routines",
                subtitle = "Complete, skip gently, or pause anytime — equal to the garden view",
                categoryKey = "health",
                icon = CairnIcons.Heart,
                badgeText = "${care.completedTodayCount}/${care.routines.size} today"
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CairnSelectChip(
                    label = "All",
                    selected = categoryFilter == "all",
                    onClick = { categoryFilter = "all" }
                )
                CareRoutineCategory.entries.forEach { cat ->
                    CairnSelectChip(
                        label = cat.label,
                        selected = categoryFilter == cat.id,
                        onClick = { categoryFilter = cat.id }
                    )
                }
            }

            val visible = if (categoryFilter == "all") care.routines else care.routines.filter { it.categoryId == categoryFilter }
            visible.forEach { routine ->
                val catLabel = CareRoutineCategory.entries.firstOrNull { it.id == routine.categoryId }?.label ?: "Care"
                val statusBadge = when (routine.status) {
                    "completed_today" -> "Done today ✓"
                    "skipped_today" -> "Skipped gently"
                    "paused" -> "Paused"
                    else -> "Ready"
                }
                CairnSunkenBox(
                    borderColor = when (routine.status) {
                        "completed_today" -> style.ok.copy(alpha = 0.45f)
                        "paused" -> style.line
                        else -> style.lineStrong
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = routine.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            Text(
                                text = "$catLabel · ${routine.gentleStep}",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        }
                        CairnTagBadge(text = statusBadge)
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (routine.status != "paused") {
                            CairnPrimaryButton(
                                onClick = { onCompleteRoutine(routine.id) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(if (routine.status == "completed_today") "Done ✓" else "Complete")
                            }
                            CairnSecondaryButton(
                                onClick = { onSkipRoutine(routine.id) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Skip Gently") }
                            CairnSecondaryButton(
                                onClick = { onTogglePauseRoutine(routine.id, true) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Pause") }
                        } else {
                            CairnPrimaryButton(
                                onClick = { onTogglePauseRoutine(routine.id, false) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Resume") }
                        }
                        CairnSecondaryButton(
                            onClick = { onSendToPlan(routine.linkedPlanTaskTitle ?: routine.title, routine.categoryId) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Add to Plan") }
                    }
                }
            }

            CairnSunkenBox {
                Text(
                    text = "Add Gentle Care Routine",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CareRoutineCategory.entries.forEach { cat ->
                        CairnSelectChip(
                            label = cat.label,
                            selected = customCategoryId == cat.id,
                            onClick = { customCategoryId = cat.id }
                        )
                    }
                }
                OutlinedTextField(
                    value = customTitle,
                    onValueChange = { customTitle = it },
                    label = { Text("Routine title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customStep,
                    onValueChange = { customStep = it },
                    label = { Text("Smallest gentle step (optional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding()
                )
                CairnSecondaryButton(
                    enabled = customTitle.isNotBlank(),
                    onClick = {
                        val cat = CareRoutineCategory.entries.firstOrNull { it.id == customCategoryId } ?: CareRoutineCategory.BODY
                        onAddCustomRoutine(customTitle, cat, customStep)
                        customTitle = ""
                        customStep = ""
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Save Care Routine")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.youConnectSection(
    snapshot: YouWorkspaceSnapshot,
    onRecordPractice: (String) -> Unit,
    onOpenCommScenarios: () -> Unit,
    onOpenEnglishStudio: () -> Unit,
    onOpenRelationships: () -> Unit
) {
    val connect = snapshot.connect
    item(key = "you_connect_panel") {
        val style = LocalSanctuaryStyle.current
        val relPal = style.categoryPalette("relationships")
        CairnCard(borderColor = relPal.border) {
            CairnSectionTitle(
                title = "Connect",
                subtitle = "Listening, empathy, clear boundaries, conflict repair & public speaking",
                categoryKey = "relationships",
                icon = CairnIcons.Heart,
                badgeText = "${connect.practicedIds.size}/${connect.skills.size} practiced"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnStatPill(
                    label = "Scenarios",
                    value = "${connect.completedCommScenarios}/${connect.totalCommScenarios}",
                    categoryKey = "relationships",
                    icon = CairnIcons.Compass,
                    modifier = Modifier.weight(1f)
                )
                CairnStatPill(
                    label = "Contacts",
                    value = "${connect.activeContactsCount}",
                    categoryKey = "relationships",
                    icon = CairnIcons.Heart,
                    modifier = Modifier.weight(1f)
                )
            }

            connect.skills.forEach { skill ->
                val practiced = skill.id in connect.practicedIds
                CairnSunkenBox(borderColor = if (practiced) style.ok.copy(alpha = 0.45f) else style.line) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = skill.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        if (practiced) {
                            CairnTagBadge(text = "Practiced ✓", tint = style.ok, border = style.ok.copy(alpha = 0.45f))
                        }
                    }
                    Text(skill.practicalCue, style = MaterialTheme.typography.bodySmall, color = style.text2)
                    Text(
                        text = "Try saying: \"${skill.samplePhrase}\"",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.emberText
                    )
                    CairnSecondaryButton(
                        onClick = { onRecordPractice(skill.id) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (practiced) "Practiced Again" else "Mark Practiced")
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnPrimaryButton(
                    onClick = onOpenCommScenarios,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Practice Scenarios")
                }
                CairnSecondaryButton(
                    onClick = onOpenEnglishStudio,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Speaking Studio")
                }
                CairnSecondaryButton(
                    onClick = onOpenRelationships,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Relationships & Kindness")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.youGrowthEvidenceSection(
    snapshot: YouWorkspaceSnapshot,
    onDismissEvidence: (String) -> Unit,
    onRestoreDismissed: () -> Unit,
    onCorrectEvidence: (evidenceId: String, correction: String) -> Unit
) {
    val evidence = snapshot.growthEvidence

    item(key = "you_growth_evidence_panel") {
        val style = LocalSanctuaryStyle.current
        CairnCard(borderColor = style.lineStrong) {
            CairnSectionTitle(
                title = "Growth Evidence",
                subtitle = "Four distinct dimensions of evidence — never collapsed into one personal score",
                categoryKey = "learning",
                icon = CairnIcons.CheckCircle2,
                badgeText = "${evidence.totalVisibleCount} items"
            )

            CairnSunkenBox(borderColor = style.ember.copy(alpha = 0.35f)) {
                Text(
                    text = "Epistemic honesty: Self-reported confidence, observed patterns, practiced reps, and demonstrated capability remain separate. Dismissing an evidence item never deletes your original journal, workout, or task.",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
                if (evidence.dismissedCount > 0) {
                    CairnSecondaryButton(
                        onClick = onRestoreDismissed,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Restore ${evidence.dismissedCount} Dismissed Reference(s)")
                    }
                }
            }

            GrowthEvidenceType.entries.forEach { dim ->
                val list = evidence.entriesByType[dim].orEmpty()
                val icon = when (dim) {
                    GrowthEvidenceType.SELF_REPORTED_GROWTH -> CairnIcons.Target
                    GrowthEvidenceType.OBSERVED_PATTERN -> CairnIcons.BarChart3
                    GrowthEvidenceType.PRACTICED_ABILITY -> CairnIcons.Dumbbell
                    GrowthEvidenceType.DEMONSTRATED_CAPABILITY -> CairnIcons.CheckCircle2
                }
                CairnSunkenBox {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(icon, contentDescription = null, tint = style.emberText, modifier = Modifier.size(18.dp))
                            Text(
                                text = dim.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                        }
                        CairnTagBadge(text = "${list.size}")
                    }
                    Text(dim.helperText, style = MaterialTheme.typography.labelSmall, color = style.text2)

                    if (list.isEmpty()) {
                        Text(
                            text = "No entries recorded under ${dim.label} yet.",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text3
                        )
                    } else {
                        list.take(6).forEach { entry ->
                            var correctionInput by rememberSaveable(entry.id) { mutableStateOf(entry.userCorrection) }
                            Surface(
                                shape = RoundedCornerShape(style.controlCorner),
                                color = style.surface,
                                border = BorderStroke(1.dp, style.lineStrong),
                                tonalElevation = 0.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text
                                    )
                                    Text(
                                        text = "${entry.sourceDisplayLabel}${if (entry.dateStr.isNotBlank()) " · ${entry.dateStr}" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (entry.isSourceMissing) style.warn else style.text2
                                    )
                                    OutlinedTextField(
                                        value = correctionInput,
                                        onValueChange = { correctionInput = it },
                                        label = { Text("Context or correction note (optional)") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .imePadding()
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CairnSecondaryButton(
                                            onClick = { onCorrectEvidence(entry.id, correctionInput) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("Save Note") }
                                        CairnSecondaryButton(
                                            onClick = { onDismissEvidence(entry.id) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("Dismiss Reference") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YouDomainBridgeCard(
    entries: List<DomainConfidenceBridgeEntry>,
    onUpdateLegacyDomainConfidence: (domId: String, confidencePct: Int) -> Unit,
    onOpenWholeLifeDomains: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var showAll by rememberSaveable { mutableStateOf(false) }
    val visible = if (showAll) entries else entries.take(6)

    CairnCard(borderColor = style.lineStrong) {
        CairnSectionTitle(
            title = "16 Whole-Life Domains · Self-Report & Evidence",
            subtitle = "Reconciles 16 canonical domains with 12 legacy confidence fields (revisable, not permanent labels)",
            categoryKey = "learning",
            icon = CairnIcons.Compass,
            badgeText = "${entries.size} domains"
        )
        visible.forEach { item ->
            Surface(
                shape = RoundedCornerShape(style.controlCorner),
                color = style.surfaceSunken,
                border = BorderStroke(1.dp, style.line),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${item.wlOrder}. ${item.wlShortTitle}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Confidence ${item.legacyConfidencePct}% · Evidence ${item.evidenceIndexPct}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                            color = style.emberText
                        )
                    }
                    Text(
                        text = item.confidenceNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                    val primaryLegacyId = item.legacyDomIds.firstOrNull()
                    if (primaryLegacyId != null) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(25, 50, 75, 90).forEach { pct ->
                                CairnSelectChip(
                                    label = "$pct%",
                                    selected = item.legacyConfidencePct == pct,
                                    onClick = { onUpdateLegacyDomainConfidence(primaryLegacyId, pct) }
                                )
                            }
                        }
                    }
                }
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CairnSecondaryButton(
                onClick = { showAll = !showAll },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(if (showAll) "Show Top 6" else "Show All ${entries.size} Domains")
            }
            CairnPrimaryButton(
                onClick = onOpenWholeLifeDomains,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Open Whole-Life Atlas")
            }
        }
    }
}
