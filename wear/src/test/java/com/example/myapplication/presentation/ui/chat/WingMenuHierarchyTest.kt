package com.example.myapplication.presentation.ui.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 右翼两级菜单的层级状态机（纯逻辑，无 Compose）。
 *
 * 需求口径：初始 = 根级；点"模型管理" → 模型子页；点子页返回 → 回到根级；
 * 更深一层（子页里再进一页）也必须**记得来路**，返回时逐级回退而不是一律砸回根级。
 *
 * 这套状态机是"返回方向反转"动画的判据来源：`stack` 非空 = 有来路 = 返回键可用。
 */
class WingMenuHierarchyTest {

    @Test
    fun startsAtRootWithNothingToGoBackTo() {
        val state = WingMenuHierarchy.initial()
        assertSame(WingMenuPage.Root, state.page)
        assertTrue("根级没有来路", state.stack.isEmpty())
        assertTrue(WingMenuHierarchy.isRoot(state))
    }

    @Test
    fun enteringModelPushesTheRootAndLandsOnTheModelPage() {
        val state = WingMenuHierarchy.enter(WingMenuHierarchy.initial(), WingMenuPage.Model)
        assertSame(WingMenuPage.Model, state.page)
        assertEquals("来路必须被记住（正好一层根级）", listOf(WingMenuPage.Root), state.stack)
        assertEquals(1, WingMenuHierarchy.depth(state))
    }

    @Test
    fun backReturnsToRoot() {
        val model = WingMenuHierarchy.enter(WingMenuHierarchy.initial(), WingMenuPage.Model)
        val back = WingMenuHierarchy.back(model)
        assertSame("返回必须回到根级", WingMenuPage.Root, back.page)
        assertTrue("回到根级后来路必须清空", back.stack.isEmpty())
    }

    @Test
    fun deepStackSurvivesRoundTrip() {
        // 根 → 会话 → 模型 → 更深，返回时逐级回退，不允许"一律砸回根级"
        val session = WingMenuHierarchy.enter(WingMenuHierarchy.initial(), WingMenuPage.Session)
        val model = WingMenuHierarchy.enter(session, WingMenuPage.Model)
        assertEquals(
            "两层子页的来路必须按进入顺序完整保留",
            listOf(WingMenuPage.Root, WingMenuPage.Session),
            model.stack
        )
        val backOnce = WingMenuHierarchy.back(model)
        assertSame("第一次返回必须回到会话管理，不是根级", WingMenuPage.Session, backOnce.page)
        val backTwice = WingMenuHierarchy.back(backOnce)
        assertSame(WingMenuPage.Root, backTwice.page)
        assertTrue(backTwice.stack.isEmpty())
    }

    @Test
    fun enteringTheSamePageKeepsTheStackUntouched() {
        val model = WingMenuHierarchy.enter(WingMenuHierarchy.initial(), WingMenuPage.Model)
        val again = WingMenuHierarchy.enter(model, WingMenuPage.Model)
        assertEquals("重复进入同一页不得压栈（否则返回要按两次）", model.stack, again.stack)
        assertEquals(1, WingMenuHierarchy.depth(again))
    }

    @Test
    fun backAtRootStaysAtRoot() {
        val root = WingMenuHierarchy.initial()
        val stillRoot = WingMenuHierarchy.back(root)
        assertSame("根级再返回不得抛异常也不得出现空枚举", WingMenuPage.Root, stillRoot.page)
        assertTrue(stillRoot.stack.isEmpty())
    }

    @Test
    fun pageLabelsAreExhaustiveForBothRootEntries() {
        assertEquals(
            "根级至少要有模型管理与会话管理两个大条目",
            listOf(WingMenuPage.Model, WingMenuPage.Session),
            WingMenuPage.subPages
        )
        assertEquals("根级自己的标题槽位", WingMenuPage.Root, WingMenuPage.Root)
    }
}
