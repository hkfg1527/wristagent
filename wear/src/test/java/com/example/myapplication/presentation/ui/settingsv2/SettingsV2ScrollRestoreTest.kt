package com.example.myapplication.presentation.ui.settingsv2

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 子页关闭后必须**滚回父行**，五套一视同仁（0.0.0.285）。
 *
 * 真机缺陷（0.0.284）：TERMINAL 的 `TerminalSettings` 没有 `scrollToKey` / `onScrollConsumed` 两个参数，
 * 而 `SettingsV2Screen` 只给四套 Material 传了它们 —— 于是在终端风格里从「识别语言」子页选完一项回来，
 * 页脚从 **3/4 直接变 1/4**（列表弹到第 1 页，用户丢了位置）。
 *
 * 这条测试读源码钉住"五套都接同一个回滚协议"，因为滚动效果本身在 Robolectric 里不可靠
 * （列表是 `TransformingLazyColumn`，测量依赖真实视口）。
 */
class SettingsV2ScrollRestoreTest {

    private fun read(rel: String): String =
        File("wear/src/main/java/com/example/myapplication/presentation/ui/settingsv2/$rel")
            .let { if (it.exists()) it else File("../wear/src/main/java/com/example/myapplication/presentation/ui/settingsv2/$rel") }
            .readText()

    @Test
    fun terminalAcceptsScrollRestore() {
        val src = read("style/TerminalStyle.kt")
        assertTrue("TerminalSettings 必须收 scrollToKey", src.contains("scrollToKey: String? = null"))
        assertTrue("TerminalSettings 必须收 onScrollConsumed", src.contains("onScrollConsumed: (() -> Unit)? = null"))
        assertTrue(
            "必须真的滚过去（用 absoluteItemIndex 换算 + state.scrollToItem）",
            src.contains("absoluteItemIndex(sections)[key]") && src.contains("state.scrollToItem(index)"),
        )
        assertTrue(
            "程序化滚动要标记，别把焦点行带跑",
            src.contains("programmaticScroll = true") && src.contains("onScrollConsumed?.invoke()"),
        )
    }

    @Test
    fun screenPassesTheSameProtocolToAllFiveStyles() {
        val screen = read("SettingsV2Screen.kt")
        // 四套 Material 一行一个（同一模板），加 TERMINAL 的显式传参
        val occurrences = Regex("scrollToKey = restoreKey").findAll(screen).count()
        assertTrue("五套都必须传 scrollToKey = restoreKey，实际 $occurrences 处", occurrences >= 5)
        assertTrue(
            "TERMINAL 分支里必须同时传 onScrollConsumed（清掉 restoreKey，避免下次又跳）",
            screen.contains("onScrollConsumed = { restoreKey = null }"),
        )
    }
}
