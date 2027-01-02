package com.selfcarehero.nativeapp.ui.screens.studio

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleAssessment
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleExercise
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleLesson
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleRoutine
import com.selfcarehero.nativeapp.plugins.DevelopmentModuleScenario
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

/**
 * PDM-T3 first player suite: manifest-driven lesson/exercise/scenario/
 * assessment/routine cards. State is local for attempts; durable progress is
 * persisted through [DevelopmentModulesController] into module state.
 * Reflections are never scored (I-spec §2 / PD precedent).
 */

@Composable
internal fun LessonCard(
    lesson: DevelopmentModuleLesson,
    done: Boolean,
    onToggleDone: () -> Unit,
    onSaveToRecall: (() -> Unit)? = null,
    savedToRecall: Boolean = false
) {
    val style = LocalSanctuaryStyle.current
    CairnSunkenBox {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                CairnIcons.CheckCircle2,
                contentDescription = if (done) "Completed lesson" else "Lesson not completed",
                tint = if (done) style.ok else style.text3,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(lesson.title, style = MaterialTheme.typography.titleSmall, color = style.text)
                if (lesson.durationMinutes > 0) {
                    Text("${lesson.durationMinutes} min", style = MaterialTheme.typography.labelSmall, color = style.text3)
                }
            }
            CairnSecondaryButton(onClick = onToggleDone) {
                Text(if (done) "Completed" else "Mark done")
            }
        }
        if (lesson.body.isNotBlank()) {
            Text(lesson.body, style = MaterialTheme.typography.bodySmall, color = style.text2)
        }
        if (onSaveToRecall != null) {
            if (savedToRecall) {
                CairnTagBadge(text = "Saved to Learn")
            } else {
                CairnSecondaryButton(onClick = onSaveToRecall) {
                    Text("Save to Recall")
                }
            }
        }
    }
}

@Composable
internal fun ExerciseCard(
    exercise: DevelopmentModuleExercise,
    savedReflection: String,
    onSaveReflection: (String) -> Unit,
    onProposeVaultCapture: ((String) -> Unit)? = null,
    savedToVault: Boolean = false
) {
    val style = LocalSanctuaryStyle.current
    CairnSunkenBox {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                exercise.title,
                style = MaterialTheme.typography.titleSmall,
                color = style.text,
                modifier = Modifier.weight(1f)
            )
            CairnTagBadge(text = exerciseKindLabel(exercise.kind))
        }
        if (exercise.prompt.isNotBlank()) {
            Text(exercise.prompt, style = MaterialTheme.typography.bodySmall, color = style.text2)
        }

        when (exercise.kind) {
            "choice" -> ChoiceExerciseBody(exercise)
            "open_reflection" -> ReflectionExerciseBody(
                exercise = exercise,
                savedReflection = savedReflection,
                onSaveReflection = onSaveReflection,
                onProposeVaultCapture = onProposeVaultCapture,
                savedToVault = savedToVault
            )
            "numeric_entry" -> NumericExerciseBody(exercise)
            "checklist" -> ChecklistExerciseBody(exercise)
        }
    }
}

@Composable
private fun ChoiceExerciseBody(exercise: DevelopmentModuleExercise) {
    val style = LocalSanctuaryStyle.current
    var selectedId by remember(exercise.id) { mutableStateOf<String?>(null) }
    var checked by remember(exercise.id) { mutableStateOf(false) }
    val chosen = exercise.options.firstOrNull { it.id == selectedId }

    exercise.options.forEach { option ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    selectedId = option.id
                    checked = false
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RadioButton(
                selected = selectedId == option.id,
                onClick = {
                    selectedId = option.id
                    checked = false
                }
            )
            Text(option.text, style = MaterialTheme.typography.bodyMedium, color = style.text)
        }
    }
    CairnSecondaryButton(onClick = { checked = true }, enabled = selectedId != null) {
        Text("Check answer")
    }
    if (checked && chosen != null) {
        val correct = chosen.correct
        Text(
            text = if (correct) "That is the strongest choice." else "Not quite — review the explanation.",
            style = MaterialTheme.typography.bodySmall,
            color = if (correct) style.ok else style.danger
        )
        if (exercise.explanation.isNotBlank()) {
            Text(exercise.explanation, style = MaterialTheme.typography.bodySmall, color = style.text2)
        }
    }
}

@Composable
private fun ReflectionExerciseBody(
    exercise: DevelopmentModuleExercise,
    savedReflection: String,
    onSaveReflection: (String) -> Unit,
    onProposeVaultCapture: ((String) -> Unit)?,
    savedToVault: Boolean
) {
    val style = LocalSanctuaryStyle.current
    var text by remember(exercise.id) { mutableStateOf(savedReflection) }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        label = { Text("Your reflection") },
        minLines = 3,
        modifier = Modifier.fillMaxWidth()
    )
    CairnSecondaryButton(onClick = { onSaveReflection(text) }) {
        Text("Save reflection")
    }
    if (onProposeVaultCapture != null) {
        if (savedToVault) {
            CairnTagBadge(text = "Saved to Vault")
        } else {
            CairnSecondaryButton(
                onClick = { onProposeVaultCapture(text) },
                enabled = text.isNotBlank()
            ) {
                Text("Propose Vault capture")
            }
        }
    }
    Text(
        "Reflections are private and are never scored. A Vault capture is only written after you approve it in the pending queue.",
        style = MaterialTheme.typography.labelSmall,
        color = style.text3
    )
}

@Composable
private fun NumericExerciseBody(exercise: DevelopmentModuleExercise) {
    val style = LocalSanctuaryStyle.current
    var numericText by remember(exercise.id) { mutableStateOf("") }
    var checked by remember(exercise.id) { mutableStateOf(false) }
    val value = numericText.toDoubleOrNull()
    val answer = exercise.numericAnswer
    val correct = value != null && answer != null &&
        kotlin.math.abs(value - answer) <= exercise.numericTolerance

    OutlinedTextField(
        value = numericText,
        onValueChange = { input -> numericText = input.filter { it.isDigit() || it == '.' || it == '-' } },
        label = { Text("Your answer") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    CairnSecondaryButton(onClick = { checked = true }, enabled = value != null) {
        Text("Check answer")
    }
    if (checked) {
        Text(
            text = if (correct) "Correct." else "Not quite — review the explanation.",
            style = MaterialTheme.typography.bodySmall,
            color = if (correct) style.ok else style.danger
        )
        if (exercise.explanation.isNotBlank()) {
            Text(exercise.explanation, style = MaterialTheme.typography.bodySmall, color = style.text2)
        }
    }
}

@Composable
private fun ChecklistExerciseBody(exercise: DevelopmentModuleExercise) {
    val style = LocalSanctuaryStyle.current
    var checkedItems by remember(exercise.id) { mutableStateOf<Set<String>>(emptySet()) }
    exercise.checklistItems.forEach { item ->
        val checked = item in checkedItems
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    checkedItems = if (checked) checkedItems - item else checkedItems + item
                }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                CairnIcons.CheckCircle2,
                contentDescription = if (checked) "Checked" else "Not checked",
                tint = if (checked) style.ok else style.text3,
                modifier = Modifier.size(22.dp)
            )
            Text(item, style = MaterialTheme.typography.bodyMedium, color = style.text)
        }
    }
}

@Composable
internal fun ScenarioCard(scenario: DevelopmentModuleScenario) {
    val style = LocalSanctuaryStyle.current
    CairnSunkenBox {
        Text(scenario.title, style = MaterialTheme.typography.titleSmall, color = style.text)
        scenario.turns.forEach { turn ->
            Text(turn.prompt, style = MaterialTheme.typography.bodySmall, color = style.text2)
            var chosenId by remember(turn.id) { mutableStateOf<String?>(null) }
            val chosen = turn.options.firstOrNull { it.id == chosenId }
            turn.options.forEach { option ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { chosenId = option.id }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RadioButton(selected = chosenId == option.id, onClick = { chosenId = option.id })
                    Text(option.text, style = MaterialTheme.typography.bodyMedium, color = style.text)
                }
            }
            chosen?.qualityLabel?.takeIf { it.isNotBlank() }?.let { label ->
                Text(
                    scenarioFeedback(label),
                    style = MaterialTheme.typography.bodySmall,
                    color = style.emberText
                )
            }
        }
    }
}

@Composable
internal fun AssessmentCard(
    assessment: DevelopmentModuleAssessment,
    savedValues: Map<String, Int>,
    onSave: (Map<String, Int>) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var values by remember(assessment.id, savedValues) { mutableStateOf(savedValues) }
    CairnSunkenBox {
        Text(assessment.title, style = MaterialTheme.typography.titleSmall, color = style.text)
        assessment.scales.forEach { scale ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(scale.label, style = MaterialTheme.typography.bodySmall, color = style.text2)
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    (scale.min..scale.max).forEach { n ->
                        val active = values[scale.id] == n
                        Surface(
                            shape = CircleShape,
                            color = if (active) style.ember else style.surfaceSunken,
                            border = BorderStroke(
                                1.dp,
                                if (active) style.ember else style.line
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .clickable(role = androidx.compose.ui.semantics.Role.RadioButton) {
                                    values = values + (scale.id to n)
                                }
                                .semantics {
                                    selected = active
                                    contentDescription = "${scale.label}: $n of ${scale.max}"
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    "$n",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) style.onEmber else style.text2
                                )
                            }
                        }
                    }
                }
            }
        }
        CairnSecondaryButton(onClick = { onSave(values) }) {
            Text("Save self-rating")
        }
    }
}

@Composable
internal fun RoutineCard(
    routine: DevelopmentModuleRoutine,
    totalReps: Int,
    onLogReps: (Int) -> Unit,
    onProposeTimeBlock: (() -> Unit)? = null,
    scheduledToPlan: Boolean = false
) {
    val style = LocalSanctuaryStyle.current
    CairnSunkenBox {
        Text(routine.title, style = MaterialTheme.typography.titleSmall, color = style.text)
        if (routine.cue.isNotBlank()) {
            Text(routine.cue, style = MaterialTheme.typography.bodySmall, color = style.text2)
        }
        Text(
            "${routine.timesPerWeek}×/week · ${routine.durationMinutes} min",
            style = MaterialTheme.typography.labelSmall,
            color = style.text3,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CairnSecondaryButton(onClick = { onLogReps(1) }) {
                Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                Text("Log practice (+1)")
            }
            Text("Total reps: $totalReps", style = MaterialTheme.typography.bodySmall, color = style.text2)
        }
        if (onProposeTimeBlock != null) {
            if (scheduledToPlan) {
                CairnTagBadge(text = "Plan block added")
            } else {
                CairnSecondaryButton(onClick = onProposeTimeBlock) {
                    Text("Propose Plan block")
                }
            }
        }
    }
}

private fun exerciseKindLabel(kind: String): String = when (kind) {
    "choice" -> "Choice"
    "open_reflection" -> "Reflection"
    "numeric_entry" -> "Numeric"
    "checklist" -> "Checklist"
    else -> "Exercise"
}

private fun scenarioFeedback(label: String): String = when (label) {
    "strong" -> "Strong choice — this keeps trust and momentum."
    "okay" -> "A reasonable move; a stronger option may exist."
    "try_again" -> "Try another approach — notice what would preserve trust."
    else -> label
}
