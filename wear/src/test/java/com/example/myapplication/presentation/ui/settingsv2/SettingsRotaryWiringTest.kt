package com.example.myapplication.presentation.ui.settingsv2

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 表冠必须在**五套风格**里都能滚设置页（0.0.0.283）。
 *
 * 真机背景（0.0.0.282 实测）：官方 `TransformingLazyColumn` 只管触摸滚动，表冠要自己挂
 * `Modifier.rotaryScrollable`。当时只有 TERMINAL 接了（它走自己的 `RotaryBus`），
 * 另外四套**一行都没接** —— 在 M3_CARD 上转表冠，可点文本签名完全不变。
 *
 * 这条测试读源码钉住"四套 Material 风格都挂了同一个 helper、且 helper 用的是官方 snap 行为"。
 * 为什么不做渲染测试：`rotaryScrollable` 的效果要靠真机表冠（或 framework 的 SOURCE_ROTARY_ENCODER）
 * 才能触发，Robolectric 里注入了也不会动 —— 0.0.0.282 试过 `sendevent` 与 `input roll`，两条都拿不到事件。
 */
class SettingsRotaryWiringTest {

    private fun styleFile(name: String): String =
        File("wear/src/main/java/com/example/myapplication/presentation/ui/settingsv2/style/$name")
            .let { if (it.exists()) it else File("../wear/src/main/java/com/example/myapplication/presentation/ui/settingsv2/style/$name") }
            .readText()

    private fun helperFile(): String =
        File("wear/src/main/java/com/example/myapplication/presentation/ui/settingsv2/common/SettingsRotary.kt")
            .let { if (it.exists()) it else File("../wear/src/main/java/com/example/myapplication/presentation/ui/settingsv2/common/SettingsRotary.kt") }
            .readText()

    @Test
    fun fourMaterialStylesWireTheCrown() {
        listOf("M3CardStyle.kt", "M3ListStyle.kt", "ArcStyle.kt", "SquareStyle.kt").forEach { f ->
            val src = styleFile(f)
            assertTrue(
                "$f 的列表必须挂 settingsRotaryScrollable(state)，否则表冠滚不动",
                src.contains("settingsRotaryScrollable(state)"),
            )
            assertTrue("$f 必须 import 这个 helper", src.contains("common.settingsRotaryScrollable"))
        }
    }

    @Test
    fun terminalKeepsItsOwnLineBasedRotary() {
        // TERMINAL 的表冠是"按行滚"（真终端语义），走 RotaryBus，不该被改成吸附式
        val src = styleFile("TerminalStyle.kt")
        assertTrue("TERMINAL 必须自己订阅 RotaryBus", src.contains("RotaryBus.events.collect"))
        assertTrue("TERMINAL 必须用 rotaryLinesToScroll 换算行数", src.contains("rotaryLinesToScroll("))
        assertFalse(
            "TERMINAL 不要挂吸附式 rotaryScrollable（两套会打架）",
            src.contains("settingsRotaryScrollable("),
        )
    }

    @Test
    fun helperUsesTheOfficialSnapBehaviour() {
        val src = helperFile()
        assertTrue(
            "必须用官方 rotaryScrollable",
            src.contains("rotaryScrollable("),
        )
        assertTrue(
            "必须用 snapBehavior(TransformingLazyColumnState)：list 本身是吸附滚动，表冠也要吸附",
            src.contains("RotaryScrollableDefaults.snapBehavior(scrollableState = state)"),
        )
        assertFalse(
            "不要自己塞 TransformingLazyColumnRotarySnapLayoutInfoProvider（1.7.1 里是 internal，编译不过）",
            // 只看"真正的调用/构造形态"，注释里提到类名不算
            src.contains("= TransformingLazyColumnRotarySnapLayoutInfoProvider(") ||
                src.contains("rotarySnapLayoutInfoProvider ="),
        )
        assertTrue("必须带 FocusRequester（Wear 表冠事件只发给有焦点的节点）", src.contains("focusRequester(rotaryFocus)"))
        assertTrue("节点必须 focusable", src.contains(".focusable()"))
    }
}
