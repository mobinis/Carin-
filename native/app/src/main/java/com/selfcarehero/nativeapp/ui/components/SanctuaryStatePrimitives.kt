package com.selfcarehero.nativeapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

/**
 * Shared exceptional-state primitives for all five Cairn spaces (Phase 1 foundation).
 * Zero raw color literals, zero black font weights, 48dp minimum touch targets, reduced-motion safe.
 */
enum class SanctuaryStateKind {
    LOADING,
    EMPTY,
    OFFLINE,
    PARTIAL_STALE,
    SAVE_FAILED,
    PERMISSION_DENIED,
    UNSAVED_DRAFT,
    INVALID_INPUT,
    RECOVERY
}

@Composable
fun SanctuaryStatePanel(
    kind: SanctuaryStateKind,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null
) {
    val style = LocalSanctuaryStyle.current
    val (bg, border, accent, ink) = when (kind) {
        SanctuaryStateKind.LOADING -> StateColors(style.surface, style.line, style.info, style.text)
        SanctuaryStateKind.EMPTY -> StateColors(style.surface, style.line, style.ember, style.text)
        SanctuaryStateKind.OFFLINE -> StateColors(style.infoSoft, style.info.copy(alpha = 0.45f), style.info, style.text)
        SanctuaryStateKind.PARTIAL_STALE -> StateColors(style.warnSoft, style.warn.copy(alpha = 0.45f), style.warn, style.text)
        SanctuaryStateKind.SAVE_FAILED -> StateColors(style.dangerSoft, style.danger.copy(alpha = 0.5f), style.danger, style.text)
        SanctuaryStateKind.PERMISSION_DENIED -> StateColors(style.warnSoft, style.warn.copy(alpha = 0.5f), style.warn, style.text)
        SanctuaryStateKind.UNSAVED_DRAFT -> StateColors(style.butterSoft, style.warn.copy(alpha = 0.4f), style.warn, style.text)
        SanctuaryStateKind.INVALID_INPUT -> StateColors(style.dangerSoft, style.danger.copy(alpha = 0.5f), style.danger, style.text)
        SanctuaryStateKind.RECOVERY -> StateColors(style.okSoft, style.ok.copy(alpha = 0.45f), style.ok, style.text)
    }
    val icon = when (kind) {
        SanctuaryStateKind.LOADING -> CairnIcons.RefreshCw
        SanctuaryStateKind.EMPTY -> CairnIcons.Sparkles
        SanctuaryStateKind.OFFLINE -> CairnIcons.Compass
        SanctuaryStateKind.PARTIAL_STALE -> CairnIcons.Clock
        SanctuaryStateKind.SAVE_FAILED -> CairnIcons.AlertTriangle
        SanctuaryStateKind.PERMISSION_DENIED -> CairnIcons.Lock
        SanctuaryStateKind.UNSAVED_DRAFT -> CairnIcons.Edit3
        SanctuaryStateKind.INVALID_INPUT -> CairnIcons.AlertTriangle
        SanctuaryStateKind.RECOVERY -> CairnIcons.Shield
    }
    val isLive = kind == SanctuaryStateKind.LOADING ||
        kind == SanctuaryStateKind.SAVE_FAILED ||
        kind == SanctuaryStateKind.INVALID_INPUT

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                if (isLive) {
                    liveRegion = LiveRegionMode.Polite
                }
            },
        shape = RoundedCornerShape(style.cardCorner),
        color = bg,
        border = BorderStroke(1.dp, border),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(style.cardPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(style.smallCorner))
                        .background(style.surfaceRaised),
                    contentAlignment = Alignment.Center
                ) {
                    if (kind == SanctuaryStateKind.LOADING && !style.reducedMotion) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = accent,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if ((primaryActionLabel != null && onPrimaryAction != null) ||
                (secondaryActionLabel != null && onSecondaryAction != null)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (primaryActionLabel != null && onPrimaryAction != null) {
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(style.controlCorner))
                                .clickable(role = Role.Button, onClick = onPrimaryAction),
                            shape = RoundedCornerShape(style.controlCorner),
                            color = accent,
                            border = BorderStroke(1.dp, accent),
                            tonalElevation = 0.dp
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = primaryActionLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (kind == SanctuaryStateKind.LOADING || kind == SanctuaryStateKind.OFFLINE || kind == SanctuaryStateKind.SAVE_FAILED || kind == SanctuaryStateKind.INVALID_INPUT) {
                                        style.onPrimary
                                    } else {
                                        style.onEmber
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (secondaryActionLabel != null && onSecondaryAction != null) {
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(style.controlCorner))
                                .clickable(role = Role.Button, onClick = onSecondaryAction),
                            shape = RoundedCornerShape(style.controlCorner),
                            color = style.surfaceRaised,
                            border = BorderStroke(1.dp, style.lineStrong),
                            tonalElevation = 0.dp
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = secondaryActionLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = style.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class StateColors(
    val bg: androidx.compose.ui.graphics.Color,
    val border: androidx.compose.ui.graphics.Color,
    val accent: androidx.compose.ui.graphics.Color,
    val ink: androidx.compose.ui.graphics.Color
)
