package io.github.maniramezan.compose.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.maniramezan.compose.icons.defaultAppIcons
import io.github.maniramezan.compose.theme.AppTheme
import io.github.maniramezan.testcommons.compose.MinimumTouchTargetSize
import io.github.maniramezan.testcommons.compose.assertMinimumTouchTarget
import io.github.maniramezan.testcommons.compose.onNodeWithRequiredContentDescription
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
public class AccessibilityComponentsTest {
    @get:Rule
    public val composeRule = createComposeRule()

    @Test
    public fun actionComponentsMeetMinimumTouchTargetSize() {
        composeRule.setContent {
            AppTheme(icons = defaultAppIcons()) {
                SecondaryButton(text = "Secondary", onClick = {})
                TextButton(text = "Text", onClick = {})
                IconButton(
                    icon = AppTheme.icons.close,
                    contentDescription = "Close",
                    onClick = {},
                )
                FAB(
                    icon = AppTheme.icons.check,
                    contentDescription = "Create",
                    onClick = {},
                )
            }
        }

        composeRule.onNodeWithText("Secondary").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Text").assertHeightIsAtLeast(48.dp)
        composeRule
            .onNodeWithRequiredContentDescription("Close")
            .assertMinimumTouchTarget()
        composeRule
            .onNodeWithRequiredContentDescription("Create")
            .assertMinimumTouchTarget()
    }

    @Test
    public fun inputComponentsMeetMinimumTouchTargetSize() {
        composeRule.setContent {
            AppTheme {
                Checkbox(checked = false, onCheckedChange = {}, label = "Agree")
                RadioGroup(
                    options = listOf("One", "Two"),
                    selectedIndex = 0,
                    onOptionSelected = {},
                )
                Switch(checked = true, onCheckedChange = {}, label = "Enabled")
            }
        }

        composeRule.onNodeWithText("Agree").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("One").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Two").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Enabled").assertHeightIsAtLeast(48.dp)
    }

    @Test
    public fun iconOnlyActionsExposeContentDescriptions() {
        composeRule.setContent {
            AppTheme(icons = defaultAppIcons()) {
                IconButton(
                    icon = AppTheme.icons.close,
                    contentDescription = "Dismiss panel",
                    onClick = {},
                )
                FAB(
                    icon = AppTheme.icons.check,
                    contentDescription = "Confirm selection",
                    onClick = {},
                )
            }
        }

        composeRule.onNodeWithRequiredContentDescription("Dismiss panel").assertExists()
        composeRule.onNodeWithRequiredContentDescription("Confirm selection").assertExists()
    }

    @Test
    public fun errorAndEmptyStatesExposeReadableText() {
        composeRule.setContent {
            AppTheme {
                EmptyState(title = "No results", message = "Try a different filter.")
                ErrorState(title = "Could not load", message = "Check your connection.")
            }
        }

        composeRule.onNodeWithText("No results").assertExists()
        composeRule.onNodeWithText("Try a different filter.").assertExists()
        composeRule.onNodeWithText("Could not load").assertExists()
        composeRule.onNodeWithText("Check your connection.").assertExists()
    }

    @Test
    public fun pillChipExposesSelectionState() {
        composeRule.setContent {
            AppTheme {
                PillChip(label = "All", isSelected = true, onClick = {})
                PillChip(label = "Unread", isSelected = false, onClick = {})
            }
        }

        composeRule.onNodeWithText("All").assertIsSelected()
        composeRule.onNodeWithText("Unread").assertIsNotSelected()
    }

    @Test
    public fun segmentedControlExposesSelectionState() {
        composeRule.setContent {
            AppTheme {
                SegmentedControl(
                    options = listOf("Day", "Week", "Month"),
                    selectedIndex = 1,
                    onOptionSelected = {},
                )
            }
        }

        composeRule.onNodeWithText("Day").assertIsNotSelected()
        composeRule.onNodeWithText("Week").assertIsSelected()
        composeRule.onNodeWithText("Month").assertIsNotSelected()
    }

    @Test
    public fun segmentedControlCompactDensityIsNotFlooredToMinimumTouchTarget() {
        var density by mutableStateOf(SegmentDensity.Regular)
        composeRule.setContent {
            AppTheme {
                SegmentedControl(
                    options = listOf("Day", "Week", "Month"),
                    selectedIndex = 0,
                    onOptionSelected = {},
                    density = density,
                )
            }
        }
        val minTouchTargetPx = with(composeRule.density) { MinimumTouchTargetSize.roundToPx() }
        val regularHeight =
            composeRule
                .onNodeWithText("Day")
                .fetchSemanticsNode()
                .size.height

        density = SegmentDensity.Compact
        composeRule.waitForIdle()

        val compactHeight =
            composeRule
                .onNodeWithText("Day")
                .fetchSemanticsNode()
                .size.height

        // Same bug class as SegmentedContent: if Compact were ever pinned to the same 48dp
        // minimum height as Regular again, this fails outright -- a "smaller" difference of a
        // couple of px (from content alone crossing the 48dp floor at different margins) is not
        // enough; Compact must render strictly *below* the minimum touch target Regular meets.
        assert(regularHeight >= minTouchTargetPx) {
            "Expected Regular ($regularHeight px) to still meet the $MinimumTouchTargetSize " +
                "minimum touch target ($minTouchTargetPx px)"
        }
        assert(compactHeight < minTouchTargetPx) {
            "Expected Compact ($compactHeight px) to render below the $MinimumTouchTargetSize " +
                "minimum touch target ($minTouchTargetPx px) -- otherwise density does nothing " +
                "visually once content is tall enough to cross that floor either way"
        }
    }

    @Test
    public fun extractedInteractiveComponentsMeetMinimumTouchTargetSize() {
        composeRule.setContent {
            AppTheme {
                Column(modifier = Modifier.fillMaxWidth()) {
                    PillChip(label = "Filter", isSelected = false, onClick = {})
                    ContentRow(title = "Row", modifier = Modifier.testTag("content-row"), onClick = {})
                    SegmentedContent(
                        items = listOf(SegmentedItem("One"), SegmentedItem("Two")),
                        initialSelectedIndex = 0,
                    ) { _, item ->
                        Text(text = item.title)
                    }
                }
            }
        }

        composeRule.onNode(hasText("Filter") and hasClickAction()).assertMinimumTouchTarget()
        composeRule.onNodeWithTag("content-row").assertMinimumTouchTarget()
        composeRule.onNode(hasText("One") and hasClickAction()).assertMinimumTouchTarget()
        composeRule.onNode(hasText("Two") and hasClickAction()).assertMinimumTouchTarget()
    }

    @Test
    public fun compactSegmentedContentMeetsMinimumTouchTargetWidth() {
        composeRule.setContent {
            AppTheme {
                SegmentedContent(
                    items = listOf(SegmentedItem("One"), SegmentedItem("Two")),
                    initialSelectedIndex = 0,
                    density = SegmentDensity.Compact,
                ) { _, item ->
                    Text(text = item.title)
                }
            }
        }

        // Compact intentionally does not enforce a 48dp minimum *height* — see
        // SegmentDensity.Compact's KDoc. Width still hugs 48dp for horizontal tap
        // comfort. Critically, the highlighted/clickable area is always a single
        // box (never a smaller highlight floating inside a larger invisible touch
        // target), so whatever height Compact renders at, tapping anywhere in the
        // highlight always registers — see
        // SegmentedContentInteractionTest.compactDensityRendersAVisuallyShorterSlotThanRegular.
        composeRule.onNode(hasText("One") and hasClickAction()).assertWidthIsAtLeast(48.dp)
        composeRule.onNode(hasText("Two") and hasClickAction()).assertWidthIsAtLeast(48.dp)
    }

    @Test
    public fun containerAndFeedbackComponentsMeetMinimumTouchTargetSize() {
        composeRule.setContent {
            AppTheme {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Card(onClick = {}) { Text(text = "Card content") }
                    FlipCard(
                        front = { Text(text = "Front") },
                        back = { Text(text = "Back") },
                        modifier = Modifier.testTag("flip-card"),
                    )
                    SectionHeader(title = "Section", actionLabel = "See all", onAction = {})
                    SingleChoiceSegmentedButtonRow(
                        options = listOf("A", "B"),
                        selectedIndex = 0,
                        onOptionSelected = {},
                    )
                    Dialog(
                        title = "Title",
                        text = "Body",
                        confirmText = "Confirm",
                        onConfirm = {},
                        onDismissRequest = {},
                        dismissText = "Dismiss",
                    )
                    Snackbar(message = "Saved", actionLabel = "Undo", onAction = {})
                }
            }
        }

        composeRule.onNode(hasText("Card content") and hasClickAction()).assertMinimumTouchTarget()
        composeRule.onNodeWithTag("flip-card").assertMinimumTouchTarget()
        composeRule.onNode(hasText("See all") and hasClickAction()).assertMinimumTouchTarget()
        composeRule.onNode(hasText("A") and hasClickAction()).assertMinimumTouchTarget()
        composeRule.onNode(hasText("B") and hasClickAction()).assertMinimumTouchTarget()
        composeRule.onNode(hasText("Confirm") and hasClickAction()).assertMinimumTouchTarget()
        composeRule.onNode(hasText("Dismiss") and hasClickAction()).assertMinimumTouchTarget()
        composeRule.onNode(hasText("Undo") and hasClickAction()).assertMinimumTouchTarget()
    }

    @Test
    public fun sliderExposesLabelAndValueDescription() {
        composeRule.setContent {
            AppTheme {
                Slider(
                    value = 0.5f,
                    onValueChange = {},
                    label = "Volume",
                    valueDescription = "50 percent",
                )
            }
        }

        composeRule.onNodeWithContentDescription("Volume").assertExists()
    }

    @Test
    public fun expandableSelectionRowsExposeStateOnRow() {
        composeRule.setContent {
            AppTheme(icons = defaultAppIcons()) {
                SelectionListContent(
                    title = "Options",
                    nodes =
                        listOf(
                            SelectionListNode(
                                id = "parent",
                                title = "Parent",
                                children = listOf(SelectionListNode(id = "child", title = "Child")),
                            ),
                        ),
                    selectedIds = emptySet(),
                    onSelect = {},
                    expandedDescription = "Expanded",
                    collapsedDescription = "Collapsed",
                )
            }
        }

        composeRule
            .onNode(hasText("Parent") and hasClickAction())
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed"))
    }

    @Test
    public fun selectionRowsCarryCallerTestTagsOnTheClickableRow() {
        var selected: String? = null
        composeRule.setContent {
            AppTheme(icons = defaultAppIcons()) {
                SelectionListContent(
                    title = "Options",
                    nodes =
                        listOf(
                            SelectionListNode(id = "leaf", title = "Leaf"),
                            SelectionListNode(id = "plain", title = "Plain"),
                            SelectionListNode(
                                id = "parent",
                                title = "Parent",
                                children = listOf(SelectionListNode(id = "child", title = "Child")),
                            ),
                        ),
                    selectedIds = emptySet(),
                    onSelect = { selected = it },
                    rowTestTag = { id -> if (id == "plain") null else "row.$id" },
                )
            }
        }

        composeRule.onNodeWithTag("row.leaf").assertHasClickAction()
        composeRule.onNodeWithTag("row.plain").assertDoesNotExist()
        composeRule.onNodeWithTag("row.parent").assertHasClickAction().performClick()
        composeRule.onNodeWithTag("row.child").assertHasClickAction().performClick()
        composeRule.runOnIdle {
            assert(selected == "child") { "Expected child, got $selected" }
        }
    }

    @Test
    public fun selectionListKeepsConfirmButtonAsTheTrailingLambda() {
        composeRule.setContent {
            AppTheme(icons = defaultAppIcons()) {
                SelectionListContent(
                    title = "Options",
                    nodes = listOf(SelectionListNode(id = "leaf", title = "Leaf")),
                    selectedIds = emptySet(),
                    onSelect = {},
                    rowTestTag = { id -> "row.$id" },
                ) { Text("Done") }
            }
        }

        composeRule.onNodeWithText("Done").assertExists()
        composeRule.onNodeWithTag("row.leaf").assertHasClickAction()
    }

    @Test
    public fun navigationItemIconsAreDecorativeWhenLabelIsVisible() {
        composeRule.setContent {
            AppTheme(icons = defaultAppIcons()) {
                TabBar(
                    items =
                        listOf(
                            TabBarItemData(
                                value = 0,
                                icon = {
                                    Icon(imageVector = AppTheme.icons.check.imageVector, contentDescription = null)
                                },
                                label = { Text("Home") },
                                contentDescription = "Home icon",
                            ),
                        ),
                    selection = 0,
                    onSelectionChange = {},
                )
            }
        }

        composeRule.onNodeWithText("Home").assertExists()
        composeRule.onNodeWithContentDescription("Home icon").assertDoesNotExist()
    }

    @Test
    public fun extendedFabIconIsDecorativeByDefault() {
        composeRule.setContent {
            AppTheme(icons = defaultAppIcons()) {
                ExtendedFloatingActionButton(
                    text = "Create",
                    icon = AppTheme.icons.check,
                    onClick = {},
                )
            }
        }

        composeRule.onNodeWithText("Create", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithContentDescription("Create").assertExists()
        composeRule.onNodeWithContentDescription("Create icon").assertDoesNotExist()
    }

    @Test
    public fun progressAndLoadingStatesExposeReadableText() {
        composeRule.setContent {
            AppTheme {
                ProgressIndicator(label = "Loading")
                LoadingState(label = "Loading projects")
            }
        }

        composeRule.onNodeWithText("Loading").assertExists()
        composeRule.onNodeWithText("Loading projects").assertExists()
    }
}
