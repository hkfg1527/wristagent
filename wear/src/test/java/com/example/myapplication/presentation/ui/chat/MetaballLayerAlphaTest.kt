package com.example.myapplication.presentation.ui.chat

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 熔球层"亮度化掉"收尾（先红后绿）。
 *
 * 主人真机口径：收起末段两个球位置已经到位、但视觉上还连着时，把整层亮度降下去，
 * 让中间那两个交接点靠变暗化掉，然后直接回到本来 UI 的大小 —— 收尾不再靠几何形状硬收。
 * 这里钉死包络的五条性质（对应任务书 ①~⑤）。
 */
class MetaballLayerAlphaTest {

    @Test
    fun collapseTailIsFullyOpaqueAtOrAboveSixteenPercent() {
        // ① 0.16 以上恒为 1：亮度化掉只发生在"液桥已被实心主球盘盖住"之后
        for (i in 0..24) {
            val p = 0.16f + i / 24f * (1f - 0.16f)
            assertEquals(
                "收起尾段包络在 p=$p（≥0.16）必须恒为 1，不许提前压暗",
                1f,
                MetaballLayerAlpha.collapseTailAlpha(p),
                1e-5f,
            )
        }
    }

    @Test
    fun collapseTailReachesZeroAtTheActiveGateWithoutJumping() {
        // ② 0.02（active 门硬关点）处必须精确为 0：硬关时整层已经看不见
        assertEquals(
            "p=0.02 是 shader active 门的硬关点：alpha 必须已经到 0，这一帧不许有跳变",
            0f,
            MetaballLayerAlpha.collapseTailAlpha(MetaballLayerAlpha.COLLAPSE_FADE_ZERO_PROGRESS),
            1e-5f,
        )
        // ④ 逐帧步长有界：采样 0..1 每 1/240，任何一帧的 alpha 变化都不许超过 0.35（不许 1 → 0 硬跳）
        var previous = MetaballLayerAlpha.layerAlpha(0f, collapsing = true)
        var p = 1f / 240f
        while (p <= 1f + 1e-6f) {
            val current = MetaballLayerAlpha.layerAlpha(p, collapsing = true)
            assertTrue(
                "收起方向逐帧 alpha 步长必须 ≤ 0.35（p=$p 上一帧=$previous 当前=$current）",
                abs(current - previous) <= 0.35f,
            )
            previous = current
            p += 1f / 240f
        }
    }

    @Test
    fun collapseTailFadesMonotonicallyAlongTheRetractDirection() {
        // ③ 单调不增：按收起方向（p 从 1 递减到 0）采样，alpha 只许越来越暗
        var previous = MetaballLayerAlpha.collapseTailAlpha(1f)
        var p = 1f
        while (p >= 0f) {
            val current = MetaballLayerAlpha.collapseTailAlpha(p)
            assertTrue(
                "收起方向上 alpha 不许回升（p=$p 上一帧=$previous 当前=$current）",
                current <= previous + 1e-6f,
            )
            previous = current
            p -= 1f / 240f
        }
    }

    @Test
    fun collapseTailActuallyDimsBeforeTheBridgeIsGone() {
        // 业务最低要求：液桥已被实心盘盖住的区段（p ≤ 0.08）必须已经明显变暗，
        // 而不是等几何消失 —— 否则"弹一下"只是换成"啪一下没了"。
        assertEquals(
            "p=0.02 必须是 0（硬关前已经看不见）",
            0f,
            MetaballLayerAlpha.layerAlpha(0.02f, collapsing = true),
            1e-5f,
        )
        assertTrue(
            "p=0.08（液桥已被主球盘完全盖住）层亮度必须已经降到 20% 以下（当前=" +
                MetaballLayerAlpha.layerAlpha(0.08f, collapsing = true) + "）",
            MetaballLayerAlpha.layerAlpha(0.08f, collapsing = true) <= 0.20f,
        )
        assertTrue(
            "p=0.12 层亮度必须在 30%~80%（当前=" +
                MetaballLayerAlpha.layerAlpha(0.12f, collapsing = true) + "）",
            MetaballLayerAlpha.layerAlpha(0.12f, collapsing = true) in 0.30f..0.80f,
        )
        // 0.16..0.94 这段仍是满亮度（液桥还在画面里）
        for (p in listOf(0.16f, 0.5f, 0.9f, 0.94f)) {
            assertEquals("p=$p 层必须满亮度", 1f, MetaballLayerAlpha.layerAlpha(p, collapsing = true), 1e-5f)
        }
    }

    @Test
    fun expandingDirectionKeepsTheExistingFadeOut() {
        // ⑤ 展开方向曲线不变：0.94 → 1 淡出，p=1 处 0、p=0.9 处接近 1
        for (p in listOf(0f, 0.25f, 0.5f, 0.9f, 0.93f, 0.94f, 0.97f, 1f)) {
            assertEquals(
                "展开方向 alpha 必须逐点等于旧 wingDissolve = 1 - smoothstep(0.94, 1, p)（p=$p）",
                legacyExpandAlpha(p),
                MetaballLayerAlpha.layerAlpha(p, collapsing = false),
                1e-5f,
            )
        }
        assertEquals(
            "p=1 两翼完全到位：液面层必须为 0",
            0f,
            MetaballLayerAlpha.layerAlpha(1f, collapsing = false),
            1e-5f,
        )
        assertTrue(
            "p=0.9 液面层必须仍接近满亮度（当前=" +
                MetaballLayerAlpha.layerAlpha(0.9f, collapsing = false) + "）",
            MetaballLayerAlpha.layerAlpha(0.9f, collapsing = false) > 0.99f,
        )
    }

    /** 旧 wingDissolve 的逐点期望（测试自带实现，防止生产实现与断言同源漂移）。 */
    private fun legacyExpandAlpha(progress: Float): Float {
        val t = ((progress - 0.94f) / (1f - 0.94f)).coerceIn(0f, 1f)
        return 1f - t * t * (3f - 2f * t)
    }
}
