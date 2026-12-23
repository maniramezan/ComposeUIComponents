package io.github.maniramezan.compose.components

import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.maniramezan.compose.theme.AppTheme
import io.github.maniramezan.testcommons.compose.ThemedComposeRule
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
public class SegmentedContentInteractionTest {
    @get:Rule
    public val composeRule = ThemedComposeRule(theme = { content -> AppTheme(content = content) })

    private val items =
        listOf(
            SegmentedItem(title = "Overview"),
            SegmentedItem(title = "Activity"),
            SegmentedItem(title = "Settings"),
        )

    @Test
    public fun tappingSegmentInvokesCallbackWithItsIndex() {
        var lastIndex = -1
        composeRule.setContent {
            SegmentedContent(
                items = items,
                selectedIndex = 0,
                onSelectionChanged = { lastIndex = it },
            ) { _, item -> Text("${item.title} body") }
        }

        composeRule.onNodeWithText("Settings").performClick()

        composeRule.runOnIdle {
            assert(lastIndex == 2) { "Expected index 2, got $lastIndex" }
        }
    }

    @Test
    public fun segmentTestTagMarksTheSelectableSlot() {
        composeRule.setContent {
            var selected by remember { mutableIntStateOf(0) }
            SegmentedContent(
                items = items.mapIndexed { index, item -> if (index == 2) item.copy(testTag = "segment.settings") else item },
                selectedIndex = selected,
                onSelectionChanged = { selected = it },
            ) { _, item -> Text("${item.title} body") }
        }

        composeRule.onNodeWithTag("segment.settings").performClick().assertIsSelected()
        composeRule.onNodeWithText("Settings body").assertIsDisplayed()
        composeRule.onNodeWithTag("$SEGMENT_SLOT_VISUAL_TEST_TAG-2").assertDoesNotExist()
        composeRule.onNodeWithTag("$SEGMENT_SLOT_VISUAL_TEST_TAG-0").assertIsDisplayed()
    }

    @Test
    public fun selectingSegmentSwapsContent() {
        composeRule.setContent {
            var selected by remember { mutableIntStateOf(0) }
            SegmentedContent(
                items = items,
                selectedIndex = selected,
                onSelectionChanged = { selected = it },
            ) { _, item -> Text("${item.title} body") }
        }

        composeRule.onNodeWithText("Overview body").assertExists()

        composeRule.onNodeWithText("Activity").performClick()

        composeRule.onNodeWithText("Activity body").assertExists()
        composeRule.onNodeWithText("Overview body").assertDoesNotExist()
    }

    @Test
    public fun removingSelectedSegmentDuringCrossfadeKeepsContentInBounds() {
        var visibleItems by mutableStateOf(items)
        composeRule.setContent {
            SegmentedContent(items = visibleItems, selectedIndex = 2, onSelectionChanged = {}) { index, item ->
                Text("$index ${item.title} body")
            }
        }

        composeRule.onNodeWithText("2 Settings body").assertIsDisplayed()
        composeRule.runOnIdle { visibleItems = items.take(1) }
        composeRule.onNodeWithText("0 Overview body").assertIsDisplayed()
        composeRule.onNodeWithText("Overview").assertIsSelected()
    }

    @Test
    public fun selectedSegmentExposesSelectedState() {
        composeRule.setContent {
            SegmentedContent(
                items = items,
                selectedIndex = 1,
                onSelectionChanged = {},
            ) { _, item -> Text("${item.title} body") }
        }

        composeRule.onNodeWithText("Activity").assertIsSelected()
    }

    @Test
    public fun segmentsMeetMinimumTouchTargetHeight() {
        composeRule.setContent {
            SegmentedContent(
                items = items,
                selectedIndex = 0,
                onSelectionChanged = {},
            ) { _, item -> Text("${item.title} body") }
        }

        composeRule.onNodeWithText("Overview").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Settings").assertHeightIsAtLeast(48.dp)
    }

    @Test
    @Config(qualifiers = "w400dp-h640dp-xhdpi")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public fun unevenTitlesRenderWithoutEllipsisAtDoubleFontScale() {
        val longTitle = "Detailed settings"
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f)) {
                SegmentedContent(
                    items = listOf(SegmentedItem(longTitle), SegmentedItem("A"), SegmentedItem("B")),
                    modifier = Modifier.width(380.dp),
                ) { _, _ -> }
            }
        }

        val titleLayouts = mutableListOf<TextLayoutResult>()
        composeRule
            .onNode(
                hasText(longTitle) and hasAnyAncestor(hasTestTag("$SEGMENT_SLOT_VISUAL_TEST_TAG-0")),
                useUnmergedTree = true,
            ).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(titleLayouts) }
        assertFalse(titleLayouts.single().isLineEllipsized(0))
    }

    @Test
    public fun narrowSegmentRowPreservesMinimumTouchWidth() {
        composeRule.setContent {
            SegmentedContent(
                items = listOf(SegmentedItem("A"), SegmentedItem("B"), SegmentedItem("C")),
                modifier = Modifier.width(150.dp),
            ) { _, _ -> }
        }

        composeRule.onNodeWithTag("$SEGMENT_SLOT_VISUAL_TEST_TAG-0").assertWidthIsAtLeast(48.dp)
    }

    @Test
    public fun compactDensityPreservesMinimumTargetSize() {
        composeRule.setContent {
            SegmentedContent(
                items = items,
                density = SegmentDensity.Compact,
                widthMode = SegmentWidthMode.Fit,
            ) { _, _ -> }
        }

        composeRule.onNodeWithText("Overview").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
    }

    @Test
    @Config(qualifiers = "w400dp-h640dp-xhdpi")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public fun compactDensityIsNarrowerThanRegularInFitMode() {
        var density by mutableStateOf(SegmentDensity.Regular)
        composeRule.setContent {
            SegmentedContent(
                items = items,
                density = density,
                widthMode = SegmentWidthMode.Fit,
            ) { _, _ -> }
        }

        fun overviewWidth() = composeRule.onNodeWithText("Overview").getUnclippedBoundsInRoot().width
        val regularWidth = overviewWidth()
        density = SegmentDensity.Compact
        composeRule.waitForIdle()

        assertTrue(overviewWidth() < regularWidth)
    }

    @Test
    public fun highlightedAreaIsAlwaysExactlyTheClickableArea() {
        var density by mutableStateOf(SegmentDensity.Regular)
        composeRule.setContent {
            SegmentedContent(
                items = items,
                selectedIndex = 0,
                onSelectionChanged = {},
                density = density,
            ) { _, item -> Text("${item.title} body") }
        }

        for (nextDensity in SegmentDensity.entries) {
            density = nextDensity
            composeRule.waitForIdle()

            // The node carrying the highlight/underline test tag must be the *same* node
            // as the one carrying the click action -- never a smaller highlight floating
            // inside a separately-sized, larger tappable area (or vice versa). If they were
            // ever split into two boxes again, this combined matcher would find no node.
            composeRule
                .onNode(
                    hasTestTag("$SEGMENT_SLOT_VISUAL_TEST_TAG-0") and hasClickAction(),
                    useUnmergedTree = true,
                ).assertExists(
                    "Expected the highlighted box and the clickable area to be the exact " +
                        "same node for density=$nextDensity",
                )
        }
    }

    @Test
    public fun intrinsicFillDoesNotComposeDistantTitlesForMeasurement() {
        val manyItems = List(100) { SegmentedItem("Tab $it") }
        composeRule.setContent {
            SegmentedContent(
                items = manyItems,
                modifier = Modifier.width(200.dp),
                fitMode = SegmentFitMode.Intrinsic,
                segmentTitle = { index, item, _ ->
                    check(index != manyItems.lastIndex)
                    Text(item.title)
                },
            ) { _, _ -> }
        }

        composeRule.onNodeWithText("Tab 0").assertIsSelected()
    }

    @Test
    public fun selectedSegmentScrollsIntoViewWhenOverflowing() {
        val manyItems =
            listOf(
                SegmentedItem(title = "Overview"),
                SegmentedItem(title = "Activity"),
                SegmentedItem(title = "Settings"),
                SegmentedItem(title = "Notifications"),
                SegmentedItem(title = "Permissions"),
                SegmentedItem(title = "Integrations"),
                SegmentedItem(title = "Billing"),
            )
        composeRule.setContent {
            SegmentedContent(
                items = manyItems,
                selectedIndex = manyItems.lastIndex,
                onSelectionChanged = {},
                fitMode = SegmentFitMode.Intrinsic,
                modifier = Modifier.width(200.dp),
            ) { _, item -> Text("${item.title} body") }
        }

        // The initially-selected last segment must be scrolled into the viewport
        // (an off-screen LazyRow item would not be composed).
        composeRule.onNodeWithText("Billing").assertIsSelected()
    }

    @Test
    public fun selectingMiddleSegmentPeeksPreviousNeighbour() {
        val manyItems =
            listOf(
                SegmentedItem(title = "Overview"),
                SegmentedItem(title = "Activity"),
                SegmentedItem(title = "Settings"),
                SegmentedItem(title = "Notifications"),
                SegmentedItem(title = "Permissions"),
                SegmentedItem(title = "Integrations"),
                SegmentedItem(title = "Billing"),
            )
        composeRule.setContent {
            SegmentedContent(
                items = manyItems,
                selectedIndex = 3,
                onSelectionChanged = {},
                fitMode = SegmentFitMode.Intrinsic,
                modifier = Modifier.width(220.dp),
            ) { _, item -> Text("${item.title} body") }
        }

        // We scrolled far enough that the first segment is gone…
        composeRule.onNodeWithText("Overview").assertIsNotDisplayed()
        // …but the segment immediately before the selection still peeks in,
        // so the user can tell there's more to the left.
        composeRule.onNodeWithText("Settings").assertIsDisplayed()
    }
}
