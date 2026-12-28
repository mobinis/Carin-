package com.selfcarehero.nativeapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.selfcarehero.nativeapp.domain.HomeLayoutPrefs
import com.selfcarehero.nativeapp.domain.HomeSectionZone
import com.selfcarehero.nativeapp.domain.ResolvedHomeSection
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

/**
 * Accessible, non-drag customization sheet for Home (Today) protected + adaptive sections.
 * Supports Pin, Hide/Show (presentation-only), Up/Down reorder, Compact/Standard size,
 * Pause auto-arrangement, and Restore recommended layout.
 */
@Composable
fun HomeLayoutCustomizeDialog(
    prefs: HomeLayoutPrefs,
    activeTabLabel: String,
    sections: List<ResolvedHomeSection>,
    onTogglePin: (String) -> Unit,
    onToggleHide: (String) -> Unit,
    onMoveSection: (String, Int) -> Unit,
    onToggleSize: (String) -> Unit,
    onTogglePauseAutoArrange: () -> Unit,
    onRestoreRecommended: () -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val corner = (22f * style.borderRadiusFactor).coerceIn(16f, 28f).dp
    val hiddenCount = sections.count { it.isHidden }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = style.surfaceRaised,
            border = BorderStroke(1.dp, style.lineStrong),
            shape = RoundedCornerShape(corner),
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .heightIn(max = 680.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Customize Home · $activeTabLabel",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = style.displayFontFamily),
                            fontWeight = FontWeight.SemiBold,
                            color = style.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = "Hiding removes a card from Home only — your tasks, notes, and goals stay intact.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }
                    Surface(
                        color = style.sunken,
                        border = BorderStroke(1.dp, style.line),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button, onClick = onDismiss)
                            .semantics { contentDescription = "Close Customize Home" }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = CairnIcons.X,
                                contentDescription = null,
                                tint = style.text,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                CairnSunkenBox(
                    borderColor = style.line,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Pause auto-rearrangement",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            Text(
                                text = if (prefs.autoArrangePaused) {
                                    "Adaptive ordering is paused; critical alerts stay active."
                                } else {
                                    "Gentle adaptation stays active below pinned cards."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                        }
                        CairnSwitch(
                            checked = prefs.autoArrangePaused,
                            onCheckedChange = { onTogglePauseAutoArrange() },
                            contentDescriptionLabel = "Pause automatic Home rearrangement"
                        )
                    }
                }

                if (hiddenCount > 0) {
                    Text(
                        text = "$hiddenCount hidden card(s) on this tab — toggle Show below to bring any back.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.emberText
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(
                        items = sections,
                        key = { _, item -> item.definition.id }
                    ) { index, item ->
                        val def = item.definition
                        val isProtected = def.zone == HomeSectionZone.PROTECTED
                        CairnCard(
                            color = if (item.isHidden) style.sunken else style.surface,
                            borderColor = if (item.isPinned) style.ember.copy(alpha = 0.45f) else style.line,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = def.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (item.isHidden) style.text3 else style.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        CairnTagBadge(
                                            text = if (isProtected) "Protected" else "Adaptive",
                                            isEmber = isProtected
                                        )
                                        if (item.isPinned) {
                                            CairnTagBadge(text = "Pinned")
                                        }
                                        if (item.isHidden) {
                                            CairnTagBadge(text = "Hidden")
                                        }
                                    }
                                    Text(
                                        text = item.explanation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = style.text2
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CairnSecondaryButton(
                                    onClick = { onTogglePin(def.id) },
                                    isActive = item.isPinned,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(
                                        imageVector = CairnIcons.Lock,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (item.isPinned) "Unpin" else "Pin",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                if (def.hideable) {
                                    CairnSecondaryButton(
                                        onClick = { onToggleHide(def.id) },
                                        isActive = item.isHidden,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text(
                                            text = if (item.isHidden) "Show" else "Hide",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                                CairnSecondaryButton(
                                    onClick = { onToggleSize(def.id) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = if (item.isCompact) "Standard" else "Compact",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                Surface(
                                    color = style.sunken,
                                    border = BorderStroke(1.dp, style.line),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(
                                            enabled = index > 0,
                                            role = Role.Button
                                        ) { onMoveSection(def.id, -1) }
                                        .semantics { contentDescription = "Move ${def.title} up" }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = CairnIcons.ArrowUp,
                                            contentDescription = null,
                                            tint = if (index > 0) style.text else style.text3,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Surface(
                                    color = style.sunken,
                                    border = BorderStroke(1.dp, style.line),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(
                                            enabled = index < sections.lastIndex,
                                            role = Role.Button
                                        ) { onMoveSection(def.id, 1) }
                                        .semantics { contentDescription = "Move ${def.title} down" }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = CairnIcons.ArrowDown,
                                            contentDescription = null,
                                            tint = if (index < sections.lastIndex) style.text else style.text3,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnSecondaryButton(
                        onClick = onRestoreRecommended,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = CairnIcons.RotateCcw,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Restore Layout", style = MaterialTheme.typography.labelMedium)
                    }
                    CairnPrimaryButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("Done", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
