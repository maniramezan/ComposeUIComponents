package io.github.maniramezan.compose.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import io.github.maniramezan.compose.theme.AppTheme
import io.github.maniramezan.compose.utils.minimumTouchTarget
import io.github.maniramezan.compose.utils.minimumTouchTargetWidth

/**
 * Represents a single segment in [SegmentedContent].
 *
 * The [title] backs the default [DefaultSegmentTitle] label; custom title slots
 * are free to render anything (icons, badges, multi-line text) and may ignore
 * the title string entirely.
 *
 * @property testTag A stable test tag for the segment, so UI tests can find it without
 *   matching its localized title. It goes on the selectable slot, which carries the tab
 *   role and selected state. `null` (the default) leaves the slot with the component's
 *   own tag.
 */
@Immutable
public data class SegmentedItem
    @JvmOverloads
    constructor(
        public val title: String,
        public val testTag: String? = null,
    ) {
        @Deprecated("Use the copy with testTag.", level = DeprecationLevel.HIDDEN)
        public fun copy(title: String = this.title): SegmentedItem = SegmentedItem(title = title, testTag = testTag)
    }

/**
 * Visual style of the selection chrome shown on the active segment.
 */
public enum class SegmentSelectionIndicator {
    /** Filled pill behind the selected segment, on a tinted bar background. iOS-segmented feel. */
    Pill,

    /** Underline beneath the selected segment, Material-tab style. Bar background is transparent. */
    Underline,

    /** No chrome; styling is left entirely to the title slot. */
    None,
}

/**
 * Whether segments are evenly distributed when they fit on one row, or
 * always sized to their intrinsic width.
 */
public enum class SegmentFitMode {
    /** Distribute evenly when every padded title and minimum touch width fits its equal share. */
    EvenWhenFits,

    /** Always size segments to their intrinsic width. Scrolls horizontally when they overflow. */
    Intrinsic,
}

/**
 * Controls whether the segment bar expands to fill the available width or
 * wraps to the natural width of its segments.
 */
public enum class SegmentWidthMode {
    /** Expand to fill available width (default). */
    Fill,

    /** Wrap to the natural width of the segments; scrolls when they overflow. */
    Fit,
}

/**
 * Controls the vertical density (height) of the segment bar.
 */
public enum class SegmentDensity {
    /** Standard internal padding with a 48dp minimum touch target (default). */
    Regular,

    /**
     * Reduced internal padding matching a native compact segmented control.
     * Unlike [Regular], Compact does **not** enforce a 48dp minimum height —
     * the whole slot (highlight/underline, clickable area, and bar height)
     * shrinks together, with no floating gap between what's tappable and
     * what's drawn. Only use Compact where a shorter-than-48dp tap target is
     * acceptable (e.g. a dense secondary control with generous surrounding
     * spacing) — not as a primary, standalone navigation control.
     */
    Compact,
}

/**
 * A tab-style picker paired with a client-supplied content slot. Tapping a
 * segment swaps the content with a short crossfade. With [SegmentWidthMode.Fill]
 * and [SegmentFitMode.EvenWhenFits], segments share the width equally when each
 * share can accommodate its padded title and minimum touch width. Otherwise
 * segments use their natural widths and the bar scrolls horizontally as needed.
 * A soft edge fade appears on either side that has more content.
 *
 * This overload owns selection state. Use the hoisted overload when the
 * caller needs to drive selection externally.
 *
 * @param backgroundColor Color painted behind the segment row.
 * @param unselectedSegmentColor Color painted behind each unselected segment.
 *   Defaults to transparent so [backgroundColor] shows through.
 */
@Composable
public fun SegmentedContent(
    items: List<SegmentedItem>,
    modifier: Modifier = Modifier,
    initialSelectedIndex: Int = 0,
    indicator: SegmentSelectionIndicator = SegmentSelectionIndicator.Pill,
    fitMode: SegmentFitMode = SegmentFitMode.EvenWhenFits,
    widthMode: SegmentWidthMode = SegmentWidthMode.Fill,
    density: SegmentDensity = SegmentDensity.Regular,
    backgroundColor: Color = AppTheme.colors.surfaceVariant,
    unselectedSegmentColor: Color = Color.Transparent,
    onSelectionChanged: ((Int) -> Unit)? = null,
    segmentTitle: @Composable (index: Int, item: SegmentedItem, isSelected: Boolean) -> Unit =
        { _, item, isSelected -> DefaultSegmentTitle(item.title, isSelected, indicator) },
    segmentContent: @Composable (index: Int, item: SegmentedItem) -> Unit,
) {
    if (items.isEmpty()) return
    val clampedInitial = initialSelectedIndex.coerceIn(0, items.lastIndex)
    var selectedIndex by rememberSaveable { mutableIntStateOf(clampedInitial) }
    SegmentedContent(
        items = items,
        selectedIndex = selectedIndex,
        onSelectionChanged = { index ->
            selectedIndex = index
            onSelectionChanged?.invoke(index)
        },
        modifier = modifier,
        indicator = indicator,
        fitMode = fitMode,
        widthMode = widthMode,
        density = density,
        backgroundColor = backgroundColor,
        unselectedSegmentColor = unselectedSegmentColor,
        segmentTitle = segmentTitle,
        segmentContent = segmentContent,
    )
}

/**
 * State-hoisted overload of [SegmentedContent]. The caller drives selection
 * via [selectedIndex] and [onSelectionChanged].
 *
 * @param backgroundColor Color painted behind the segment row.
 * @param unselectedSegmentColor Color painted behind each unselected segment.
 *   Defaults to transparent so [backgroundColor] shows through.
 */
@Composable
public fun SegmentedContent(
    items: List<SegmentedItem>,
    selectedIndex: Int,
    onSelectionChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
    indicator: SegmentSelectionIndicator = SegmentSelectionIndicator.Pill,
    fitMode: SegmentFitMode = SegmentFitMode.EvenWhenFits,
    widthMode: SegmentWidthMode = SegmentWidthMode.Fill,
    density: SegmentDensity = SegmentDensity.Regular,
    backgroundColor: Color = AppTheme.colors.surfaceVariant,
    unselectedSegmentColor: Color = Color.Transparent,
    segmentTitle: @Composable (index: Int, item: SegmentedItem, isSelected: Boolean) -> Unit =
        { _, item, isSelected -> DefaultSegmentTitle(item.title, isSelected, indicator) },
    segmentContent: @Composable (index: Int, item: SegmentedItem) -> Unit,
) {
    if (items.isEmpty()) return
    val safeIndex = selectedIndex.coerceIn(0, items.lastIndex)

    val shortMillis = AppTheme.motion.shortMillis
    val fillModifier = if (widthMode == SegmentWidthMode.Fill) Modifier.fillMaxWidth() else Modifier
    Column(modifier = modifier.then(fillModifier)) {
        SegmentBar(
            items = items,
            selectedIndex = safeIndex,
            onSelectionChanged = onSelectionChanged,
            indicator = indicator,
            fitMode = fitMode,
            widthMode = widthMode,
            density = density,
            backgroundColor = backgroundColor,
            unselectedSegmentColor = unselectedSegmentColor,
            segmentTitle = segmentTitle,
        )
        AnimatedContent(
            targetState = safeIndex,
            transitionSpec = {
                fadeIn(animationSpec = tween(shortMillis)) togetherWith
                    fadeOut(animationSpec = tween(shortMillis))
            },
            label = "SegmentedContent",
            modifier = fillModifier,
        ) { idx ->
            segmentContent(idx, items[idx])
        }
    }
}

/**
 * Default rendering for a segment label. Color depends on selection and
 * [indicator] (the Pill indicator fills behind the title and needs onPrimary
 * contrast; other indicators leave the surface visible).
 */
@Composable
internal fun DefaultSegmentTitle(
    title: String,
    isSelected: Boolean,
    indicator: SegmentSelectionIndicator,
) {
    val selectedColor =
        if (indicator == SegmentSelectionIndicator.Pill) {
            AppTheme.colors.onPrimary
        } else {
            AppTheme.colors.primary
        }
    val color by animateColorAsState(
        targetValue = if (isSelected) selectedColor else AppTheme.colors.onSurfaceVariant,
        label = "segmentTitleColor",
    )
    Text(
        text = title,
        style = AppTheme.typography.labelLarge,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun SegmentBar(
    items: List<SegmentedItem>,
    selectedIndex: Int,
    onSelectionChanged: (Int) -> Unit,
    indicator: SegmentSelectionIndicator,
    fitMode: SegmentFitMode,
    widthMode: SegmentWidthMode,
    density: SegmentDensity,
    backgroundColor: Color,
    unselectedSegmentColor: Color,
    segmentTitle: @Composable (Int, SegmentedItem, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val itemSpacingPx = with(LocalDensity.current) { AppTheme.spacing.half.roundToPx() }
    val barShape =
        if (indicator == SegmentSelectionIndicator.Pill) AppTheme.shapes.pill else RectangleShape
    val barBg = backgroundColor
    val fillWidth = widthMode == SegmentWidthMode.Fill
    val outerModifier =
        if (fillWidth) Modifier.fillMaxWidth() else Modifier

    Box(
        modifier =
            modifier
                .then(outerModifier)
                .background(barBg, barShape)
                .clip(barShape),
    ) {
        SubcomposeLayout(modifier = Modifier.padding(AppTheme.spacing.half)) { constraints ->
            // Measure intrinsic title widths (with tap padding) to decide between
            // even distribution and horizontal scroll. This pass is never placed,
            // and its semantics are cleared so the throwaway titles don't appear
            // twice to accessibility services or UI tests.
            val intrinsicWidths =
                subcompose("intrinsic") {
                    items.forEachIndexed { i, item ->
                        Box(
                            modifier =
                                Modifier
                                    .clearAndSetSemantics {}
                                    .minimumTouchTargetWidth(minimumTouchTargetSize())
                                    .padding(
                                        horizontal = AppTheme.spacing.x2,
                                        vertical = AppTheme.spacing.x1,
                                    ),
                        ) {
                            segmentTitle(i, item, i == selectedIndex)
                        }
                    }
                }.map { it.measure(constraints.copy(minWidth = 0)).width }

            val (useEven, useScrollable) =
                segmentRowLayout(
                    intrinsicWidths = intrinsicWidths,
                    spacing = itemSpacingPx,
                    maxWidth = constraints.maxWidth,
                    fitMode = fitMode,
                    fillWidth = fillWidth,
                )

            val mainPlaceables =
                subcompose("main") {
                    when {
                        useEven ->
                            EvenSegmentRow(
                                items = items,
                                selectedIndex = selectedIndex,
                                onSelectionChanged = onSelectionChanged,
                                indicator = indicator,
                                density = density,
                                unselectedSegmentColor = unselectedSegmentColor,
                                segmentTitle = segmentTitle,
                            )
                        useScrollable ->
                            ScrollableSegmentRow(
                                items = items,
                                selectedIndex = selectedIndex,
                                onSelectionChanged = onSelectionChanged,
                                indicator = indicator,
                                density = density,
                                backgroundColor = backgroundColor,
                                unselectedSegmentColor = unselectedSegmentColor,
                                segmentTitle = segmentTitle,
                            )
                        else ->
                            IntrinsicSegmentRow(
                                items = items,
                                selectedIndex = selectedIndex,
                                onSelectionChanged = onSelectionChanged,
                                indicator = indicator,
                                density = density,
                                unselectedSegmentColor = unselectedSegmentColor,
                                segmentTitle = segmentTitle,
                            )
                    }
                }.map { it.measure(constraints) }

            val width =
                if (fillWidth) {
                    constraints.maxWidth
                } else {
                    val totalIntrinsic =
                        intrinsicWidths.sum() + itemSpacingPx * intrinsicWidths.lastIndex.coerceAtLeast(0)
                    totalIntrinsic.coerceIn(constraints.minWidth, constraints.maxWidth)
                }
            val height = mainPlaceables.maxOfOrNull { it.height } ?: 0
            layout(width, height) {
                mainPlaceables.forEach { it.placeRelative(0, 0) }
            }
        }
    }
}

/** Layout choices for a segment row. */
internal data class SegmentRowLayout(
    val useEven: Boolean,
    val useScrollable: Boolean,
)

/**
 * Picks the row layout from each segment's measured width, including title
 * padding and minimum touch width.
 *
 * Even distribution gives every segment the same share of the row, so it only fits when the
 * widest segment fits its share. When equal shares are too narrow, the scrollable
 * row can give each segment its natural width.
 */
internal fun segmentRowLayout(
    intrinsicWidths: List<Int>,
    spacing: Int,
    maxWidth: Int,
    fitMode: SegmentFitMode,
    fillWidth: Boolean,
): SegmentRowLayout {
    val gapCount = (intrinsicWidths.size - 1).coerceAtLeast(0)
    val totalSpacing = spacing * gapCount
    val fits = intrinsicWidths.sum() + totalSpacing <= maxWidth
    val evenFits = (intrinsicWidths.maxOrNull() ?: 0).toLong() * intrinsicWidths.size + totalSpacing <= maxWidth
    val useEven = fitMode == SegmentFitMode.EvenWhenFits && fillWidth && evenFits
    val useScrollable = !useEven && (fillWidth || !fits)
    return SegmentRowLayout(useEven = useEven, useScrollable = useScrollable)
}

@Composable
private fun EvenSegmentRow(
    items: List<SegmentedItem>,
    selectedIndex: Int,
    onSelectionChanged: (Int) -> Unit,
    indicator: SegmentSelectionIndicator,
    density: SegmentDensity,
    unselectedSegmentColor: Color,
    segmentTitle: @Composable (Int, SegmentedItem, Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.half),
    ) {
        items.forEachIndexed { i, item ->
            SegmentSlot(
                index = i,
                item = item,
                isSelected = i == selectedIndex,
                indicator = indicator,
                onClick = { onSelectionChanged(i) },
                density = density,
                unselectedSegmentColor = unselectedSegmentColor,
                segmentTitle = segmentTitle,
                fillVisualWidth = true,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun IntrinsicSegmentRow(
    items: List<SegmentedItem>,
    selectedIndex: Int,
    onSelectionChanged: (Int) -> Unit,
    indicator: SegmentSelectionIndicator,
    density: SegmentDensity,
    unselectedSegmentColor: Color,
    segmentTitle: @Composable (Int, SegmentedItem, Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.half),
    ) {
        items.forEachIndexed { i, item ->
            SegmentSlot(
                index = i,
                item = item,
                isSelected = i == selectedIndex,
                indicator = indicator,
                onClick = { onSelectionChanged(i) },
                density = density,
                unselectedSegmentColor = unselectedSegmentColor,
                segmentTitle = segmentTitle,
            )
        }
    }
}

@Composable
private fun ScrollableSegmentRow(
    items: List<SegmentedItem>,
    selectedIndex: Int,
    onSelectionChanged: (Int) -> Unit,
    indicator: SegmentSelectionIndicator,
    density: SegmentDensity,
    backgroundColor: Color,
    unselectedSegmentColor: Color,
    segmentTitle: @Composable (Int, SegmentedItem, Boolean) -> Unit,
) {
    val state = rememberLazyListState()
    // Leave a sliver of the adjacent segment visible when scrolling the
    // selection into view, so it stays obvious there's more to either side.
    // The negative offset positions the selected segment slightly after the
    // viewport start (peeking the previous one); it clamps naturally at the
    // first/last item, where the opposite neighbour peeks instead.
    val peekPx = with(LocalDensity.current) { AppTheme.spacing.x4.roundToPx() }
    LaunchedEffect(selectedIndex) {
        state.animateScrollToItem(selectedIndex, scrollOffset = -peekPx)
    }
    val showLeading by remember {
        derivedStateOf {
            state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 0
        }
    }
    val showTrailing by remember {
        derivedStateOf {
            val last = state.layoutInfo.visibleItemsInfo.lastOrNull()
            last != null &&
                (last.index < items.lastIndex || (last.offset + last.size) > state.layoutInfo.viewportEndOffset)
        }
    }
    val leadingAlpha by animateFloatAsState(if (showLeading) 1f else 0f, label = "leadingFade")
    val trailingAlpha by animateFloatAsState(if (showTrailing) 1f else 0f, label = "trailingFade")

    val fadeColor = backgroundColor
    val fadeWidthPx = with(LocalDensity.current) { AppTheme.spacing.x3.toPx() }
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    LazyRow(
        state = state,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.half),
        contentPadding = PaddingValues(horizontal = AppTheme.spacing.half),
        modifier =
            Modifier
                .fillMaxWidth()
                .selectableGroup()
                .edgeFade(
                    leadingAlpha = { leadingAlpha },
                    trailingAlpha = { trailingAlpha },
                    color = fadeColor,
                    fadeWidthPx = fadeWidthPx,
                    isRtl = isRtl,
                ),
    ) {
        itemsIndexed(items, key = { i, _ -> i }) { i, item ->
            SegmentSlot(
                index = i,
                item = item,
                isSelected = i == selectedIndex,
                indicator = indicator,
                onClick = { onSelectionChanged(i) },
                density = density,
                unselectedSegmentColor = unselectedSegmentColor,
                segmentTitle = segmentTitle,
            )
        }
    }
}

/**
 * Overlays a soft fade-to-[color] gradient on the leading and/or trailing edge,
 * painted within the element's own bounds so the fade always matches the row
 * height. [leadingAlpha] / [trailingAlpha] are layout-direction-aware; the draw
 * happens in raw left/right pixel space so the mapping is swapped under RTL.
 * The alphas are lambdas so the animated values are read in the draw phase and
 * the fade animation does not recompose the row every frame.
 */
private fun Modifier.edgeFade(
    leadingAlpha: () -> Float,
    trailingAlpha: () -> Float,
    color: Color,
    fadeWidthPx: Float,
    isRtl: Boolean,
): Modifier =
    drawWithContent {
        drawContent()
        val leftAlpha = if (isRtl) trailingAlpha() else leadingAlpha()
        val rightAlpha = if (isRtl) leadingAlpha() else trailingAlpha()
        val w = fadeWidthPx.coerceAtMost(size.width)
        if (leftAlpha > 0f) {
            drawRect(
                brush =
                    Brush.horizontalGradient(
                        colors = listOf(color, Color.Transparent),
                        startX = 0f,
                        endX = w,
                    ),
                size = Size(w, size.height),
                alpha = leftAlpha,
            )
        }
        if (rightAlpha > 0f) {
            drawRect(
                brush =
                    Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, color),
                        startX = size.width - w,
                        endX = size.width,
                    ),
                topLeft = Offset(size.width - w, 0f),
                size = Size(w, size.height),
                alpha = rightAlpha,
            )
        }
    }

/**
 * Test tag on each [SegmentSlot]'s single clickable/highlighted box, suffixed
 * with its index. There's only one box per slot (see [SegmentSlot]) — this
 * tag's bounds are both the tappable area and the drawn highlight.
 */
internal const val SEGMENT_SLOT_VISUAL_TEST_TAG = "segment-slot-visual"

@Composable
private fun SegmentSlot(
    index: Int,
    item: SegmentedItem,
    isSelected: Boolean,
    indicator: SegmentSelectionIndicator,
    onClick: () -> Unit,
    density: SegmentDensity,
    unselectedSegmentColor: Color,
    segmentTitle: @Composable (Int, SegmentedItem, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    fillVisualWidth: Boolean = false,
) {
    val segmentBg by animateColorAsState(
        targetValue =
            when {
                indicator == SegmentSelectionIndicator.Pill && isSelected -> AppTheme.colors.primary
                indicator != SegmentSelectionIndicator.None -> unselectedSegmentColor
                else -> Color.Transparent
            },
        label = "segmentBg",
    )
    val underlineColor by animateColorAsState(
        targetValue =
            if (indicator == SegmentSelectionIndicator.Underline && isSelected) {
                AppTheme.colors.primary
            } else {
                Color.Transparent
            },
        label = "segmentUnderline",
    )
    val slotShape =
        if (indicator == SegmentSelectionIndicator.Pill) AppTheme.shapes.pill else RectangleShape
    val titleVerticalPadding =
        if (density == SegmentDensity.Compact) AppTheme.spacing.half else AppTheme.spacing.x1
    val visualWidthModifier = if (fillVisualWidth) Modifier.fillMaxWidth() else Modifier
    // The clickable/highlighted area is a single box — never a smaller visual
    // box floating inside a larger invisible touch target — so highlighting a
    // segment always highlights the *whole* tappable slot, with no gap.
    // Regular hugs a full 48dp minimum (width + height); Compact only hugs
    // width (for horizontal tap comfort and to fill EvenSegmentRow slots) and
    // otherwise sizes to content + [titleVerticalPadding], so the whole slot
    // — bar height included — actually gets shorter, not just its padding.
    val slotSizeModifier =
        if (density == SegmentDensity.Compact) {
            visualWidthModifier.minimumTouchTargetWidth(minimumTouchTargetSize())
        } else {
            visualWidthModifier.minimumTouchTarget(minimumTouchTargetSize())
        }
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current
    val selectableModifier =
        Modifier.selectable(
            selected = isSelected,
            interactionSource = interactionSource,
            indication = null,
            role = Role.Tab,
            onClick = onClick,
        )

    Box(
        modifier =
            modifier
                .then(selectableModifier)
                .then(slotSizeModifier)
                .testTag(item.testTag ?: "$SEGMENT_SLOT_VISUAL_TEST_TAG-$index")
                .clip(slotShape)
                .background(segmentBg)
                .indication(interactionSource, indication)
                .padding(horizontal = AppTheme.spacing.x2, vertical = titleVerticalPadding),
        contentAlignment = Alignment.Center,
    ) {
        segmentTitle(index, item, isSelected)
        // Tab-style underline pinned to the bottom edge of the slot.
        // matchParentSize (not fillMaxWidth) because outside EvenSegmentRow this
        // Box's incoming constraints are unbounded (Intrinsic/Scrollable rows
        // don't stretch the slot) — fillMaxWidth would resolve to zero there.
        // matchParentSize instead tracks the slot's resolved size, which the
        // title content (the other child) already determines.
        if (indicator == SegmentSelectionIndicator.Underline) {
            Box(
                modifier = Modifier.matchParentSize(),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(AppTheme.stroke.thick)
                            .background(underlineColor),
                )
            }
        }
    }
}
