package com.example.myapplication.presentation.ui

import com.example.myapplication.readProjectFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * 底栏纵向基线的单真源契约（先红后绿）。
 *
 * 真机症状：静息/飞行/落定三个位置、收回上跳、收起小条整条越出屏底 ——
 * 三条都是"同一条位移被写了三遍"的直接后果，所以这里把不变量钉成可断言的纯函数：
 * 连续、单次、收起态仍在屏内、且纵向上只有一处写者。
 */
class BottomBarBaselineTest {

    /** Pixel Watch 2：384×384px、密度 2.0 → 屏 192dp；底栏底距 18dp、栏高 58dp。 */
    private val screenHeightDp = 192f
    private val bottomInsetDp = 18f
    private val blockHeightDp = 58f

    @Test
    fun baselineIsContinuousAcrossTheWholeCollapseRange() {
        val step = 0.01f
        var previous = BottomBarBaseline.offsetDp(0f)
        var x = step
        var maxJump = 0f
        while (x <= 1f + 1e-4f) {
            val current = BottomBarBaseline.offsetDp(x)
            maxJump = maxOf(maxJump, abs(current - previous))
            previous = current
            x += step
        }
        // 合计约 24dp 跨 100 步：1% 进度最多挪 0.3dp，出现台阶就说明又换了基线来源
        assertTrue("基线在 collapseFraction 上出现台阶（最大跳变 ${maxJump}dp）", maxJump <= 0.3f)
    }

    @Test
    fun restStatePutsOrbAndWingsOnTheSameCenterLine() {
        // 两翼由 WingContainerTransformMath 钉在栏心 = 192−18−29 = 145dp（290px），
        // 主球必须与它们同心：多出来的静息下沉就是真机上的 12px 错位。
        assertEquals(
            "落定态主球中心必须与两翼同心（栏心 145dp）",
            145f,
            BottomBarBaseline.orbCenterYDp(screenHeightDp, bottomInsetDp, blockHeightDp, 1f),
            0.001f
        )
        assertEquals("落定位移必须为 0", 0f, BottomBarBaseline.offsetDp(1f), 0.001f)
    }

    @Test
    fun collapsedStripCenterStaysOnScreen() {
        val center = BottomBarBaseline.orbCenterYDp(screenHeightDp, bottomInsetDp, blockHeightDp, 0f)
        assertTrue("收起态小条中心必须 ≤170dp（实得 ${center}dp；旧实现 209dp，整条在屏外）", center <= 170f)
        assertTrue("收起态小条中心必须仍在屏内（实得 ${center}dp）", center < screenHeightDp)
    }

    @Test
    fun theBaselineIsAppliedExactlyOnceInTheBlock() {
        val code = cleanCode("src/main/java/com/example/myapplication/presentation/ui/BottomInteractiveBlock.kt")
        val writers = Regex("translationY").findAll(code).count()
        assertEquals(
            "纵向位移必须只有一处写者：热区/视觉/液桥各写一次就是把小条推出屏底（209dp）的根因，实得 $writers 处",
            1,
            writers
        )
        assertTrue(
            "唯一那处必须消费 BottomBarBaseline.offsetDp，不许再在本地拼常数",
            code.contains("BottomBarBaseline.offsetDp")
        )
    }

    @Test
    fun theMetaballLayerDoesNotCarryItsOwnVerticalBaseline() {
        val shader = cleanCode("src/main/java/com/example/myapplication/presentation/ui/chat/MetaballLayer.kt")
        assertTrue("液桥层不许自己叠 translationY（必须跟着同一个容器走）", !shader.contains("translationY"))
    }

    /** 去注释：守护断言不许被实现注释里的字面量骗绿。 */
    private fun cleanCode(path: String): String =
        readProjectFile(path)
            .replace(Regex("/\\*[\\s\\S]*?\\*/"), " ")
            .replace(Regex("//[^\\n]*"), " ")
}
