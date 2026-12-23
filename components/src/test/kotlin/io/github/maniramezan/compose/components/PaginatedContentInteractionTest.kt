package io.github.maniramezan.compose.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.maniramezan.compose.theme.AppMotion
import io.github.maniramezan.compose.theme.AppTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
public class PaginatedContentInteractionTest {
    @get:Rule
    public val composeRule = createComposeRule()

    @Test
    public fun shrinkingPagesKeepsTitlesAndProgressDescriptionsInBounds() {
        var count by mutableIntStateOf(4)
        composeRule.setContent {
            AppTheme {
                PaginatedContent(
                    pages = List(count) { PaginationPage("Page $it") },
                    initialPage = 3,
                    modifier = Modifier.height(240.dp),
                    showScrollHint = false,
                    footerStyle = PageFooterStyle.Progress,
                    pagePositionDescription = { index, total ->
                        check(index in 0 until total)
                        "${index + 1} of $total"
                    },
                ) { index, _ -> Text("Body $index") }
            }
        }

        composeRule.onNodeWithText("Body 3").assertIsDisplayed()
        composeRule.runOnIdle { count = 2 }
        composeRule.onNodeWithText("Body 1").assertIsDisplayed()
        composeRule.onNodeWithText("Page 1").assertIsDisplayed()
    }

    @Test
    public fun emptyTitleSlotLeavesThePageVisible() {
        composeRule.setContent {
            AppTheme {
                PaginatedContent(
                    pages = listOf(PaginationPage("First")),
                    modifier = Modifier.height(240.dp),
                    pageTitle = { _, _, _ -> },
                ) { _, page -> Text(page.title) }
            }
        }

        composeRule.onNodeWithText("First").assertIsDisplayed()
    }

    @Test
    public fun callbackReplacementDoesNotRepeatTheCurrentPageAndUsesTheLatestCallback() {
        var revision by mutableIntStateOf(0)
        val events = mutableListOf<String>()
        lateinit var pagerState: PagerState
        lateinit var scope: CoroutineScope
        composeRule.setContent {
            AppTheme {
                val currentRevision = revision
                pagerState = rememberPagerState(pageCount = { 2 })
                scope = rememberCoroutineScope()
                PaginatedContent(
                    pages = listOf(PaginationPage("First"), PaginationPage("Second")),
                    pagerState = pagerState,
                    modifier = Modifier.height(240.dp),
                    showScrollHint = false,
                    onPageChanged = { events += "$currentRevision:$it" },
                ) { _, page -> Text(page.title) }
            }
        }

        composeRule.runOnIdle { assertThat(events).containsExactly("0:0") }
        composeRule.runOnIdle { revision = 1 }
        composeRule.runOnIdle { assertThat(events).containsExactly("0:0") }
        composeRule.runOnIdle { scope.launch { pagerState.scrollToPage(1) } }
        composeRule.runOnIdle { assertThat(events).containsExactly("0:0", "1:1").inOrder() }
    }

    @Test
    public fun unidirectionalOnlySwipesForwardInLtr() {
        assertForwardOnlySwipes(LayoutDirection.Ltr, forward = { swipeLeft() }, backward = { swipeRight() })
    }

    @Test
    public fun unidirectionalOnlySwipesForwardInRtl() {
        assertForwardOnlySwipes(LayoutDirection.Rtl, forward = { swipeRight() }, backward = { swipeLeft() })
    }

    @Test
    public fun zeroLongDurationSkipsTheScrollHint() {
        val pagerState = setHintContent(motion = { AppMotion.default().copy(longMillis = 0) })

        repeat(100) {
            composeRule.mainClock.advanceTimeBy(20L)
            composeRule.runOnIdle { assertThat(pagerState().currentPageOffsetFraction).isEqualTo(0f) }
        }
    }

    @Test
    public fun pagesArrivingAfterTheDelayStillGetTheHint() {
        var count by mutableIntStateOf(1)
        lateinit var pagerState: PagerState
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            AppTheme {
                pagerState = rememberPagerState(pageCount = { count })
                PaginatedContent(
                    pages = List(count) { PaginationPage("Page $it") },
                    pagerState = pagerState,
                    modifier = Modifier.height(240.dp),
                ) { index, _ -> Box(Modifier.fillMaxSize()) { Text("Body $index") } }
            }
        }

        composeRule.mainClock.advanceTimeBy(2_000L)
        changeState { count = 3 }
        advanceIntoPeek { pagerState }
    }

    @Test
    public fun swipingDuringTheHintDelaySuppressesThePeek() {
        val pagerState = setHintContent()

        composeRule.mainClock.advanceTimeBy(100L)
        composeRule.onNodeWithTag("pager").performTouchInput { swipeLeft(durationMillis = 100L) }

        repeat(100) { composeRule.mainClock.advanceTimeBy(20L) }
        composeRule.runOnIdle {
            assertThat(pagerState().settledPage).isEqualTo(1)
            assertThat(pagerState().currentPageOffsetFraction).isEqualTo(0f)
        }
    }

    @Test
    public fun motionChangeAfterTheHintDoesNotReplayIt() {
        var motion by mutableStateOf(AppMotion.default())
        val pagerState = setHintContent(motion = { motion })

        composeRule.mainClock.advanceTimeBy(2_000L)
        composeRule.runOnIdle { assertThat(pagerState().currentPageOffsetFraction).isEqualTo(0f) }
        changeState { motion = motion.copy(longMillis = motion.longMillis + 100) }

        repeat(100) {
            composeRule.mainClock.advanceTimeBy(20L)
            composeRule.runOnIdle { assertThat(pagerState().currentPageOffsetFraction).isEqualTo(0f) }
        }
    }

    @Test
    public fun disablingTheHintMidPeekSettlesOnTheInitialPage() {
        var showScrollHint by mutableStateOf(true)
        val pagerState = setHintContent(showScrollHint = { showScrollHint })

        advanceIntoPeek(pagerState)
        changeState { showScrollHint = false }

        assertSettledOnFirstPage(pagerState)
    }

    @Test
    public fun removingTheLongDurationMidPeekSettlesOnTheInitialPage() {
        var motion by mutableStateOf(AppMotion.default())
        val pagerState = setHintContent(motion = { motion })

        advanceIntoPeek(pagerState)
        changeState { motion = motion.copy(longMillis = 0) }

        assertSettledOnFirstPage(pagerState)
    }

    @Test
    public fun disablingTheHintDoesNotOverrideADragThatInterruptedThePeek() {
        var showScrollHint by mutableStateOf(true)
        val pagerState = setHintContent(showScrollHint = { showScrollHint })

        advanceIntoPeek(pagerState)
        composeRule.onNodeWithTag("pager").performTouchInput {
            down(center)
            moveBy(Offset(-width * 0.3f, 0f))
        }
        composeRule.mainClock.advanceTimeByFrame()
        val draggedOffset = pagerState().currentPageOffsetFraction
        changeState { showScrollHint = false }
        repeat(5) { composeRule.mainClock.advanceTimeByFrame() }

        composeRule.runOnIdle {
            assertThat(draggedOffset).isNotEqualTo(0f)
            assertThat(pagerState().currentPageOffsetFraction).isEqualTo(draggedOffset)
        }
        composeRule.onNodeWithTag("pager").performTouchInput { up() }
    }

    private fun assertForwardOnlySwipes(
        layoutDirection: LayoutDirection,
        forward: TouchInjectionScope.() -> Unit,
        backward: TouchInjectionScope.() -> Unit,
    ) {
        lateinit var pagerState: PagerState
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                AppTheme {
                    pagerState = rememberPagerState(pageCount = { 3 })
                    PaginatedContent(
                        pages = List(3) { PaginationPage("Page $it") },
                        pagerState = pagerState,
                        modifier = Modifier.height(240.dp).testTag("pager"),
                        direction = PageDirection.Unidirectional,
                        showScrollHint = false,
                    ) { index, _ -> Box(Modifier.fillMaxSize()) { Text("Body $index") } }
                }
            }
        }

        composeRule.onNodeWithTag("pager").performTouchInput(forward)
        composeRule.runOnIdle { assertThat(pagerState.settledPage).isEqualTo(1) }
        composeRule.onNodeWithTag("pager").performTouchInput(backward)
        composeRule.runOnIdle { assertThat(pagerState.settledPage).isEqualTo(1) }
    }

    private fun setHintContent(
        motion: () -> AppMotion = { AppMotion.default() },
        showScrollHint: () -> Boolean = { true },
    ): () -> PagerState {
        lateinit var pagerState: PagerState
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            AppTheme(motion = motion()) {
                pagerState = rememberPagerState(pageCount = { 3 })
                PaginatedContent(
                    pages = List(3) { PaginationPage("Page $it") },
                    pagerState = pagerState,
                    modifier = Modifier.height(240.dp).testTag("pager"),
                    showScrollHint = showScrollHint(),
                ) { index, _ -> Box(Modifier.fillMaxSize()) { Text("Body $index") } }
            }
        }
        return { pagerState }
    }

    private fun changeState(change: () -> Unit) {
        composeRule.runOnIdle(change)
        composeRule.waitForIdle()
    }

    private fun advanceIntoPeek(pagerState: () -> PagerState) {
        composeRule.mainClock.advanceTimeBy(600L + AppMotion.default().longMillis / 2)
        composeRule.runOnIdle { assertThat(pagerState().currentPageOffsetFraction).isGreaterThan(0f) }
    }

    private fun assertSettledOnFirstPage(pagerState: () -> PagerState) {
        repeat(5) { composeRule.mainClock.advanceTimeByFrame() }
        composeRule.runOnIdle {
            assertThat(pagerState().currentPage).isEqualTo(0)
            assertThat(pagerState().currentPageOffsetFraction).isEqualTo(0f)
        }
    }
}
