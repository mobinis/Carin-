package com.selfcarehero.nativeapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

/** One of the 12 legacy whole-life domain confidence projections (0 = not self-reported). */
data class DomainConfidence(
    val name: String,
    val percent: Int
)

/**
 * Canonical Home/You projection for the 12 legacy confidence fields.
 *
 * The fields are self-reported and start at 0 (unset); zero must never be presented as a
 * measured "0% confidence" fault. Keeping the mapping here lets the Home header show an
 * honest summary while the You → Develop bridge remains the editing surface (N-P10ORPHAN-01).
 */
fun domainConfidenceEntries(state: AppState): List<DomainConfidence> = listOf(
    DomainConfidence("Psychology", state.psychDomainConfidence),
    DomainConfidence("Communication", state.commDomainConfidence),
    DomainConfidence("English", state.englishDomainConfidence),
    DomainConfidence("Fitness", state.fitnessDomainConfidence),
    DomainConfidence("Appearance", state.appearanceDomainConfidence),
    DomainConfidence("Creativity", state.creativityDomainConfidence),
    DomainConfidence("Safety", state.safetyDomainConfidence),
    DomainConfidence("Identity", state.identityDomainConfidence),
    DomainConfidence("Money", state.moneyDomainConfidence),
    DomainConfidence("Learning", state.learningDomainConfidence),
    DomainConfidence("Career", state.careerDomainConfidence),
    DomainConfidence("Relationships", state.relationshipsDomainConfidence)
)

// Domain status chip with color-coded confidence
@Composable
fun DomainChip(
    domain: String,
    confidence: Int,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    // Color based on confidence level
    val confidenceColor = when (confidence) {
        in 80..100 -> style.ok
        in 50..79 -> style.ember
        in 0..49 -> style.warn
        else -> style.text2
    }

    Surface(
        modifier = modifier.semantics {
            contentDescription = "$domain, confidence $confidence percent"
        },
        shape = RoundedCornerShape(style.controlCorner),
        color = confidenceColor.copy(alpha = 0.14f),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, confidenceColor.copy(alpha = 0.35f))
    ) {
        Text(
            text = domain,
            style = MaterialTheme.typography.labelMedium,
            color = confidenceColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .heightIn(min = 32.dp)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

/**
 * Compact entry point for the domain-confidence strip on Home.
 *
 * Shows how many of the 12 domains carry a self-reported value and routes to the
 * You → Develop bridge where values are edited. Neutral styling (not the warning color)
 * because "not set yet" is the honest first-run state, not an error.
 */
@Composable
fun DomainConfidenceSummaryChip(
    setCount: Int,
    totalCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    Surface(
        modifier = modifier
            .heightIn(min = 36.dp)
            .clip(RoundedCornerShape(style.controlCorner))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription =
                    "Domain confidence: $setCount of $totalCount set. Open domain confidence settings."
            },
        shape = RoundedCornerShape(style.controlCorner),
        color = style.surfaceSunken,
        border = BorderStroke(1.dp, style.lineStrong),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = CairnIcons.Compass,
                contentDescription = null,
                tint = style.text2,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "Domains $setCount/$totalCount",
                style = MaterialTheme.typography.labelMedium,
                color = style.text2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = CairnIcons.ChevronRight,
                contentDescription = null,
                tint = style.text3,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
