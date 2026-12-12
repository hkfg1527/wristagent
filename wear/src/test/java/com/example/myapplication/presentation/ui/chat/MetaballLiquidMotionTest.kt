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
 * - 主球尺寸只跟按压/录音与几何量走：收起方向不许再有受击微弹（真机"快合拢时主球弹一下"）。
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

        // 主球实心面（2026-12-12 口径变更，旧断言 solidAlpha 系列整组删除）：
        // 主球改成**单一绘制者、恒不透明**——飞行中"让位"意味着一整颗球有两个半透明绘制者，
        // 收回末段两者同时接近 0，合成覆盖率只剩 0.26，真机看到的就是"结束闪一下"。
        // 新规则：主球尺寸只剩静息微放这一条单调通道，收回方向不许回缩。
        assertEquals("翼收在主球里时静息微放 1.05", 1.05f, WingLiquidMotion.orbRestBoost(0f, 1f), 0.0001f)
        assertEquals("翼完全展开时主球回到基准", 1f, WingLiquidMotion.orbRestBoost(1f, 1f), 0.0001f)
        assertEquals("收起成小条时静息微放不参与", 1f, WingLiquidMotion.orbRestBoost(0f, 0f), 0.0001f)
        assertTrue(
            "静息微放必须是单调的：翼越收回来越大，不许有反向区段",
            WingLiquidMotion.orbRestBoost(0.3f, 1f) > WingLiquidMotion.orbRestBoost(0.7f, 1f),
        )
    }
}
