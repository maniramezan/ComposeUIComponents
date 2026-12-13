package io.github.maniramezan.compose.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.maniramezan.compose.theme.AppTheme

/**
 * The embeddable body of [SelectionList] — the searchable two-level selection list
 * without the surrounding `ModalBottomSheet`.
 *
 * Use this directly to place the list inside your own screen (for example a full-screen
 * onboarding step that already has its own header and primary button); use [SelectionList]
 * when you want it presented as a modal bottom sheet. It owns the search query and
 * inline-expansion state. A blank [title] with no [confirmButton] renders no header, so the
 * host screen can supply its own.
 *
 * @param rowTestTag resolves a stable test tag for each row from its node identifier, so UI tests
 *   can find a row without matching its localized title. It is called for leaves, expandable
 *   parents and their children, and the tag goes on the row's clickable node. `null` leaves
 *   that row untagged. It is required here and comes before `modifier`, so a trailing lambda
 *   still goes to `confirmButton`; the overload without it tags no row.
 */
@Composable
public fun <ID : Any> SelectionListContent(
    title: String,
    nodes: List<SelectionListNode<ID>>,
    selectedIds: Set<ID>,
    onSelect: (ID) -> Unit,
    rowTestTag: (ID) -> String?,
    modifier: Modifier = Modifier,
    isSearchable: Boolean = false,
    searchPlaceholder: String = "",
    noResultsText: String = "",
    expandedDescription: String = "",
    collapsedDescription: String = "",
    confirmButton: (@Composable () -> Unit)? = null,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var expandedIds by remember {
        mutableStateOf(
            nodes
                .filter { parent -> parent.children.any { it.id in selectedIds } }
                .map { it.id }
                .toSet(),
        )
    }

    val isSearching = isSearchable && query.isNotBlank()
    val visibleNodes =
        remember(nodes, query, isSearchable) {
            filterSelectionListNodes(nodes, if (isSearchable) query else "")
        }

    Column(modifier = modifier.fillMaxWidth()) {
        SelectionListHeader(title = title, confirmButton = confirmButton)

        if (isSearchable) {
            SearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = searchPlaceholder,
                modifier =
                    Modifier.padding(
                        horizontal = AppTheme.spacing.x2,
                        vertical = AppTheme.spacing.x1,
                    ),
            )
        }

        LazyColumn(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
        ) {
            if (visibleNodes.isEmpty() && isSearching && noResultsText.isNotBlank()) {
                item {
                    Text(
                        text = noResultsText,
                        style = AppTheme.typography.bodyMedium,
                        color = AppTheme.colors.onSurfaceVariant,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(AppTheme.spacing.x3),
                    )
                }
            }

            items(visibleNodes, key = { it.id }) { node ->
                if (node.isLeaf) {
                    SelectionListRow(
                        title = node.title,
                        subtitle = node.subtitle,
                        leadingGlyph = node.leadingGlyph,
                        isSelected = node.id in selectedIds,
                        isIndented = false,
                        expanded = null,
                        onClick = { onSelect(node.id) },
                        testTag = rowTestTag(node.id),
                    )
                } else {
                    val expanded = isSearching || node.id in expandedIds
                    val childrenSummary =
                        remember(node, selectedIds) { selectedChildrenSummary(node, selectedIds) }
                    SelectionListRow(
                        title = node.title,
                        subtitle = childrenSummary ?: node.subtitle,
                        leadingGlyph = node.leadingGlyph,
                        isSelected = false,
                        isIndented = false,
                        expanded = expanded,
                        onClick = {
                            expandedIds =
                                if (node.id in expandedIds) expandedIds - node.id else expandedIds + node.id
                        },
                        expandedDescription = expandedDescription,
                        collapsedDescription = collapsedDescription,
                        testTag = rowTestTag(node.id),
                    )
                    AnimatedVisibility(
                        visible = expanded,
                        enter =
                            expandVertically(
                                animationSpec =
                                    spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow,
                                    ),
                            ),
                        exit =
                            shrinkVertically(
                                animationSpec =
                                    spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow,
                                    ),
                            ),
                    ) {
                        Column {
                            node.children.forEach { child ->
                                SelectionListRow(
                                    title = child.title,
                                    subtitle = child.subtitle,
                                    leadingGlyph = child.leadingGlyph,
                                    isSelected = child.id in selectedIds,
                                    isIndented = true,
                                    expanded = null,
                                    onClick = { onSelect(child.id) },
                                    testTag = rowTestTag(child.id),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * [SelectionListContent] with no row test tags. See the overload taking `rowTestTag` to tag each
 * row for UI tests; the parameters are otherwise the same.
 */
@Composable
public fun <ID : Any> SelectionListContent(
    title: String,
    nodes: List<SelectionListNode<ID>>,
    selectedIds: Set<ID>,
    onSelect: (ID) -> Unit,
    modifier: Modifier = Modifier,
    isSearchable: Boolean = false,
    searchPlaceholder: String = "",
    noResultsText: String = "",
    expandedDescription: String = "",
    collapsedDescription: String = "",
    confirmButton: (@Composable () -> Unit)? = null,
) {
    SelectionListContent(
        title = title,
        nodes = nodes,
        selectedIds = selectedIds,
        onSelect = onSelect,
        modifier = modifier,
        isSearchable = isSearchable,
        searchPlaceholder = searchPlaceholder,
        noResultsText = noResultsText,
        expandedDescription = expandedDescription,
        collapsedDescription = collapsedDescription,
        confirmButton = confirmButton,
        rowTestTag = { null },
    )
}

/** The list title, with an optional trailing confirm control. */
@Composable
private fun SelectionListHeader(
    title: String,
    confirmButton: (@Composable () -> Unit)?,
) {
    when {
        confirmButton != null ->
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AppTheme.spacing.x2, vertical = AppTheme.spacing.x1),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x1),
            ) {
                Text(
                    text = title,
                    style = AppTheme.typography.titleLarge,
                    color = AppTheme.colors.onSurface,
                    modifier =
                        Modifier
                            .weight(1f)
                            .semantics { heading() },
                )
                confirmButton()
            }
        // Blank title with no confirm control: render no header so the host screen
        // (e.g. an inline onboarding step) can supply its own.
        title.isNotBlank() ->
            Text(
                text = title,
                style = AppTheme.typography.titleLarge,
                color = AppTheme.colors.onSurface,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AppTheme.spacing.x2, vertical = AppTheme.spacing.x1)
                        .semantics { heading() },
            )
    }
}
