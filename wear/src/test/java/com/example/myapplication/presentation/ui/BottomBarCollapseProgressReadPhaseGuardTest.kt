package com.example.myapplication.presentation.ui

import com.example.myapplication.readProjectFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 收展进度的**读取阶段**守护（真机"展开/收起有点小卡"的结构性根因）。
 *
 * collapseProgress 是 ChatScreen 持有的 Animatable。旧实现把它 .value 在组合期读出来、
 * 当 Float 参数传给 BottomInteractiveBlock —— 这条动画的每一帧都会让
 * ChatScreen → BottomInteractiveBlock → MetaballLayer/主球/热区整棵重组。
 *
 * 新规则（本测试钉死）：
 *  1. ChatScreen 只许把**稳定的 lambda**下传，全文只有 lambda 体内那一处 .value；
 *  2. BottomInteractiveBlock 的函数签名必须收 () -> Float，不许再收 Float 连续量；
 *  3. 底栏内部不许把连续量求值后直接赋给组合期 val、或当参数继续往下传；
 *     组合期只允许读 derivedStateOf 折叠出来的阈值布尔量。
 */
class BottomBarCollapseProgressReadPhaseGuardTest {

    @Test
    fun chatScreenPassesAStableDrawPhaseReaderInsteadOfTheAnimatedValue() {
        val chat = cleanCode(ChatPath)

        assertFalse(
            "ChatScreen 不许把 collapseProgress.value 当参数传给底栏（组合期读 = 动画每帧整棵重组）",
            chat.contains("collapseProgress = collapseProgress.value"),
        )
        assertTrue(
            "ChatScreen 必须以稳定 lambda 下传收展进度（remember { { collapseProgress.value } }）",
            chat.contains("remember { { collapseProgress.value } }"),
        )
        assertTrue(
            "ChatScreen 必须用 collapseProgressFor 这个绘制期读取器接进底栏参数",
            chat.contains("collapseProgress = collapseProgressFor"),
        )
        assertEquals(
            "collapseProgress.value 在 ChatScreen 全文只许出现一次（就是那个 lambda 体内）；" +
                "任何额外的组合期读取都会把整棵 ChatScreen 拖回每帧重组",
            1,
            occurrences(chat, "collapseProgress.value"),
        )
    }

    @Test
    fun theBottomBlockTakesALambdaAndNeverDereferencesTheAnimatableInComposition() {
        val block = cleanCode(BottomPath)

        assertTrue(
            "BottomInteractiveBlock 的 collapseProgress 参数必须是 () -> Float（绘制/布局期读）",
            block.contains("collapseProgress: () -> Float"),
        )
        assertFalse(
            "BottomInteractiveBlock 不许再收 Float 连续量（那就是组合期读取的入口）",
            Regex("""collapseProgress:\s*Float\b""").containsMatchIn(block),
        )
        assertFalse(
            "BottomInteractiveBlock 收的是 lambda，内部不许出现 collapseProgress.value",
            block.contains("collapseProgress.value"),
        )
        assertFalse(
            "组合期不许把连续量求值成 val（旧实现：val collapseProgressRaw = collapseProgress...）",
            Regex("""val\s+collapseProgressRaw\s*=""").containsMatchIn(block),
        )
        assertFalse(
            "组合期不许把连续量求值后当参数继续往下传（旧实现：collapseFracForMetaball = collapseProgress...）",
            Regex("""collapseFracForMetaball\s*=""").containsMatchIn(block),
        )
        assertTrue(
            "组合期只许读 derivedStateOf 折叠出的阈值布尔量（isCollapsed），不许读连续量",
            block.contains("derivedStateOf { BottomBarBaseline.isCollapsed(collapseProgress()) }"),
        )
    }

    private fun occurrences(source: String, needle: String): Int {
        var count = 0
        var index = source.indexOf(needle)
        while (index >= 0) {
            count++
            index = source.indexOf(needle, index + needle.length)
        }
        return count
    }

    private fun cleanCode(path: String): String =
        readProjectFile(path)
            .replace(Regex("""/\*[\s\S]*?\*/"""), " ")
            .replace(Regex("""//[^\n]*"""), " ")

    private companion object {
        const val BottomPath =
            "src/main/java/com/example/myapplication/presentation/ui/BottomInteractiveBlock.kt"
        const val ChatPath =
            "src/main/java/com/example/myapplication/presentation/ui/chat/ChatScreen.kt"
    }
}
