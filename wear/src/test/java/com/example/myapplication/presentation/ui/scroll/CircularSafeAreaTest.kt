package com.example.myapplication.presentation.ui.scroll

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 圆屏安全区几何：行四角必须落在内切圆里，否则两端会被表壳切平。
 *
 * 起点是实机量到的坏数据：384px 圆屏上，172dp 行（345px）未收时 x=20..363，
 * 四角距圆心 180.3px，距可见圆边仅 11.7px。
 */
class CircularSafeAreaTest {

    private val viewport = 384f
    private val centerY = 192f
    private val rowW = 345f
    private val rowH = 109f

    private fun cornerDistance(scaleX: Float, w: Float, h: Float, cy: Float, vh: Float): Float {
        val halfW = w * scaleX / 2f
        val reach = kotlin.math.abs(cy - vh / 2f) + h / 2f
        return kotlin.math.sqrt(halfW * halfW + reach * reach)
    }

    @Test
    fun centeredRowIsClampedInsideTheSafeCircle() {
        val limit = CircularSafeArea.clampScaleX(
            requestedScaleX = 1f,
            rowWidthPx = rowW,
            rowHeightPx = rowH,
            centerY = centerY,
            viewportWidthPx = viewport,
            viewportHeightPx = viewport,
        )

        assertTrue("居中行必须被收窄（实收 $limit）", limit < 1f)
        // 收到上限后四角正好压在安全圆上，且明显离开可见圆边
        val dist = cornerDistance(limit, rowW, rowH, centerY, viewport)
        val safeRadius = viewport / 2f * CircularSafeArea.SafeFraction
        assertTrue("四角 $dist 必须不超过安全半径 $safeRadius", dist <= safeRadius + 0.01f)
        assertTrue("四角应贴到安全圆而不是收得过狠（$dist vs $safeRadius）", dist >= safeRadius - 0.5f)
        // 两侧各留出 12px 以上（6dp+）肉眼可辨的边距
        val halfW = rowW * limit / 2f
        assertTrue("左右边距必须 >= 12px（实为 ${180f - halfW}）", 180f - halfW >= 12f)
    }

    @Test
    fun narrowRowKeepsRequestBodyScaleIncludingCrownFlare() {
        val flared = CircularSafeArea.clampScaleX(
            requestedScaleX = 1.05f,
            rowWidthPx = 240f,
            rowHeightPx = 80f,
            centerY = centerY,
            viewportWidthPx = viewport,
            viewportHeightPx = viewport,
        )

        assertEquals("窄行撑得开，表冠微展不该被吃掉", 1.05f, flared, 0.0001f)
    }

    @Test
    fun crownFlareCannotPushAWideRowPastTheSafeCircle() {
        val flared = CircularSafeArea.clampScaleX(
            requestedScaleX = 1.05f,
            rowWidthPx = rowW,
            rowHeightPx = rowH,
            centerY = centerY,
            viewportWidthPx = viewport,
            viewportHeightPx = viewport,
        )

        assertTrue("表冠微展 1.05 必须被几何上限压住（实为 $flared）", flared < 1.05f)
        val dist = cornerDistance(flared, rowW, rowH, centerY, viewport)
        val safeRadius = viewport / 2f * CircularSafeArea.SafeFraction
        assertTrue("四角 $dist 超出安全半径 $safeRadius", dist <= safeRadius + 0.01f)
    }

    @Test
    fun offCenterRowGetsATighterLimitThanTheCenteredOne() {
        val centered = CircularSafeArea.clampScaleX(1f, rowW, rowH, centerY, viewport, viewport)
        val offCenter = CircularSafeArea.clampScaleX(
            requestedScaleX = 1f,
            rowWidthPx = rowW,
            rowHeightPx = rowH,
            centerY = centerY - 60f,
            viewportWidthPx = viewport,
            viewportHeightPx = viewport,
        )

        assertTrue("离屏心越远收得越紧（居中 $centered / 偏离 $offCenter）", offCenter < centered)
    }

    @Test
    fun rowAlreadyBeyondTheSafeCircleIsLeftToTheEdgeFade() {
        val result = CircularSafeArea.clampScaleX(
            requestedScaleX = 0.84f,
            rowWidthPx = rowW,
            rowHeightPx = rowH,
            centerY = 8f,
            viewportWidthPx = viewport,
            viewportHeightPx = viewport,
        )

        assertEquals("整块越过安全圆的行交给边缘淡出，几何不再插嘴", 0.84f, result, 0.0001f)
    }

    @Test
    fun invalidMeasurementsNeverProduceNaNOrCollapse() {
        val samples = listOf(
            CircularSafeArea.clampScaleX(Float.NaN, rowW, rowH, centerY, viewport, viewport),
            CircularSafeArea.clampScaleX(1f, 0f, rowH, centerY, viewport, viewport),
            CircularSafeArea.clampScaleX(1f, rowW, rowH, Float.POSITIVE_INFINITY, viewport, viewport),
            CircularSafeArea.clampScaleX(1f, rowW, rowH, centerY, 0f, viewport),
            CircularSafeArea.clampScaleX(1f, Float.NaN, rowH, centerY, viewport, viewport),
        )

        samples.forEach { value ->
            assertTrue("非法输入返回 $value 必须有限", value.isFinite())
            assertTrue("非法输入不得把行收成 0（$value）", value > 0.5f)
        }
        assertFalse(samples.any { it.isNaN() })
    }

    @Test
    fun safeFractionTightensTheLimitMonotonicallyAndNeverFabricates() {
        // 三角验证：两组真正会触发的安全系数，边界必须同向变化
        val tight = CircularSafeArea.clampScaleX(1f, rowW, rowH, centerY, viewport, viewport, safeFraction = 0.80f)
        val loose = CircularSafeArea.clampScaleX(1f, rowW, rowH, centerY, viewport, viewport, safeFraction = 0.90f)

        assertTrue("安全半径越小收得越紧（0.80 -> $tight, 0.90 -> $loose）", tight < loose)
        assertTrue("0.90 也收不回满宽（$loose）", loose < 1f)
        // 边界：几何上限一旦高于原宽就不许再拦（0.98 时四角本就在圆内）
        val unbounded = CircularSafeArea.clampScaleX(1f, rowW, rowH, centerY, viewport, viewport, safeFraction = 0.98f)
        assertEquals("几何上限高于 1 不得反向放大或压窄", 1f, unbounded, 0.0001f)
    }
}
