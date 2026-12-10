package com.example.myapplication.presentation.ui.scroll

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 硬规则守卫：列表行**只许等比缩放，且渲染宽永不超过布局宽**。
 *
 * 1) 任意位置 / 任意模式 / 任意混合权重下，`scaleX` 与 `scaleY` 必须相等（差 < 1e-4）；
 * 2) 两轴都不得超过 1.0 —— 1.0 就是布局宽（官方视口 `[20..364] = 344px`），越界就被圆屏剪掉；
 * 3) 屏心行严格 1:1 撑满布局宽，边缘行仍按收边曲线缩小（收边效果不许被这条守卫抹平）。
 *
 * 真实症状（主人 2026-12-11 真机）：「选中项微凸起变宽」——表冠居中行 X 多出 5%，
 * 而 Y 没有，就是"只缩一轴"。
 */
class RowScaleUniformGuardTest {

    private val viewports = listOf(384f, 480f, 240f)

    private fun sampleAll(onSample: (centerY: Float, viewport: Float, mode: ScrollInputMode, weight: Float, x: Float, y: Float) -> Unit) {
        viewports.forEach { viewport ->
            val step = viewport / 96f
            var centerY = -step * 4f
            while (centerY <= viewport + step * 4f) {
                ScrollInputMode.entries.forEach { mode ->
                    listOf(0f, 0.35f, 0.7f, 1f).forEach { weight ->
                        val (x, y) = rowScaleFor(
                            centerY = centerY,
                            viewportHeight = viewport,
                            mode = mode,
                            crownWeight = weight,
                            touchMinEdgeScale = 0.84f,
                            crownMinScale = 0.74f,
                        )
                        onSample(centerY, viewport, mode, weight, x, y)
                    }
                }
                centerY += step
            }
        }
    }

    @Test
    fun bothAxesAlwaysCarryTheSameFactor() {
        var worst = 0f
        var worstAt = ""
        sampleAll { centerY, viewport, mode, weight, x, y ->
            val delta = kotlin.math.abs(x - y)
            if (delta > worst) {
                worst = delta
                worstAt = "centerY=$centerY viewport=$viewport mode=$mode weight=$weight x=$x y=$y"
            }
        }
        assertTrue(
            "两轴缩放必须恒等，最大偏差 $worst 出现在 $worstAt",
            worst < 1e-4f,
        )
    }

    @Test
    fun renderedWidthNeverExceedsLayoutWidth() {
        sampleAll { _, _, _, _, x, y ->
            assertTrue("scaleX $x 不得 > 1.0（会撑破圆边被剪）", x <= 1f + 1e-6f)
            assertTrue("scaleY $y 不得 > 1.0", y <= 1f + 1e-6f)
        }
    }

    @Test
    fun centerRowFillsLayoutWidthExactlyOneToOne() {
        viewports.forEach { viewport ->
            listOf(ScrollInputMode.TOUCH, ScrollInputMode.CROWN).forEach { mode ->
                val (x, y) = rowScaleFor(viewport / 2f, viewport, mode)
                assertEquals("屏心行 X 必须严格 1.0（mode=$mode）", 1f, x, 1e-5f)
                assertEquals("屏心行 Y 必须严格 1.0（mode=$mode）", 1f, y, 1e-5f)
            }
        }
    }

    @Test
    fun edgeRowsStillShrinkOnBothAxes() {
        val viewport = 384f
        val crown = rowScaleFor(0f, viewport, ScrollInputMode.CROWN)
        assertEquals(0.74f, crown.first, 1e-4f)
        assertEquals(0.74f, crown.second, 1e-4f)
        val touch = rowScaleFor(0f, viewport, ScrollInputMode.TOUCH)
        assertEquals(0.84f, touch.first, 1e-4f)
        assertEquals(0.84f, touch.second, 1e-4f)
    }

    @Test
    fun degenerateViewportCollapsesToOneToOne() {
        assertEquals(1f to 1f, rowScaleFor(0f, 0f, ScrollInputMode.CROWN))
        assertEquals(1f to 1f, rowScaleFor(0f, -10f, ScrollInputMode.TOUCH))
    }
}
