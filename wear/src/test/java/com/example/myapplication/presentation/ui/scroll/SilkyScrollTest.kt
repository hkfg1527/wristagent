package com.example.myapplication.presentation.ui.scroll

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * `SilkyScroll` 的可执行规格（纯函数部分，不依赖 Android）。
 *
 * 这个文件是上一阶段在真机上调出来的手感实现，一直没有测试。这里钉住四件在真机上出过事的事：
 * 1. **错峰延迟不能随行号线性增长** —— 否则滚到列表深处时，新进视口的行要等几百毫秒才开始淡入，
 *    使劲转一下表冠就是"整片全黑，再慢慢浮上来"（0.0.0.292 用户报的就是这个）。
 * 2. 只有首屏内的行播入场动画，其余行一进组合就是完成态。
 * 3. 圆屏收边取"上/中/下"三处弦长的最小值，缩到下限就不再缩。
 * 4. 终端式按行滚动的余数规则。
 */
class SilkyScrollTest {

    private val motion = SilkyMotions.M3e

    // ===================== 入场错峰 =====================

    @Test
    fun firstRowHasNoDelayAndStaggerGrowsPerRow() {
        assertEquals("首行立刻开始", 0L, SilkyMotions.enterDelayMs(0, motion))
        assertEquals(motion.staggerMs, SilkyMotions.enterDelayMs(1, motion))
        assertEquals(motion.staggerMs * 2, SilkyMotions.enterDelayMs(2, motion))
    }

    /**
     * 核心回归：延迟必须**夹在首屏内**。
     *
     * 旧实现是 `index * staggerMs`：第 20 行要等 640ms（旧参数 40ms 时是 800ms），
     * 这段时间 alpha 还是 0 —— 猛滚时就是一片黑。
     */
    @Test
    fun staggerDelayIsClampedSoDeepRowsNeverWaitLong() {
        val cap = motion.enterMaxIndex
        assertEquals(
            "第 20 行的延迟必须被夹到上限",
            motion.staggerMs * cap,
            SilkyMotions.enterDelayMs(20, motion),
        )
        assertEquals(SilkyMotions.enterDelayMs(cap, motion), SilkyMotions.enterDelayMs(99, motion))
        assertTrue(
            "最坏情况下的等待也必须短于一次呼吸（< 200ms），否则就是'先黑再慢慢进'",
            SilkyMotions.enterDelayMs(999, motion) < 200L,
        )
        assertEquals("负行号按 0 处理", 0L, SilkyMotions.enterDelayMs(-5, motion))
    }

    @Test
    fun onlyTheFirstScreenfulsPlayAnEnterAnimation() {
        assertTrue(SilkyMotions.playsEnter(0, motion))
        assertTrue(SilkyMotions.playsEnter(motion.enterMaxIndex - 1, motion))
        assertFalse(
            "首屏之外的行必须一进组合就是完成态，不能淡入",
            SilkyMotions.playsEnter(motion.enterMaxIndex, motion),
        )
        assertFalse(SilkyMotions.playsEnter(40, motion))
    }

    @Test
    fun enterDurationIsShortEnoughToNotFeelLikeAFade() {
        // 用户原话"浮动动画太长了"：单行入场必须远短于 300ms
        assertTrue("入场时长 ${motion.enterMs}ms 太长", motion.enterMs <= 220)
        assertTrue("入场位移 ${motion.enterSlide} 太大", motion.enterSlide.value <= 8f)
    }

    // ===================== 边缘淡出 =====================

    @Test
    fun edgeAlphaKeepsTheRowReadableAtTheVeryEdge() {
        assertEquals("屏心完全不透明", 1f, SilkyMotions.edgeAlpha(0f, motion), 1e-4f)
        assertEquals(
            "贴边时只降到下限，不能降到看不见",
            motion.edgeAlphaMin,
            SilkyMotions.edgeAlpha(1f, motion),
            1e-4f,
        )
        assertTrue("下限必须仍然可读（>= 0.5）", motion.edgeAlphaMin >= 0.5f)
        // 单调：越往边越淡，绝不回弹
        var previous = 1f
        for (step in 0..10) {
            val next = SilkyMotions.edgeAlpha(step / 10f, motion)
            assertTrue("第 $step 步不该变亮", next <= previous + 1e-4f)
            previous = next
        }
    }

    // ===================== 圆屏收边 =====================

    @Test
    fun circleFitDoesNotShrinkAnElementSittingInTheMiddle() {
        // 正中心的一"点"：三处弦长都是 384 → 系数正好 1
        assertEquals(
            1f,
            circleFitScale(top = 192f, bottom = 192f, screenW = 384f, screenH = 384f),
            1e-3f,
        )
        // 一行有高度就必然差一点：64px 高的行居中时，上边已经离屏心 32px，
        // 弦长 378.6px / 384 = 0.986 —— 这是几何事实，不是误差。
        val centered = circleFitScale(top = 160f, bottom = 224f, screenW = 384f, screenH = 384f)
        assertTrue("居中一行应几乎不缩（实际 $centered）", centered > 0.98f)
        assertTrue("但也不能超过 1", centered <= 1f)
    }

    @Test
    fun circleFitShrinksToTheFloorWhenTheElementReachesTheEdge() {
        val scale = circleFitScale(top = 0f, bottom = 96f, screenW = 384f, screenH = 384f, minScale = 0.76f)
        assertEquals("贴到圆边就缩到下限，不再往下缩", 0.76f, scale, 1e-3f)
        assertTrue("永远不放大", scale <= 1f)
    }

    @Test
    fun circleFitUsesTheNarrowestOfTheThreeSamplePoints() {
        // 元素跨过顶部圆弧：上边几乎为 0 弦 → 必须按上边算，而不是按中线
        val crossing = circleFitScale(top = 4f, bottom = 120f, screenW = 384f, screenH = 384f, minScale = 0.1f)
        val byMid = chordWidthAt(62f, 384f, 384f) / 384f
        assertTrue("跨界元素必须比按中线算出来的更小", crossing < byMid)
    }

    @Test
    fun chordWidthIsZeroOutsideTheCircleAndMaximalAtTheCentre() {
        assertEquals(0f, chordWidthAt(-10f, 384f, 384f), 1e-3f)
        assertEquals(0f, chordWidthAt(400f, 384f, 384f), 1e-3f)
        assertEquals(384f, chordWidthAt(192f, 384f, 384f), 1e-3f)
        // 关于中线对称
        assertEquals(chordWidthAt(100f, 384f, 384f), chordWidthAt(284f, 384f, 384f), 1e-3f)
    }

    // ===================== 终端式按行滚动 =====================

    @Test
    fun rotaryLinesAccumulateRemainders() {
        val (rest1, lines1) = rotaryLinesToScroll(0f, 18f, 36f)
        assertEquals(0, lines1)
        assertEquals(18f, rest1, 1e-4f)

        val (rest2, lines2) = rotaryLinesToScroll(rest1, 18f, 36f)
        assertEquals(1, lines2)
        assertEquals(0f, rest2, 1e-4f)

        val (rest3, lines3) = rotaryLinesToScroll(0f, 126f, 36f)
        assertEquals(3, lines3)
        assertEquals(18f, rest3, 1e-4f)
    }

    @Test
    fun rotaryLinesGoNegativeWithoutBouncing() {
        val (rest, lines) = rotaryLinesToScroll(0f, -20f, 36f)
        assertEquals("不够一行就不走，否则反向会回弹", 0, lines)
        assertEquals(-20f, rest, 1e-4f)
    }

    @Test
    fun rotaryLinesRejectAZeroLineHeight() {
        val (rest, lines) = rotaryLinesToScroll(5f, 100f, 0f)
        assertEquals(0, lines)
        assertEquals(5f, rest, 1e-4f)
    }
}
