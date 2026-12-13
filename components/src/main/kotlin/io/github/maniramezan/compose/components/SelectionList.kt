package io.github.maniramezan.compose.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * A themed selection list presented as a modal bottom sheet, with optional search and
 * inline two-level disclosure. This single-choice overload marks one row as selected;
 * see the [SelectionList] overload taking `selectedIds` for multiple choice.
 *
 * Rows come from a [SelectionListNode] tree: leaf nodes are selectable, while parent nodes
 * expand inline to reveal their children. Dismissal depends on [confirmButton]:
 * - **No [confirmButton]** (default): tapping an item reports it through [onSelect] **and**
 *   dismisses via [onDismissRequest]. Just update your selection in [onSelect].
 * - **With a [confirmButton]**: tapping items only updates the selection (the sheet stays
 *   open); dismissal happens when the confirm control is used.
 *
 * ```kotlin
 * if (showSheet) {
 *     SelectionList(
 *         title = "Category",
 *         nodes = nodes,
 *         selectedId = choice,
 *         isSearchable = true,
 *         onSelect = { choice = it },          // sheet dismisses automatically on tap
 *         onDismissRequest = { showSheet = false },
 *     )
 * }
 * ```
 *
 * @param selectedId identifier of the selected leaf or child, marked with a check; `null` for none.
 * @param onSelect invoked with the tapped leaf or child identifier; just update your selection — dismissal is handled per [confirmButton].
 * @param onDismissRequest invoked when the sheet is dismissed by scrim tap, drag, back, item tap (when there is no [confirmButton]), or the confirm control.
 * @param confirmButton optional slot for a confirm/close control shown at the trailing edge of the header — supply your own localized text button, icon, or image and wire its `onClick` (e.g. to [onDismissRequest]). When provided, item taps no longer dismiss; only the confirm control does.
 * @param expandedDescription localized state description for expanded parent rows (e.g. `"expanded"`). When blank, no custom state is announced.
 * @param collapsedDescription localized state description for collapsed parent rows (e.g. `"collapsed"`). When blank, no custom state is announced.
 * @param rowTestTag resolves a stable test tag for each row from its node identifier, so UI tests
 *   can find a row without matching its localized title. It is called for leaves, expandable
 *   parents and their children, and the tag goes on the row's clickable node. `null` leaves
 *   that row untagged. It is required here and comes before `modifier`, so a trailing lambda
 *   still goes to `confirmButton`; the overload without it tags no row.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun <ID : Any> SelectionList(
    title: String,
    nodes: List<SelectionListNode<ID>>,
    selectedId: ID?,
    onSelect: (ID) -> Unit,
    onDismissRequest: () -> Unit,
    rowTestTag: (ID) -> String?,
    modifier: Modifier = Modifier,
    isSearchable: Boolean = false,
    searchPlaceholder: String = "",
    noResultsText: String = "",
    expandedDescription: String = "",
    collapsedDescription: String = "",
    confirmButton: (@Composable () -> Unit)? = null,
) {
    SelectionList(
        title = title,
        nodes = nodes,
        selectedIds = selectedId?.let { setOf(it) } ?: emptySet(),
        // Without a confirm control, single choice dismisses on tap; with one, only the
        // confirm control dismisses so the user can revise the selection first.
        onSelect =
            if (confirmButton == null) {
                { id ->
                    onSelect(id)
                    onDismissRequest()
                }
            } else {
                onSelect
            },
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        isSearchable = isSearchable,
        searchPlaceholder = searchPlaceholder,
        noResultsText = noResultsText,
        expandedDescription = expandedDescription,
        collapsedDescription = collapsedDescription,
        confirmButton = confirmButton,
        rowTestTag = rowTestTag,
    )
}

/**
 * A themed selection list presented as a modal bottom sheet, with optional search and
 * inline two-level disclosure. This multiple-choice overload marks every row in
 * [selectedIds] as selected; see the [SelectionList] overload taking `selectedId` for
 * single choice.
 *
 * Rows come from a [SelectionListNode] tree: leaf nodes are selectable, while parent nodes
 * expand inline to reveal their children. The list reports taps through [onSelect] and
 * does not change the selection itself — toggle membership in your callback and keep the
 * sheet open. A collapsed parent lists its selected children as its subtitle, and the
 * parent that contains a selection starts expanded.
 *
 * ```kotlin
 * if (showSheet) {
 *     SelectionList(
 *         title = "Categories",
 *         nodes = nodes,
 *         selectedIds = choices,
 *         onSelect = { id -> choices = choices.toggling(id) },
 *         onDismissRequest = { showSheet = false },
 *         confirmButton = { TextButton(text = doneLabel, onClick = { showSheet = false }) },
 *     )
 * }
 * ```
 *
 * @param selectedIds identifiers of the selected leaves or children, each marked with a check.
 * @param onSelect invoked with the tapped leaf or child identifier; toggle membership yourself.
 * @param onDismissRequest invoked when the sheet is dismissed by scrim tap, drag, or back.
 * @param isSearchable when `true`, shows a search field that filters across both levels.
 * @param searchPlaceholder hint shown in the search field when it is empty; supply a localized string. Defaults to no hint.
 * @param noResultsText shown when a search matches nothing; supply a localized string. Defaults to no message.
 * @param expandedDescription localized state description for expanded parent rows (e.g. `"expanded"`). When blank, no custom state is announced.
 * @param collapsedDescription localized state description for collapsed parent rows (e.g. `"collapsed"`). When blank, no custom state is announced.
 * @param confirmButton optional slot for a confirm/close control shown at the trailing edge of the header — supply your own localized text button, icon, or image and wire its `onClick` (e.g. to [onDismissRequest]). Recommended for multiple choice, which does not dismiss on tap.
 * @param rowTestTag resolves a stable test tag for each row from its node identifier, so UI tests
 *   can find a row without matching its localized title. It is called for leaves, expandable
 *   parents and their children, and the tag goes on the row's clickable node. `null` leaves
 *   that row untagged. It is required here and comes before `modifier`, so a trailing lambda
 *   still goes to `confirmButton`; the overload without it tags no row.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun <ID : Any> SelectionList(
    title: String,
    nodes: List<SelectionListNode<ID>>,
    selectedIds: Set<ID>,
    onSelect: (ID) -> Unit,
    onDismissRequest: () -> Unit,
    rowTestTag: (ID) -> String?,
    modifier: Modifier = Modifier,
    isSearchable: Boolean = false,
    searchPlaceholder: String = "",
    noResultsText: String = "",
    expandedDescription: String = "",
    collapsedDescription: String = "",
    confirmButton: (@Composable () -> Unit)? = null,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        SelectionListContent(
            title = title,
            nodes = nodes,
            selectedIds = selectedIds,
            onSelect = onSelect,
            isSearchable = isSearchable,
            searchPlaceholder = searchPlaceholder,
            noResultsText = noResultsText,
            expandedDescription = expandedDescription,
            collapsedDescription = collapsedDescription,
            confirmButton = confirmButton,
            rowTestTag = rowTestTag,
            modifier = Modifier.weight(1f, fill = false),
        )
    }
}

/**
 * Single-choice [SelectionList] with no row test tags. See the overload taking `rowTestTag` to tag
 * each row for UI tests; the parameters are otherwise the same.
 */
@Composable
public fun <ID : Any> SelectionList(
    title: String,
    nodes: List<SelectionListNode<ID>>,
    selectedId: ID?,
    onSelect: (ID) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    isSearchable: Boolean = false,
    searchPlaceholder: String = "",
    noResultsText: String = "",
    expandedDescription: String = "",
    collapsedDescription: String = "",
    confirmButton: (@Composable () -> Unit)? = null,
) {
    SelectionList(
        title = title,
        nodes = nodes,
        selectedId = selectedId,
        onSelect = onSelect,
        onDismissRequest = onDismissRequest,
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

/**
 * Multiple-choice [SelectionList] with no row test tags. See the overload taking `rowTestTag` to
 * tag each row for UI tests; the parameters are otherwise the same.
 */
@Composable
public fun <ID : Any> SelectionList(
    title: String,
    nodes: List<SelectionListNode<ID>>,
    selectedIds: Set<ID>,
    onSelect: (ID) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    isSearchable: Boolean = false,
    searchPlaceholder: String = "",
    noResultsText: String = "",
    expandedDescription: String = "",
    collapsedDescription: String = "",
    confirmButton: (@Composable () -> Unit)? = null,
) {
    SelectionList(
        title = title,
        nodes = nodes,
        selectedIds = selectedIds,
        onSelect = onSelect,
        onDismissRequest = onDismissRequest,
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
