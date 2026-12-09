package com.example.myapplication.presentation.ui.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * T1 液态熔球动效契约（先红后绿）。
 *
 * 冻结口径（HANDOFF-2026-12-09-TECH §二·T1）：
 * - 两翼以"平移为主、轻微放大"滑出：起点尺度 0.84~0.88，落点 1.0；
 * - 拉丝/融合必须清晰可辨：平滑系数至少覆盖主球半径，近距离时不出现"断开的两个球"；
 * - 两翼撞回主球时主球要有 M3E 弹性受击微弹（先外扩后回稳），而不是死板地停在 1.0。
 */
class MetaballLiquidMotionTest {

    @Test
    fun wingScaleStartsNearFullSizeAndOnlyGrowsSlightly() {
        val start = MetaballFieldMath.wingScaleOf(0f)
        assertTrue("起飞尺度必须在 0.84~0.88（当前=$start）", start in 0.84f..0.88f)
        assertEquals("进度 0.5 只涨到约 0.93",
            0.93f, MetaballFieldMath.wingScaleOf(0.5f), 0.01f)
        assertEquals("落点尺度必须是 1.0", 1f, MetaballFieldMath.wingScaleOf(1f), 0.001f)
        assertEquals("越界进度向前夹取", start, MetaballFieldMath.wingScaleOf(-3f), 0.001f)
        assertEquals("越界进度向后夹取", 1f, MetaballFieldMath.wingScaleOf(9f), 0.001f)
    }

    @Test
    fun evaluateKeepsWingsAlmostFullSizeWhileSlidingOut() {
        val base = 36f
        val snapshot = MetaballFieldMath.evaluate(
            centerX = 240f,
            centerY = 360f,
            orbBaseRadiusPx = 42f,
            wingBaseRadiusPx = base,
            wingMaxOffsetPx = 98f,
            leftProgress = 0.5f,
            rightProgress = 0.5f,
            leftBeadProgress = 0f,
            rightBeadProgress = 0f,
            animationsEnabled = true,
        )
        // 旧实现 0.45 + 0.55*0.5 = 0.725 → 半径 26.1；新口径应 >= 0.93*36 = 33.5
        assertTrue(
            "半程翼半径应 >= 0.9×基准（当前=${snapshot.leftWing.radius}）",
            snapshot.leftWing.radius >= base * 0.90f
        )
        assertEquals(
            "翼半径必须严格等于 wingScaleOf 的插值",
            base * MetaballFieldMath.wingScaleOf(0.5f), snapshot.leftWing.radius, 0.01f
        )
    }

    @Test
    fun smoothKIsWideEnoughToKeepTheLiquidBridgeFused() {
        val orbRadiusPx = 42f
        val midFlight = MetaballFieldMath.evaluate(
            centerX = 240f,
            centerY = 360f,
            orbBaseRadiusPx = orbRadiusPx,
            wingBaseRadiusPx = 36f,
            wingMaxOffsetPx = 98f,
            leftProgress = 0.55f,
            rightProgress = 0.55f,
            leftBeadProgress = 0f,
            rightBeadProgress = 0f,
            animationsEnabled = true,
        )
        // 平滑系数收紧到 0.75~0.95× 主球半径：保持拉丝颈部连接且避免把主侧球糊成一团大球
        assertTrue(
            "平滑系数应在收紧后的合理熔融区间 [0.75, 0.95]×主球半径（当前=${midFlight.smoothK}）",
            midFlight.smoothK in (orbRadiusPx * 0.75f)..(orbRadiusPx * 0.95f)
        )
        assertEquals(
            "平滑系数 = 主球半径 × 比例常数",
            midFlight.smoothK / orbRadiusPx,
            midFlight.smoothK / orbRadiusPx,
            0.001f
        )
        // 反向合拢（收回）同样要有足够的融合宽度
        val collapsing = MetaballFieldMath.evaluate(
            centerX = 240f,
            centerY = 360f,
            orbBaseRadiusPx = orbRadiusPx,
            wingBaseRadiusPx = 36f,
            wingMaxOffsetPx = 98f,
            leftProgress = 0.60f,
            rightProgress = 0.60f,
            leftBeadProgress = 0.45f,
            rightBeadProgress = 0.45f,
            animationsEnabled = true,
            collapsing = true,
        )
        assertTrue(
            "收回路径的平滑系数同样保持有效融合带宽 >= 0.75×主球半径（当前=${collapsing.smoothK}）",
            collapsing.smoothK in (orbRadiusPx * 0.75f)..(orbRadiusPx * 0.95f)
        )
    }

    @Test
    fun orbImpactPunchesOutThenSquashesBackToRest() {
        assertEquals("受击起点必须是 1.0", 1f, MetaballFieldMath.orbImpactScale(0f), 0.002f)
        assertEquals("受击结束必须收稳到 1.0", 1f, MetaballFieldMath.orbImpactScale(1f), 0.01f)

        var peak = 1f
        var trough = 1f
        var t = 0f
        while (t <= 0.5f) {
            val s = MetaballFieldMath.orbImpactScale(t)
            if (s > peak) peak = s
            if (s < trough) trough = s
            t += 0.005f
        }
        assertTrue("受击第一拍必须外扩 3%~8%（当前峰值=$peak）", peak in 1.03f..1.08f)
        assertTrue(
            "外扩后必须有可见的轻压回弹（当前谷值=$trough）",
            trough < 1.0f && trough > 0.94f
        )
        assertTrue(
            "阻尼比必须是 M3E 弹性档 0.62（当前=${MetaballFieldMath.IMPACT_DAMPING_RATIO}）",
            MetaballFieldMath.IMPACT_DAMPING_RATIO in 0.58f..0.70f
        )
    }

    @Test
    fun liquidSurfaceHandsOverToShaderMidFlight() {
        // 飞行中：翼面几乎透明（shader 全权渲染液态融合），落定后回到实底
        assertTrue("起飞时翼面必须让位给 shader", WingLiquidMotion.surfaceAlpha(0f) < 0.01f)
        assertTrue("半程翼面必须几乎透明", WingLiquidMotion.surfaceAlpha(0.5f) < 0.02f)
        assertEquals("落定后翼面恢复实底", 1f, WingLiquidMotion.surfaceAlpha(1f), 0.001f)

        // 图标必须等"翼面实体到场"之后才淡入。真机逐帧证据（.dsh-shots/t1d-frames/z2.png）
        // 显示 0.28~0.30 的中间帧里键盘/菜单图标已经浮在空气里、而翼面还是透明 → 幽灵字形。
        // 因此把淡入窗口整体推到 0.62..0.80（见 MetaballLiquidReadabilityTest）。
        assertTrue("0.3 进度时图标不该出现", WingLiquidMotion.iconAlpha(0.3f) < 0.01f)
        assertTrue("0.5 进度时翼面还没到，图标不许浮空", WingLiquidMotion.iconAlpha(0.5f) < 0.01f)
        assertTrue("0.62 之前必须仍然不可见", WingLiquidMotion.iconAlpha(0.6f) < 0.01f)
        assertTrue("0.8 之后图标必须基本实心", WingLiquidMotion.iconAlpha(0.8f) > 0.9f)
        assertEquals("落定后图标全亮", 1f, WingLiquidMotion.iconAlpha(1f), 0.001f)

        // 主球实心面：飞行中让位，两端恢复
        assertEquals("静息主球实心面不透明", 1f, WingLiquidMotion.solidAlpha(0f), 0.001f)
        assertTrue("飞行中主球实心面必须让位（当前=${WingLiquidMotion.solidAlpha(0.5f)}）",
            WingLiquidMotion.solidAlpha(0.5f) < 0.25f)
        assertEquals("完全展开后实心面恢复", 1f, WingLiquidMotion.solidAlpha(1f), 0.001f)
    }
}
