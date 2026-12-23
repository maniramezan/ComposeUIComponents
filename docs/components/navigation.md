# Navigation

Navigation components provide themed Material 3 wrappers for common app structure.

## Components

- `TopAppBar`
- `MediumTopAppBar`
- `LargeTopAppBar`
- `TabBar`
- `TabRow`
- `NavRail`
- `AdaptiveNavScaffold`
- `PaginatedContent`
- `SegmentedContent`
- `PageIndicator`

![Navigation components](https://maniramezan.github.io/ComposeUIComponents/images/screenshots/navigation-components.png)

## TabRow

Use `TabRow` for a fixed set of peer tabs when the caller renders the panel.
An empty list hides the row. If the list shrinks, the indicator and accessibility
selection use the nearest valid index. This does not trigger `onItemSelected`.
Clamp the index in the caller too before indexing the corresponding panels.

## TabBar

A bottom navigation bar for switching between top-level destinations. Selection is driven by
a caller-owned value (`selection`/`onSelectionChange`) rather than list position, so reordering
`items` never changes which destination is selected — closer to SwiftUI's `TabView(selection:)`
than a plain index.

```kotlin
AppTheme {
    TabBar(
        items = items, // List<TabBarItemData<Destination>>
        selection = selection,
        onSelectionChange = { selection = it },
    )
}
```

`TabBarItemData.icon` and `label` are full composable slots, not raw `ImageVector`/`String`
params, so badges, selected-icon swaps, or any custom rendering fall out of the slot API with
no extra parameters needed:

```kotlin
TabBarItemData(
    value = Destination.Home,
    icon = { Icon(Icons.Filled.Home, contentDescription = null) },
    label = { Text("Home") },
    badge = { Text("3") },
)
```

Use `arrangement = TabBarArrangement.Centered` to group destinations in the horizontal center
of the bar (sized to content) instead of the default `EqualWeight` (every destination fills
equal width — the common 3–5 destination case).

For full control over individual items — e.g. per-item composition a plain data model can't
express — use the primitive overload with `TabBarItem` calls inside `content`:

```kotlin
TabBar {
    TabBarItem(value = Destination.Home, selection = selection, onSelectionChange = { selection = it }, icon = { ... })
    TabBarItem(value = Destination.Account, selection = selection, onSelectionChange = { selection = it }, icon = { ... })
}
```

The sample browser includes a standalone `TabBarItem` page so the primitive slot API can be
exercised independently from the data-driven `TabBar` wrapper.

### Scroll-to-hide

Pass a `scrollBehavior` (from `rememberTabBarScrollBehavior()`) to have the bar hide itself as
the caller's scrollable content scrolls down, and reappear on scroll up. Attach the same
behavior's `nestedScrollConnection` to that scrollable content:

```kotlin
val scrollBehavior = rememberTabBarScrollBehavior()

LazyColumn(modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)) { ... }

TabBar(
    items = items,
    selection = selection,
    onSelectionChange = { selection = it },
    scrollBehavior = scrollBehavior,
)
```

When a scroll or fling ends with the bar partly hidden, it settles to whichever of fully shown
or fully hidden is closer, so it never rests half-visible. The bar reads the scroll offset in
its layout phase, so hiding it re-lays out the bar without recomposing its items.

## NavRail / AdaptiveNavScaffold

`NavRail` and `AdaptiveNavScaffold` share `TabBarItemData`/`TabBarItemColors` with `TabBar`, so
a rail and a bar built from the same `items` stay visually consistent. `AdaptiveNavScaffold`
shows a `TabBar` on compact screens (< 600 dp wide) and a `NavRail` on medium/expanded screens;
`scrollBehavior` only applies to the compact-width `TabBar` — the rail stays persistent.

```kotlin
AppTheme {
    AdaptiveNavScaffold(
        items = items,
        selection = selection,
        onSelectionChange = { selection = it },
        topBar = { TopAppBar(title = "Dashboard") },
    ) { innerPadding ->
        // Your screen content here
    }
}
```

Navigation state is owned by the caller. Pass callbacks instead of navigation controllers to keep components reusable.


## PaginatedContent

A horizontally-paged container with a clickable title row and optional page indicator. Similar to Play Store app sections.

```kotlin
AppTheme {
    PaginatedContent(
        pages = listOf(
            PaginationPage(title = "Popular"),
            PaginationPage(title = "New"),
            PaginationPage(title = "Top Rated"),
        ),
    ) { pageIndex, page ->
        // Your page content here
        Text(text = page.title)
    }
}
```

Custom title slots are supported via the `pageTitle` parameter. For external page control, pass a caller-owned `PagerState`.

When supplying a `PagerState`, use `rememberPagerState(pageCount = { pages.size })`
so the pager tracks list changes. A custom `pageTitle` can emit no content to
hide the title. Group multiple elements in a row or column to arrange them.

If the initial page is still idle and has a next page after a short delay, `PaginatedContent` plays a brief peek-and-return animation to signal that the content is horizontally scrollable. Suppress it with `showScrollHint = false` when scrollability is already obvious:

```kotlin
PaginatedContent(
    pages = pages,
    showScrollHint = false,
) { _, page ->
    Text(text = page.title)
}
```

Inactive page titles are dimmed using the theme `outline` color to match the de-emphasis level of the dot indicators, and the title row mirrors correctly under right-to-left layout direction.

## SegmentedContent

A tap-driven segmented picker paired with a client-supplied content slot. Tapping a segment crossfades to that segment's content.

In the default fill-width mode, `SegmentFitMode.EvenWhenFits` gives each segment an equal share when every share can hold the padded title and minimum touch width. If any share is too narrow, the bar sizes each segment to its content and scrolls horizontally as needed. A soft edge fade shows where more segments are available, and scrolling the selection into view leaves part of a neighboring segment visible when space allows.

Reach for `SegmentedContent` when selection should be discrete and tap-driven (settings sections, filter modes). Reach for `PaginatedContent` when the user should be able to swipe between full-width pages of content.

State-managed overload (the component owns the selection):

```kotlin
AppTheme {
    SegmentedContent(
        items = listOf(
            SegmentedItem(title = "Overview"),
            SegmentedItem(title = "Activity"),
            SegmentedItem(title = "Settings"),
        ),
    ) { _, item ->
        Text(text = "${item.title} content")
    }
}
```

State-hoisted overload with a custom title slot:

```kotlin
var selectedIndex by remember { mutableIntStateOf(0) }
SegmentedContent(
    items = items,
    selectedIndex = selectedIndex,
    onSelectionChanged = { selectedIndex = it },
    indicator = SegmentSelectionIndicator.Underline,
    fitMode = SegmentFitMode.Intrinsic,
    segmentTitle = { _, item, isSelected -> SectionTitle(item, isSelected) },
) { _, item ->
    SectionContent(item)
}
```

Use `SegmentSelectionIndicator` to choose between `Pill` (filled background, iOS-segmented feel), `Underline` (Material-tab feel), or `None` (style entirely through the title slot). Use `SegmentFitMode.EvenWhenFits` for distribute-evenly-or-scroll behavior, or `SegmentFitMode.Intrinsic` to always size segments to their content.

For long lists, pair `SegmentFitMode.Intrinsic` with `SegmentWidthMode.Fill`.
This lets the lazy row compose titles on demand. Other modes measure all titles
to decide how much space the row needs, so keep custom titles free of side effects.

Both densities keep a 48dp minimum touch target. Choose `SegmentDensity.Compact`
to reduce label padding when space is tight.

The underline expands from the center on selection and contracts on deselection.
The indicator, default label and panel fade use `AppTheme.motion.shortMillis`.
Selection follows the index. When the list shrinks, the displayed index is
clamped and removed panels are skipped during the transition.

Set `SegmentedItem.testTag` to give a segment a stable test tag, so UI tests can select a segment without matching its localized title. The tag goes on the selectable slot, which carries the tab role and selected state.

## PageIndicator

Use [PageIndicator](page-indicator.md) for standalone page position dots or bind it to a
`PagerState`. It also supplies the `Dots` footer in `PaginatedContent`.
