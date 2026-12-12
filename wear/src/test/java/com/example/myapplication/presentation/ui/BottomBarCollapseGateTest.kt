package com.example.myapplication.presentation.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 底栏"自动收起"闸的状态机契约（先红后绿）。
 *
 * 用户口径（2026-12-12）：
 *  - 自动收起只在本轮对话刚开始、用户滚动时生效；
 *  - 一旦用户主动收起或主动展开过，就取消自动收起，直到下一轮对话开始之前都保持"不自动"。
 */
class BottomBarCollapseGateTest {

    private val windowMs = 3_000L
    private val turnStart = 100_000L

    private fun armed(now: Long = turnStart) =
        BottomBarCollapseGate.onTurnStart(BottomBarCollapseGate.State(), now)

    private fun scroll(
        mode: BottomBarMode,
        state: BottomBarCollapseGate.State,
        now: Long,
        atBottom: Boolean = false,
        forceExpanded: Boolean = false,
    ) = BottomBarCollapseGate.onUserScroll(
        mode = mode,
        state = state,
        nowMs = now,
        atBottom = atBottom,
        forceExpanded = forceExpanded,
        delayMs = windowMs,
    )

    @Test
    fun scrollingBeforeAnyTurnNeverCollapses() {
        val out = scroll(BottomBarMode.Expanded, BottomBarCollapseGate.State(), turnStart)
        assertEquals("还没有本轮对话：滚动不许自动收起", BottomBarMode.Expanded, out.mode)
    }

    @Test
    fun scrollingWhileTheTurnHasJustStartedCollapses() {
        val out = scroll(BottomBarMode.Expanded, armed(), turnStart + 500L)
        assertEquals("本轮刚开始 + 用户滚动：自动收起", BottomBarMode.Collapsed, out.mode)
        assertFalse("自动收起不算用户接管", out.state.userTookOver)
    }

    @Test
    fun scrollingAfterTheTurnWindowLeavesTheBarAlone() {
        val out = scroll(BottomBarMode.Expanded, armed(), turnStart + windowMs + 1L)
        assertEquals("本轮已经过了'刚开始'的窗口：滚动不许自动收起", BottomBarMode.Expanded, out.mode)
    }

    @Test
    fun userCollapseThenExpandCancelsAutoUntilTheNextTurn() {
        val collapsed = BottomBarCollapseGate.onUserCollapse(BottomBarMode.Expanded, armed(), forceExpanded = false)
        assertEquals("主键下滑 = 主动收起", BottomBarMode.Collapsed, collapsed.mode)
        assertTrue(collapsed.state.userTookOver)
        val expanded = BottomBarCollapseGate.onUserExpand(collapsed.mode, collapsed.state, forceExpanded = false)
        assertEquals("小白条上滑/轻触 = 主动展开", BottomBarMode.Expanded, expanded.mode)
        val scrolled = scroll(expanded.mode, expanded.state, turnStart + 500L)
        assertEquals("主动收起/展开过之后，滚动不许再自动收起", BottomBarMode.Expanded, scrolled.mode)
        assertTrue(scrolled.state.userTookOver)
    }

    @Test
    fun userExpandCancelsAutoUntilTheNextTurn() {
        val auto = scroll(BottomBarMode.Expanded, armed(), turnStart + 100L)
        assertEquals(BottomBarMode.Collapsed, auto.mode)
        val tapped = BottomBarCollapseGate.onUserExpand(auto.mode, auto.state, forceExpanded = false)
        assertEquals(BottomBarMode.Expanded, tapped.mode)
        val scrolled = scroll(tapped.mode, tapped.state, turnStart + 800L)
        assertEquals("用户把按钮叫回来之后，手一碰不许再被收走", BottomBarMode.Expanded, scrolled.mode)
    }

    @Test
    fun theNextTurnRearmsAutoCollapse() {
        val taken = BottomBarCollapseGate.onUserCollapse(BottomBarMode.Expanded, armed(), forceExpanded = false)
        val rearmed = BottomBarCollapseGate.onTurnStart(taken.state, turnStart + 60_000L)
        assertFalse("新一轮对话开始：自动收起重新上膛", rearmed.userTookOver)
        val scrolled = scroll(taken.mode, rearmed, turnStart + 60_500L)
        assertEquals(BottomBarMode.Collapsed, scrolled.mode)
    }

    @Test
    fun takeoverAlsoStopsTheAutomaticRestore() {
        val taken = BottomBarCollapseGate.onUserCollapse(BottomBarMode.Expanded, armed(), forceExpanded = false)
        val atBottom = scroll(taken.mode, taken.state, turnStart + 500L, atBottom = true)
        assertEquals("用户主动收起后，滚到底不许自动展开", BottomBarMode.Collapsed, atBottom.mode)
        val contentEnd = BottomBarCollapseGate.onContentEndVisible(taken.mode, taken.state)
        assertEquals("用户主动收起后，内容结尾不许自动展开", BottomBarMode.Collapsed, contentEnd.mode)
    }

    @Test
    fun withoutTakeoverScrollingToTheBottomStillRestores() {
        val atBottom = scroll(BottomBarMode.Collapsed, armed(), turnStart + 500L, atBottom = true)
        assertEquals(BottomBarMode.Expanded, atBottom.mode)
        val contentEnd = BottomBarCollapseGate.onContentEndVisible(BottomBarMode.Collapsed, armed())
        assertEquals(BottomBarMode.Expanded, contentEnd.mode)
    }

    @Test
    fun forceExpandedNeverCollapses() {
        val scrolled = scroll(BottomBarMode.Expanded, armed(), turnStart + 100L, forceExpanded = true)
        assertEquals(BottomBarMode.Expanded, scrolled.mode)
        val forced = BottomBarCollapseGate.onUserCollapse(BottomBarMode.Expanded, armed(), forceExpanded = true)
        assertEquals("强制态吞掉主动收起", BottomBarMode.Expanded, forced.mode)
        assertTrue("但用户确实动过手：接管照记", forced.state.userTookOver)
    }

    @Test
    fun outOfRangeWindowIsClampedNotObedient() {
        // 0 秒（越界下界）夹到 1 秒：0.999 秒仍在窗口内（收），1.001 秒已出窗口（不收）
        assertEquals(
            BottomBarMode.Collapsed,
            BottomBarCollapseGate.onUserScroll(
                BottomBarMode.Expanded, armed(), turnStart + 999L,
                atBottom = false, forceExpanded = false, delayMs = 0L
            ).mode
        )
        assertEquals(
            BottomBarMode.Expanded,
            BottomBarCollapseGate.onUserScroll(
                BottomBarMode.Expanded, armed(), turnStart + 1_001L,
                atBottom = false, forceExpanded = false, delayMs = 0L
            ).mode
        )
        // 一小时（越界上界）夹到 8 秒：8 秒整仍在窗口内（收），8.001 秒已出窗口（不收）
        assertEquals(
            BottomBarMode.Collapsed,
            BottomBarCollapseGate.onUserScroll(
                BottomBarMode.Expanded, armed(), turnStart + 8_000L,
                atBottom = false, forceExpanded = false, delayMs = 3_600_000L
            ).mode
        )
        assertEquals(
            BottomBarMode.Expanded,
            BottomBarCollapseGate.onUserScroll(
                BottomBarMode.Expanded, armed(), turnStart + 8_001L,
                atBottom = false, forceExpanded = false, delayMs = 3_600_000L
            ).mode
        )
    }

    @Test
    fun stripTapAlwaysExpands() {
        val out = BottomBarCollapseGate.onUserExpand(BottomBarMode.Collapsed, BottomBarCollapseGate.State(), forceExpanded = false)
        assertEquals(BottomBarMode.Expanded, out.mode)
        assertTrue(out.state.userTookOver)
    }
}
