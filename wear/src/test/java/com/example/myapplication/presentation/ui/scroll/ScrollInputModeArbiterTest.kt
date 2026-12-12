package com.example.myapplication.presentation.ui.scroll

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

/**
 * 点击不许切换滚动模式。
 *
 * 触摸与表冠是两套收边曲线（边缘 0.84 / 0.74），切换靠 crownWeight 弹簧插值。
 * 老实现里「手指一按下就切 TOUCH」，于是点一下列表项，所有行会从表冠曲线弹到触摸曲线再弹回，
 * 屏幕上就是一次无意义的抖动。判定必须看位移，不看按下。
 */
class ScrollInputModeArbiterTest {

    private val slop = 10f

    @Test
    fun aBareTapNeverFlipsToTouch() {
        val arbiter = ScrollInputModeArbiter(touchSlopPx = slop)

        val onDown = arbiter.onPointerEvent(pressed = true, dragDistancePx = 0f)
        val onUp = arbiter.onPointerEvent(pressed = false, dragDistancePx = 0f)

        assertNull("按下不算滑动", onDown)
        assertNull("抬起不算滑动", onUp)
    }

    @Test
    fun aTinyJitterUnderTheSlopIsStillATap() {
        val arbiter = ScrollInputModeArbiter(touchSlopPx = slop)

        val down = arbiter.onPointerEvent(pressed = true, dragDistancePx = 0f)
        val wobble = arbiter.onPointerEvent(pressed = true, dragDistancePx = 4.5f)

        assertNull(down)
        assertNull("手指抖一下不是滑动，不许切换", wobble)
    }

    @Test
    fun aRealDragFlipsToTouchAsSoonAsTheSlopIsExceeded() {
        val arbiter = ScrollInputModeArbiter(touchSlopPx = slop)

        arbiter.onPointerEvent(pressed = true, dragDistancePx = 0f)
        val moved = arbiter.onPointerEvent(pressed = true, dragDistancePx = 12f)

        assertEquals(ScrollInputMode.TOUCH, moved)
    }

    @Test
    fun theSlopAccumulatesAcrossFrames() {
        val arbiter = ScrollInputModeArbiter(touchSlopPx = slop)

        arbiter.onPointerEvent(pressed = true, dragDistancePx = 4f)
        val second = arbiter.onPointerEvent(pressed = true, dragDistancePx = 4f)
        val third = arbiter.onPointerEvent(pressed = true, dragDistancePx = 4f)

        assertNull("两帧共 8px 还没到阈值", second)
        assertEquals("三帧累计 12px 越过阈值", ScrollInputMode.TOUCH, third)
    }

    @Test
    fun releaseResetsTheAccumulator() {
        val arbiter = ScrollInputModeArbiter(touchSlopPx = slop)

        arbiter.onPointerEvent(pressed = true, dragDistancePx = 9f)
        arbiter.onPointerEvent(pressed = false, dragDistancePx = 0f)
        val secondTapDrag = arbiter.onPointerEvent(pressed = true, dragDistancePx = 9f)

        assertNull("上一次手势的位移不许攒到这一次", secondTapDrag)
    }

    @Test
    fun oneBigFrameOfMovementCounts() {
        val arbiter = ScrollInputModeArbiter(touchSlopPx = slop)

        val moved = arbiter.onPointerEvent(pressed = true, dragDistancePx = 40f)

        assertEquals(ScrollInputMode.TOUCH, moved)
    }

    @Test
    fun turningTheCrownSwitchesBackToCrown() {
        val arbiter = ScrollInputModeArbiter(touchSlopPx = slop)

        arbiter.onPointerEvent(pressed = true, dragDistancePx = 40f)

        assertEquals(ScrollInputMode.CROWN, arbiter.onRotary())
    }

    @Test
    fun theCrownClearsTheUnfinishedDragAccumulator() {
        val arbiter = ScrollInputModeArbiter(touchSlopPx = slop)

        arbiter.onPointerEvent(pressed = true, dragDistancePx = 8f)
        arbiter.onRotary()
        val afterCrown = arbiter.onPointerEvent(pressed = true, dragDistancePx = 8f)

        assertNull("转完表冠再按，不能凭上一次的累计直接判滑动", afterCrown)
    }

    @Test
    fun thePointerPathNeverAssignsTouchDirectly() {
        val source = File("src/main/java/com/example/myapplication/presentation/ui/scroll/SilkyScroll.kt")
            .readText()

        assertEquals(
            "TOUCH 只能由 ScrollInputModeArbiter 判定后写入，指针通路不许自己写",
            0,
            Regex(Regex.escape("modeState.value = ScrollInputMode.TOUCH")).findAll(source).count(),
        )
    }
}
