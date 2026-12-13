package io.github.maniramezan.compose.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import io.github.maniramezan.compose.theme.AppTheme
import io.github.maniramezan.compose.utils.minimumTouchTargetHeight

/**
 * A single themed row inside [SelectionListContent].
 *
 * Renders an optional leading glyph, a title with optional subtitle, and a trailing
 * indicator. When [expanded] is non-null the row is an expandable parent and shows a
 * disclosure chevron (rotated when expanded); when [expanded] is null it is a selectable
 * leaf/child and shows a checkmark when [isSelected].
 *
 * @param expandedDescription localized state description when the row is expanded
 *   (e.g. `"expanded"`). When blank, no custom state is announced. Ignored for leaf rows.
 * @param collapsedDescription localized state description when the row is collapsed
 *   (e.g. `"collapsed"`). When blank, no custom state is announced. Ignored for leaf rows.
 * @param testTag test tag for the row's clickable node; `null` leaves the row untagged.
 */
@Composable
internal fun SelectionListRow(
    title: String,
    subtitle: String?,
    leadingGlyph: String?,
    isSelected: Boolean,
    isIndented: Boolean,
    expanded: Boolean?,
    onClick: () -> Unit,
    expandedDescription: String = "",
    collapsedDescription: String = "",
    testTag: String?,
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded == true) 180f else 0f,
        animationSpec =
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
        label = "chevron",
    )
    val interaction =
        if (expanded == null) {
            Modifier.selectable(selected = isSelected, role = Role.Button, onClick = onClick)
        } else {
            Modifier.clickable(role = Role.Button, onClick = onClick)
        }
    val expandableStateDescription =
        when (expanded) {
            true -> expandedDescription.ifBlank { null }
            false -> collapsedDescription.ifBlank { null }
            null -> null
        }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .minimumTouchTargetHeight(minimumTouchTargetSize())
                .then(interaction)
                .then(testTag?.let { Modifier.testTag(it) } ?: Modifier)
                .semantics { expandableStateDescription?.let { stateDescription = it } }
                .padding(
                    start = if (isIndented) AppTheme.spacing.x4 else AppTheme.spacing.x2,
                    end = AppTheme.spacing.x2,
                    top = AppTheme.spacing.x1,
                    bottom = AppTheme.spacing.x1,
                ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x1_5),
    ) {
        if (leadingGlyph != null) {
            Text(text = leadingGlyph, style = AppTheme.typography.titleLarge)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = if (isSelected) AppTheme.typography.bodyLargeSemibold else AppTheme.typography.bodyLarge,
                color = if (isSelected) AppTheme.colors.primary else AppTheme.colors.onSurface,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = AppTheme.typography.bodyMedium,
                    color = AppTheme.colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        when {
            expanded != null -> {
                Icon(
                    imageVector = AppTheme.icons.expand.imageVector,
                    contentDescription = null, // @check:suppress — decorative; expanded/collapsed state is on the row
                    tint = AppTheme.colors.onSurfaceVariant,
                    // Rotate in the draw layer so the expand animation does not recompose the row.
                    modifier = Modifier.graphicsLayer { rotationZ = chevronRotation },
                )
            }
            isSelected ->
                Icon(
                    imageVector = AppTheme.icons.check.imageVector,
                    contentDescription = null, // @check:suppress — decorative; selected state is in selectable() on the row
                    tint = AppTheme.colors.primary,
                )
        }
    }
}

/** The comma-joined titles of [node]'s selected children, or `null` when none are selected. */
internal fun <ID : Any> selectedChildrenSummary(
    node: SelectionListNode<ID>,
    selectedIds: Set<ID>,
): String? {
    val titles = node.children.filter { it.id in selectedIds }.map { it.title }
    return if (titles.isEmpty()) null else titles.joinToString(", ")
}

@Deprecated("Use the overload with testTag.", level = DeprecationLevel.HIDDEN)
@Composable
internal fun SelectionListRow(
    title: String,
    subtitle: String?,
    leadingGlyph: String?,
    isSelected: Boolean,
    isIndented: Boolean,
    expanded: Boolean?,
    onClick: () -> Unit,
    expandedDescription: String = "",
    collapsedDescription: String = "",
) {
    SelectionListRow(
        title = title,
        subtitle = subtitle,
        leadingGlyph = leadingGlyph,
        isSelected = isSelected,
        isIndented = isIndented,
        expanded = expanded,
        onClick = onClick,
        expandedDescription = expandedDescription,
        collapsedDescription = collapsedDescription,
        testTag = null,
    )
}
